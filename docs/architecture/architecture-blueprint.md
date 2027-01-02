---
estado: aprobado
actualizado: 2027-01-02
aprobado: 2027-01-02
pasos-completados: []
---

# Blueprint de arquitectura: WhiteLightPass

> Define con qué se construye el sistema, en qué partes se divide y cómo se conectan. Parte de la [definición](../domain/definition/system-definition-document.md), los [requisitos](../domain/definition/requirements-specification.md), el [modelo de dominio](./domain-and-state-model.md) y el [contrato de interfaces](./interfaces-contract.md).

## 1. Vista general

El sistema son tres aplicaciones independientes, una por plataforma, sin servidor propio. Todas tienen los mismos 12 componentes y comparten el formato de la bóveda y los casos de prueba, no el código.

Cada una guarda en su dispositivo una copia cifrada, que contiene solo la lista de cambios. Al abrirla, obtiene de ella las credenciales y los grupos y los mantiene en la memoria. Para sincronizar, sube a Google Drive un archivo cifrado nuevo y une los que hayan subido los demás dispositivos.

Este diseño encaja porque hay un solo usuario, pocos datos y ningún presupuesto para servidores, y porque nadie más debe poder leer la bóveda. El costo mensual esperado es cero.

**Lo que condiciona el diseño:**

- **Sin servidores propios** (RES-01, RNF-08): todo ocurre en los dispositivos, y el sistema solo se comunica con la nube personal del usuario.
- **Tres plataformas, una sola bóveda** (RNF-14 a RNF-17): Windows 11, Android 8 o superior y las dos últimas versiones de Chrome, Edge y Firefox. La misma copia abre en todas sin convertirla. El navegador web es `posterior`.
- **Cifrado de principio a fin** (REG-01, REG-02, REG-05, RNF-01, RNF-02, RNF-09): solo se guarda la bóveda cifrada, los secretos descifrados no llegan al almacenamiento permanente y cambiar un solo byte impide abrirla.
- **Tamaño por escalones** (REG-03, RNF-07): el tamaño de la copia no revela cuántas credenciales contiene.
- **Apertura lenta de adivinar y rápida de usar** (RNF-03, RNF-11): comprobar la frase maestra tarda al menos 0,5 segundos, y abrir la bóveda de referencia, 3 segundos o menos, también en el teléfono.
- **Trabajo sin conexión y unión sin pérdidas** (REG-04, REG-09, RF-44, RF-49 a RF-53): cada dispositivo guarda su copia y une los cambios de los demás por su cuenta.
- **Guardado a prueba de cortes** (RNF-10): un cambio confirmado sobrevive a un cierre de golpe.
- **Sincronización a tiempo** (RNF-13): 30 segundos para enviar un cambio y 2 minutos para que otro dispositivo lo reciba, con la bóveda abierta en ambos.
- **Volumen pequeño** (modelo 6.2): 1.000 credenciales, 10.000 cambios, decenas de grupos y menos de diez dispositivos. Cabe completo en la memoria.
- **Datos privados:** todos los marcados `[sensible]` en el modelo, la frase maestra, el archivo-llave y el permiso de acceso a la nube personal (`accesoNube`).

**Respuestas del usuario:**

- **Experiencia:** buena en C#/.NET, Kotlin y Angular; ha hecho aplicaciones con las tres.
- **Presupuesto:** el mínimo posible. Las aplicaciones de Windows y Android se instalan en el dispositivo y no necesitan alojamiento. La web se aloja gratis; pagar un alojamiento barato es el último recurso.
- **Licencia:** el sistema será de código abierto y gratuito.
- **PC de trabajo:** permite instalar programas que no sean de pago y entrar al Google Drive personal.
- **Teléfono:** Xiaomi 14T Pro con Android 16 (HyperOS 3).

```mermaid
graph TB
    U([Usuario])
    K[Archivo de KeePass2]
    subgraph Dispositivos del usuario
        C1["CON-01: Aplicación de Windows"]
        C2["CON-02: Aplicación de Android"]
        C3["CON-03: Aplicación web"]
        O[Otra aplicación]
    end
    G[Google Identity]
    D[(Google Drive)]
    H[Cloudflare Workers]
    U --> C1
    U --> C2
    U --> C3
    K -->|importación| C1
    K -->|importación| C2
    C1 -->|dato copiado o autocompletado| O
    C2 -->|dato copiado o autocompletado| O
    C3 -->|dato copiado| O
    C1 -->|permiso| G
    C2 -->|permiso| G
    C3 -->|permiso| G
    C1 <-->|bóveda cifrada| D
    C2 <-->|bóveda cifrada| D
    C3 <-->|bóveda cifrada| D
    H -->|archivos de la página| C3
```

## 2. Sistemas externos

| Sistema | Para qué se usa | Qué pasa si falla |
|---------|-----------------|-------------------|
| Google Drive | Guarda la copia remota de la bóveda cifrada (ADR-002, ADR-003). | El usuario sigue trabajando con la copia del dispositivo. Los cambios quedan pendientes y se reintenta (RF-48). Lo mismo pasa al superar el límite gratuito de 5.000 peticiones al día, que rige desde el 1 de abril de 2027. Tres dispositivos con la bóveda abierta 10 horas hacen unas 1.800 revisiones, más unas pocas peticiones por cada guardado. El límite es del registro en Google: si otras personas usan el sistema, cada una debe registrar el suyo. |
| Google Identity | Entrega el permiso para usar Google Drive cuando el usuario lo autoriza. | No se puede conectar la nube personal ni renovar el permiso. Si no responde, se reintenta; si el usuario retiró el permiso, la conexión pasa a SIN_CONECTAR. El registro del sistema en Google se publica: en estado de prueba, el permiso vence a los 7 días. |
| Cloudflare Workers | Entrega los archivos de la aplicación web (ADR-004). | La web no carga. Las aplicaciones de Windows y Android no se afectan. |
| Archivo de KeePass2 | Entrega las credenciales en la importación. | Si no se puede leer, no se importa nada y se avisa con ERR-ARCHIVO-NO-VALIDO. |
| Otra aplicación | Recibe un dato copiado o autocompletado. | Se avisa con ERR-NO-SE-ENTREGO y el usuario puede ver el dato en la credencial. |

## 3. Tecnologías

Versiones comprobadas el 2026-12-31 en los registros oficiales de cada una.

| Uso | Tecnología | Versión | Motivo |
|-----|------------|---------|--------|
| Windows: lenguaje y base | C# con .NET | 10 (LTS) | Con soporte hasta noviembre de 2028. La versión 8 del proyecto actual ya no lo tiene. |
| Windows: versión del sistema | SDK de Windows | compila con 10.0.26100; mínimo 10.0.22000 | La mínima es la primera de Windows 11 (RNF-14). |
| Windows: pantallas | WinUI 3, con Windows App SDK | 2.7.2 | Pantallas nativas de Windows 11 (ADR-001). |
| Windows: herramientas de construcción | Microsoft.Windows.SDK.BuildTools | 10.0.28000.3231 | Las necesita WinUI 3. |
| Windows: unión de pantallas y lógica | CommunityToolkit.Mvvm | 8.4.2 | Evita código repetitivo. |
| Windows: cifrado | NSec.Cryptography, sobre libsodium | 26.4.0 | ADR-005. |
| Windows: permiso de Google | System.Security.Cryptography.ProtectedData | 10.0.16 | Cifra `accesoNube` con la protección de Windows (sección 8). |
| Windows: Google Drive | Google.Apis.Drive.v3 | 1.79.0.4357 | Librería oficial de Google; incluye la autorización. |
| Windows: archivo de KeePass2 | KPCLib | 2.0.4 | Lee el formato de KeePass2. Sin cambios desde 2023, pero en una prueba con .NET 10 abrió un archivo KDBX 4 con grupos, tildes y adjuntos. Se prueba con el archivo real al construir la importación. |
| Windows: fuerza de las contraseñas | zxcvbn-core | 7.0.92 | Estima los intentos que pide RNF-04. |
| Windows: pruebas | xUnit v3 | 4.0.4 | La más usada en .NET. |
| Android: lenguaje | Kotlin | 2.5.0 | ADR-001. |
| Android: construcción | Android Gradle Plugin y Gradle | 9.5.3 y 9.9.4 | Versiones vigentes; el complemento exige Gradle 9.6 o superior. |
| Android: Java para construir | JDK | 21 (LTS), con código para Java 17 | Tiene soporte largo. Se fija en el proyecto para que el PC y GitHub Actions usen el mismo. |
| Android: versiones del sistema | SDK de Android | compila con 37.0; se dirige a 36; mínima 26 | Las librerías de esta tabla exigen compilar con 37. 36 es Android 16, el del teléfono, donde se puede probar. 26 es Android 8 (RNF-15). |
| Android: pantallas | Jetpack Compose (BOM) | 2026.09.00 | Forma recomendada por Google para pantallas nativas. No se usa una más nueva porque las dos que hay, 2026.11.01 y 2026.12.00, exigen compilar con Android 37.1, y el proyecto compila con 37.0. Comprobado el 2027-01-02 en el repositorio de Google. |
| Android: base de las pantallas | activity-compose y core-ktx | 1.13.1 y 1.20.0 | Conectan Compose con la Activity y con el sistema. |
| Android: estado de las pantallas | lifecycle (viewmodel-compose, runtime-compose y viewmodel-navigation3) | 2.11.1 | ViewModel por pantalla, que se descarta al salir de ella (ADR-011). |
| Android: navegación | Navigation 3 | 1.2.2 | La lista de pantallas es del sistema y se vacía al bloquear (ADR-011). |
| Android: tareas en segundo plano | kotlinx-coroutines | 1.11.0 | Forma habitual en Kotlin; permite simular el reloj en las pruebas. |
| Android: JSON | kotlinx-serialization-json | 1.13.0 | Lee y escribe el contenido de la copia. En Windows y en la web ya viene incluido. |
| Android: cifrado | lazysodium-android, sobre libsodium | 5.2.0 | ADR-005. Compatible con las páginas de memoria de 16 KB de los teléfonos recientes. |
| Android: puente con libsodium | JNA | 5.17.0 | La exige lazysodium-android, en esa versión. Se pide en su formato para Android (`aar`) y se excluye la que lazysodium-android trae por su cuenta, porque con las dos la aplicación no se construye. |
| Android: permiso de Google | play-services-auth | 22.0.0 | Renueva el permiso sin servidor. Google Drive se usa con peticiones HTTPS directas. |
| Android: archivo de KeePass2 | kotpass | 0.13.0 | Lee el formato de KeePass2. |
| Android: fuerza de las contraseñas | zxcvbn4j | 1.9.0 | Estima los intentos que pide RNF-04. |
| Android: pruebas | JUnit 4 y AndroidX Test | 4.13.2 y 1.3.0 | Ya están en el proyecto; AndroidX Test las ejecuta también en el teléfono. |
| Android: cifrado en las pruebas del PC | lazysodium-java, sobre libsodium | 5.2.0 | Solo para pruebas; no llega a la aplicación instalada. lazysodium-android no trae libsodium para el PC, y las pruebas usan el cifrado real. |
| Web: base | Angular | 22.3.4 | Con soporte hasta junio de 2028. La versión 20 del proyecto actual ya no lo tiene. Sin ejecución en servidor. |
| Web: lenguaje | TypeScript | 6.0 | Angular 22 todavía no admite la 7. |
| Web: librería que exige Angular | rxjs | 7.8.2 | Angular la necesita para funcionar. El estado usa signals (ADR-012). |
| Web: cifrado | libsodium-wrappers-sumo | 0.9.0 | ADR-005. |
| Web: permiso de Google | Google Identity Services | sin versión | Google la entrega desde su propio sitio. |
| Web: fuerza de las contraseñas | @zxcvbn-ts/core | 4.3.0 | Estima los intentos que pide RNF-04. |
| Web: palabras comunes para esa estimación | @zxcvbn-ts/language-common y @zxcvbn-ts/language-en | 4.2.0 y 4.1.2 | La librería anterior no las incluye. En inglés, como las de Windows y Android, para que los avisos se parezcan. |
| Web: pruebas | Vitest y Playwright | 5.1.2 y 1.66.1 | Vitest prueba la lógica; Playwright, los navegadores de RNF-16. |
| Web: navegador simulado | jsdom | 31.3.0 | Vitest lo usa para probar las pantallas sin abrir un navegador. |
| Web: construcción y publicación | Node.js y Wrangler | 24 (LTS) y 4.177.0 | Node.js construye la página y Wrangler la publica en Cloudflare. |
| Construcción y pruebas automáticas | GitHub Actions | sin versión | El código ya está en GitHub. |

## 4. Contenedores

### 4.1. Inventario

| ID | Contenedor | Tecnología | Responsabilidad | Dónde se ejecuta |
|----|------------|------------|-----------------|------------------|
| CON-01 | Aplicación de Windows | C#, .NET 10 y WinUI 3 | Usar la bóveda en Windows, guardar su copia y sincronizarla. | PC personal y PC de trabajo, con Windows 11 |
| CON-02 | Aplicación de Android | Kotlin y Jetpack Compose | Usar la bóveda en Android, guardar su copia y sincronizarla. | Teléfono, con Android 8 o superior |
| CON-03 | Aplicación web | Angular 22 y TypeScript | Usar la bóveda en emergencias o equipos ajenos. | Navegador web; Cloudflare Workers solo entrega sus archivos |

### 4.2. Comunicación

Las tres aplicaciones no se hablan entre sí: solo comparten los archivos de Google Drive.

| Desde | Hacia | Qué se envía | Protocolo | Síncrona o asíncrona |
|-------|-------|--------------|-----------|----------------------|
| CON-01, CON-02, CON-03 | Google Drive | La bóveda cifrada y la lista de sus archivos | HTTPS, API REST v3 de Google Drive | Asíncrona: no detiene al usuario |
| CON-01, CON-02, CON-03 | Google Identity | La solicitud del permiso y su renovación | HTTPS, OAuth 2.0 | Síncrona al conectar; asíncrona al renovar |
| Cloudflare Workers | CON-03 | Los archivos de la página | HTTPS | Síncrona |
| Archivo de KeePass2 | CON-01, CON-02 | Las credenciales que se importan | Lectura de archivo KDBX | Síncrona |
| CON-01, CON-02, CON-03 | Otra aplicación | El dato que eligió el usuario | Portapapeles; autocompletado del sistema operativo en CON-01 y CON-02 | Síncrona |

## 5. Componentes

Las tres aplicaciones tienen los mismos componentes, con los mismos ID y nombres, para que un cambio se haga en el mismo lugar de cada una. No comparten código (ADR-001). La tabla de 5.1 vale para las tres; 5.2 y 5.3 solo dicen qué cambia.

### 5.1. CON-01: Aplicación de Windows

| ID | Componente | Responsabilidad | Ofrece | Depende de | Requisitos |
|----|------------|-----------------|--------|------------|------------|
| COM-01 | Pantallas | Mostrar, recibir lo que pide el usuario y avisar de su actividad. No contiene reglas. | Nada a los demás | COM-02 a COM-08 | RNF-14 |
| COM-02 | Dispositivo | Decir cómo está el dispositivo, guardar sus ajustes y quitar de él la bóveda. | Estado, ajustes, retiro de la bóveda y pasos ante una pérdida | COM-03, COM-06, COM-08, COM-12 | RF-14, RF-47, RF-74, RF-75, RF-76 |
| COM-03 | Acceso | Crear, abrir, bloquear y proteger la bóveda. Es el único que tiene la bóveda abierta y su clave en la memoria. | La bóveda abierta, su guardado y los avisos "se abrió", "se bloqueó", "falló un intento" y "se guardó un cambio" | COM-05, COM-09, COM-10, COM-11, COM-12 | RF-01 a RF-13, RF-56 a RF-60, RF-64, RF-70 |
| COM-04 | Credenciales | Aplicar las reglas de las credenciales, los grupos y sus valores anteriores. | Consultas, búsqueda y cambios, de a uno o en lote | COM-03, COM-05, COM-10 | RF-15 a RF-22, RF-27 a RF-31, RF-63 |
| COM-05 | Contraseñas seguras | Generar contraseñas y estimar si una es débil. | Generación y evaluación | Ninguno | RF-33 a RF-36 |
| COM-06 | Entrega | Llevar un dato a otra aplicación y limpiar lo copiado. | Copia, limpieza y autocompletado | COM-04, COM-12 | RF-23, RF-24, RF-25, RF-77, RF-78, RF-79 |
| COM-07 | Importación | Leer el archivo de KeePass2 y convertirlo en credenciales y grupos. | Importación y su resultado | COM-04 | RF-37 a RF-40 |
| COM-08 | Sincronización | Mantener de acuerdo la copia del dispositivo y la de la nube personal, y resolver cuando no lo están. | Conexión, sincronización, reemplazos y reposición | COM-03, COM-05, COM-09, COM-10, COM-11, COM-12 | RF-41, RF-42, RF-43, RF-45, RF-46, RF-48, RF-52, RF-54, RF-55, RF-61, RF-62, RF-65 a RF-69, RF-71, RF-72, RF-73 |
| COM-09 | Nube personal | Hablar con Google. Presenta los archivos de Google Drive como una sola copia (7.3). | Permiso, lectura y guardado de la copia | COM-11, COM-12 | RNF-08 |
| COM-10 | Historial | Guardar en la memoria los cambios, obtener de ellos el estado de credenciales y grupos, y unir dos historiales. No usa disco, red ni reloj propio. | Contenido actual, valores anteriores y unión | Ninguno | RF-26, RF-32, RF-49, RF-50, RF-51, RF-53 |
| COM-11 | Bóveda cifrada | Convertir un historial en una copia cifrada y al revés, y decir si una copia está sana (7.2). | Cifrar, descifrar y revisar una copia | COM-10 | RNF-01, RNF-07, RNF-09, RNF-17 |
| COM-12 | Almacén del dispositivo | Guardar y leer lo que queda en el dispositivo, completo o nada. | Lectura, escritura y retiro | Ninguno | RF-44, RNF-10 |

**Bordes que se pueden reemplazar en las pruebas (ADR-014):** los archivos de Google Drive y su permiso, dentro de COM-09; todo COM-12; el portapapeles, dentro de COM-06; y el reloj.

Las dependencias van en un solo sentido. COM-08 se entera de que hay algo que enviar por los avisos de COM-03, que no lo conoce.

**Recorrido de prueba, INT-15 (modificar una credencial):** COM-01 entrega los datos a COM-04, que los valida, pregunta a COM-05 si la contraseña es débil y pide a COM-10 el cambio. COM-03 toma el historial nuevo, COM-11 lo cifra y COM-12 lo guarda. Solo entonces COM-01 dice que quedó guardado. COM-03 avisa, y COM-08 lo envía con COM-09.

**Arquitectura interna (ADR-013):**

- **Estilo:** MVVM. `App` tiene las vistas y el arranque; `Core` tiene los ViewModel y COM-02 a COM-12. `App` depende de `Core` y nunca al revés.
- **Estado de la pantalla:** en su ViewModel, con propiedades que la vista observa.
- **Conexión de los componentes:** a mano, por constructor, en un solo archivo de `App`.
- **Navegación:** el `Frame` de WinUI, manejado por una pieza pequeña de `App`. Las pantallas reciben un ID, nunca un secreto. Al bloquear, se vacía el historial de pantallas.

### 5.2. CON-02: Aplicación de Android

Los mismos componentes. Cambia:

- **COM-01:** cumple RNF-15.
- **COM-06:** autocompleta con el servicio de autocompletado de Android, y limpia con un servicio breve que sigue activo aunque la aplicación no esté a la vista.
- **COM-09:** el permiso lo conserva y lo renueva Google en el teléfono; el sistema no lo guarda.

**Arquitectura interna (ADR-011):**

- **Estilo:** MVVM con Compose, un solo módulo y una carpeta por componente.
- **Activities:** `MainActivity` para toda la aplicación y `AutofillActivity` solo para autocompletar, que se crea con RF-25.
- **Estado de la pantalla:** un ViewModel por pantalla con un único estado, que Compose observa. Nada se guarda en el estado que Android restaura, porque puede llegar al disco (REG-02). Los campos de texto secretos también viven en el ViewModel.
- **Conexión de los componentes:** a mano, por constructor, en un solo archivo que crea la clase `Application`. Así comparten la misma bóveda abierta las dos Activities, el servicio de autocompletado y el que limpia lo copiado.
- **Navegación:** Navigation 3. Al bloquear, la lista de pantallas queda solo con la de apertura y se descartan los ViewModel.

### 5.3. CON-03: Aplicación web

Los mismos componentes, menos COM-07, porque el contrato no permite importar desde el navegador web. Cambia:

- **COM-01:** cumple RNF-16.
- **COM-06:** solo copia y limpia; no autocompleta.
- **COM-09:** el permiso solo está en la memoria y se renueva con una pulsación del usuario (ADR-009).
- **COM-12:** guarda en IndexedDB, el almacén de datos del navegador, y no en archivos.

**Arquitectura interna (ADR-012):** `core`, `features` y `shared`.

| Carpeta | Qué contiene | Componentes | Puede usar |
|---------|--------------|-------------|------------|
| `core/` | Lo que está siempre en la aplicación: encabezado con la navegación, pie, avisos generales y control de rutas | COM-01 | `features/` y `shared/` |
| `features/` | Todo lo demás: cada tema con sus pantallas y su lógica | COM-01 y COM-02 a COM-12 | `shared/` y las features que indica la tabla siguiente |
| `shared/` | Piezas visuales que usan varias pantallas, como el campo de contraseña o el diálogo de advertencias; y lo que comparten todas las features: el tipo de resultado, el catálogo de errores y sus mensajes. Sin reglas del negocio ni componentes COM-02 a COM-12. | COM-01 y lo común a todos | Nada de las otras dos |

| Feature | Pantallas | Componentes | Puede usar |
|---------|-----------|-------------|------------|
| `vault/` | Ninguna | COM-09, COM-10, COM-11, COM-12 | Ninguna |
| `passwords/` | Generador | COM-05 | Ninguna |
| `access/` | Creación, apertura, copia alterada y protección | COM-03 | `vault`, `passwords` |
| `credentials/` | Lista, credencial, grupos e historial | COM-04, COM-06 | `access`, `passwords`, `vault` |
| `sync/` | Conexión | COM-08 | `access`, `passwords`, `vault` |
| `device/` | Ajustes, ayuda y quitar la bóveda | COM-02 | `access`, `credentials`, `sync`, `vault` |

- **Estado de la pantalla:** en su componente de Angular, con signals. Lo que comparten varias pantallas, como la bóveda abierta, está en el componente COM que lo maneja.
- **Conexión de los componentes:** la inyección de dependencias de Angular.
- **Navegación:** Angular Router. Sin la bóveda abierta, un control de ruta lleva a la pantalla de apertura. La dirección solo lleva ID, nunca lo buscado ni un secreto, porque el navegador la guarda en su historial.

## 6. Interacciones

Las interacciones con el usuario ocurren dentro de cada aplicación: una pantalla llama a un componente. No hay una API propia. Valen para todas:

- **Respuesta:** cada operación devuelve su salida o un `error` con el código, el mensaje y el detalle del contrato. Una falla inesperada se convierte en uno de esos códigos antes de llegar a la pantalla.
- **Errores de datos y confirmaciones:** ERR-DATOS-INVALIDOS se muestra junto al campo. ERR-FALTA-CONFIRMAR, ERR-FRASE-DEBIL y ERR-CONTRASEÑA-DEBIL abren un diálogo con las advertencias; al aceptarlas, se repite la operación.
- **Los demás errores** se muestran en la pantalla con su mensaje. La columna "Errores" solo nombra los que tienen un trato propio; la lista completa está en el contrato.
- **Una sola escritura a la vez:** las operaciones que cambian algo se hacen en fila, y solo puede haber una ventana o pestaña del sistema abierta por dispositivo. La bóveda se guarda completa: dos escrituras a la vez se pisarían.

| Interacción | Forma técnica | Componente | Éxito | Errores |
|-------------|---------------|------------|-------|---------|
| INT-01 | Consulta al iniciar y cada vez que cambia el estado | COM-02 | Elige la pantalla inicial y muestra los avisos | Ninguno |
| INT-02 | Pantalla de creación | COM-03 | Abre la lista de credenciales | ERR-YA-HAY-BOVEDA → ofrece obtenerla |
| INT-03 | Pantalla de copia alterada | COM-03 | Abre la lista vacía | ERR-HAY-COPIA-SANA → ofrece usarla |
| INT-04 | Pantalla de apertura | COM-03 | Abre la lista de credenciales | ERR-APERTURA-CAMBIADA → muestra los pasos; ERR-COPIA-ALTERADA → pantalla de copia alterada |
| INT-05 | Botón de bloquear y cierre de la aplicación | COM-03 | Pantalla de apertura | Los comunes |
| INT-06 | Temporizador desde la última actividad. Al volver de una suspensión, compara el tiempo pasado antes de mostrar nada. En Android lo respalda una alarma del sistema. | COM-03 | Pantalla de apertura, con aviso si se perdió algo | Ninguno |
| INT-07, INT-08, INT-09 | Pantalla de protección | COM-03 | Aviso de que quedó hecho | Los comunes |
| INT-10 | Pantalla de ajustes | COM-02 | Valores vigentes | Los comunes |
| INT-11 | Pantalla de ayuda, con texto fijo | COM-02 | Muestra los pasos | Ninguno |
| INT-12, INT-15 | Formulario de la credencial | COM-04 | Vuelve a la credencial | ERR-BORRADA → ofrece recuperarla |
| INT-13 | Cuadro de búsqueda sobre los datos en la memoria | COM-04 | Lista | Los comunes |
| INT-14 | Pantalla de la credencial | COM-04 | Datos, con la contraseña oculta hasta pedirla | Los comunes |
| INT-16, INT-25 | Botones de la credencial | COM-04 | Lista actualizada | Los comunes |
| INT-17 a INT-20 | Panel de grupos | COM-04 | Panel actualizado | ERR-NOMBRE-REPETIDO → junto al nombre |
| INT-21 | Botón de copiar. **Windows:** portapapeles, fuera de su historial y de la copia entre equipos. **Android:** portapapeles, marcado como sensible. **Web:** portapapeles del navegador. | COM-06 | Cuenta regresiva hasta la limpieza | ERR-NO-SE-ENTREGO → ofrece ver el dato |
| INT-22 | Temporizador. **Windows:** compara si lo copiado cambió y limpia. **Android:** servicio breve que limpia siempre, porque sin la aplicación a la vista no puede saber si lo copiado sigue siendo suyo. Se prueba en el teléfono, porque el fabricante puede impedirlo; si pasa, avisa y limpia en la siguiente acción. **Web:** intenta limpiar y, si el navegador lo impide, avisa y limpia en la siguiente pulsación. | COM-06 | Quita el aviso | Ninguno: si falla, queda el aviso |
| INT-23 | **Windows:** combinación de teclas que abre un buscador; al elegir, escribe en la ventana en que estaba el usuario. **Android:** servicio de autocompletado. | COM-06 | Vuelve a la otra aplicación | ERR-NO-SE-ENTREGO, también si la ventana es de un programa con permisos de administrador |
| INT-24, INT-26, INT-27 | Pantalla de historial de la credencial | COM-04 | Historial actualizado | Los comunes |
| INT-28, INT-29 | Generador y aviso junto al campo, mientras se escribe | COM-05 | Contraseña o aviso | Los comunes |
| INT-30 | Selector de archivo y pantalla de resultado | COM-07 | Resultado, que no se guarda | ERR-ARCHIVO-NO-VALIDO → vuelve al selector |
| INT-31 | Autorización de Google. **Windows:** navegador del equipo. **Android:** ventana de Google en el teléfono. **Web:** ventana emergente. | COM-08 | Lo que sigue según la tabla de INT-31 | ERR-NUBE-SIN-PERMISO si el usuario no autoriza |
| INT-32, INT-33, INT-36 a INT-39 | Pantalla de conexión, según el estado | COM-08 | Estado nuevo | ERR-FALTA-FRASE-NUEVA → pide la frase nueva; ERR-HAY-COPIA-SANA → sincroniza |
| INT-34 | Botón de desconectar. Quita el permiso del dispositivo sin anularlo en Google: anularlo podría desconectar también a los demás dispositivos. | COM-08 | Estado nuevo | Los comunes |
| INT-35 | Tarea en segundo plano. Envía 5 segundos después del último cambio y revisa la nube cada 60 segundos con la bóveda abierta. Tras una falla, espera cada vez más, hasta 5 minutos. | COM-08 | Actualiza la lista y los avisos | Los cambios siguen pendientes; se ve cuántos son |
| INT-40 | `GET files`, solo de la carpeta del sistema y fuera de la papelera, y `GET files/{id}?alt=media` por cada archivo que no se haya leído. `version` es la lista de los ID con su suma de comprobación. | COM-09 | 200 | 401 → renueva el permiso y, si no puede, ERR-NUBE-SIN-PERMISO; límite de peticiones, 5xx o sin respuesta → ERR-NUBE-NO-RESPONDE |
| INT-41 | `POST` a `upload/files` con `uploadType=resumable`, y otro `GET files` al terminar | COM-09 | 200, sin archivos nuevos de otros | Aparece un archivo no leído → ERR-NUBE-CAMBIO; 403 `storageQuotaExceeded` → ERR-NUBE-LLENA; los demás, como en INT-40 |
| INT-42 | Pantalla de quitar la bóveda, y al iniciar si quedó a medias | COM-02 | Pantalla de bienvenida | ERR-NO-SE-QUITO → pide reiniciar |

## 7. Datos

### 7.1. Dónde se guarda cada entidad

Cada aplicación guarda dos cosas en su dispositivo: la **copia de la bóveda** y los **datos del dispositivo**. En Google Drive solo está la copia de la bóveda.

| Entidad | Contenedor | Cómo se guarda | Notas |
|---------|------------|----------------|-------|
| Bóveda | CON-01, CON-02, CON-03 y Google Drive | Una copia cifrada, con el formato de 7.2 | Sus cinco campos van en la cabecera legible, porque hacen falta antes de abrirla. |
| Cambio | Dentro de la copia | JSON cifrado, con sus `valores` y `valoresEliminados` | Es lo único del contenido que se guarda (ADR-007). |
| Credencial | No se guarda aparte | Se obtiene de sus cambios al abrir | Vive en la memoria mientras la bóveda está abierta. |
| Grupo | No se guarda aparte | Se obtiene de sus cambios al abrir | Igual que la credencial. |
| Dispositivo | CON-01, CON-02, CON-03, cada uno el suyo | JSON sin cifrar, sin `accesoNube` | Guarda de `pendientes` solo los ID, que no revelan nada. ABIERTA se guarda como BLOQUEADA. |
| Dispositivo: `accesoNube` | CON-01 | Aparte, cifrado por Windows para ese usuario | En CON-02 lo conserva Google en el teléfono, y en CON-03 solo está en la memoria. |

**Lugar en cada plataforma:**

| Plataforma | Lugar | En la versión de desarrollo (Debug) |
|------------|-------|-------------------------------------|
| Windows | `%LOCALAPPDATA%\WhiteLightPass\` | `%LOCALAPPDATA%\WhiteLightPass Debug\` |
| Android | Carpeta privada de la aplicación, excluida de las copias de seguridad de Google: esas copias enviarían datos a otro servicio (RNF-08) | La carpeta privada de una aplicación aparte, con las mismas exclusiones. Su identificador termina en `.debug` y se instala junto a la real. |
| Navegador web | IndexedDB del sitio. El navegador puede vaciarlo; en ese caso, la bóveda se vuelve a obtener de la nube personal. | IndexedDB de `localhost`. El navegador ya lo separa del de la página publicada. |

La versión de desarrollo tiene sus propios datos para que programar o probar nunca toque la bóveda real. En Windows tiene también su propia ventana única, así que puede estar abierta a la vez que la real. No se pisan, porque cada una escribe solo en su carpeta: la regla de una sola ventana (sección 6) vale dentro de cada versión.

**Traducciones que deben ser iguales en las tres:**

- **Identificadores:** UUID versión 4, al azar, en texto y minúsculas. Cuando dos cambios tienen el mismo `momento`, gana el ID mayor en orden alfabético.
- **Fechas:** entero con los milisegundos desde 1970, en UTC.
- **Límites de texto:** se cuentan en caracteres Unicode completos (puntos de código): un emoji simple cuenta como uno.
- **Frase maestra:** se lleva a la forma Unicode NFC antes de usarla. Así "canción" abre igual aunque cada teclado escriba la tilde de otra manera.
- **Búsqueda y nombres de grupo:** se comparan en minúsculas, sin depender del idioma del equipo. La búsqueda, además, quita las tildes.

### 7.2. Formato de la copia de la bóveda

Es el mismo en el dispositivo y en Google Drive.

| Parte | Contenido | Se lee sin la frase maestra |
|-------|-----------|-----------------------------|
| 1. Marca | Que es una bóveda de WhiteLightPass y la versión del formato | Sí |
| 2. Cabecera | Los campos de la Bóveda, el número de la protección que reemplazó, los datos para calcular la clave, el comprobador de la clave y los archivos previos (7.3) | Sí |
| 3. Contenido | Los cambios en JSON y un relleno, cifrados con XChaCha20-Poly1305 | No |
| 4. Suma | BLAKE2b de todo lo anterior | Sí |

- **Clave:** se calcula con Argon2id a partir de la frase maestra y, si se usa, se combina con la huella BLAKE2b del archivo-llave. Usa 64 MiB de memoria y las pasadas necesarias para tardar al menos 0,5 segundos en el dispositivo que crea la bóveda. `nivelProteccion` empieza en 1 y sube uno cada vez que un refuerzo aumenta las pasadas, que se guardan en la cabecera.
- **Cambio de protección:** usa datos al azar nuevos, así que la clave es otra y no tiene relación con la anterior (REG-08).
- **Cada guardado** usa un número al azar nuevo para cifrar, con la misma clave. La frase maestra no se vuelve a pedir.
- **Tamaño:** el archivo completo mide exactamente 1, 2, 4, 8 MiB y así, al doble cada vez. La bóveda de referencia ocupa unos 3 MiB, según una estimación con datos simulados, y cae en el escalón de 4.

**Qué se sabe de una copia:**

| Situación | Resultado |
|-----------|-----------|
| La marca o la suma no coinciden | Está alterada. Se sabe sin la frase maestra. |
| La suma coincide, pero la clave no coincide con el comprobador | Lo que se entregó para abrirla es incorrecto. |
| La clave coincide, pero el contenido o la cabecera no pasan la comprobación del cifrado | Está alterada a propósito. Solo se sabe al abrirla o al unirla. |
| La versión del formato es más nueva que la aplicación | No está alterada, pero esta aplicación no la entiende: no toca nada y pide actualizarse. |

Sin la frase maestra, "sana" quiere decir que la suma coincide. Eso detecta daños y copias incompletas, pero no a quien altere el archivo y recalcule la suma: a ese lo detecta el cifrado. Quien altere a propósito la cabecera puede hacer que la frase correcta parezca incorrecta, pero no abrir la bóveda ni cambiar su contenido.

### 7.3. Varios archivos en Google Drive, una sola copia

Por ADR-002 puede haber varios archivos a la vez. Cada archivo nuevo anota en su cabecera todos los que había en la carpeta cuando se subió: son sus **archivos previos**. COM-09 decide con estas reglas, en orden, y las tres aplicaciones llegan a lo mismo:

1. **Los archivos previos de otro archivo sano no cuentan.** Su contenido ya está en él o ya se decidió no usarlo.
2. **Si alguno de los que quedan está alterado,** la copia de la nube personal está alterada.
3. **Si quedan bóvedas distintas,** vale la del archivo que Google Drive registró primero. Las demás son "otra bóveda" para su dispositivo.
4. **Si quedan protecciones distintas,** no cuenta la que tenga un número igual o menor que el que otra reemplazó, porque es antigua. Entre las demás, vale la que se registró primero (RF-62).
5. **Los que quedan se unen.** Si todos tienen los mismos cambios, vale el que se registró primero y no se sube otro.

Un dispositivo borra un archivo previo solo si su contenido ya está en el que subió. Los cambios salen de `pendientes` cuando, después de subir, se comprueba que el archivo propio cuenta.

### 7.4. Orden de guardado

- **En el dispositivo:** se escribe un archivo nuevo completo, se obliga al equipo a pasarlo al disco y solo entonces toma el lugar del anterior. En el navegador web lo hace una transacción de IndexedDB.
- **Un cambio en la bóveda:** primero se anota su ID en `pendientes` y después se guarda la copia. Si hay un corte entre los dos, al abrir se descartan los ID que no están en la copia.
- **Un cambio que toca el dispositivo y la nube personal** (INT-03, INT-33, INT-38 e INT-39): primero la nube y después el dispositivo (ADR-008).
- **Quitar la bóveda:** se guarda QUITANDO, se quitan la copia y `accesoNube`, y al final los datos del dispositivo, donde está `copiadoPorLimpiar`.

### 7.5. Dónde se cumplen las reglas

| Regla | Componente |
|-------|------------|
| REG-01, REG-03, REG-05, REG-07 | COM-11 |
| REG-02 | COM-12, que solo recibe la copia ya cifrada y los datos del dispositivo |
| REG-04, REG-09 | COM-10 al unir; COM-09 al no pisar ni borrar archivos sin leer |
| REG-06 | COM-05, con el azar seguro del sistema operativo |
| REG-08 | COM-11 con la clave nueva; COM-08 con la regla de la frase anterior |
| Límites y reglas de credenciales y grupos | COM-04 |
| Cambios de estado del dispositivo (modelo 5.3 y 5.4) | COM-03 el acceso, COM-08 la conexión y COM-02 el retiro |

## 8. Seguridad

- **Identificación:** no hay cuentas ni inicio de sesión. Quien entrega la frase maestra, y el archivo-llave si se usa, es el usuario. La nube personal identifica a cada aplicación con el permiso de Google.
- **Permisos:** COM-03 es el único que tiene la bóveda abierta. Sin ella, los demás componentes no tienen datos que entregar y responden ERR-BOVEDA-CERRADA: ocultar una pantalla no es la protección. A Google solo se le pide `drive.file`, que alcanza los archivos del sistema.
- **Datos sensibles guardados:** todos los `[sensible]` del modelo están dentro del contenido cifrado de la copia (7.2), salvo `accesoNube`.
- **Datos sensibles en la memoria:** la clave está en memoria protegida de libsodium. Al bloquear, se borra la clave y se sueltan los datos descifrados. Los textos en C#, Kotlin y TypeScript no se pueden sobrescribir: desaparecen cuando el equipo reutiliza esa memoria (ADR-010).
- **Registros y errores:** no se guarda un registro de actividad ni se envían informes de fallas. Ningún mensaje incluye un secreto.

**`accesoNube` en cada plataforma:**

| Plataforma | Cómo se protege | Al desconectar o quitar la bóveda |
|------------|-----------------|-----------------------------------|
| Windows | Cifrado por Windows (DPAPI) para la cuenta de usuario del equipo. La librería de Google lo guarda por omisión sin cifrar, así que se le entrega un almacén propio que lo cifra. | Se borra el archivo. |
| Android | Lo conserva Google en el teléfono. El sistema solo recibe un permiso de corta duración y lo tiene en la memoria. | Se olvida y no se vuelve a pedir. |
| Navegador web | Solo en la memoria (ADR-009). | Se olvida. |

Ninguna lo anula en Google, por lo que se dice en INT-34. Quien robe un dispositivo podría usar el permiso para leer o borrar la copia cifrada, pero no para abrirla. El usuario lo retira en su cuenta de Google (RF-14) y después vuelve a conectar sus demás dispositivos.

**Protección propia de cada plataforma:**

- **Windows:** lo copiado queda fuera del historial del portapapeles y de la copia entre equipos.
- **Android:** las pantallas no admiten capturas ni aparecen en la vista de aplicaciones recientes, porque el teléfono guardaría esa imagen. A los campos secretos se les pide al teclado no aprender lo escrito. La copia de seguridad de Google está desactivada.
- **Navegador web:** los encabezados solo permiten ejecutar el código de la página y el de Google para el permiso, y conectarse solo con Google. La página no se puede mostrar dentro de otra. Los campos secretos desactivan el corrector y el guardado de contraseñas del navegador, que podrían enviar o guardar lo escrito.

**Secretos del proyecto:** no están en el repositorio, que es público.

| Secreto | Dónde se guarda |
|---------|-----------------|
| Clave que firma el APK | Secretos de GitHub Actions, y una copia fuera de GitHub que conserva el usuario |
| Permiso para publicar en Cloudflare | Secretos de GitHub Actions |
| Datos con que la aplicación de Windows se identifica ante Google | Se agregan al construirla. Van dentro del programa, así que no se consideran secretos: por sí solos no dan acceso a ningún Drive. |

Las cuentas de GitHub, Google y Cloudflare exigen verificación en dos pasos. Las versiones de las librerías quedan fijas y se cambian a propósito.

**Lo que el diseño no evita:**

- Un programa malicioso en un dispositivo con la bóveda abierta puede leerla.
- En la web, el código de Google para el permiso se ejecuta en la misma página que la bóveda. Google desaconseja pedir el permiso sin ese código, y por eso se acepta.
- Las copias antiguas siguen abriendo con lo que las abría (RES-05).

## 9. Requisitos no funcionales

"Casos compartidos" son los de `shared-test-cases/` (sección 10). Las medidas de tiempo usan la bóveda de referencia.

| Requisito | Cómo se cumple | Cómo se comprueba |
|-----------|----------------|-------------------|
| RNF-01 | Todo el contenido va cifrado (7.2). La cabecera no tiene datos de credenciales, grupos ni cambios. | Prueba automática: guarda una bóveda con textos conocidos y los busca en la copia y en los datos del dispositivo. |
| RNF-02 | COM-12 solo recibe datos ya cifrados o no sensibles, y no hay registros. | Prueba automática: usa y bloquea la bóveda, y busca los textos conocidos en todo lo que escribió la aplicación. |
| RNF-03 | Las pasadas de Argon2id se miden al crear y al reforzar, con un mínimo de 3 (7.2). | Prueba que mide el tiempo en cada PC y en el teléfono. |
| RNF-04 | Una librería estima los intentos en cada plataforma. | Casos compartidos con contraseñas claramente débiles y claramente fuertes. |
| RNF-05 | COM-03 mide el tiempo sin uso (INT-06). COM-02 rechaza valores fuera del rango. | Prueba automática con reloj simulado, y a mano con suspensión del equipo. |
| RNF-06 | COM-06 limpia, avisa y reintenta (INT-22). | Prueba automática con reloj simulado, y a mano en Windows, en el teléfono y en los tres navegadores. |
| RNF-07 | El relleno lleva la copia hasta su escalón (ADR-007). | Prueba automática: dos bóvedas del mismo escalón miden lo mismo, byte por byte. |
| RNF-08 | Solo COM-09 usa la red. En la web lo refuerzan los encabezados, que también dejan cargar la página desde su alojamiento. | A mano, revisando las conexiones de cada aplicación durante un uso completo. En la web, también una prueba automática de los encabezados. |
| RNF-09 | La suma y el cifrado cubren todos los bytes (7.2). | Casos compartidos, y una prueba que cambia un byte en posiciones de todas las partes. |
| RNF-10 | Se escribe un archivo nuevo completo antes de reemplazar el anterior (7.4). | Prueba automática que cierra el proceso de golpe en muchos momentos del guardado y vuelve a abrir. |
| RNF-11 | Leer, calcular la clave, descifrar y obtener el estado en la memoria. Lo más lento es la clave. | Medida en los PC y en el teléfono, con una bóveda creada en el PC más rápido. |
| RNF-12 | Búsqueda en la memoria, sobre textos ya preparados al abrir. | Prueba automática que mide el tiempo, y medida en el teléfono. |
| RNF-13 | Envío a los 5 segundos y revisión cada 60 (INT-35). | Medida con dos dispositivos y Google Drive real. |
| RNF-14 | WinUI 3 en Windows 11. | Pruebas automáticas en Windows y recorrido a mano en los dos PC. |
| RNF-15 | La versión mínima de la aplicación es Android 8 (API 26). | Pruebas en un emulador con Android 8 y en el teléfono. |
| RNF-16 | Solo funciones que tienen los tres navegadores. | Playwright, y recorrido a mano en Chrome, Edge y Firefox antes de publicar. |
| RNF-17 | El mismo formato y las mismas traducciones (7.1 y 7.2). | Cada aplicación abre las copias de los casos compartidos hechas por las otras dos. |
| RNF-18 | COM-02 quita todo lo guardado (7.4). | Prueba automática que revisa el almacenamiento después de quitar la bóveda. |

**Límites aceptados en la fuerza de las contraseñas (RNF-04):** las tres librerías son distintas, así que una contraseña cercana al límite puede ser débil en un dispositivo y no en otro. Solo cambia un aviso: el usuario decide igual. Además, reconocen mejor las palabras en inglés que en español, y pueden dar por fuerte una frase común en español.

## 10. Estructura del código

Se conservan las tres carpetas que ya existen. Dentro de cada aplicación hay una carpeta por componente, con el mismo nombre en las tres, adaptado a la forma de escribir de cada lenguaje. En Kotlin, `import` es una palabra reservada, y por eso esa carpeta se llama `importing`.

```text
WhiteLightPass/
├── shared-test-cases/            Casos que las tres aplicaciones deben resolver igual (ADR-001)
│   ├── vault-file/               Copias sanas y alteradas, con lo que las abre
│   ├── history/                  Uniones y su resultado
│   ├── cloud-files/              Conjuntos de archivos y cuál vale (7.3)
│   └── text/                     Búsqueda, límites y contraseñas débiles
├── scripts/                      Comprobación de cada aplicación con dos comandos: verificar y recorrer
│   ├── CheckReport.ps1           Informe común de los scripts
│   ├── windows/                  CON-01
│   ├── android/                  CON-02
│   └── web/                      CON-03
├── WhiteLightPassDesktop/
│   ├── App/                      Proyecto WinUI: solo lo que necesita pantallas
│   │   ├── Screens/              COM-01: vistas
│   │   ├── Navigation/           Cambio de pantalla
│   │   └── Composition/          Conexión de los componentes
│   ├── Core/                     Proyecto sin WinUI, que se puede probar solo
│   │   ├── Screens/              COM-01: ViewModel
│   │   ├── Device/               COM-02
│   │   ├── Access/               COM-03
│   │   ├── Credentials/          COM-04
│   │   ├── Passwords/            COM-05
│   │   ├── Delivery/             COM-06
│   │   ├── Import/               COM-07
│   │   ├── Sync/                 COM-08
│   │   ├── Cloud/                COM-09
│   │   ├── History/              COM-10
│   │   ├── VaultFile/            COM-11
│   │   └── Storage/              COM-12
│   └── Tests/                    Proyecto de pruebas de Core
├── WhiteLightPassMobile/
│   └── app/src/
│       ├── main/java/…/
│       │   ├── MainActivity.kt
│       │   ├── composition/      Application y conexión de los componentes
│       │   ├── screens/          COM-01: una carpeta por tema, con pantalla y ViewModel
│       │   ├── autofill/         COM-01: AutofillActivity
│       │   └── device/ access/ credentials/ passwords/ delivery/ importing/
│       │       sync/ cloud/ history/ vaultfile/ storage/    COM-02 a COM-12
│       ├── test/                 Pruebas en el PC
│       └── androidTest/          Pruebas en el teléfono
└── WhiteLightPassWeb/
    ├── src/app/
    │   ├── core/                 Encabezado, pie, avisos generales y control de rutas: COM-01
    │   ├── features/             Pantallas (COM-01) y lógica, por tema
    │   │   ├── vault/            cloud, history, vault-file, storage: COM-09 a COM-12
    │   │   ├── passwords/        COM-05
    │   │   ├── access/           COM-03
    │   │   ├── credentials/      credentials, delivery: COM-04 y COM-06
    │   │   ├── sync/             COM-08
    │   │   └── device/           COM-02
    │   └── shared/               Piezas visuales comunes (COM-01), tipo de resultado, errores y sus mensajes
    └── e2e/                      Pruebas en los navegadores
```

El código actual de las tres carpetas es la plantilla inicial de cada herramienta. En la web se quitan los archivos de ejecución en servidor, que no se usan. En Windows, el proyecto actual pasa a ser `App`.

## 11. Decisiones de arquitectura (ADR)

### ADR-001: Tres aplicaciones independientes, una por plataforma

- **Contexto:** la misma bóveda debe funcionar en Windows, Android y el navegador web (RNF-14 a RNF-17). El usuario conoce bien C#/.NET, Kotlin y Angular, quiere aplicaciones nativas y mantiene el sistema solo.
- **Decisión:** cada plataforma tiene su propia aplicación, con su propia lógica: C# y WinUI 3 en Windows, Kotlin en Android, y Angular con TypeScript en el navegador web. No comparten código. Comparten el formato de la bóveda y un mismo juego de casos de prueba, que las tres deben resolver con idéntico resultado.
- **Alternativas descartadas:**
  - *Núcleo común en Kotlin, con Compose en Windows y Android:* escribe una sola vez el cifrado, el formato, la unión y la sincronización, pero deja WinUI 3, exige código adicional para integrarse con Windows y su librería de cifrado candidata se declara experimental.
  - *Una sola aplicación Angular empaquetada para todas las plataformas:* no es nativa, como pidió el usuario.
- **Consecuencias:** cada aplicación se integra bien con su plataforma y usa tecnologías que el usuario ya domina. A cambio, el cifrado, el formato, la unión de cambios y la sincronización se escriben y se corrigen tres veces, y una diferencia entre ellas podría impedir abrir la bóveda o unir mal los cambios. Los casos de prueba compartidos son obligatorios para detectarla.

### ADR-002: Un archivo nuevo en la nube personal por cada guardado

- **Contexto:** INT-41 pide guardar la copia solo si nadie la cambió desde que se leyó, para no perder cambios en silencio (REG-04). La documentación de Google Drive no describe ninguna forma de poner esa condición al reemplazar un archivo.
- **Decisión:**
  - Cada guardado sube un archivo nuevo con la bóveda cifrada completa. Ningún archivo se reemplaza.
  - Después de subirlo, el dispositivo vuelve a listar los archivos. Si aparece uno que no había leído, es ERR-NUBE-CAMBIO: lo lee, lo une y guarda otra vez.
  - Un dispositivo solo borra los archivos cuyo contenido ya está en el que acaba de subir.
  - Si dos dispositivos cambian la protección por separado, queda la del archivo que Google Drive registró primero (RF-62).
  - Para el resto del sistema sigue habiendo una sola copia en la nube personal: el conjunto de esos archivos. Lo normal es que haya uno.
  - En cada dispositivo, la copia es un archivo cifrado que se carga completo en la memoria al abrir la bóveda. No hay base de datos.
- **Alternativas descartadas:**
  - *Un solo archivo que se reemplaza:* es más simple, pero dos guardados casi simultáneos se pisan. El cambio pisado solo vuelve si su dispositivo sincroniza otra vez, y un cambio de protección posterior podría ganar al primero.
  - *Una base de datos cifrada en cada dispositivo:* el volumen cabe en la memoria (modelo 6.2), y obligaría a mantener dos formatos.
- **Consecuencias:** ningún guardado pisa a otro, y un archivo a medias nunca reemplaza a uno sano. A cambio, hay que listar, unir y limpiar archivos, y por un momento puede haber varios. Falta probar que un archivo recién subido aparece enseguida en la lista de Google Drive. Si tarda, los cambios no se pierden, porque cada sincronización vuelve a comparar todo; se agregaría una espera antes de dar por bueno un cambio de protección.

### ADR-003: Carpeta visible en Google Drive

- **Contexto:** los archivos de ADR-002 pueden vivir en la carpeta oculta que Google Drive reserva a cada aplicación o en una carpeta normal.
- **Decisión:** se usa una carpeta normal, visible para el usuario, con el permiso `drive.file`, que solo alcanza los archivos que el sistema usa.
- **Alternativas descartadas:** *carpeta oculta de la aplicación* (`drive.appdata`): evita que el usuario la toque por error, pero se borra entera al desinstalar la aplicación de la cuenta y no deja descargar una copia desde Drive.
- **Consecuencias:** el usuario puede descargar el archivo cifrado cuando quiera, y el sistema no ve nada más de su Drive. A cambio, puede mover o borrar un archivo por error. Si falta la copia, rigen RF-71 y RF-72. Se acepta, sin haberlo probado, que las tres aplicaciones, registradas en un mismo proyecto de Google, ven los mismos archivos. Se prueba con dos aplicaciones mínimas antes de construir la sincronización; si falla, se corrige este ADR.

### ADR-004: La web se aloja en Cloudflare Workers

- **Contexto:** la aplicación web son archivos fijos que el navegador descarga. El presupuesto es el mínimo posible y no hay servidores propios (RES-01).
- **Decisión:** se publica como archivos estáticos en el plan gratuito de Cloudflare Workers, sin código que se ejecute allí. El alojamiento entrega la página y nunca recibe la bóveda ni otros datos del usuario: el navegador habla directamente con Google (RNF-08). Se configuran encabezados que limitan qué código se ejecuta y con quién se conecta la página.
- **Alternativas descartadas:**
  - *GitHub Pages:* gratuita y sin otra cuenta, pero sus condiciones desaconsejan usarla para transacciones sensibles, como enviar contraseñas, y su documentación no describe cómo configurar los encabezados.
  - *Alojamiento de pago:* no aporta nada que la opción gratuita no cubra.
- **Consecuencias:** costo cero y mejor protección en el navegador. A cambio, hace falta una cuenta más. Quien controle el alojamiento o esa cuenta podría cambiar la página para capturar la frase maestra: la cuenta exige verificación en dos pasos y la web se reserva para emergencias.

### ADR-005: libsodium en las tres aplicaciones

- **Contexto:** las tres aplicaciones deben cifrar y descifrar exactamente igual (RNF-17), y un error de cifrado expone la bóveda.
- **Decisión:** las tres usan libsodium, cada una con su adaptador: NSec en Windows, lazysodium en Android y libsodium-wrappers-sumo en la web. La frase maestra se protege con Argon2id y la bóveda se cifra con XChaCha20-Poly1305, que también detecta cualquier alteración (REG-05).
- **Alternativas descartadas:**
  - *El cifrado propio de cada plataforma:* no ofrece Argon2id ni XChaCha20-Poly1305 en las tres.
  - *Una librería distinta en cada plataforma:* más diferencias posibles entre las tres.
  - *HMAC-SHA256 además del cifrado, como en la idea original:* XChaCha20-Poly1305 ya comprueba la integridad, y ningún requisito pide hacerlo dos veces.
- **Consecuencias:** el mismo cifrado, conocido y mantenido, en las tres. A cambio, se depende de tres adaptadores de terceros, y Argon2id usa un solo hilo, que es lo que libsodium permite.

### ADR-006: Instalación directa desde GitHub, sin tiendas

- **Contexto:** el sistema es gratuito, de código abierto y para un solo usuario, con el presupuesto mínimo.
- **Decisión:** cada versión se publica en GitHub. La de Windows es una carpeta comprimida que incluye todo lo que necesita. La de Android es un APK firmado con una clave propia, registrado con la cuenta gratuita de distribución limitada de Google.
- **Alternativas descartadas:**
  - *Microsoft Store y Google Play:* agregan trámites y revisiones que ningún requisito pide.
  - *Certificado de firma para Windows:* tiene un costo periódico.
- **Consecuencias:** costo cero. A cambio, Windows puede mostrar una advertencia al abrir la aplicación por primera vez, y el usuario instala las versiones nuevas a mano. La clave que firma el APK se debe conservar: sin ella no se puede actualizar la aplicación instalada.

### ADR-007: La copia guarda solo los cambios, en JSON cifrado y con tamaños que se duplican

- **Contexto:** las tres aplicaciones deben leer y escribir la misma copia (RNF-17), unir cambios sin perder ninguno (REG-04), no revelar cuántas credenciales hay (REG-03) y decir algo de una copia sin la frase maestra (INT-31, INT-35, INT-42).
- **Decisión:** el contenido es la lista de cambios, y las credenciales y los grupos se obtienen de ella al abrir. Es el registro de eventos que se une sin conflictos (CRDT) que el usuario prefería. Se escribe en JSON, sin comprimir, se rellena hasta 1, 2, 4, 8 MiB y así, y se cifra. Una cabecera legible y una suma permiten identificar la copia y detectar daños sin abrirla. El detalle está en 7.2.
- **Alternativas descartadas:**
  - *Formato binario, como CBOR:* ocupa menos, pero agrega una librería en cada aplicación y es más difícil de revisar cuando dos no coinciden.
  - *Comprimir antes de cifrar:* reduce lo que se envía, pero agrega un paso que ningún requisito necesita. Se puede reconsiderar si el tamaño molesta.
  - *Guardar también las credenciales ya calculadas:* abriría algo más rápido, pero habría dos versiones de lo mismo que podrían no coincidir.
  - *Escalones fijos de 1 MiB:* envían menos relleno, pero cada escalón deja ver con más precisión cuánto crece la bóveda.
- **Consecuencias:** un formato fácil de probar en las tres plataformas y sin librerías nuevas. A cambio, cada guardado escribe y envía la copia completa: 4 MiB con la bóveda de referencia. La cabecera deja ver a Google si se usa archivo-llave, cuántas veces cambió la protección y qué tan reforzada está. Una versión nueva del formato exige actualizar antes las tres aplicaciones.

### ADR-008: Primero la nube personal y después el dispositivo

- **Contexto:** cuatro interacciones cambian las dos copias (INT-03, INT-33, INT-38, INT-39), y un corte puede ocurrir entre una y otra. No existe una operación que cambie ambas a la vez.
- **Decisión:** se sube primero el archivo nuevo completo. Ese es el momento en que el cambio queda hecho. Después se guarda en el dispositivo y al final se borran los archivos previos. Si se corta antes de terminar la subida, no cambió nada. Si se corta después, el dispositivo quedó atrasado frente a la nube, y eso ya lo resuelve la sincronización:
  - *INT-38 e INT-39:* encuentra una copia sana. Si se había elegido una frase maestra nueva, la pide (INT-36).
  - *INT-03:* encuentra la bóveda nueva y la obtiene (INT-32 o INT-37).
  - *INT-33:* la bóveda del dispositivo sigue intacta y el paso se repite sin duplicar nada.
- **Alternativas descartadas:**
  - *Primero el dispositivo:* un corte dejaría el dispositivo con una protección o una bóveda que la nube no conoce, y la anterior ya se habría perdido.
  - *Anotar la operación y terminarla al reiniciar:* necesita guardar un estado más y qué hacer si no hay conexión, para llegar al mismo resultado.
- **Consecuencias:** no hace falta un mecanismo de recuperación aparte. A cambio, tras un corte en ese instante el usuario puede ver un error aunque el cambio sí llegó a la nube, y tener que entregar la frase nueva que acababa de elegir.

### ADR-009: En la web, el permiso de Google solo vive en la memoria

- **Contexto:** sin servidor propio, el permiso que Google da a una página dura poco y se renueva con una acción del usuario. La web se usa en equipos ajenos.
- **Decisión:** el permiso no se guarda. Cuando está por vencer, se renueva aprovechando una pulsación que el usuario ya hace, como abrir la bóveda o guardar.
- **Alternativas descartadas:**
  - *Un botón para renovar:* más claro, pero agrega una acción manual a la sincronización.
  - *Un servidor que lo renueve:* RES-01 lo impide.
- **Consecuencias:** en un equipo ajeno no queda el permiso guardado. A cambio, puede verse por un instante una ventana de Google. Si el navegador la bloquea, los cambios quedan pendientes hasta la siguiente pulsación.

### ADR-010: Los datos descifrados en la memoria no se cifran otra vez

- **Contexto:** con la bóveda abierta, sus datos están descifrados en la memoria. Windows puede pasar parte de la memoria al disco por su cuenta, sobre todo al hibernar. REG-02 prohíbe guardar secretos descifrados, y RNF-02 lo comprueba sobre los archivos que escribe el sistema.
- **Decisión:** la clave se mantiene en memoria protegida y los datos se sueltan al bloquear. El resto de la memoria queda a cargo del equipo. Se recomienda al usuario tener cifrado el disco de sus PC.
- **Alternativas descartadas:** *mantener las contraseñas y las notas cifradas en la memoria y descifrar solo la que se usa*, como hace KeePass2: reduce lo que podría llegar al disco, pero no lo elimina, porque lo mostrado o copiado pasa por textos normales. Agrega trabajo y riesgo de errores en tres aplicaciones.
- **Consecuencias:** un diseño más simple. A cambio, si el equipo hiberna con la bóveda abierta y su disco no está cifrado, alguien con acceso al disco podría recuperar secretos.

### ADR-011: Android con MVVM, una Activity principal y otra solo para autocompletar

- **Contexto:** el usuario prefiere una sola Activity y MVVM con Compose. La bóveda abierta debe llegar también al autocompletado (RF-25) y a la limpieza de lo copiado (INT-22), que funcionan fuera de la pantalla principal. Al bloquear no debe quedar nada descifrado (REG-02).
- **Decisión:**
  - *Estilo:* MVVM, un solo módulo y sin capa de casos de uso, porque COM-02 a COM-08 ya cumplen esa función.
  - *Autocompletado:* sí necesita una Activity aparte. Android la abre encima de la otra aplicación para que el usuario abra la bóveda y elija la credencial, y espera que le devuelva el dato. Usa los mismos componentes y termina al entregarlo.
  - *Estado:* un ViewModel por pantalla, sin usar el estado que Android guarda y restaura.
  - *Conexión:* a mano, por constructor.
  - *Navegación:* Navigation 3.
- **Alternativas descartadas:**
  - *MVI:* ordena mejor pantallas con muchos eventos a la vez, pero obliga a escribir más en cada una.
  - *Varios módulos:* el compilador vigila las dependencias, pero agrega configuración que una sola persona debe mantener.
  - *Usar MainActivity para autocompletar:* evita una clase, pero mezcla dos recorridos y puede mostrar la aplicación completa encima de la otra.
  - *Hilt:* conecta solo, pero agrega un generador de código y otra versión que mantener para unos 12 componentes. Google admite hacerlo a mano en aplicaciones simples.
  - *Navigation Compose:* es más conocida, pero guarda por su cuenta la lista de pantallas y es menos directo vaciarla.
- **Consecuencias:** poco código de conexión y un bloqueo fácil de comprobar. A cambio, si Android cierra la aplicación, lo que se estaba escribiendo se pierde, y las dependencias entre carpetas las vigilan los estándares y no el compilador.

### ADR-012: Web con core, features y shared

- **Contexto:** el usuario organiza sus aplicaciones de Angular en `core`, para lo que se ve siempre; `shared`, para las piezas visuales comunes; y `features`, para todo lo demás. Los componentes deben llamarse igual que en las otras aplicaciones, y varios los usa más de un tema.
- **Decisión:**
  - *Carpetas:* COM-02 a COM-12 van en `features/`, cada uno en su tema. `core/` solo tiene partes de COM-01. `shared/` tiene partes de COM-01 y lo que comparten todas las features. El detalle está en 5.3.
  - *Resultado y errores:* el tipo de resultado, el catálogo de errores y sus mensajes van en `shared/`, porque es la única carpeta que todas las features pueden usar. Sigue sin reglas del negocio ni componentes COM-02 a COM-12.
  - *Entre features:* una puede usar otra solo en el orden de la tabla de 5.3, que no tiene círculos. Por eso COM-09 está en `vault` y no en `sync`: COM-03 lo necesita, y `access` y `sync` dependerían una de la otra.
  - *Estado:* signals, en cada pantalla.
  - *Conexión:* la inyección de Angular.
  - *Navegación:* Angular Router, con las pantallas de cada tema cargadas al usarlas.
- **Alternativas descartadas:**
  - *Toda la lógica en `core/`:* ninguna feature usaría otra, pero `core/` sería la carpeta más grande y no lo que el usuario espera de ella.
  - *Una carpeta por componente, sin core ni features:* es más parecida a las otras dos aplicaciones, pero no separa las pantallas de la lógica.
  - *Una librería de estado, como NgRx:* agrega piezas para un estado pequeño que signals ya cubre.
- **Consecuencias:** cada tema reúne sus pantallas y su lógica, como el usuario acostumbra. A cambio, unas features dependen de otras, y los estándares deben vigilar que se respete el orden.

### ADR-013: Windows con MVVM y dos proyectos, App y Core

- **Contexto:** el usuario pide MVVM y el nivel de arquitectura limpia que convenga, sin proyectos que no aporten. Un proyecto WinUI es difícil de probar por separado.
- **Decisión:**
  - *Nivel:* se toma de la arquitectura limpia lo que aporta aquí: la lógica no conoce las pantallas, y Google Drive y el disco se pueden reemplazar. Son `App`, `Core` y el proyecto de pruebas.
  - *ViewModel:* en `Core`, sin usar nada de WinUI, para poder probarlos.
  - *Conexión:* a mano, por constructor, en `App`.
  - *Navegación:* el `Frame` de WinUI, sin conservar pantallas en la memoria.
- **Alternativas descartadas:**
  - *Un solo proyecto:* es lo más simple, pero las pruebas cargarían WinUI y nada impediría mezclar pantallas y lógica.
  - *Cuatro proyectos (dominio, aplicación, infraestructura y presentación):* el compilador impediría que el historial use el disco o la red. A cambio, cada cambio pasa por más proyectos, y serían los mismos 12 componentes repartidos de otra forma.
  - *Microsoft.Extensions.DependencyInjection:* es conocida, pero agrega una librería y sus errores de conexión aparecen al ejecutar; a mano, al compilar.
- **Consecuencias:** el compilador impide que la lógica dependa de las pantallas, y casi todo se prueba sin abrir una ventana. A cambio, dentro de `Core` son los estándares los que vigilan que COM-10 no use disco ni red.

### ADR-014: Google Drive, el disco, el portapapeles y el reloj detrás de una interfaz

- **Contexto:** hay que probar cortes, guardados simultáneos y plazos (RNF-05, RNF-06, RNF-10, RNF-13) sin depender de Google Drive, del disco ni de esperar minutos.
- **Decisión:** en las tres aplicaciones:
  - *COM-09:* la interfaz cubre solo lo que habla con Google: pedir el permiso, y listar, descargar, subir y borrar archivos. Las reglas de 7.3 quedan fuera de ella, y así se prueban las verdaderas contra un Google Drive simulado.
  - *COM-12:* queda completo detrás de una interfaz, con una versión en la memoria para las pruebas de los demás componentes.
  - *Portapapeles y reloj:* también, porque RNF-05 y RNF-06 se comprueban con un reloj simulado. Cada plataforma ya ofrece un reloj reemplazable o una forma simple de hacerlo.
  - *Los demás componentes* se usan directamente, sin interfaz.
- **Alternativas descartadas:**
  - *Todo COM-09 detrás de una interfaz:* es más simple, pero las pruebas de sincronización no usarían las reglas que deciden qué archivo vale, que son lo más delicado.
  - *Una interfaz para cada componente:* agrega archivos sin una segunda versión que los justifique.
  - *Sin interfaces, con Google Drive y disco reales:* pruebas lentas, que fallan por causas ajenas y no pueden provocar un corte en un momento exacto.
- **Consecuencias:** los casos difíciles se prueban rápido y siempre igual. A cambio, la versión simulada puede no comportarse como la real: por eso siguen las pruebas con disco real (RNF-10) y con Google Drive real (RNF-13).

## Dudas abiertas

Sin dudas abiertas
