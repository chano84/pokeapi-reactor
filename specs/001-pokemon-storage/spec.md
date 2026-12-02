# Feature Specification: Baúl de Pokémon y Equipo Activo

**Feature Branch**: `001-pokemon-storage`

**Created**: 2026-12-01

**Status**: Draft

**Input**: User description: "Gestionar los Pokémon individuales de un entrenador, diferenciando el
Equipo Activo del Baúl de Almacenamiento. Cada ejemplar tiene genética y metadata propias (IVs, EVs,
naturaleza, habilidad, género, variocolor, datos de captura, hasta 4 movimientos y 1 objeto). Se
debe poder capturar/crear ejemplares que se ubican automáticamente en el equipo o el baúl, consultar
el detalle de un ejemplar, listar el equipo (combinado con los datos de la especie) y el baúl, y
mover ejemplares entre ambos respetando los límites. Opcional: evolucionar un ejemplar del equipo
validando la línea evolutiva y conservando su identidad, genética y slot."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Capturar un Pokémon (Priority: P1)

Un entrenador registra un Pokémon recién capturado indicando su especie y todos sus atributos
individuales. El sistema valida que el ejemplar sea coherente con su especie y lo ubica
automáticamente en el primer lugar libre del equipo activo; si el equipo está lleno, en el baúl.

**Why this priority**: sin ejemplares no hay nada que listar, mover ni evolucionar. Es el MVP.

**Independent Test**: se captura un ejemplar válido y se obtiene su identificador y la ubicación
asignada; se intentan capturas inválidas y se reciben errores descriptivos.

**Acceptance Scenarios**:

1. **Given** un entrenador con 2 Pokémon en el equipo, **When** captura un Pikachu válido,
   **Then** el ejemplar queda en el equipo, en el primer slot libre, y recibe un identificador único.
2. **Given** un entrenador con el equipo completo y lugar en el baúl, **When** captura un Pokémon,
   **Then** el ejemplar queda en el baúl.
3. **Given** un entrenador con equipo y baúl completos, **When** intenta capturar,
   **Then** la captura se rechaza indicando que no hay espacio y no se crea nada.
4. **Given** cualquier entrenador, **When** envía EVs que suman 511, o un EV de 253, o un IV de 32,
   **Then** la captura se rechaza indicando qué valor es inválido.
5. **Given** cualquier entrenador, **When** envía una habilidad o un movimiento que la especie no
   puede tener, **Then** la captura se rechaza indicando el atributo incoherente.
6. **Given** cualquier entrenador, **When** envía una especie inexistente, **Then** se rechaza
   indicando que la especie no existe.

---

### User Story 2 - Consultar el detalle de un ejemplar (Priority: P1)

Un entrenador consulta toda la información técnica, genética y de origen de un ejemplar a partir
de su identificador.

**Why this priority**: es la forma de verificar que lo capturado se guardó correctamente y la base
de cualquier otra pantalla.

**Independent Test**: tras capturar un ejemplar, su detalle devuelve exactamente los valores
enviados más la ubicación asignada.

**Acceptance Scenarios**:

1. **Given** un ejemplar existente, **When** se consulta su detalle, **Then** se obtienen especie,
   IVs, EVs, naturaleza, habilidad, género, variocolor, movimientos, objeto, datos de captura y
   ubicación actual.
2. **Given** un identificador inexistente, **When** se consulta, **Then** se informa que el ejemplar
   no existe.

---

### User Story 3 - Ver el equipo activo y el baúl (Priority: P2)

Un entrenador lista su equipo activo, donde cada ejemplar se muestra combinado con los datos
generales de su especie (nombre, tipos, estadísticas base, imagen). También lista el contenido de
su baúl.

**Why this priority**: es la vista principal del entrenador; depende de que existan capturas.

**Independent Test**: con ejemplares en ambas ubicaciones, cada listado devuelve solo los de su
ubicación, ordenados por slot.

**Acceptance Scenarios**:

1. **Given** un equipo con 3 ejemplares, **When** se lista el equipo, **Then** se obtienen los 3
   ordenados por slot, cada uno con sus datos individuales y los de su especie.
2. **Given** un baúl con 25 ejemplares, **When** se lista el baúl con páginas de 10,
   **Then** se obtienen 3 páginas ordenadas por slot.
3. **Given** un entrenador sin ejemplares, **When** lista equipo o baúl, **Then** obtiene una lista
   vacía (no un error).

---

### User Story 4 - Mover ejemplares entre equipo y baúl (Priority: P2)

Un entrenador deposita un Pokémon del equipo en el baúl o retira uno del baúl hacia el equipo.

**Why this priority**: completa la gestión de almacenamiento que pide la consigna.

**Independent Test**: se mueve un ejemplar y su detalle refleja la nueva ubicación; los movimientos
que violan límites se rechazan sin cambios.

**Acceptance Scenarios**:

1. **Given** un ejemplar en el equipo y lugar en el baúl, **When** se lo mueve al baúl,
   **Then** queda en el primer slot libre del baúl y su slot en el equipo se libera.
2. **Given** un ejemplar en el baúl y el equipo completo, **When** se lo mueve al equipo,
   **Then** se rechaza indicando que el equipo está lleno y nada cambia.
3. **Given** un ejemplar que ya está en el destino pedido, **When** se lo mueve allí,
   **Then** se rechaza indicando que ya se encuentra en esa ubicación.
4. **Given** un ejemplar de otro entrenador, **When** se intenta moverlo, **Then** se informa que el
   ejemplar no existe para ese entrenador.

---

### User Story 5 - Evolucionar un ejemplar (Priority: P3, opcional)

Un entrenador evoluciona un Pokémon de su equipo activo a una especie destino. El sistema verifica
que el destino sea una evolución directa de la especie actual (incluyendo líneas ramificadas) y
conserva todo lo individual del ejemplar.

**Why this priority**: es el bonus de la consigna.

**Independent Test**: se evoluciona un Magikarp del slot 3 a Gyarados y se verifica que mantiene
identificador, genética, movimientos, objeto, datos de captura y slot 3, con una habilidad válida
de Gyarados.

**Acceptance Scenarios**:

1. **Given** un Eevee en el equipo, **When** se lo evoluciona a Vaporeon, **Then** pasa a ser
   Vaporeon conservando identificador, slot y genética.
2. **Given** un Bulbasaur en el equipo, **When** se lo intenta evolucionar a Venusaur,
   **Then** se rechaza porque no es una evolución directa.
3. **Given** un Magikarp con "Swift Swim", **When** evoluciona a Gyarados, **Then** su habilidad pasa
   a ser una habilidad válida de Gyarados ("Intimidate"), priorizando la que ocupa la misma posición.
4. **Given** un ejemplar en el baúl, **When** se lo intenta evolucionar, **Then** se rechaza porque
   solo pueden evolucionar ejemplares del equipo activo.
5. **Given** una especie sin evoluciones, **When** se la intenta evolucionar, **Then** se rechaza.

---

### Edge Cases

- Dos capturas simultáneas para el mismo entrenador con un solo lugar libre: exactamente una
  debe ocupar el lugar; la otra va a la siguiente ubicación disponible o se rechaza si no hay.
- La fuente externa de datos de especies no responde: la captura y la evolución se rechazan con un
  error de servicio no disponible; el detalle y el baúl siguen funcionando con los datos propios.
- Movimientos repetidos dentro del set: se rechazan.
- Set de movimientos vacío: se rechaza (todo ejemplar conoce al menos 1 movimiento).
- Especie sin género (ej. Magnemite) con género Macho/Hembra, o especie con solo un género con el
  opuesto: se rechaza.
- Fecha de captura futura o nivel de captura fuera de 1–100: se rechaza.
- Nombre de especie, habilidad o movimiento con distinto uso de mayúsculas: se normaliza.

## Requirements *(mandatory)*

### Functional Requirements

**Atributos del ejemplar**

- **FR-001**: Cada ejemplar MUST tener un identificador único que no cambia durante toda su vida,
  incluida la evolución.
- **FR-002**: El sistema MUST registrar 6 IVs (Salud, Ataque, Defensa, Ataque Especial, Defensa
  Especial, Velocidad), cada uno entre 0 y 31 inclusive.
- **FR-003**: El sistema MUST registrar 6 EVs, cada uno entre 0 y 252 inclusive, con una suma total
  de 510 o menos.
- **FR-004**: El sistema MUST registrar una naturaleza entre las 25 posibles; cada naturaleza
  incrementa una estadística un 10% y reduce otra un 10% (las neutras no modifican ninguna).
- **FR-005**: El sistema MUST registrar exactamente una habilidad, que MUST pertenecer a las
  habilidades posibles de la especie.
- **FR-006**: El sistema MUST registrar el género (Macho, Hembra, Sin Género), coherente con la
  distribución de géneros de la especie, y un indicador de variocolor.
- **FR-007**: El sistema MUST registrar los datos de origen: entrenador original, Pokéball usada,
  fecha de captura (no futura), nivel inicial (1–100) y ubicación de origen. Estos datos MUST ser
  inmutables.
- **FR-008**: El sistema MUST registrar entre 1 y 4 movimientos distintos, todos aprendibles por la
  especie.
- **FR-009**: El sistema MUST permitir como máximo un objeto equipado, que debe existir en el
  catálogo de objetos; puede no tener ninguno.
- **FR-010**: El entrenador original MUST registrarse por separado del dueño actual. Si al capturar
  no se informa, es el entrenador que captura; puede ser un entrenador no registrado en el sistema.

**Almacenamiento**

- **FR-011**: Cada entrenador MUST tener un equipo activo de como máximo 6 ejemplares.
- **FR-012**: Cada entrenador MUST tener un único baúl con capacidad máxima configurable, de 30
  ejemplares por defecto.
- **FR-013**: Cada ejemplar MUST estar en exactamente una ubicación (equipo o baúl) y un slot;
  dos ejemplares del mismo entrenador MUST NOT compartir ubicación y slot.
- **FR-014**: Al capturar, el sistema MUST ubicar el ejemplar en el primer slot libre del equipo;
  si está lleno, en el primer slot libre del baúl; si ambos están llenos, MUST rechazar la captura.
- **FR-015**: El sistema MUST permitir mover un ejemplar del equipo al baúl y viceversa, ocupando el
  primer slot libre del destino y rechazando el movimiento si el destino está lleno.
- **FR-016**: Las operaciones de captura y movimiento MUST ser atómicas: ante un rechazo, el estado
  del entrenador queda exactamente igual que antes.

**Consultas**

- **FR-017**: El sistema MUST devolver el detalle completo de un ejemplar por su identificador.
- **FR-018**: El listado del equipo MUST combinar los datos individuales de cada ejemplar con los
  datos de su especie (nombre, tipos, estadísticas base, imagen), ordenado por slot.
- **FR-019**: El listado del baúl MUST estar paginado y ordenado por slot.
- **FR-020**: Un entrenador MUST poder consultar y operar solo sobre sus propios ejemplares.

**Evolución (opcional)**

- **FR-021**: El sistema MUST permitir evolucionar un ejemplar del equipo activo a una especie que
  sea evolución directa de la actual según su línea evolutiva, incluidas las líneas ramificadas.
- **FR-022**: No se MUST validar requisitos situacionales (nivel, objeto, felicidad, hora).
- **FR-023**: Al evolucionar, la habilidad MUST reemplazarse por una habilidad válida de la nueva
  especie, priorizando la que ocupa la misma posición que la anterior.
- **FR-024**: Al evolucionar, el ejemplar MUST conservar identificador, IVs, EVs, naturaleza,
  género, variocolor, movimientos, objeto, datos de origen y su slot exacto en el equipo.

**Errores**

- **FR-025**: Todo rechazo MUST informar un motivo legible y distinguir entre: datos inválidos,
  recurso inexistente, falta de espacio o conflicto de estado, regla de negocio incumplida y fuente
  externa no disponible.
- **FR-026**: El sistema MUST permitir dar de alta un entrenador indicando su nombre, y devolver su
  identificador. Toda operación sobre ejemplares de un entrenador inexistente MUST rechazarse
  informando que el entrenador no existe.

### Key Entities

- **Entrenador**: dueño de ejemplares. Tiene identidad, nombre y la capacidad de su equipo y baúl.
- **Ejemplar (Pokémon individual)**: un Pokémon concreto. Referencia a una especie y tiene su
  genética (IVs, EVs, naturaleza), habilidad, género, variocolor, movimientos, objeto, datos de
  origen, dueño actual y ubicación (equipo/baúl + slot).
- **Especie**: datos generales provenientes de la fuente externa (nombre, tipos, estadísticas base,
  habilidades y movimientos posibles, distribución de género, línea evolutiva). No se almacena como
  dato propio.
- **Ubicación**: par (equipo o baúl, slot) que identifica dónde está un ejemplar.
- **Datos de origen**: entrenador original, Pokéball, fecha, nivel y lugar de captura.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El 100% de las reglas de validez (FR-002 a FR-009) se rechaza con un motivo que
  identifica el atributo inválido, verificado por al menos un caso de prueba por regla.
- **SC-002**: En ninguna circunstancia, incluyendo 50 capturas simultáneas para el mismo entrenador,
  el equipo supera 6 ejemplares ni el baúl su capacidad, ni dos ejemplares comparten slot.
- **SC-003**: Un entrenador ve su equipo completo, con datos de especie, en menos de 1 segundo
  cuando los datos de especie ya fueron consultados antes, y en menos de 3 segundos la primera vez.
- **SC-004**: Tras una evolución, el 100% de los atributos individuales y el slot coinciden con los
  previos, salvo especie y habilidad.
- **SC-005**: Una persona nueva en el proyecto puede ejecutar el flujo completo (capturar, listar,
  mover, evolucionar) siguiendo solo la documentación, en menos de 15 minutos.

## Clarifications

### Session 2026-12-01

- Q: ¿Qué capacidad tiene el baúl? → A: Un único baúl de 30 lugares, configurable.
- Q: ¿Cómo se dan de alta los entrenadores? → A: Con una operación explícita de alta (nombre → id).

## Assumptions

- Los IVs representan la genética de 0 a 31 que se suma a las estadísticas base de la especie; las
  estadísticas base (que comienzan en 1) provienen de la fuente externa y no se cargan por ejemplar.
- El equipo activo tiene 6 lugares, como en los juegos originales.
- El equipo puede quedar vacío tras mover ejemplares al baúl (la consigna no exige un mínimo).
- No hay autenticación en esta versión: el entrenador se identifica en la ruta de cada operación.
  La autenticación queda fuera de alcance y se documenta como evolución futura.
- El nivel actual, la experiencia y las estadísticas finales calculadas quedan fuera de alcance;
  solo se registra el nivel de captura.
- La Pokéball se valida contra el catálogo de objetos de la fuente externa (categoría de Pokéballs).
- Liberar o eliminar ejemplares e intercambiarlos entre entrenadores quedan fuera de alcance.
- Depende de la disponibilidad de PokéAPI para validar capturas y evoluciones y para enriquecer el
  listado del equipo.
