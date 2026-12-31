# Documento de Requerimientos del Sistema (Funcionales y No Funcionales)

> Este documento traduce la definición abstracta del negocio (SDD) en mandatos accionables, evaluables y estrictos para las máquinas. Las descripciones deben ser atómicas y verificables para que el agente *Architect* y el *Peer-Reviewer* puedan usarlas como checklist.
>

## 1. Capacidades Funcionales Base (Requerimientos Funcionales)

*Esta sección define QUÉ capacidades debe tener el sistema a nivel modular.* *El detalle exacto de CÓMO el usuario interactúa con ellas pertenece a las Historias de Usuario.*

- **[RF-01] [Nombre corto de la capacidad]:** [Descripción atómica y verificable. Ej. El sistema debe permitir guardar el progreso de la sesión localmente en formato JSON].
- **[RF-02] [Nombre corto de la capacidad]:** [Descripción de la capacidad].
- **[RF-03] [Nombre corto de la capacidad]:** [Descripción de la capacidad].

## 2. Atributos de Calidad (Requerimientos No Funcionales)

*Esta sección define las restricciones físicas, temporales y de seguridad bajo las cuales las capacidades funcionales están obligadas a operar.*

- **[RNF-01] [Categoría - Ej. Rendimiento]:** [Restricción estricta y medible. Ej. El tiempo de respuesta de la acción de guardado debe ser menor a 16ms].
- **[RNF-02] [Categoría - Ej. Seguridad]:** [Restricción estricta y medible. Ej. Todos los datos sensibles en reposo deben estar encriptados mediante AES-256].
- **[RNF-03] [Categoría - Ej. Portabilidad]:** [Restricción estricta y medible. Ej. El ejecutable final no debe requerir la instalación de dependencias externas en el entorno del usuario].

## 3. Glosario del Dominio (Ubiquitous Language)

*Esta sección establece el lenguaje común y unificado entre negocio, desarrolladores y agentes de IA. Evita sinonimias; si aquí se define un término, ese término debe usarse idénticamente en todo el código, esquemas e historias de usuario.*

- **[Término del dominio 1]:** [Definición exacta dentro de las fronteras de este sistema. Ej. **Partida:** El conjunto de datos serializados que representa el estado completo de un jugador en un instante de tiempo].
- **[Término del dominio 2]:** [Definición exacta].
- **[Término del dominio 3]:** [Definición exacta].