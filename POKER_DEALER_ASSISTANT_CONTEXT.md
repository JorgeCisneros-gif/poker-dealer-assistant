# Poker Dealer Assistant

## Documento de contexto, arquitectura y plan de implementación

**Propósito:** documento de transferencia para que cualquier asistente
de IA o desarrollador pueda comprender el proyecto, continuar su
implementación y respetar las decisiones ya tomadas.

**Estado del documento:** contexto inicial del proyecto y plan de
trabajo.\
**Idioma de trabajo:** español.\
**Tecnología principal:** Java 21 + Spring Boot + PostgreSQL.

------------------------------------------------------------------------

## 1. Resumen del proyecto

Poker Dealer Assistant es una aplicación que asiste a un **dealer
humano** durante una partida presencial de póker. Su objetivo es guiar
al dealer paso a paso y mantener el estado de la partida, las apuestas,
las cartas conocidas, los botes y los resultados.

No es una plataforma de póker online, no sustituye al dealer y no
automatiza físicamente el reparto de cartas o el movimiento de fichas.
La aplicación funciona como una herramienta de apoyo para una mesa
física.

La primera modalidad que se implementará es **Texas Hold'em**.

La aplicación debe ayudar a responder en todo momento preguntas
operativas como:

-   ¿Qué jugador debe actuar ahora?
-   ¿Cuánto debe pagar para igualar la apuesta actual?
-   ¿Qué acciones puede realizar?
-   ¿La ronda de apuestas ya terminó?
-   ¿Corresponde avanzar al flop, turn o river?
-   ¿Qué jugadores siguen activos?
-   ¿Quién ganó la mano?
-   ¿Cómo se distribuye el bote principal y cada bote secundario?

El sistema debe validar las reglas. La interfaz no debe decidir por sí
misma si una acción es legal.

## 2. Objetivos funcionales

### 2.1 Gestión de mesas y sesiones

La aplicación deberá permitir:

-   Crear y configurar una mesa.
-   Registrar jugadores y asignarlos a asientos.
-   Trabajar con una cantidad variable de jugadores, dentro de los
    límites que defina la configuración de la mesa.
-   Identificar dealer button, small blind y big blind.
-   Iniciar, pausar y finalizar sesiones.
-   Diferenciar partidas Cash Game y Tournament.
-   Configurar la estructura de apuestas: No Limit, Pot Limit o Fixed
    Limit.

### 2.2 Gestión de una mano

Para Texas Hold'em, el ciclo general de una mano será:

1.  Preparación de la mano y asignación de posiciones.
2.  Publicación de small blind y big blind.
3.  Reparto de dos cartas privadas por jugador.
4.  Ronda preflop.
5.  Flop: tres cartas comunitarias y ronda de apuestas.
6.  Turn: una carta comunitaria y ronda de apuestas.
7.  River: una carta comunitaria y ronda de apuestas.
8.  Showdown, cuando corresponda.
9.  Evaluación de manos, determinación de ganadores y distribución de
    botes.
10. Cierre de la mano y preparación de la siguiente.

El motor debe contemplar que una mano puede terminar antes del showdown
si todos los jugadores excepto uno se retiran (fold).

### 2.3 Asistencia al dealer

La vista del dealer debe presentar instrucciones claras y accionables:

-   Jugador al que le corresponde actuar.
-   Importe que debe pagar para igualar la apuesta (`call amount`).
-   Apuesta mínima y máxima permitida, según la estructura de apuestas y
    el estado actual.
-   Acciones legales disponibles: fold, check, call, bet, raise o
    all-in, según corresponda.
-   Jugadores que ya actuaron y jugadores con acción pendiente.
-   Estado de la ronda y siguiente paso esperado.
-   Advertencias cuando una acción no sea válida.

La aplicación debe impedir que una acción inválida altere el estado de
la mano.

### 2.4 Cartas privadas y privacidad

Esta es una decisión funcional importante:

-   Durante el reparto inicial, las cartas privadas se consideran boca
    abajo.
-   El sistema registra que se repartieron dos cartas a cada jugador,
    pero **no conoce sus valores**.
-   No se deben inventar ni generar valores para esas cartas.
-   Las cartas privadas se ingresan o revelan cuando los jugadores las
    muestran durante el showdown, de acuerdo con el flujo operativo
    definido.
-   Si todos los jugadores menos uno hacen fold, se declara ganador al
    último jugador activo sin exigir que se revelen cartas privadas.
-   La vista pública nunca debe mostrar cartas privadas que no hayan
    sido reveladas.
-   La vista del dealer tampoco puede mostrar valores que el dealer no
    conoce en la mesa física.

La entrada manual de cartas será la primera implementación. La captura
mediante cámara puede añadirse en el futuro como un módulo
intercambiable.

### 2.5 Evaluación y distribución de premios

El sistema deberá:

-   Evaluar las mejores combinaciones de cinco cartas usando las cartas
    disponibles del jugador y las comunitarias.
-   Determinar empates.
-   Calcular el bote principal (`main pot`) y los botes secundarios
    (`side pots`) cuando existan apuestas all-in de diferentes importes.
-   Distribuir cada bote únicamente entre los jugadores elegibles para
    ganarlo.
-   Gestionar divisiones del bote y reglas de desempate.
-   Registrar los resultados de la mano.

No se debe implementar la distribución de botes como una simple división
del total entre todos los jugadores: primero hay que determinar la
elegibilidad de cada jugador para cada bote.

------------------------------------------------------------------------

## 3. Tipos de partida y reglas configurables

Se contemplan dos tipos de sesión:

-   **Cash Game:** las fichas representan importes de dinero o unidades
    de juego y los jugadores pueden entrar o salir según las reglas de
    la sesión.
-   **Tournament:** los jugadores compiten dentro de una estructura de
    torneo, con niveles de ciegas y eliminación.

Estructuras de apuestas previstas:

-   **No Limit:** un jugador puede apostar cualquier importe permitido
    desde el mínimo hasta el máximo de sus fichas disponibles.
-   **Pot Limit:** la apuesta o subida máxima está limitada por el
    tamaño del bote y las reglas de cálculo de la apuesta máxima.
-   **Fixed Limit:** los importes de apuesta y subida siguen límites
    predefinidos.

Las reglas deben modelarse de forma explícita y validarse en el dominio.
No asumir que todos los tipos de partida utilizan la misma gestión de
fichas, ciegas, buy-in o límites.

El alcance inicial debe priorizar una implementación correcta de Texas
Hold'em y una estructura configurable, sin intentar implementar todas
las variantes de póker desde el comienzo.

------------------------------------------------------------------------

## 4. Arquitectura técnica acordada

### 4.1 Enfoque

Implementar inicialmente un **monolito modular** con Spring Boot.

No iniciar con microservicios. No incorporar Apache Camel, Redis,
LangChain ni LangGraph en la primera versión.

El motor de reglas debe ser Java puro, independiente de Spring, JPA y la
base de datos. Esto permitirá probar las reglas de póker de forma
determinista y mantenerlas separadas de la infraestructura.

### 4.2 Tecnologías

  -----------------------------------------------------------------------
  Componente                          Tecnología acordada
  ----------------------------------- -----------------------------------
  Lenguaje                            Java 21

  Framework                           Spring Boot 4.2.0 (versión
                                      seleccionada al generar el
                                      proyecto)

  Construcción                        Maven

  Persistencia relacional             PostgreSQL

  Acceso a datos                      Spring Data JPA

  Migraciones                         Flyway

  API                                 Spring Web MVC / REST

  Comunicación en tiempo real         WebSocket

  JSON                                Jackson

  Validación                          Jakarta Bean Validation / Spring
                                      Validation

  Pruebas                             JUnit 5 y AssertJ

  Desarrollo                          Spring Boot DevTools
  -----------------------------------------------------------------------

**Nota de versiones:** el proyecto fue generado con Spring Boot 4.2.0 y
Java 21. Antes de cambiar versiones, comprobar compatibilidad de
dependencias y plugins. No cambiar versiones arbitrariamente durante una
tarea funcional.

### 4.3 Dependencias y componentes que no se incorporarán inicialmente

-   Apache Camel.
-   Redis.
-   LangChain / LangGraph o agentes IA.
-   Microservicios.
-   Reconocimiento de cartas mediante cámara.

Podrán evaluarse más adelante si existe una necesidad concreta. La
lógica central de reglas no debe depender de ellos.

### 4.4 Organización de paquetes

Paquete raíz:

`com.pokerassistant`

Estructura propuesta:

``` text
com.pokerassistant
├── domain
│   ├── session
│   ├── table
│   ├── player
│   ├── game
│   ├── card
│   ├── betting
│   ├── pot
│   ├── evaluator
│   └── result
├── application
│   ├── session
│   ├── hand
│   ├── betting
│   └── cardinput
├── infrastructure
│   ├── persistence
│   ├── json
│   └── websocket
└── interfaces
    └── rest
```

Responsabilidades:

-   `domain`: entidades, objetos de valor, reglas y políticas propias
    del póker. No debe importar clases de Spring ni JPA.
-   `application`: casos de uso y coordinación de operaciones del
    sistema.
-   `infrastructure`: persistencia, serialización, mensajería y detalles
    técnicos.
-   `interfaces`: controladores REST, DTOs y adaptación de
    entradas/salidas.

Se pueden crear subpaquetes adicionales cuando el dominio lo requiera,
manteniendo esta separación.

------------------------------------------------------------------------

## 5. Diseño del estado y persistencia

### 5.1 Fuente de verdad

PostgreSQL será la fuente persistente de verdad.

Se acordó conservar:

1.  Un estado actual de la partida en formato JSON/JSONB.
2.  Eventos de dominio o de aplicación en formato JSON, append-only
    cuando corresponda.
3.  Datos relacionales para las entidades y consultas que lo requieran.

El JSON representa el estado serializado; **no reemplaza al motor de
reglas**. Toda acción debe pasar por validaciones del dominio antes de
modificar el estado.

No guardar el estado de una partida en archivos JSON locales como
mecanismo principal de persistencia.

### 5.2 Tablas candidatas

Nombres iniciales sujetos a revisión durante el diseño de persistencia:

-   `POKER_GAME_STATE`: snapshot del estado actual, versión del esquema
    y control de concurrencia.
-   `POKER_GAME_EVENT`: historial de eventos, preferentemente
    append-only.
-   `POKER_HAND_SNAPSHOT`: snapshots del estado de una mano, si se
    confirma que son necesarios.
-   Tablas relacionales para sesiones, mesas, jugadores, asientos,
    manos, acciones, apuestas, botes y resultados.

No crear todas las tablas de forma anticipada sin definir primero sus
relaciones, restricciones e invariantes.

### 5.3 Reglas para el JSON

-   Incluir `schemaVersion` para versionar el contrato.
-   Definir DTOs o modelos de persistencia; no serializar
    indiscriminadamente objetos internos del dominio.
-   No exponer información privada en snapshots o respuestas públicas.
-   Aplicar concurrencia optimista para evitar que dos operaciones
    sobrescriban cambios.
-   Registrar eventos relevantes con identificadores y marcas de tiempo.
-   Diseñar la evolución del esquema JSON para que versiones anteriores
    puedan migrarse o leerse de forma controlada.

### 5.4 Publicación en tiempo real

Los cambios deben persistirse primero y publicarse por WebSocket después
del commit exitoso.

No notificar a los clientes que una acción fue confirmada antes de que
la transacción haya sido confirmada. Para una implementación robusta,
evaluar un patrón outbox cuando se implemente la publicación de eventos.

------------------------------------------------------------------------

## 6. API y vistas

### 6.1 REST

REST se utilizará para comandos y consultas, por ejemplo:

-   Crear sesión.
-   Configurar mesa.
-   Registrar o retirar jugadores.
-   Iniciar una mano.
-   Registrar una acción de apuesta.
-   Registrar cartas comunitarias.
-   Registrar cartas reveladas en showdown.
-   Consultar estado de la mesa.
-   Consultar historial y resultados.

Los endpoints definitivos y sus contratos se diseñarán al implementar
cada caso de uso. No asumir rutas HTTP que todavía no hayan sido
aprobadas.

### 6.2 WebSocket

WebSocket se utilizará para comunicar actualizaciones en tiempo real a
las vistas conectadas, por ejemplo:

-   Cambio de jugador activo.
-   Actualización de apuestas y stacks.
-   Cambio de fase de la mano.
-   Nuevas cartas comunitarias.
-   Estado de showdown.
-   Ganadores y distribución de botes.

### 6.3 Separación de vistas

Como mínimo, deben existir dos proyecciones de información:

-   **Vista del dealer:** muestra la información que el dealer conoce y
    necesita para operar la mesa.
-   **Vista pública:** muestra el estado compartible, sin cartas
    privadas no reveladas ni datos internos.

No reutilizar directamente el mismo DTO para ambas vistas. Construir
respuestas separadas o proyecciones con permisos explícitos.

------------------------------------------------------------------------

## 7. Principios de diseño del dominio

1.  **Las reglas viven en el dominio.** Los controladores no calculan
    apuestas ni determinan ganadores.
2.  **El dominio no depende de Spring.** Las reglas deben poder probarse
    sin iniciar el contexto de Spring.
3.  **Validar antes de mutar.** Una acción inválida no debe dejar el
    estado parcialmente modificado.
4.  **Modelar dinero/fichas con precisión.** Preferir unidades enteras
    de fichas o la representación monetaria exacta definida por la
    sesión; evitar `double` para importes.
5.  **No duplicar cartas.** Una carta física solo puede estar en una
    ubicación/estado válido durante una mano.
6.  **No inventar información privada.** Las cartas boca abajo no tienen
    rango ni palo conocidos por el sistema.
7.  **Distinguir jugadores activos, all-in y retirados.** No tratarlos
    como un único estado.
8.  **Controlar la acción pendiente.** Una ronda no termina solo porque
    todos hayan actuado una vez; deben cumplirse las condiciones de
    cierre de apuestas.
9.  **Gestionar side pots por elegibilidad.** Cada bote tiene un
    conjunto de jugadores que pueden ganarlo.
10. **Hacer las reglas configurables donde corresponda.** No codificar
    ciegas, límites o cantidad de jugadores como constantes globales.
11. **Mantener trazabilidad.** Registrar acciones y transiciones
    relevantes.
12. **Proteger la privacidad por diseño.** Nunca enviar hole cards
    ocultas a la vista pública.

------------------------------------------------------------------------

## 8. Estado actual del desarrollo

### 8.1 Proyecto creado

Proyecto generado en Spring Initializr con estos datos:

  Campo         Valor
  ------------- --------------------------
  Group         `com.pokerassistant`
  Artifact      `poker-dealer-assistant`
  Name          `poker-dealer-assistant`
  Package       `com.pokerassistant`
  Java          21
  Packaging     Jar
  Spring Boot   4.2.0

Dependencias seleccionadas:

-   Spring Web (WebMVC).
-   Spring Data JPA.
-   Validation.
-   PostgreSQL Driver.
-   Flyway Migration.
-   WebSocket.
-   Spring Boot DevTools.
-   Spring Boot Starter Test.

Repositorio GitHub indicado para el proyecto:

`https://github.com/JorgeCisneros-gif/poker-dealer-assistant`

Se realizó el primer commit con el mensaje:

`Initial commit - Poker Dealer Assistant`

### 8.2 Primer módulo implementado: cartas

Ubicación:

`src/main/java/com/pokerassistant/domain/card/`

Clases creadas:

-   `Suit.java`: enum con `HEARTS`, `DIAMONDS`, `CLUBS`, `SPADES`.
-   `Rank.java`: enum desde `TWO(2)` hasta `ACE(14)`, con `getValue()`.
-   `Card.java`: `record Card(Rank rank, Suit suit)` con validación de
    nulos mediante `Objects.requireNonNull`.

Pruebas creadas en:

`src/test/java/com/pokerassistant/domain/card/CardTest.java`

Casos:

-   Crear una carta correctamente.
-   Rechazar rango nulo.
-   Rechazar palo nulo.
-   Reconocer cartas diferentes.

El usuario confirmó que las pruebas terminaron correctamente con
`BUILD SUCCESS`.

### 8.3 Incidencia conocida de Spring context test

El test generado automáticamente por Initializr
(`PokerDealerAssistantApplicationTests`) intentó levantar el contexto
Spring y falló porque todavía no se configuró la conexión PostgreSQL:

``` text
Failed to configure a DataSource:
'url' attribute is not specified
Reason: Failed to determine a suitable driver class
```

Esto no fue un fallo de las pruebas unitarias del dominio. Como todavía
no se ha configurado la base de datos, se recomendó retirar
temporalmente ese test de contexto y mantener las pruebas unitarias del
dominio.

**Importante para la siguiente IA:** no afirmar que PostgreSQL está
configurado ni que la prueba de contexto ya funciona. Cuando se
implemente la configuración de base de datos, se deberá recuperar o
crear una prueba de integración adecuada.

### 8.4 Siguiente tarea en curso: Deck

Se propuso crear:

`src/main/java/com/pokerassistant/domain/card/Deck.java`

Responsabilidad prevista:

-   Construir una baraja estándar de 52 cartas.
-   Mezclarla.
-   Entregar una carta y retirarla de la baraja.
-   Informar cuántas cartas quedan.
-   Indicar si está vacía.
-   Rechazar el intento de robar una carta cuando ya no quedan cartas.

También se propuso:

`src/test/java/com/pokerassistant/domain/card/DeckTest.java`

Casos previstos:

-   La baraja contiene 52 cartas al crearse.
-   Las 52 cartas son únicas.
-   Robar una carta reduce el total a 51.
-   Robar cuando está vacía lanza `IllegalStateException`.

**Estado real:** la implementación de `Deck` y sus pruebas todavía está
pendiente de confirmación por el usuario. No asumir que ya fueron
creadas ni que pasan.

------------------------------------------------------------------------

## 9. Hoja de ruta de implementación

El orden siguiente es una guía de trabajo. Avanzar de forma incremental
y validar cada etapa.

### Fase 1 --- Fundamentos de cartas

1.  Confirmar `Suit`, `Rank` y `Card`.
2.  Implementar `Deck` y sus pruebas.
3.  Evaluar si se requiere una abstracción para representar cartas
    ocultas o cartas desconocidas. No usar una `Card` con rango/palo
    ficticios para representar una carta boca abajo.
4.  Definir validaciones para cartas comunitarias y cartas reveladas.

### Fase 2 --- Evaluación de manos

Implementar `HandEvaluator` como componente puro de dominio.

Debe identificar las categorías de Texas Hold'em:

1.  High Card.
2.  One Pair.
3.  Two Pair.
4.  Three of a Kind.
5.  Straight.
6.  Flush.
7.  Full House.
8.  Four of a Kind.
9.  Straight Flush.
10. Royal Flush (o modelar la escalera real como el caso máximo de
    Straight Flush, según la representación elegida).

Requisitos:

-   Evaluar la mejor combinación de cinco cartas entre las siete
    disponibles (dos privadas más cinco comunitarias), o las cartas
    disponibles en fases anteriores cuando aplique.
-   Resolver desempates mediante kickers y comparación lexicográfica de
    valores.
-   Considerar el As bajo en la escalera A-2-3-4-5 y alto en 10-J-Q-K-A.
-   Cubrir empates exactos.
-   Probar categorías y desempates con pruebas unitarias exhaustivas.
-   No depender de Spring ni de persistencia.

### Fase 3 --- Jugadores y asientos

Modelar:

-   Jugador.
-   Asiento.
-   Posición en la mesa.
-   Dealer button.
-   Small blind y big blind.
-   Stack disponible.
-   Estado del jugador durante la mano: activo, fold, all-in, etc.

Definir claramente qué datos son permanentes del jugador y cuáles
pertenecen a una sesión o mano.

### Fase 4 --- Mano y flujo de juego

Modelar el ciclo de una mano y sus fases:

-   Preparación.
-   Preflop.
-   Flop.
-   Turn.
-   River.
-   Showdown.
-   Finalizada.

Definir transiciones válidas y condiciones de finalización. Contemplar
el caso de victoria por fold antes del showdown.

### Fase 5 --- Motor de apuestas

Implementar reglas de:

-   Fold.
-   Check.
-   Call.
-   Bet.
-   Raise.
-   All-in.

El motor deberá conocer:

-   Apuesta actual de la ronda.
-   Aporte individual de cada jugador.
-   Importe necesario para igualar.
-   Mínimo de apuesta/subida.
-   Máximo permitido.
-   Jugadores con acción pendiente.
-   Reglas de reapertura de apuestas cuando corresponda.
-   Diferencias entre No Limit, Pot Limit y Fixed Limit.

Probar escenarios normales, all-in, subidas, apuestas incompletas y
cierre de ronda.

### Fase 6 --- Botes y resultados

Implementar:

-   Bote principal.
-   Uno o varios botes secundarios.
-   Elegibilidad por contribuciones.
-   Ganadores por bote.
-   Empates y reparto de fichas.
-   Tratamiento de fichas indivisibles o restos según una política
    explícita.

Validar escenarios con diferentes stacks y all-ins.

### Fase 7 --- Casos de uso y aplicación

Crear servicios/casos de uso que coordinen las operaciones del dominio:

-   Crear sesión.
-   Configurar mesa.
-   Incorporar jugadores.
-   Iniciar mano.
-   Registrar acción.
-   Avanzar fase.
-   Registrar cartas comunitarias.
-   Revelar cartas en showdown.
-   Resolver mano.
-   Consultar estado.

Los casos de uso deben invocar el dominio y controlar transacciones, sin
duplicar reglas.

### Fase 8 --- Persistencia

Diseñar entidades, repositorios y migraciones Flyway.

Incorporar:

-   PostgreSQL.
-   Snapshots JSONB.
-   Eventos JSON.
-   Versionado de esquema.
-   Concurrencia optimista.
-   Historial y trazabilidad.

No acoplar entidades JPA directamente a los objetos de dominio si esto
introduce dependencias o compromete el diseño.

### Fase 9 --- API y tiempo real

Implementar controladores REST, DTOs, validación y manejo uniforme de
errores.

Añadir WebSocket para notificaciones posteriores al commit.

Separar las respuestas de dealer y público y verificar que no filtren
cartas privadas.

### Fase 10 --- Interfaz de usuario

Diseñar una interfaz enfocada en el uso de una mesa física:

-   Vista de dealer con guía de la acción actual.
-   Vista pública con información permitida.
-   Representación de jugadores, asientos, stacks y apuestas.
-   Cartas comunitarias.
-   Botes.
-   Acciones disponibles.
-   Entrada manual de cartas reveladas.

La interfaz debe ser clara, rápida y usable durante una partida en
curso.

### Fase 11 --- Funcionalidades futuras

Después de validar el flujo manual:

-   Captura de cartas por cámara como módulo intercambiable.
-   Posible entrada de acciones por voz.
-   Estadísticas e historial de sesiones.
-   Soporte para otras variantes de póker.
-   Funcionalidades específicas de torneos, como niveles de ciegas y
    eliminaciones.

La IA puede ayudar en interfaces de voz, visión o explicación, pero no
debe ser la autoridad que decide las reglas ni el resultado de una mano.
El motor determinista de Java debe mantener esa responsabilidad.

------------------------------------------------------------------------

## 10. Estrategia de pruebas

Priorizar pruebas unitarias del dominio antes de pruebas de integración.

### Pruebas unitarias

-   No requieren levantar Spring.
-   No requieren PostgreSQL.
-   Cubren reglas, invariantes y casos límite.
-   Deben ser deterministas.
-   Evitar depender del orden aleatorio de una baraja; cuando sea
    necesario, permitir inyectar una secuencia o fuente de aleatoriedad
    controlada para pruebas.

### Pruebas de aplicación

-   Verificar que los casos de uso coordinan correctamente el dominio.
-   Simular repositorios cuando corresponda.
-   Comprobar que las acciones inválidas no se persisten.

### Pruebas de integración

Cuando PostgreSQL y el contexto estén configurados:

-   Repositorios y migraciones Flyway.
-   Serialización/deserialización JSON.
-   Control de concurrencia.
-   Transacciones.
-   Publicación de eventos después del commit.
-   Contratos REST y WebSocket.

### Comando Maven usado en el proyecto

En PowerShell:

``` powershell
.\mvnw.cmd clean test
```

No dar por exitoso un paso sin revisar el resultado real de Maven.

------------------------------------------------------------------------

## 11. Forma de trabajo para cualquier IA que continúe el proyecto

Estas instrucciones son obligatorias para mantener continuidad y evitar
cambios innecesarios:

1.  **Leer este documento completo antes de proponer cambios.**
2.  Responder en español, salvo que el usuario solicite otro idioma.
3.  Trabajar paso a paso. No generar todo el sistema en una sola
    respuesta.
4.  Antes de modificar código existente, solicitar o inspeccionar la
    versión actual del archivo. No asumir que coincide con ejemplos
    anteriores.
5.  Proponer una tarea acotada, explicar su propósito y listar los
    archivos que se crearán o modificarán.
6.  Cuando el usuario solicite código, entregar archivos completos y
    listos para copiar, con su ruta exacta.
7.  No reemplazar archivos completos si solo se requiere un cambio
    pequeño, salvo que se explique por qué.
8.  Después de cada unidad de trabajo, indicar el comando exacto para
    compilar o ejecutar pruebas.
9.  Esperar el resultado del usuario antes de avanzar a la siguiente
    etapa.
10. Si aparece un error, diagnosticarlo a partir del log real. No
    atribuirlo a una causa sin evidencia.
11. No introducir nuevas dependencias o tecnologías sin justificar la
    necesidad y consultar al usuario cuando cambie una decisión
    arquitectónica.
12. Mantener el dominio libre de Spring, JPA, infraestructura y
    servicios externos.
13. No inventar requisitos ni asumir decisiones que este documento deja
    abiertas. Identificar las decisiones pendientes y proponer
    alternativas cuando sea necesario.
14. No afirmar que un archivo, una prueba, una migración o una
    funcionalidad existe si no se ha inspeccionado o confirmado.
15. Mantener pruebas para las reglas y casos límite de cada
    funcionalidad.
16. Actualizar este documento cuando se aprueben decisiones relevantes o
    cambie el estado del proyecto.

### Formato recomendado para cada paso

-   **Objetivo:** qué se implementará.
-   **Motivo:** por qué corresponde hacerlo ahora.
-   **Archivos:** rutas exactas que se crearán o modificarán.
-   **Implementación:** código completo y explicación breve.
-   **Pruebas:** escenarios que deben verificarse.
-   **Ejecución:** comandos concretos.
-   **Criterio de aceptación:** resultado esperado.
-   **Pausa:** esperar confirmación antes de continuar.

------------------------------------------------------------------------

## 12. Decisiones pendientes que deben resolverse durante el desarrollo

No asumir respuestas definitivas a estos puntos sin conversarlos:

-   Cantidad mínima y máxima de jugadores por mesa.
-   Denominación y unidad de las fichas.
-   Reglas de redondeo y distribución de fichas indivisibles.
-   Política exacta para cartas mostradas y mucked en showdown.
-   Reglas de re-subida y apuestas all-in incompletas para cada
    estructura.
-   Reglas detalladas de Cash Game y Tournament.
-   Configuración de ciegas, antes y niveles de torneo.
-   Autenticación, roles y permisos de dealer, administrador y
    espectadores.
-   Tecnología de frontend.
-   Política de recuperación ante desconexiones.
-   Retención y auditoría de eventos.
-   Si la aplicación debe admitir varias mesas simultáneas desde la
    primera versión.

Estas decisiones pueden implementarse progresivamente, pero deben
documentarse antes de afectar las reglas o los contratos persistentes.

------------------------------------------------------------------------

## 13. Primer paso que debe ejecutar la siguiente IA

Retomar exactamente desde el estado confirmado:

1.  `Suit`, `Rank` y `Card` están implementados.
2.  Las cuatro pruebas de `CardTest` terminaron con éxito.
3.  El usuario confirmó `BUILD SUCCESS` para esa etapa.
4.  La implementación de `Deck` fue propuesta, pero aún no está
    confirmada.

Por tanto, preguntar o revisar si el usuario ya creó `Deck.java` y
`DeckTest.java`. Si todavía no existen, continuar con esa implementación
y sus pruebas. No saltar directamente a `HandEvaluator` hasta validar la
baraja.

**Objetivo inmediato de aceptación:** las pruebas de `CardTest` y
`DeckTest` deben pasar con `.\mvnw.cmd clean test`, sin necesitar
levantar el contexto Spring ni conectarse a PostgreSQL.

------------------------------------------------------------------------

## 14. Regla final de continuidad

Este documento es la referencia inicial del proyecto, pero el código
actual y las confirmaciones del usuario son la evidencia definitiva del
estado real. Si existe una diferencia entre este documento y el
repositorio, inspeccionar el repositorio, explicar la diferencia y
confirmar con el usuario antes de realizar cambios estructurales.

El objetivo es construir una aplicación fiable para asistir a un dealer
humano, con reglas de póker correctas, privacidad de cartas,
trazabilidad y una arquitectura mantenible.
