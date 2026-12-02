package com.betwarrior.trainer.api.error;

import java.net.URI;
import java.util.List;
import java.util.Map;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;

import com.betwarrior.trainer.domain.error.BusinessRuleViolation;
import com.betwarrior.trainer.domain.error.CatalogUnavailable;
import com.betwarrior.trainer.domain.error.Conflict;
import com.betwarrior.trainer.domain.error.DomainError;
import com.betwarrior.trainer.domain.error.InvalidInput;
import com.betwarrior.trainer.domain.error.NotFound;

/**
 * Traduce errores a Problem Details (RFC 9457) según la tabla de research R9:
 * 400 entrada inválida · 404 inexistente · 409 conflicto de estado · 422 regla de negocio · 503 PokéAPI.
 * <p>
 * Precedencia máxima: con {@code spring.webflux.problemdetails.enabled} Boot registra su propio
 * handler, que cubre los errores del framework no mapeados acá, pero no debe ganarle a este.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ProblemDetailsHandler {

	static final String TYPE_BASE = "https://pokeapi-reactor/problems/";
	private static final HttpStatus UNPROCESSABLE = HttpStatus.valueOf(422);
	private static final Logger log = LoggerFactory.getLogger(ProblemDetailsHandler.class);

	@ExceptionHandler(DomainError.class)
	ProblemDetail handleDomainError(DomainError error, ServerWebExchange exchange) {
		// Exhaustivo sobre la jerarquía sealed: una categoría nueva no compila hasta mapearla.
		var mapping = switch (error) {
			case InvalidInput e -> new Mapping(HttpStatus.BAD_REQUEST, "Datos inválidos");
			case NotFound e -> new Mapping(HttpStatus.NOT_FOUND, "Recurso inexistente");
			case Conflict e -> new Mapping(HttpStatus.CONFLICT, "Conflicto de estado");
			case BusinessRuleViolation e -> new Mapping(UNPROCESSABLE, "Regla de negocio incumplida");
			case CatalogUnavailable e -> new Mapping(HttpStatus.SERVICE_UNAVAILABLE, "PokéAPI no disponible");
		};

		if (error instanceof CatalogUnavailable) {
			log.warn("PokéAPI no disponible: {}", error.getMessage(), error.getCause());
		}

		ProblemDetail problem = problem(mapping.status(), mapping.title(), error.code(), error.getMessage(), exchange);
		if (error instanceof InvalidInput invalid) {
			problem.setProperty("errors", List.of(fieldError(invalid.field(), invalid.getMessage())));
		}
		return problem;
	}

	/** Violaciones de Bean Validation sobre el body (generadas desde las restricciones del contrato). */
	@ExceptionHandler(WebExchangeBindException.class)
	ProblemDetail handleBindException(WebExchangeBindException ex, ServerWebExchange exchange) {
		var errors = ex.getFieldErrors().stream()
				.map(fe -> fieldError(fe.getField(), fe.getDefaultMessage()))
				.toList();
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Datos inválidos", "invalid-input",
				"El request tiene " + errors.size() + " campo(s) inválido(s)", exchange);
		problem.setProperty("errors", errors);
		return problem;
	}

	/** Violaciones sobre parámetros de ruta o query (por ejemplo size > 30). */
	@ExceptionHandler(HandlerMethodValidationException.class)
	ProblemDetail handleMethodValidation(HandlerMethodValidationException ex, ServerWebExchange exchange) {
		var errors = ex.getParameterValidationResults().stream()
				.flatMap(result -> result.getResolvableErrors().stream()
						.map(err -> fieldError(result.getMethodParameter().getParameterName(), err.getDefaultMessage())))
				.toList();
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Datos inválidos", "invalid-input",
				"Parámetros inválidos", exchange);
		problem.setProperty("errors", errors);
		return problem;
	}

	/**
	 * Violaciones sobre parámetros detectadas por el proxy de validación: las interfaces generadas
	 * llevan {@code @Validated}, así que Spring valida por AOP y no en el binding del handler.
	 */
	@ExceptionHandler(ConstraintViolationException.class)
	ProblemDetail handleConstraintViolation(ConstraintViolationException ex, ServerWebExchange exchange) {
		var errors = ex.getConstraintViolations().stream()
				.map(v -> fieldError(lastNode(v.getPropertyPath()), v.getMessage()))
				.toList();
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Datos inválidos", "invalid-input",
				"Parámetros inválidos", exchange);
		problem.setProperty("errors", errors);
		return problem;
	}

	/** JSON mal formado, UUID inválido en la ruta, valor de enum desconocido, etc. */
	@ExceptionHandler(ServerWebInputException.class)
	ProblemDetail handleInputException(ServerWebInputException ex, ServerWebExchange exchange) {
		return problem(HttpStatus.BAD_REQUEST, "Datos inválidos", "invalid-input", ex.getReason(), exchange);
	}

	private static ProblemDetail problem(HttpStatus status, String title, String code, String detail,
			ServerWebExchange exchange) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setType(URI.create(TYPE_BASE + code));
		problem.setTitle(title);
		problem.setInstance(URI.create(exchange.getRequest().getPath().value()));
		return problem;
	}

	/** {@code getBox.size} → {@code size}: el nombre del parámetro tal como figura en el contrato. */
	private static String lastNode(Path path) {
		String name = null;
		for (Path.Node node : path) {
			name = node.getName();
		}
		return name == null ? path.toString() : name;
	}

	private static Map<String, String> fieldError(String field, String message) {
		return Map.of("field", field, "message", message == null ? "inválido" : message);
	}

	private record Mapping(HttpStatus status, String title) {
	}
}
