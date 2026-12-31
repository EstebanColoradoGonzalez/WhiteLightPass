# Mapa y Manifiesto de Historias (Story Mapping Index)

> Este documento actúa como el enrutador central y el mapa topológico del progreso. No contiene los detalles de implementación de cada historia; su propósito es organizar las unidades de trabajo en épicas lógicas, definir el orden cronológico del "Viaje del Agente" y establecer las fases de entrega (Releases). Para ver los detalles, criterios de aceptación o dependencias, navega al archivo `.md` enlazado de cada historia.
>

## 1. Módulos y Épicas (El Viaje del Agente)

*Define las agrupaciones macro de funcionalidad o el orden cronológico estricto de la experiencia de usuario/sistema.*

- **[EPIC-01] [Nombre de la Fase / Módulo Inicial]:** [Breve descripción de la interacción inicial o validación. Ej. Autenticación y Onboarding].
- **[EPIC-02] [Nombre de la Fase / Módulo de Operación]:** [Breve descripción de la etapa intermedia en el flujo. Ej. Gestión de Inventario].
- **[EPIC-03] [Nombre de la Fase / Módulo de Cierre]:** [Breve descripción de la culminación del ciclo. Ej. Cierre de sesión y guardado en la nube].

## 2. Índice de Historias de Usuario (Story Router)

*Catálogo completo de historias estructurado por épicas. Cada ítem DEBE ser un enlace directo al archivo de la historia atómica.*

### [EPIC-01] [Nombre de la Fase / Módulo Inicial]

- **[US-001]** [Título breve de la acción] -> `[Ruta del archivo, ej. ./US-001_login_usuario.md]` | **Estado:** `[Todo / In Progress / Done]`
- **[US-002]** [Título breve de la acción] -> `[Ruta del archivo, ej. ./US-002_recuperar_password.md]` | **Estado:** `[Todo]`

### [EPIC-02] [Nombre de la Fase / Módulo de Operación]

- **[US-003]** [Título breve de la acción] -> `[Ruta del archivo, ej. ./US-003_crear_item.md]` | **Estado:** `[Todo]`
- **[US-004]** [Título breve de la acción] -> `[Ruta del archivo, ej. ./US-004_eliminar_item.md]` | **Estado:** `[Todo]`

## 3. Restricciones Transversales (RNF Implícitos)

*Lista de restricciones operativas o invariantes del sistema que NO se asignan a una historia específica porque permean toda la estructura. Los agentes de Desarrollo y QA (Peer-Reviewer) deben aplicar estos criterios como validadores implícitos en todas las historias.*

- **[ID-RNF Transversal]:** [Descripción de la restricción global. Ej. Todas las interacciones de interfaz deben ser accesibles por teclado].
- **[ID-RNF Transversal]:** [Descripción de la restricción global. Ej. Ninguna petición a la API puede carecer de un token JWT válido].
- **[ID-RNF Transversal]:** [Descripción de la restricción global. Ej. El sistema de logs debe registrar cualquier mutación de estado].

## 4. Fases de Entrega (Release Plan / Slices)

*Define las fronteras de entrega, agrupando las historias indexadas en incrementos de valor funcional.*

### 4.1. Iteración Base (MVP / Release 1.0)

- **Objetivo de la Liberación:** [Declaración del propósito de valor principal de esta iteración. Ej. Permitir que un usuario único gestione su inventario localmente].
- **Historias Incluidas:**
  - `[US-001]`, `[US-003]`, `[US-004]`

### 4.2. Iteración de Expansión (Release 1.1)

- **Objetivo de la Liberación:** [Declaración del propósito de valor secundario o escalamiento. Ej. Añadir sincronización en la nube y recuperación de contraseñas].
- **Historias Incluidas:**
  - `[US-002]`, `[US-005]`, `[US-006]`
