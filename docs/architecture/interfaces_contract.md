# Contrato de Interfaces e Interacciones

> Este documento define los "puertos" de comunicación del sistema. Debe detallar estrictamente cómo el entorno interactúa con el sistema (entradas) y cómo el sistema responde (salidas). **Debe mantenerse agnóstico a la presentación visual**, enfocándose puramente en la estructura de los datos, eventos, comandos o llamadas.
>

## 1. Protocolos y Canales de Comunicación

*Define los canales a través de los cuales el sistema escucha y emite información.*

- **Canal Principal:** `[Ej. API REST (HTTPS), Interfaz de Línea de Comandos (CLI), Bus de Eventos (WebSockets), Sistema de Input (Teclado/Gamepad)]`.
- **Formato de Intercambio Base:** `[Ej. JSON, XML, Texto plano, Serialización binaria]`.
- **Autenticación/Autorización:** `[Ej. Tokens JWT en cabeceras HTTP, Permisos de administrador de SO, Ninguna]`.

## 2. Catálogo de Triggers e Interacciones

*Esta es la sección central. Por cada acción o evento que el sistema pueda recibir, define el contrato exacto de entrada y salida.*

### 2.1. Dominio o Módulo: `[Nombre del Módulo, Ej. Autenticación / PlayerMovement]`

### `[ID-Trigger]`: `[Nombre de la Acción / Endpoint / Comando]`

- **Tipo de Trigger (Entrada):** `[Ej. HTTP POST /api/v1/login | Comando CLI: 'app auth login' | Evento de Teclado: 'Tecla_Espacio']`
- **Descripción:** `[Qué hace exactamente esta acción en el sistema]`

**Payload / Parámetros (Input):**

*Estructura exacta que el sistema espera recibir. Usar JSON, YAML o definición de tipos.*

JSON

```
{
  "[nombre_parametro]": "[Tipo de dato] // [Restricción u obligatoriedad. Ej. Obligatorio. Formato email]",
  "[otro_parametro]": "[Tipo de dato] // [Ej. Opcional. Min 8 caracteres]"
}
```

**Respuesta / Salida (Output Esperado):**

*Qué devuelve el sistema si la acción es exitosa.*

- **Código de Éxito / Estado:** `[Ej. HTTP 200 OK | Exit Code 0 | Evento emitido: 'Player_Jumped']`

JSON

```
{
  "[campo_respuesta]": "[Tipo de dato] // [Descripción de la salida]"
}
```

### `[ID-Trigger]`: `[Nombre de la siguiente Acción]`

- *(Replicar el bloque anterior para cada interacción del módulo)*

## 3. Manejo de Errores y Excepciones

*Define la estructura estandarizada que el sistema devolverá cuando una interacción falle, y los códigos específicos de error que las interfaces consumidoras deben manejar.*

### 3.1. Estructura Estándar de Error

*Formato unificado que siempre se devolverá en caso de fallo, sin importar el trigger.*

JSON

```
{
  "error_code": "String // Código interno del error",
  "message": "String // Mensaje legible para humanos (o para logs)",
  "details": "Object|Array // [Opcional] Detalles técnicos o campos que fallaron la validación"
}
```

### 3.2. Diccionario de Códigos de Error

| **Código de Error (App / HTTP / Exit Code)** | **Razón / Escenario de Fallo** | **Acción Sugerida (Para el consumidor)** |
| --- | --- | --- |
| `[Ej. ERR_VALIDATION / 400]` | `[Ej. El payload no cumple con las restricciones del contrato]` | `[Ej. Corregir los datos enviados y reintentar]` |
| `[Ej. ERR_UNAUTHORIZED / 401]` | `[Ej. Falta de credenciales o sesión expirada]` | `[Ej. Redirigir al flujo de login]` |
| `[Ej. ERR_NOT_FOUND / 404]` | `[Ej. La entidad solicitada no existe en el sistema]` | `[Ej. Mostrar pantalla de 'No encontrado']` |
| `[Ej. ERR_INTERNAL / 500]` | `[Ej. Falla de conexión con base de datos u otro sistema]` | `[Ej. Notificar al usuario y registrar en telemetría]` |

## 4. Limitaciones y Restricciones de Interfaz (Rate Limits / Throttling)

*Define las barreras de protección de las interfaces para evitar abusos o sobrecargas sistémicas.*

- **Tasa Máxima de Peticiones:** `[Ej. Máximo 100 peticiones por minuto por IP | Máximo 5 pulsaciones de tecla por segundo]`.
- **Penalización por Exceso:** `[Qué ocurre si se supera el límite. Ej. Bloqueo temporal de 5 minutos, respuesta con código 429]`.
- **Tiempo Máximo de Ejecución (Timeout):** `[Ej. Si la interacción tarda más de 5 segundos, se aborta y devuelve error de timeout]`.
