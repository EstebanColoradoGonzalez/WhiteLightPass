---
estado: aprobado
actualizado: 2027-01-02
aprobado: 2027-01-02
pasos-completados: []
---

# Estándares de código: WhiteLightPass

> Reglas obligatorias para escribir y revisar el código. Parten del [blueprint de arquitectura](./architecture-blueprint.md). El plan de cada historia cita las que aplican, y la revisión comprueba que se cumplan.

## 1. Herramientas y comandos

Las tres aplicaciones ya tienen estos archivos, y sus comandos y scripts funcionan. Solo faltan los parámetros de `recorrer.ps1` (1.2), que crea una tarea nueva de US-001.

### 1.1. Herramientas

| Uso | Herramienta | Archivo de configuración | Ajustes acordados |
|-----|-------------|--------------------------|-------------------|
| Windows: formato | `dotnet format`, incluido en .NET | `WhiteLightPassDesktop/.editorconfig` | Convenciones de Microsoft: métodos y propiedades con mayúscula inicial, campos privados con `_` y sin `this.`. En `Tests` se admiten guiones bajos en los nombres (EST-34). |
| Windows: lint | Analizadores incluidos en .NET | `WhiteLightPassDesktop/Directory.Build.props` y el `.editorconfig` anterior | `AnalysisLevel` en `10.0-recommended`: las reglas recomendadas de .NET 10, fijas, para que otro SDK no agregue reglas que rompan el build. El estilo y los nombres también se revisan al compilar. Toda advertencia detiene el build. |
| Android: formato | ktlint 2.0.0, con el complemento ktlint-gradle 15.0.1 | `WhiteLightPassMobile/.editorconfig` | Estilo `ktlint_official`, con líneas de hasta 120 caracteres. Las funciones `@Composable` pueden empezar por mayúscula. Los nombres de las pruebas pueden llevar guiones bajos y pasar del límite de línea (EST-34). |
| Android: lint | Android Lint, incluido en Android | `WhiteLightPassMobile/app/build.gradle.kts` | Toda advertencia cuenta como error, salvo los avisos de versiones nuevas: las versiones se cambian a propósito (blueprint 8). |
| Web: formato | Prettier 3.10.3 | `WhiteLightPassWeb/.prettierrc` | Líneas de hasta 100 caracteres y comillas simples, como en el proyecto actual. |
| Web: lint | ESLint 10.17.0, con angular-eslint 22.9.0 y typescript-eslint 8.79.0 | `WhiteLightPassWeb/eslint.config.js` | Reglas recomendadas de Angular y TypeScript. No se permite `any` ni escribir en la consola. Las importaciones entre carpetas se limitan según EST-16 y EST-43, y se prohíbe lo que indican EST-17, EST-18, EST-31 y EST-44. Toda advertencia cuenta como error. |

El archivo `global.json`, en la raíz, fija la versión de .NET y activa la forma nueva de ejecutar pruebas (Microsoft.Testing.Platform).

### 1.2. Comandos

Se ejecutan en PowerShell desde la raíz del proyecto. Todos terminan solos, salvo los de ejecutar en Windows y en la web, y devuelven un código de error si algo falla.

**Windows**

| Acción | Comando |
|--------|---------|
| Instalar dependencias | `dotnet restore WhiteLightPassDesktop/WhiteLightPassDesktop.slnx` |
| Ejecutar | `dotnet run --project WhiteLightPassDesktop/App -p:Platform=x64` |
| Formatear | `dotnet format WhiteLightPassDesktop/WhiteLightPassDesktop.slnx` |
| Lint | `dotnet format WhiteLightPassDesktop/WhiteLightPassDesktop.slnx --verify-no-changes`. Los analizadores se ejecutan en el build. |
| Pruebas de un archivo | `dotnet test --project WhiteLightPassDesktop/Tests --filter-class "*.NombreTests"` |
| Todas las pruebas | `dotnet test --project WhiteLightPassDesktop/Tests` |
| Build | `dotnet build WhiteLightPassDesktop/WhiteLightPassDesktop.slnx -p:Platform=x64` |
| Verificar todo | `pwsh scripts/windows/verificar.ps1` |
| Recorrer la aplicación | `pwsh scripts/windows/recorrer.ps1`, con los parámetros de "Formas de recorrer" y sin usar el teclado ni el ratón mientras corre |

**Android**

| Acción | Comando |
|--------|---------|
| Instalar dependencias | No aplica: Gradle las descarga en el primer comando. |
| Ejecutar | `WhiteLightPassMobile/gradlew -p WhiteLightPassMobile installDebug`, con el teléfono o un emulador conectado. Después se abre en él. |
| Formatear | `WhiteLightPassMobile/gradlew -p WhiteLightPassMobile ktlintFormat` |
| Lint | `WhiteLightPassMobile/gradlew -p WhiteLightPassMobile ktlintCheck lintDebug` |
| Pruebas de un archivo | `WhiteLightPassMobile/gradlew -p WhiteLightPassMobile :app:testDebugUnitTest --tests "*.NombreTest"` |
| Todas las pruebas | `WhiteLightPassMobile/gradlew -p WhiteLightPassMobile testDebugUnitTest` |
| Pruebas en el teléfono | `WhiteLightPassMobile/gradlew -p WhiteLightPassMobile connectedDebugAndroidTest` |
| Build | `WhiteLightPassMobile/gradlew -p WhiteLightPassMobile assembleDebug` |
| Verificar todo | `pwsh scripts/android/verificar.ps1` |
| Recorrer la aplicación | `pwsh scripts/android/recorrer.ps1`, con los parámetros de "Formas de recorrer". Usa solo un emulador, nunca el teléfono |

**Web**

| Acción | Comando | Qué ejecuta |
|--------|---------|-------------|
| Instalar dependencias | `npm --prefix WhiteLightPassWeb ci` | Las versiones exactas de `package-lock.json` |
| Ejecutar | `npm --prefix WhiteLightPassWeb start` | `ng serve` |
| Formatear | `npm --prefix WhiteLightPassWeb run format` | `prettier --write .` |
| Lint | `npm --prefix WhiteLightPassWeb run lint` | `prettier --check . && ng lint --max-warnings 0` |
| Pruebas de un archivo | `npm --prefix WhiteLightPassWeb run test:file src/app/ruta/nombre.spec.ts` | `ng test --no-watch --include` |
| Todas las pruebas | `npm --prefix WhiteLightPassWeb test` | `ng test --no-watch` |
| Pruebas en los navegadores | `npm --prefix WhiteLightPassWeb run e2e` | `playwright test --reporter=list` |
| Build | `npm --prefix WhiteLightPassWeb run build` | `ng build` |
| Verificar todo | `pwsh scripts/web/verificar.ps1` | Formato, lint, pruebas y build |
| Recorrer la aplicación | `pwsh scripts/web/recorrer.ps1`, con los parámetros de "Formas de recorrer" y sin usar el teclado ni el ratón mientras corre | Las pruebas de `e2e/` y los casos que necesitan un navegador real |

**Scripts de las tres aplicaciones**

- **"Verificar todo"** ejecuta formato, lint, todas las pruebas y el build. **"Recorrer la aplicación"** la usa como lo haría una persona.
- Necesitan PowerShell 7.4 o posterior.
- Muestran una línea por comprobación, el detalle de lo que falla y un resumen. El registro completo queda en `scripts/registros/`, que Git ignora.
- Devuelven 0 solo si todo pasó. Lo que no se pudo probar cuenta como fallo.
- Tienen límite de tiempo y usan solo datos de prueba, nunca la bóveda real.

`scripts/comprobar.ps1` ejecuta los de varias aplicaciones, uno después de otro, y muestra una línea por script y lo que falle:

| Qué comprueba | Comando |
|---------------|---------|
| "Verificar todo" en las tres | `pwsh scripts/comprobar.ps1` |
| "Verificar todo" en una o varias | `pwsh scripts/comprobar.ps1 web`, o `"windows,web"` |
| Lo mismo y, en cada una que quede en verde, el recorrido completo | `pwsh scripts/comprobar.ps1 "windows,web" -Recorrer`, o sin nombres para las tres |

**Formas de recorrer**

Los parámetros son iguales en las tres aplicaciones. **Todavía no existen:** los crea una tarea nueva de US-001. Hasta entonces, `recorrer.ps1` solo hace el recorrido completo.

| Forma | Parámetro | Qué recorre |
|-------|-----------|-------------|
| Completo | Ninguno | Todos los casos. En Android, también las pruebas del emulador; en la web, todos los navegadores. |
| Casos elegidos | `-Casos "US-001 QA-05,US-001 QA-07"` | Solo esos casos, completos. Si necesitan una bóveda, el script la crea antes. Un caso que no existe cuenta como fallo. |
| Rápido | `-Rapido` | Crear la bóveda y abrirla: US-001 QA-01 y QA-07. En Android, sin las pruebas del emulador; en la web, solo en Chromium. |
| Emulador encendido, solo en Android | `-DejarEncendido`, solo o con cualquiera de los anteriores | No apaga el emulador al terminar, y la siguiente ejecución lo usa. La primera que no lleve este parámetro lo apaga al final. |

`-Casos` y `-Rapido` no se usan juntos.

**Cuándo se usa cada uno**

| Momento | Qué se ejecuta |
|---------|----------------|
| Al terminar una tarea | Solo las pruebas de lo que cambió, con "Pruebas de un archivo". Si la tarea cambia una pantalla, el almacén o el arranque, también el recorrido rápido de esa aplicación. |
| Al terminar un grupo de tareas del plan | "Verificar todo" en las aplicaciones que cambiaron y el recorrido de los casos tocados |
| Al cerrar la historia | "Verificar todo" y el recorrido completo en cada aplicación que tocó (EST-40) |

- Nunca se ejecutan dos trabajos pesados a la vez en el mismo equipo: ni dos scripts, ni un script y un build.
- Al recorrido solo va lo que no se puede probar sin la aplicación real. Lo demás se prueba sin ella.

**Tiempo máximo**

| Script | Windows | Android | Web |
|--------|---------|---------|-----|
| Verificar todo | 2 min (hoy, 44 s) | 2 min (hoy, 35 s) | 2 min (hoy, 23 s) |
| Recorrido rápido | 1 min | 1 min, con el emulador ya encendido | 1 min |
| Recorrido completo | 2 min (hoy, 44 s) | 6 min (hoy, 276 s) | 4 min (hoy, 128 s) |

"Hoy" es lo medido el 2027-01-02. Si un script pasa de su tiempo, se revisa qué lo alarga antes de agregarle casos.

**Cómo prueba el usuario**

- **El usuario ejecuta con:** Visual Studio 2026 en Windows, Android Studio en Android y el navegador en la web. Los pasos que se le pidan se escriben para esas herramientas.
- **Cuándo prueba:** al terminar todas las historias, no en cada una. Única excepción: una comprobación a mano que pueda cambiar el diseño, como QA-11 de US-001, se hace antes de cerrar su historia. Lo que un script no puede comprobar queda anotado, con sus pasos, en el plan de su historia.

## 2. Nombres

| ID | Regla | Cómo se comprueba |
|----|-------|-------------------|
| EST-01 | El código, los comentarios y los mensajes de commit se escriben en inglés. Los textos que ve el usuario, en español. | Revisión |
| EST-02 | Los conceptos del dominio usan el nombre en inglés de la tabla de abajo, igual en las tres aplicaciones. Un concepto que falte se agrega primero a la tabla. | Revisión |
| EST-03 | Las clases y las operaciones públicas de COM-02 a COM-12 se llaman igual en las tres aplicaciones. Solo cambia la forma de escribir de cada lenguaje. | Revisión |
| EST-04 | Las pantallas terminan en `Page` en Windows y en `Screen` en Android. Su lógica termina en `ViewModel`, y su estado en Android, en `UiState`. En la web no llevan sufijo, como pide la guía de Angular: `unlock-vault.ts` contiene `UnlockVault`. | Revisión |
| EST-05 | Una constante dice qué significa, no cuánto vale, e incluye la unidad: `MAX_TITLE_LENGTH`, no `FIVE_HUNDRED`. Vive en el archivo que la usa o en el componente dueño de la regla, no en un archivo general de constantes. | Revisión |
| EST-06 | Un sí/no se nombra como algo que se cumple o no: `isLocked`, `hasKeyFile`, `requiresKeyFile`, `canRetry`. | Revisión |
| EST-07 | Los commits siguen la forma `tipo: descripción`, con `feat`, `fix`, `refactor`, `test`, `docs` o `chore`. | Revisión |
| EST-41 | Lo que se guarda en la copia de la bóveda usa exactamente los nombres y valores de "Nombres de la copia", con las mismas mayúsculas. Cada aplicación los declara al leer y escribir; no los deduce del nombre en el código. Cambiar uno exige una versión nueva del formato. | Caso compartido de `vault-file/` |
| EST-42 | Los estados y los campos del Dispositivo usan los nombres de las tablas de abajo, también al guardarlos. | Revisión |

**Nombres del dominio**

| Término | En el código | Término | En el código |
|---------|--------------|---------|--------------|
| Bóveda | `Vault` | Nube personal | `Cloud` |
| Copia de la bóveda | `VaultCopy` | Cambio | `Change` |
| Copia alterada | `TamperedCopy` | Cambios pendientes | `PendingChanges` |
| Copia sana | `HealthyCopy` | Historial de cambios | `History` |
| Copia antigua | `OldCopy` | Valor anterior | `PreviousValue` |
| Credencial | `Credential` | Bloquear | `lock` |
| Usuario, como dato | `username` | Sincronizar | `sync` |
| Contraseña | `Password` | Unir | `merge` |
| Grupo | `Group` | Borrar | `delete` |
| Frase maestra | `MasterPassphrase` | Eliminar para siempre | `erase` |
| Archivo-llave | `KeyFile` | Quitar la bóveda | `removeVault` |
| Secreto | `Secret` | Importar | `import` |
| Débil | `weak` | Protección | `Protection` |
| Dispositivo | `Device` | | |

**Nombres de la copia (EST-41)**

Los bloques siguen el formato del blueprint 7.2.

| Parte | Dato | Nombre |
|-------|------|--------|
| Marca | Que es una bóveda de WhiteLightPass | `signature` |
| Marca | Versión del formato | `formatVersion` |
| Cabecera | Bóveda: `id` | `vaultId` |
| Cabecera | Bóveda: `exigeArchivoLlave` | `requiresKeyFile` |
| Cabecera | Bóveda: `nivelProteccion` | `protectionLevel` |
| Cabecera | Bóveda: `proteccion` | `protectionId` |
| Cabecera | Bóveda: `numeroProteccion` | `protectionNumber` |
| Cabecera | Número de la protección que reemplazó | `replacedProtectionNumber` |
| Cabecera | Datos al azar para calcular la clave | `keySalt` |
| Cabecera | Pasadas de Argon2id | `keyPasses` |
| Cabecera | Comprobador de la clave | `keyCheck` |
| Cabecera | Archivos previos, por su ID en Google Drive | `previousFileIds` |
| Cabecera | Número al azar de cada guardado, necesario para descifrar | `nonce` |
| Contenido | Lista de cambios | `changes` |
| Contenido | Relleno | `padding` |
| Suma | BLAKE2b de todo lo anterior | `checksum` |

| Entidad | Campo del modelo | Nombre en el JSON |
|---------|------------------|-------------------|
| Cambio | `id` | `id` |
| Cambio | `tipo` | `type` |
| Cambio | `credencial` | `credentialId` |
| Cambio | `grupo` | `groupId` |
| Cambio | `momento` | `timestamp` |
| Cambio | `anteriores` | `previousChangeIds` |
| Cambio | `valores` | `values` |
| Cambio | `valoresEliminados` | `erasedValues` |
| Valor | `dato` | `field` |
| Valor | `contenido` | `content` |
| ValorEliminado | `cambio` | `changeId` |
| ValorEliminado | `dato` | `field` |

| Catálogo | Valores |
|----------|---------|
| TipoCambio, `ChangeType` | ALTA `CREATE`, MODIFICACION `UPDATE`, BORRADO `DELETE`, ELIMINACION_CREDENCIAL `ERASE_CREDENTIAL`, ELIMINACION_VALORES `ERASE_VALUES` |
| DatoModificable, `Field` | TITULO `TITLE`, USUARIO `USERNAME`, CONTRASEÑA `PASSWORD`, URL `URL`, NOTAS `NOTES`, GRUPO `GROUP`, NOMBRE `NAME` |

En el JSON se escriben siempre todos los campos. Una referencia vacía es `null`, una lista vacía es `[]` y un `content` sin valor es `""`, también para `GROUP`.

El caso compartido es una copia sana que usa todos los campos y todos los valores de estas tablas, con su contenido esperado al lado. Cada aplicación la lee, la vuelve a escribir y compara los nombres y valores con los esperados.

**Nombres de los estados y del Dispositivo (EST-42)**

| Catálogo | Valores |
|----------|---------|
| EstadoCredencial, `CredentialState` | ACTIVA `ACTIVE`, BORRADA `DELETED`, ELIMINADA `ERASED` |
| EstadoGrupo, `GroupState` | ACTIVO `ACTIVE`, BORRADO `DELETED` |
| EstadoAcceso, `AccessState` | SIN_BOVEDA `NO_VAULT`, BLOQUEADA `LOCKED`, ABIERTA `OPEN`, COPIA_ALTERADA `TAMPERED_COPY`, QUITANDO `REMOVING` |
| EstadoConexion, `ConnectionState` | SIN_CONECTAR `DISCONNECTED`, CONECTADA `CONNECTED`, ESPERA_PROTECCION `AWAITING_PROTECTION`, NUBE_ALTERADA `CLOUD_TAMPERED`, NUBE_SIN_COPIA `CLOUD_COPY_MISSING` |

| Campo de Dispositivo | Nombre | Campo de Dispositivo | Nombre |
|----------------------|--------|----------------------|--------|
| `acceso` | `accessState` | `accesoNube` | `cloudAccess` |
| `conexion` | `connectionState` | `proteccionConfirmada` | `confirmedProtectionId` |
| `minutosBloqueo` | `lockMinutes` | `numeroConfirmado` | `confirmedProtectionNumber` |
| `segundosLimpieza` | `clearSeconds` | `numeroSinAdoptar` | `unadoptedProtectionNumber` |
| `copiadoPorLimpiar` | `hasClipboardToClear` | `pendientes` | `pendingChangeIds` |

## 3. Organización del código

| ID | Regla | Cómo se comprueba |
|----|-------|-------------------|
| EST-08 | Cada archivo tiene un tipo principal y se llama como él. Los tipos pequeños que solo él usa pueden acompañarlo. | Revisión |
| EST-09 | No hay archivos generales como `Utils`, `Helpers` o `Constants`. | Revisión |
| EST-10 | Una función hace una sola cosa y no pasa de 40 líneas, salvo las que solo describen una pantalla. | Revisión |
| EST-11 | Los casos que no siguen se descartan al principio de la función, con una salida temprana, en vez de anidar condiciones. | Revisión |
| EST-12 | Un comentario explica por qué, no qué hace el código. Si aplica una regla de los documentos, cita su ID: `// REG-08: ...`. | Revisión |
| EST-13 | No queda código comentado ni un `TODO` sin el ID de su historia o bug. | Revisión |
| EST-14 | Los mensajes de los códigos ERR están en un solo archivo por aplicación. Los demás textos van en la vista en Windows y en la web, y en `strings.xml` en Android. | Revisión; Android Lint en Android |
| EST-43 | En la web, cada feature se organiza como indica "Features de la web", abajo. Una feature usa de otra solo su lógica, nunca su carpeta `components/`. | Revisión; ESLint, `no-restricted-imports` |

**Features de la web (EST-43)**

```text
features/
├── access/                       Un solo componente COM: su lógica va en shared/
│   ├── access.routes.ts          Rutas de la feature
│   ├── components/               Pantallas y sus partes, una carpeta por cada una
│   │   └── unlock-vault/         unlock-vault.ts, .html, .css y .spec.ts
│   └── shared/
│       ├── model/                Tipos de datos
│       └── service/              Lógica: aquí, COM-03
├── credentials/                  Varios componentes COM: una carpeta por cada uno
│   ├── credentials.routes.ts
│   ├── components/
│   ├── credentials/              COM-04, con model/ y service/
│   └── delivery/                 COM-06, con model/ y service/
└── vault/                        Sin pantallas: no tiene components/ ni rutas
    ├── cloud/                    COM-09, con model/ y service/
    └── history/ vault-file/ storage/
```

- **Por tipo de archivo:** la guía de Angular desaconseja carpetas como `components/` o `service/`. Aquí se usan porque es la organización que el usuario conoce y prefiere.
- **Carpetas por componente:** donde hay varios COM, sus carpetas reemplazan a `shared/`. Así lo fija el blueprint 10, y permite a ESLint comprobar qué componente usa a cuál.
- **Rutas:** un archivo `.routes.ts` reemplaza a los módulos de Angular (`.module.ts`), que ya no hacen falta.
- **Servicios:** los de COM-02 a COM-12 usan `providedIn: 'root'`, para que toda la aplicación comparta una sola bóveda abierta.

## 4. Arquitectura en el código

**Dependencias**

La prueba de arquitectura es una prueba propia, sin librerías, que lee las importaciones y las referencias de cada carpeta y falla si alguna no está permitida.

| ID | Regla | Cómo se comprueba |
|----|-------|-------------------|
| EST-15 | En Windows y Android, cada carpeta de componente usa solo los componentes que indica "Depende de" en el blueprint 5.1. Las pantallas solo usan COM-02 a COM-08. Solo `Composition` los conoce a todos. | Prueba de arquitectura |
| EST-16 | En la web, `core`, `features` y `shared` usan solo lo que permiten las tablas del blueprint 5.3. Dentro de una feature rige también "Depende de" de 5.1. | ESLint, `no-restricted-imports` |
| EST-17 | Solo COM-09 usa la red, solo COM-06 usa el portapapeles y solo COM-12 lee y escribe lo que el sistema guarda. Única excepción: un archivo que elige el usuario, como el de KeePass2 o el archivo-llave, lo lee COM-01 con una sola pieza por aplicación, `SelectedFileReader`. Solo lo lee, no lo copia a otro lugar, y entrega su contenido, nunca su ruta, a COM-03, COM-07 o COM-08. | Prueba de arquitectura, que admite esa pieza por su nombre; ESLint en la web |
| EST-18 | COM-05, COM-10 y COM-11 no usan disco, red ni reloj. Si necesitan la hora, la reciben como parámetro. | Prueba de arquitectura; ESLint en la web |
| EST-19 | En Android, COM-02 a COM-12 no usan Compose ni `screens`. Solo `access`, `delivery`, `cloud` y `storage` usan clases de Android. | Prueba de arquitectura |
| EST-20 | Solo tienen interfaz los archivos y el permiso de Google Drive, el almacén del dispositivo, el portapapeles y el reloj (ADR-014). | Revisión |
| EST-21 | Cada clase recibe lo que necesita por constructor, y en la web con `inject()`. En Windows y Android los componentes se crean solo en `Composition`. | Revisión |
| EST-22 | No se agregan dependencias que no estén en el blueprint o en la sección 1 sin aprobación del usuario. | Revisión |

**Estado**

| ID | Regla | Cómo se comprueba |
|----|-------|-------------------|
| EST-23 | Los datos del dominio y los estados de pantalla no se modifican: se crea una copia con el cambio. No hay variables estáticas que cambien. | Revisión |
| EST-24 | El estado que cambia es privado de su dueño y se ofrece solo para lectura. En Android, cada pantalla tiene un único `UiState`. | Revisión |
| EST-25 | En Android, cada pantalla se divide en dos funciones: una conecta el ViewModel y otra dibuja, con solo datos y acciones como parámetros. No se usan `rememberSaveable` ni `SavedStateHandle` (ADR-011). | Revisión |
| EST-26 | Toda tarea en segundo plano pertenece a un dueño que la cancela. No se usan `GlobalScope` en Kotlin ni `async void` en C#, salvo en los eventos de una vista. | Revisión |

**Errores**

| ID | Regla | Cómo se comprueba |
|----|-------|-------------------|
| EST-27 | Una operación que puede fallar devuelve un resultado: su salida o un error del contrato. No lanza excepciones para los casos previstos. | Revisión |
| EST-28 | Cada código ERR es un valor de un solo catálogo por aplicación, con su código del contrato en un comentario. | Revisión |
| EST-29 | Las excepciones de librerías y del sistema se capturan en el componente que las llama y se convierten en un código ERR. Ninguna se ignora en silencio, y en Kotlin `CancellationException` se vuelve a lanzar. | Revisión |

**Seguridad**

| ID | Regla | Cómo se comprueba |
|----|-------|-------------------|
| EST-30 | No se escribe en registros ni en la consola. Ningún mensaje, excepción ni texto de depuración incluye un secreto: los tipos que contienen uno no lo muestran al convertirse en texto. | Prueba de cada tipo con secretos; ESLint en la web |
| EST-31 | El cifrado y las huellas de la bóveda se hacen solo con libsodium, dentro de COM-11. Hay dos excepciones: en Windows, COM-09 cifra `accesoNube` con la protección de Windows (DPAPI) antes de entregarlo a COM-12; y en COM-07, la librería de KeePass2 descifra el archivo que se importa. | Prueba de arquitectura; ESLint en la web |
| EST-44 | Las contraseñas y los números al azar usan el azar seguro del sistema, nunca `Random` ni `Math.random`. | Prueba de arquitectura; ESLint en la web |
| EST-32 | Todo lo que viene de fuera se valida antes de usarlo: lo que escribe el usuario, los archivos y las respuestas de Google. Ninguna clave del proyecto está en el repositorio. | Revisión |

## 5. Pruebas

| ID | Regla | Cómo se comprueba |
|----|-------|-------------------|
| EST-33 | Se prueban siempre las reglas de COM-02 a COM-12, los errores que puede devolver cada operación y la lógica de cada pantalla. Un bug se corrige después de escribir la prueba que lo reproduce. | Revisión |
| EST-34 | El nombre dice la condición, la acción y el resultado, con la forma de la tabla de abajo. El cuerpo separa `// Given`, `// When` y `// Then`. | Revisión |
| EST-35 | Cada prueba que cubre un caso de prueba de la historia lo cita en un comentario: `// US-003 QA-02`. En las pruebas de navegador de la web (`e2e/`), además, el título empieza por la historia y el caso, para poder elegirla sin confundirla con el mismo caso de otra historia: `'US-001 QA-01 given a new browser, when creating the vault, then the empty list is shown'`. | Revisión |
| EST-36 | Las tres aplicaciones ejecutan todos los casos de `shared-test-cases/` que correspondan a componentes ya construidos. Un cambio en el formato, la unión, la elección de archivos o el tratamiento de textos empieza por agregar su caso ahí. | Prueba que recorre cada carpeta completa |
| EST-37 | Solo se simula lo que tiene interfaz (EST-20), con una versión escrita a mano y compartida por las pruebas. Lo demás se usa de verdad, también al probar una pantalla. | Revisión |
| EST-38 | Las pruebas no dependen de la hora real, de esperas, de la red ni del orden. Las medidas de tiempo y las pruebas con Google Drive real (blueprint 9) se ejecutan aparte. | Revisión |
| EST-39 | Los datos se crean con funciones que traen valores por omisión; cada prueba escribe solo lo que le importa. Nunca se usan credenciales reales. | Revisión |
| EST-40 | Una historia termina con "Verificar todo" y "Recorrer la aplicación" en verde en cada aplicación que tocó. | Comandos de 1.2 |

**Dónde viven y cómo se nombran**

| Aplicación | Lugar | Archivo | Nombre de la prueba |
|------------|-------|---------|---------------------|
| Windows | `Tests/`, con las mismas carpetas de `Core` | `GroupRulesTests.cs` | `Given_a_repeated_name_When_creating_Then_it_is_rejected` |
| Android, en el PC | `test/`, con las mismas carpetas de `main` | `GroupRulesTest.kt` | `` `given a repeated name, when creating, then it is rejected` `` |
| Android, en el teléfono | `androidTest/` | `GroupRulesTest.kt` | `given_a_repeated_name_when_creating_then_it_is_rejected`, porque Android 8 no admite espacios |
| Web | Junto al archivo que prueba; las de navegador, en `e2e/` | `group-rules.spec.ts` | `'given a repeated name, when creating, then it is rejected'` |

## 6. Ejemplos

### EST-27: un error previsto es un resultado

```kotlin
// Correcto
fun createGroup(name: String): Result<Group> {
    if (isNameTaken(name)) return Result.Failure(ErrorCode.DUPLICATE_NAME)
    return Result.Success(addGroup(name))
}

// Incorrecto
fun createGroup(name: String): Group {
    if (isNameTaken(name)) throw IllegalArgumentException("Duplicate name: $name")
    return addGroup(name)
}
```

`Result` es un tipo propio, no el de Kotlin, que solo guarda excepciones.

### EST-30: un tipo con secretos no los muestra

En Kotlin, `data class` escribe todos sus campos al convertirse en texto. En C#, `record` hace lo mismo.

```kotlin
// Correcto
data class Credential(val id: String, val password: String) {
    override fun toString() = "Credential(id=$id)"
}

// Incorrecto: cualquier mensaje con "$credential" muestra la contraseña
data class Credential(val id: String, val password: String)
```

## Dudas abiertas

Sin dudas abiertas
