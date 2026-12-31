# Modelo de Dominio y Estado

> Este documento define la arquitectura estructural de la memoria del sistema y el ciclo de vida de sus entidades. Actúa simultáneamente como Modelo Entidad-Relación, Diccionario de Datos y Máquina de Estados. Se debe utilizar una sintaxis declarativa (pseudo-código, TypeScript types o Prisma schema) para definir las estructuras, utilizando los comentarios inline como el diccionario de datos.
>

## 1. Convenciones Base (Dominios Universales)

*Define las normas absolutas aplicadas en el almacenamiento y manejo de la información en todo el sistema para garantizar la homeostasis de los datos.*

- **Manejo de Tiempos y Fechas:** `[Ej. Todas las fechas se almacenarán en UTC bajo la norma ISO 8601]`.
- **Manejo de Estados Lógicos:** `[Ej. Uso estricto de booleanos true/false, sin admitir nulos para lógicas binarias]`.
- **Manejo de Valores de Alta Precisión:** `[Ej. Los valores monetarios o métricas exactas se almacenarán como enteros multiplicados por 100 para evitar pérdida por coma flotante]`.

## 2. Esquema de Estructuras y Diccionario Integrado

*Inventario ontológico del sistema. Define las entidades fundamentales, sus propiedades y relaciones. Los comentarios junto a cada propiedad actúan como el Diccionario de Datos estricto (indicando propósito, límites y valores por defecto).*

TypeScript

```
// ==========================================
// ENTIDAD: [Nombre de la Entidad / Concepto]
// PROPÓSITO: [Descripción conceptual de qué abstracción del negocio representa]
// ==========================================

model [NombreEntidad] {
  // [Nombre del campo]  [Tipo de Dato]  [Restricciones/Modificadores] // [Diccionario: Descripción semántica. Límites. Valor por defecto]

  id                  String          @id @default(uuid)            // PK, Obligatorio. Identificador único universal.
  [campo_estado]      [Enum]          @default(ESTADO_INICIAL)      // Obligatorio. Define la fase actual del ciclo de vida (ver Máquina de Estados).
  [campo_relacion]    [Referencia]    @relation(fields: [id])       // FK. Relación con [OtraEntidad]. [Explicación de la dependencia].
  [campo_datos]       [Tipo]          @optional                     // Opcional. [Rango aceptado: ej. 0 a 100]. [Descripción de negocio].
}

// Repetir el bloque 'model' por cada entidad principal del sistema...
```

## 3. Matriz de Relaciones y Topología

*Define explícitamente las reglas matemáticas de existencia, dependencia y cardinalidad entre las entidades definidas en la sección anterior, así como el comportamiento de las eliminaciones.*

| **Entidad Origen** | **Cardinalidad** | **Entidad Destino** | **Verbo / Naturaleza** | **Regla de Integridad (Comportamiento en Cascada)** |
| --- | --- | --- | --- | --- |
| `[Entidad A]` | `[Ej. 1 : N]` | `[Entidad B]` | `[Ej. "Contiene", "Es Dueño de"]` | `[Ej. Restrict: No se puede borrar A si tiene B / Cascade: Si se borra A, se borra B]` |
| `[Entidad C]` | `[Ej. N : M]` | `[Entidad D]` | `[Naturaleza de la relación]` | `[Regla de preservación o eliminación]` |

## 4. Dominios Cerrados (Enums y Catálogos)

*Conjuntos de valores estáticos predefinidos que limitan la entrada de datos, previniendo la entropía y asegurando la consistencia semántica.*

TypeScript

```
enum [NombreDelDominio] {
  [VALOR_1] // [Significado lógico / Implicación en el sistema]
  [VALOR_2] // [Significado lógico / Implicación en el sistema]
}
```

## 5. Máquina de Estados (Ciclos de Vida)

*Para las entidades que mutan con el tiempo, esta sección define estrictamente los estados posibles y las transiciones legales. Evita estados huérfanos o transiciones imposibles.*

### 5.1. Ciclo de Vida de: `[Nombre de la Entidad]`

- **Estado Inicial (Nacimiento):** `[Estado por defecto al crearse]`
- **Estados Finales (Terminación):** `[Estados de los cuales no se puede salir, ej. Cancelado, Completado]`

| **Estado Origen** | **Evento / Trigger (Acción)** | **Estado Destino (Resultado)** | **Condiciones / Validaciones Previas** |
| --- | --- | --- | --- |
| `[Estado A]` | `[Acción que invoca el cambio]` | `[Estado B]` | `[Ej. El stock debe ser mayor a 0]` |
| `[Estado B]` | `[Acción que invoca el cambio]` | `[Estado C]` | `[Validación requerida]` |

## 6. Datos Semilla y Retención (Termodinámica del Dato)

*Reglas de inicialización y envejecimiento de la memoria del sistema.*

### 6.1. Condiciones de Inicialización (Big Bang)

- **`[Entidad Afectada]`:** `[Explicación de los registros que deben existir en el momento cero del despliegue. Ej. Usuario Administrador raíz, Monedas base]`.

### 6.2. Volumen y Depuración (Purge / Archiving)

- **Tasa de Crecimiento Esperada:** `[Estimación del volumen de registros generados por ciclo]`.
- **Políticas de Depuración:** `[Reglas para borrar o archivar datos caducos. Ej. Los registros de telemetría se destruyen a los 30 días para evitar el colapso del almacenamiento]`.
