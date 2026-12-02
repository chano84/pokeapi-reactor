package com.betwarrior.trainer.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Constitución, principio I: el dominio no conoce frameworks ni PokéAPI, y las dependencias
 * apuntan hacia adentro. Una violación rompe el build.
 */
@AnalyzeClasses(packages = "com.betwarrior.trainer", importOptions = ImportOption.DoNotIncludeTests.class)
class LayerDependencyTest {

	private static final String ROOT = "com.betwarrior.trainer";

	@ArchTest
	static final ArchRule layers = layeredArchitecture()
			.consideringOnlyDependenciesInLayers()
			.withOptionalLayers(true)
			.layer("Domain").definedBy(ROOT + ".domain..")
			.layer("Application").definedBy(ROOT + ".application..")
			.layer("Infrastructure").definedBy(ROOT + ".infrastructure..")
			.layer("Api").definedBy(ROOT + ".api..")
			.whereLayer("Api").mayNotBeAccessedByAnyLayer()
			.whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
			.whereLayer("Application").mayOnlyBeAccessedByLayers("Api", "Infrastructure")
			.whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Api", "Infrastructure");

	@ArchTest
	static final ArchRule domainIsFrameworkFree = noClasses()
			.that().resideInAPackage(ROOT + ".domain..")
			.should().dependOnClassesThat().resideInAnyPackage(
					"org.springframework..", "io.r2dbc..", "com.fasterxml..", "tools.jackson..",
					"skaro.pokeapi..", "reactor.netty..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule applicationIsFrameworkFree = noClasses()
			.that().resideInAPackage(ROOT + ".application..")
			.should().dependOnClassesThat().resideInAnyPackage(
					"org.springframework..", "io.r2dbc..", "skaro.pokeapi..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule onlyInfrastructureTalksToPokeApi = noClasses()
			.that().resideOutsideOfPackage(ROOT + ".infrastructure..")
			.should().dependOnClassesThat().resideInAPackage("skaro.pokeapi..")
			.allowEmptyShould(true);
}
