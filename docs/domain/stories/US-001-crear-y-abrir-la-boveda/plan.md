# Plan: US-001 Crear la bóveda y abrirla con la frase maestra

> Cómo se construye [story.md](./story.md). Se aprueba antes de escribir código.

## 1. Enfoque

Cada aplicación se construye por separado, con las mismas piezas y los mismos nombres. Las une el formato de la copia (1.1) y los casos de `shared-test-cases/vault-file/`, que las tres deben resolver igual.

- **Iniciar:** COM-12 lee los datos del dispositivo y mira si hay una copia. COM-03 decide el acceso y COM-02 lo ofrece a las pantallas: sin copia, la bienvenida; con copia, la apertura.
- **Crear:** la pantalla comprueba que las dos frases coincidan. COM-03 valida que la frase no esté vacía, pide las advertencias que falten, mide las pasadas y calcula la clave. COM-11 arma la copia con un historial vacío de COM-10 y COM-12 la guarda. Solo entonces se ve la lista.
- **Abrir:** COM-03 valida la frase y las advertencias, y pide la copia a COM-12. COM-11 la revisa, calcula la clave, la compara con el comprobador y descifra. El historial queda en COM-10 y se ve la lista.
- **Cerrar:** COM-03 borra la clave y suelta el historial. El acceso vuelve a BLOQUEADA.

**Piezas principales:**

| Pieza | Componente | Responsabilidad | Nueva o existente |
|-------|------------|-----------------|-------------------|
| `VaultFile` | COM-11 | Escribir y leer la copia según 1.1, y decir si está sana. Recibe los datos al azar y las pasadas; no usa reloj. | Nueva |
| `VaultKey` | COM-11 | Calcular la clave y el comprobador, y guardarla en memoria protegida hasta bloquear. | Nueva |
| `History` y `Change` | COM-10 | Tener en la memoria los cambios. En esta historia la lista está vacía, salvo en los casos compartidos. | Nueva |
| `DeviceStorage` | COM-12 | Interfaz para leer y escribir la copia y los datos del dispositivo, completos o nada. Versión real por plataforma y otra en la memoria para pruebas. | Nueva |
| `DeviceData` | COM-12 | Los campos del Dispositivo con los nombres de EST-42, sin `cloudAccess`. | Nueva |
| `Access` | COM-03 | Crear, abrir y bloquear. Único dueño de la bóveda abierta y del acceso. | Nueva |
| `KeyCalibration` | COM-03 | Elegir las pasadas de Argon2id midiendo el tiempo. | Nueva |
| `Clock` | COM-03 | Interfaz del reloj. En Windows es `TimeProvider`, que ya viene en .NET. | Nueva; en Windows, existente |
| `Device` | COM-02 | Responder INT-01. | Nueva |
| `Result`, `ErrorCode` y `ErrorMessages` | Comunes a los COM | Resultado propio, los errores del contrato que usa esta historia y, en un solo archivo, sus mensajes y detalles (1.4). | Nuevas |
| Bienvenida, creación, apertura y lista vacía | COM-01 | Las pantallas de la sección 6 de la historia, con su diálogo de advertencias. | Nuevas |

### 1.1. Formato de la copia, versión 1

T1 lo escribe así en `shared-test-cases/vault-file/FORMAT.md`. No queda nada por decidir al programarlo.

**Convenciones**

- Los enteros no tienen signo y van con el byte mayor primero.
- Un UUID ocupa 16 bytes, en el mismo orden en que se lee su texto. En C#, `Guid.ToByteArray(bigEndian: true)`.
- "ASCII" es el texto sin comillas, sin byte final de cierre y sin su longitud delante.
- `‖` significa "seguido de". `BLAKE2b-256(clave, mensaje)` es BLAKE2b con 32 bytes de salida, sin sal ni personalización. "Sin clave" es la forma normal de la huella.

**Partes del archivo**

| Posición | Bytes | Dato | Valor |
|----------|-------|------|-------|
| 0 | 8 | `signature` | ASCII `WLPVAULT`: `57 4C 50 56 41 55 4C 54` |
| 8 | 2 | `formatVersion` | 1 |
| 10 | 16 | `vaultId` | UUID versión 4 |
| 26 | 1 | `requiresKeyFile` | 0 no, 1 sí. En esta historia, siempre 0 |
| 27 | 4 | `protectionLevel` | Empieza en 1 |
| 31 | 16 | `protectionId` | UUID versión 4 |
| 47 | 4 | `protectionNumber` | Empieza en 1 |
| 51 | 4 | `replacedProtectionNumber` | 0 si no reemplazó ninguna |
| 55 | 16 | `keySalt` | Al azar, nuevo en cada protección |
| 71 | 4 | `keyPasses` | De 3 a 512. El motivo del máximo está en la sección 5 |
| 75 | 32 | `keyCheck` | Ver "Claves" |
| 107 | 24 | `nonce` | Al azar, nuevo en cada guardado |
| 131 | 2 | Cantidad de `previousFileIds` | 0 en esta historia |
| 133 | variable | Cada ID de `previousFileIds` | Longitud en bytes (2) ‖ ID en UTF-8 |
| `H` | `N` − `H` − 48 | Contenido cifrado | Ver "Contenido" |
| `N` − 48 | 16 | Código de autenticación | El que entrega XChaCha20-Poly1305 |
| `N` − 32 | 32 | `checksum` | Ver "Suma" |

- `H` es el tamaño de la marca y la cabecera: 133 más, por cada ID previo, 2 y sus bytes.
- `N` es el tamaño del archivo.

**Claves**

1. **Frase:** cada sustituto Unicode suelto (medio carácter, entre U+D800 y U+DFFF) se cambia por U+FFFD; después se lleva a NFC y se codifica en UTF-8, sin marca inicial. No se quitan espacios. Se fija lo primero porque cada lenguaje trata distinto ese caso.
2. **`rootKey`** = Argon2id versión 1.3, con la frase como contraseña, `keySalt` como sal, `keyPasses` pasadas, 67.108.864 bytes de memoria, un hilo y 32 bytes de salida.
3. **`accessKey`:**
   - Sin archivo-llave: es `rootKey`.
   - Con archivo-llave: `BLAKE2b-256(rootKey, "WhiteLightPass/v1/key-file" ‖ BLAKE2b-256(sin clave, bytes del archivo-llave))`. Queda definido aquí y se construye en US-013.
4. **`encryptionKey`** = `BLAKE2b-256(accessKey, "WhiteLightPass/v1/encryption-key")`.
5. **`keyCheck`** = `BLAKE2b-256(accessKey, "WhiteLightPass/v1/key-check")`.

`keyPasses` se revisa antes del paso 2: si no está entre 3 y 512, la copia está alterada y no se calcula ninguna clave.

Las tres etiquetas van en ASCII. En los pasos 4 y 5 el mensaje es solo la etiqueta. `keyCheck` se compara en tiempo constante. `rootKey` y `accessKey` se borran en cuanto se usan.

**Contenido**

- Es JSON en UTF-8, sin marca inicial ni espacios fuera de los textos, con dos miembros en este orden: `{"changes":[…],"padding":"…"}`.
- Cada cambio lleva siempre todos sus campos, en este orden: `id`, `type`, `credentialId`, `groupId`, `timestamp`, `previousChangeIds`, `values` (cada uno, `field` y `content`) y `erasedValues` (cada uno, `changeId` y `field`). Los UUID van en texto y minúsculas.
- Cada librería puede escapar los caracteres del JSON a su manera: lo que se compara son los datos leídos. Por eso el relleno se calcula después de escribir el JSON.

**Relleno**

1. `B` son los bytes del JSON completo con `"padding":""`.
2. `N` es el menor entre 1.048.576, 2.097.152, 4.194.304 y así, al doble cada vez, que cumple `H + B + 48 ≤ N`.
3. `padding` es el carácter `0` (byte `30`) repetido `N − H − B − 48` veces. Puede ser cero.

Comprobación con una bóveda nueva: `H` = 133, `B` = 27 y `N` = 1.048.576, así que el relleno mide 1.048.368.

**Cifrado**

- XChaCha20-Poly1305 en su forma IETF, la de `crypto_aead_xchacha20poly1305_ietf_encrypt`, con `encryptionKey` y `nonce`.
- **Datos autenticados sin cifrar:** los bytes de 0 a `H` − 1, tal como están en el archivo: marca, cabecera completa, `nonce` y archivos previos.
- El resultado es el contenido cifrado, del mismo largo que el JSON, y justo después sus 16 bytes de autenticación.

**Suma**

`checksum` = `BLAKE2b-256(sin clave, bytes de 0 a N − 33)`. Incluye el código de autenticación. En toda versión futura seguirá siendo los últimos 32 bytes y cubriendo todo lo anterior, para distinguir un archivo dañado de uno más nuevo.

**Orden de lectura.** La primera condición que se cumple decide:

| # | Condición | Resultado |
|---|-----------|-----------|
| 1 | `N` no es 1 MiB ni uno de sus dobles, `signature` no coincide o `checksum` no coincide | Alterada |
| 2 | `formatVersion` es mayor que 1 | Versión más nueva |
| 3 | `formatVersion` es 0, o la cabecera tiene un valor fuera de la tabla, como `keyPasses` mayor que 512, o no cabe en el archivo | Alterada |
| 4 | `requiresKeyFile` es 1, hasta US-013 | Necesita una aplicación más nueva |
| 5 | `keyCheck` no coincide | Frase incorrecta |
| 6 | El cifrado no pasa su comprobación | Alterada |
| 7 | El JSON no tiene exactamente los nombres y valores de EST-41, o el relleno tiene algo distinto de `0` | Alterada |
| 8 | Ninguna de las anteriores | Abierta |

Las filas 1 a 4 se resuelven sin calcular la clave, que empieza a calcularse en la 5.

### 1.2. Cuándo se detecta una copia alterada

La copia **no se revisa al iniciar**, sino cuando el usuario entrega una frase:

| Momento | Qué hace el sistema | ¿Admite la frase? |
|---------|---------------------|-------------------|
| Se inicia por primera vez después de la alteración | El acceso guardado es `LOCKED`. Muestra la apertura normal, porque aún no sabe que está alterada. | Sí |
| El usuario entrega una frase y acepta las advertencias | Si falla la fila 1 o 3 de 1.1, responde ERR-COPIA-ALTERADA sin calcular la clave: pasa con cualquier frase. Si falla la 6 o la 7, solo se descubre con la frase correcta. | Es la última vez |
| Justo después de descubrirlo | Se guarda `TAMPERED_COPY` y solo después el acceso pasa a ese estado, para que un cierre en ese instante no vuelva a pedir la frase. La apertura muestra el mensaje y quita el campo y el botón "Abrir". | No |
| Se vuelve a iniciar | Lee `TAMPERED_COPY` y muestra el mismo mensaje desde el principio. No ofrece crear otra. | No |

**Comprobado contra la historia:**

- **Alcance de `story.md`:** pide que no se abra ni se modifique, y que la apertura muestre el mensaje, "también al volver a iniciar el sistema". Coincide. Coincide también con el cambio de BLOQUEADA a COPIA_ALTERADA "si al abrirla se descubre" (sección 5).
- **QA-15, paso 1:** el byte cambiado a la mitad está en el contenido cifrado. El campo sigue disponible, la frase A se puede entregar, la suma no coincide y aparece el mensaje.
- **QA-15, paso 2:** aparece el mismo mensaje sin pedir la frase.
- **Copia igual byte por byte:** solo se escribe en los datos del dispositivo, que son otro archivo.
- **CA-06:** los intentos sin límite valen para una copia sana. Una frase incorrecta nunca cambia el acceso.

Si no se pudo guardar `TAMPERED_COPY`, el mensaje se muestra igual y se volverá a descubrir en el siguiente intento. US-014 reemplaza esta pantalla.

Las filas 2 y 4 de 1.1 no son una copia alterada: responden ERR-ESTADO-NO-PERMITE, con el detalle de que hay que actualizar la aplicación, y no cambian el acceso. Lo mismo, con otro detalle, si el equipo no deja leer la copia o no tiene memoria para calcular la clave. Los textos están en 1.4.

### 1.3. Guardado y arranque

- **Lugar:** en Windows y Android, `vault.wlp` y `device.json`, en las carpetas del blueprint 7.1. La versión de desarrollo (Debug) usa otras, para no tocar nunca la bóveda real: en Windows, `%LOCALAPPDATA%\WhiteLightPass Debug\`; en Android, las de una aplicación aparte, terminada en `.debug`. En la web no hace falta: el navegador separa lo que guardan `localhost` y la página publicada. En la web, la base `WhiteLightPass` de IndexedDB, con las claves `vault` y `device`.
- **Escritura en Windows y Android:** se escribe `<nombre>.tmp` completo, se obliga a pasarlo al disco y se renombra encima del anterior. Si falla, se borra el `.tmp`.
- **Escritura en la web:** una transacción con `durability: 'strict'`. Solo se da por guardado cuando termina la transacción.
- **Al crear:** primero `device.json` con `LOCKED` y al final la copia, que es el momento en que la bóveda existe. Si la copia falla, se repone `device.json` y se responde ERR-NO-SE-GUARDO.
- **Al iniciar manda la copia:** si no hay, el acceso es `NO_VAULT`, diga lo que diga `device.json`. Si hay, es `LOCKED`, salvo que `device.json` diga `TAMPERED_COPY`. Si `device.json` falta o no se entiende, se usan los datos iniciales del modelo 6.1. Si el equipo no deja saber si hay una copia, el acceso es `LOCKED`, para no ofrecer crear otra encima. Así un corte entre las dos escrituras no deja un estado a medias.

### 1.4. Textos que ve el usuario

Son exactos, con sus tildes y signos, e iguales en las tres aplicaciones. Los títulos, botones, nombres de campo y motivos junto al campo no llevan punto final. El signo `…` es un solo carácter.

**Dónde se escriben (EST-14):** los marcados "ERR" van en `ErrorMessages`; los demás, en la vista en Windows y en la web, y en `strings.xml` en Android.

**Pantallas**

| Pantalla | Elemento | Texto | Lugar |
|----------|----------|-------|-------|
| Todas | Título de la ventana y de la pestaña, y nombre de la aplicación en Android | `WhiteLightPass` | Vista |
| Bienvenida | Título | `WhiteLightPass` | Vista |
| Bienvenida | Qué es el sistema | `Guarda tus credenciales en una bóveda cifrada que solo tú puedes leer.` | Vista |
| Bienvenida | Botón | `Crear bóveda` | Vista |
| Creación | Título | `Crear la bóveda` | Vista |
| Creación | Primer campo | `Frase maestra` | Vista |
| Creación | Segundo campo | `Repetir la frase maestra` | Vista |
| Creación | Botones | `Crear` y `Volver` | Vista |
| Apertura | Título | `Abrir la bóveda` | Vista |
| Apertura | Campo | `Frase maestra` | Vista |
| Apertura | Botón | `Abrir` | Vista |
| Creación y apertura | Botón para ver lo escrito en `Frase maestra`, según esté oculto o visible. Es un icono: el texto lo leen los lectores de pantalla y, en Windows y en la web, aparece al pasar el puntero. | `Ver la frase maestra` y `Ocultar la frase maestra` | Vista |
| Creación | El mismo botón en el segundo campo | `Ver la repetición` y `Ocultar la repetición` | Vista |
| Lista | Título | `Credenciales` | Vista |
| Lista | Sin credenciales | `Todavía no hay credenciales.` | Vista |

**Advertencias**

| Cuándo | Elemento | Texto | Lugar |
|--------|----------|-------|-------|
| Al crear | Título del diálogo | `Antes de crear la bóveda` | Vista |
| Al abrir, solo en la web | Título del diálogo | `Antes de abrir la bóveda` | Vista |
| Al crear | Sin recuperación (CA-02) | `Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.` | ERR, detalle de ERR-FALTA-CONFIRMAR |
| Al crear y al abrir, solo en la web | Navegador (CA-07) | `En un navegador web no se puede garantizar que el equipo no guarde secretos descifrados.` | ERR, detalle de ERR-FALTA-CONFIRMAR |
| Siempre | Botones | `Aceptar` y `Cancelar` | Vista |

Al crear en la web van las dos en el mismo diálogo, cada una en su párrafo: primero la de recuperación.

**Avisos**

| Cuándo | Texto | Lugar |
|--------|-------|-------|
| Mientras crea | `Creando la bóveda…` | Vista |
| Mientras abre | `Comprobando la frase maestra…` | Vista |
| Otra pestaña en la web (CA-10) | `WhiteLightPass ya está abierto en otra pestaña. Usa esa pestaña, o ciérrala y recarga esta.` | Vista |

Crear y abrir bien no tienen aviso: se ve la lista. En Windows, abrir otra ventana tampoco: pasa al frente la primera.

**Mensajes de error**

| Situación | Texto | Dónde se ve | Lugar |
|-----------|-------|-------------|-------|
| Frase vacía, al crear o abrir | `Falta la frase maestra` | Junto a `Frase maestra` | ERR, detalle de ERR-DATOS-INVALIDOS |
| La repetición es distinta o está vacía | `No coinciden` | Junto a `Repetir la frase maestra` | Vista, porque lo comprueba la pantalla |
| ERR-DATOS-INVALIDOS | `Revisa los datos marcados.` | No se ve: se muestra su detalle junto al campo | ERR |
| ERR-FALTA-CONFIRMAR | `Falta aceptar las advertencias.` | No se ve: se abre el diálogo | ERR |
| ERR-APERTURA-INCORRECTA | `La frase maestra no es correcta. Vuelve a intentarlo.` | Apertura | ERR |
| ERR-COPIA-ALTERADA | `La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado.` | Apertura, sin campo ni botón | ERR |
| ERR-NO-SE-GUARDO | `La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.` | Creación | ERR |
| ERR-YA-HAY-BOVEDA | `Ya hay una bóveda en este dispositivo.` | Creación | ERR |
| ERR-ESTADO-NO-PERMITE | `Esta acción no se puede hacer ahora.` | Creación o apertura, seguido de su detalle si lo hay | ERR |
| Su detalle, filas 2 y 4 de 1.1 | `Esta copia de la bóveda necesita una versión más nueva de WhiteLightPass. Actualízalo para abrirla.` | Apertura | ERR |
| Su detalle, el equipo no deja leer la copia | `El dispositivo no dejó leer la copia de la bóveda. Vuelve a intentarlo.` | Apertura | ERR |
| Su detalle, falta memoria para calcular la clave | `El dispositivo no tiene memoria suficiente. Cierra otras aplicaciones y vuelve a intentarlo.` | Creación o apertura | ERR |

- Si la frase está vacía, solo se muestra `Falta la frase maestra`, aunque la repetición sea distinta.
- El motivo junto a un campo se quita al escribir en él. Los demás errores, al volver a pulsar el botón.
- Solo están los errores que esta historia puede dar. Cada historia agrega los suyos.

## 2. Reutilización

Es la primera historia: el código actual es la plantilla inicial de cada herramienta, sin lógica. Las tres aplicaciones no comparten código (ADR-001).

| Elemento | Decisión | Motivo |
|----------|----------|--------|
| `WhiteLightPassDesktop/App.xaml`, `App.xaml.cs`, `MainWindow.xaml`, `MainWindow.xaml.cs`, `app.manifest`, `Properties/` y el `.csproj` | Se usan; pasan a `WhiteLightPassDesktop/App/` | El blueprint (10) pide que el proyecto actual sea `App`. |
| `WhiteLightPassDesktop/Package.appxmanifest` | Se quita | `App` no se empaqueta. |
| `WhiteLightPassDesktop/WhiteLightPassDesktop.slnx` | Se usa | Se le agregan `Core` y `Tests`. |
| Iconos de la plantilla: `App/Assets/` en Windows, `ic_launcher*` en Android y `public/favicon.ico` en la web | Se reemplazan | Por el logo del usuario (T27). |
| `scripts/logo/convertir.ps1` | Se crea | Ninguna herramienta del proyecto convierte imágenes. |
| Proyecto de `WhiteLightPassMobile/`, con su paquete y Gradle | Se usa | Solo cambian versiones y dependencias. |
| `appcompat`, `material` y `espresso-core` en Android | Se quitan | No están en el blueprint. Las pantallas usan Compose. |
| `WhiteLightPassMobile/app/src/main/res/xml/backup_rules.xml` y `data_extraction_rules.xml` | Se usan | Se completan para excluir todo de las copias de seguridad. |
| Proyecto de `WhiteLightPassWeb/`, con `angular.json` y los `tsconfig` | Se usa | Solo cambian versiones y pruebas. |
| `src/main.server.ts`, `src/server.ts`, `app.config.server.ts`, `app.routes.server.ts`, `@angular/ssr`, `@angular/platform-server`, Express, Karma y Jasmine en la web | Se quitan | No hay ejecución en servidor, y las pruebas usan Vitest. |
| `app.html` de la web y las pruebas de ejemplo de las tres | Se reemplazan | Son la página y las pruebas de demostración. |
| Libsodium: NSec, lazysodium-android y libsodium-wrappers-sumo; en las pruebas de Android en el PC, lazysodium-java | Se usan | ADR-005 y blueprint 3. No se escribe cifrado propio. |
| Todas las piezas de la sección 1 | Se crean | No hay equivalente. |
| `scripts/CaseSelection.ps1` | Se crea una sola vez | Interpreta `-Casos` y `-Rapido` para los tres recorridos (T25). `scripts/CheckReport.ps1` solo informa, y también lo usan los `verificar.ps1`. |
| `InMemoryDeviceStorage` y reloj simulado, uno por aplicación | Se crean una sola vez | Los necesitan las pruebas de acceso y de pantallas (EST-37). |
| `docs_legacy/` | No se usa | Describe otro cifrado y otro formato. |

## 3. Estándares que aplican

| Regla | Aplica a |
|-------|----------|
| EST-01 a EST-06, EST-08 a EST-13 | Todo el código. Los textos en español son los de 1.4 |
| EST-07 | Los commits, si el usuario los pide |
| EST-14, EST-28 | `ErrorCode` y `ErrorMessages`: T3, T10, T15. Los demás textos: T6, T12, T17 |
| EST-15, EST-17, EST-18, EST-19, EST-31, EST-44 | Prueba de arquitectura: T2, T8. ESLint: T14 |
| EST-16, EST-43 | T14 a T17 |
| EST-20, EST-21, EST-37 | `DeviceStorage`, `Clock` y la conexión: T4 a T6, T11, T12, T15 a T17 |
| EST-22 | T2, T8, T14 |
| EST-23, EST-24, EST-26 | T5, T6, T11, T12, T16, T17 |
| EST-25 | T12 |
| EST-27, EST-29 | T3 a T5, T10, T11, T15, T16 |
| EST-30 | Los tipos con la frase, la clave y los cambios: T3, T5, T10, T11, T15, T16 |
| EST-32 | La lectura de la copia y de `device.json`: T3, T4, T10, T11, T15 |
| EST-33 a EST-35, EST-39 | Todas las pruebas. EST-33, la prueba antes de la corrección: T26. EST-35, la historia en los títulos de `e2e/`: T25 |
| EST-36, EST-41 | T1, T3, T10, T15, T19 |
| EST-38 | Las medidas de QA-11 y QA-12 con disco real se ejecutan aparte |
| EST-40 | T7, T13, T18, y los recorridos de T25 |
| EST-42 | `DeviceData`: T4, T11, T15 |

## 4. Tareas

Las rutas de Windows parten de `WhiteLightPassDesktop/`; las de Android, de `WhiteLightPassMobile/`; y las de la web, de `WhiteLightPassWeb/`. En Android, `main/…`, `test/…` y `androidTest/…` son las carpetas de `app/src/` hasta el paquete `com/estebancoloradogonzalez/whitelightpassmobile/`. Salvo lo que la sección 2 dice que existe, los archivos se crean. Cada grupo se puede construir en un hilo aparte; Android y la web necesitan T1 y T3.

### Común: formato

- [x] **T1. Escribir el formato y preparar los casos compartidos**: `shared-test-cases/vault-file/FORMAT.md`, `.gitattributes` en la raíz. Cubre: REG-01, REG-02. Pruebas: se usa en QA-14, QA-15, QA-17 y QA-20.
  - `FORMAT.md` lleva 1.1 completo.
  - Cada caso es una carpeta con `vault.wlp` y `case.json`: frases que abren, frases que no, cabecera y contenido esperados, y alteraciones. Cada alteración dice posición, valor nuevo, si se recalcula la suma y el resultado esperado. Así no se guarda un archivo de 1 MiB por cada una.
  - `.gitattributes` marca `*.wlp` como binario.

### CON-01: Aplicación de Windows

- [x] **T2. Preparar el proyecto**: `App/`, `Core/Core.csproj`, `Tests/Tests.csproj`, `WhiteLightPassDesktop.slnx`, `Directory.Build.props`, `.editorconfig`, `global.json` en la raíz, `.gitignore`, `Tests/Architecture/DependencyTests.cs`. Cubre: RNF-14. Pruebas: los comandos de Windows de los estándares (1.2) terminan bien.
  - Primero se suben las versiones del blueprint (sección 3) y se comprueba que compila y abre una ventana. Después se divide.
  - Solo se agregan las librerías que esta historia usa: Windows App SDK, BuildTools, CommunityToolkit.Mvvm, NSec y xUnit v3.
  - `App` lleva `WindowsPackageType` en `None`. En `.gitignore`, `bin/` y `obj/` se excluyen también en las carpetas nuevas.
- [x] **T3. Construir la bóveda cifrada y el historial**: `Core/Result.cs`, `Core/ErrorCode.cs`, `Core/ErrorMessages.cs`, `Core/History/`, `Core/VaultFile/`, `shared-test-cases/vault-file/all-names/`. Cubre: CA-05, CA-06, REG-01, REG-07. Pruebas: QA-14, QA-15, QA-17, en `Tests/VaultFile/VaultFileTests.cs` y `SharedVaultCasesTests.cs`.
  - Genera `all-names`, el caso de EST-41, con 3 pasadas: todos los campos, todos los tipos de cambio y datos, `protectionLevel` 2, `protectionNumber` 2, `replacedProtectionNumber` 1 y dos ID previos. Se revisa contra 1.1 antes de darlo por bueno.
  - Sus alteraciones cubren un byte en cada dato de 1.1, con y sin la suma recalculada.
  - **Máximo de pasadas:** cuatro alteraciones más cambian `keyPasses` a 2, 513, 2.147.483.647 y 4.294.967.295, con la suma recalculada. Las cuatro dan "Alterada" con la frase correcta. Con 513, calcular la clave daría "Frase incorrecta", así que el resultado demuestra que se rechazó antes. El último valor descubre a quien lea el entero con signo.
  - `VaultFileTests` comprueba que una cabecera con 3 y otra con 512 se leen como válidas, sin calcular la clave. El mínimo y el máximo son constantes de COM-11: `MIN_KEY_PASSES` y `MAX_KEY_PASSES`.
  - `ErrorMessages.cs` lleva los textos "ERR" de 1.4.
- [x] **T4. Construir el almacén**: `Core/Storage/DeviceStorage`, `FileDeviceStorage.cs` y `DeviceData.cs`; `Tests/Storage/`. Cubre: CA-04, CA-09, REG-02. Pruebas: QA-12, QA-19, en `FileDeviceStorageTests.cs` y `CrashDuringSaveTests.cs`. En C#, la interfaz se llama `IDeviceStorage`.
- [x] **T5. Construir el acceso y el estado del dispositivo**: `Core/Access/`, `Core/Device/`, `Tests/Access/`, `Tests/Device/`. Cubre: CA-01 a CA-06, CA-08, CA-09, RES-02. Pruebas: QA-02, QA-04, QA-05, QA-08, QA-09, QA-12, QA-15, QA-16, en `AccessTests.cs`, `KeyCalibrationTests.cs`, `StoredSecretsTests.cs` y `DeviceTests.cs`.
  - `KeyCalibration` nunca pasa de `MAX_KEY_PASSES`. La cuenta que convierte un tiempo medido en pasadas es una función aparte, que se prueba con números y sin calcular claves: un equipo lento da 3 y uno rapidísimo, 512.
  - `AccessTests` entrega la frase correcta a una copia con 513 pasadas y la suma recalculada: responde ERR-COPIA-ALTERADA, el acceso queda en `TAMPERED_COPY` y la copia no cambia.
- [x] **T6. Construir las pantallas y la ventana única**: `Core/Screens/`, `App/Program.cs`, `App/Screens/`, `App/Navigation/`, `App/Composition/`, `Tests/Screens/`. Cubre: CA-01 a CA-06, CA-10. Pruebas: QA-01, QA-02, QA-03, QA-07, QA-08, QA-12, QA-15 en los ViewModel; QA-06 y QA-13, con la ventana real (T21).
  - `Program.cs` reemplaza el arranque generado: registra la instancia con `AppInstance` y, si ya hay otra, le pasa la activación y termina. La primera restaura su ventana y la trae al frente.
  - Cerrar la ventana bloquea y termina el proceso.
  - Los textos son los de 1.4. Las pruebas de los ViewModel comparan los de error letra por letra; los de la vista los compara T21 en QA-01.
- [x] **T7. Comprobar Windows completo**: `Tests/Access/KeyTimingMeasurement.cs`. Cubre: CA-08, RNF-08. Pruebas: QA-11 en este PC y QA-18. Formato, lint, pruebas y build en verde.
- [x] **T21. Comprobar Windows con dos comandos**: `App/Composition/AppIdentity.cs`, `Directory.Build.props` y, en la raíz, `scripts/CheckReport.ps1`, `scripts/windows/verificar.ps1`, `recorrer.ps1` y `AppWindow.ps1`, `.gitignore`; `README.md`. Cubre: CA-01, CA-02, CA-04, CA-05, CA-10, REG-01, REG-02, RNF-08. Pruebas: QA-01, QA-05, QA-06, QA-07, QA-13, QA-15, QA-16 y QA-18 en la ventana real. Agregada el 2027-01-01, a petición del usuario.
  - **Datos separados:** Debug usa la carpeta y la ventana única `WhiteLightPass Debug`. Solo Debug lee `WLP_DEBUG_SUFFIX`, que agrega un sufijo de letras y números; con cualquier otro carácter no inicia. Release no lleva ese código.
  - **`verificar.ps1`:** build, formato, lint y todas las pruebas.
  - **`recorrer.ps1`:** maneja la ventana con UI Automation, que viene con .NET. Usa una carpeta de datos nueva y la borra al final. Se niega a iniciar un programa que no separe sus datos, y al final comprueba que la bóveda real no cambió.
  - **Reglas de todos los scripts, también T22 y T23:** una línea por comprobación y un resumen; el registro completo en `scripts/registros/`, que Git ignora, y pruebas de la pantalla solo si algo falla. Código 0 solo si todo pasó; lo que no se pudo probar cuenta como fallo. Límite de tiempo. Esperan por condición, no con pausas.
  - `AnalysisLevel` queda en `10.0-recommended`: con `latest`, otro SDK agrega reglas y rompe el build.

### CON-02: Aplicación de Android

- [x] **T8. Preparar el proyecto**: `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradle/gradle-daemon-jvm.properties`, `build.gradle.kts`, `app/build.gradle.kts`, `.editorconfig`, `test/…/architecture/DependencyTest.kt`. Cubre: RNF-15. Pruebas: los comandos de Android de los estándares (1.2) terminan bien.
  - Primero se comprueba que compila con las versiones del blueprint, y que ktlint-gradle 15.0.1 funciona con Kotlin 2.5.0. Si no funciona, se detiene: los estándares se corrigen antes.
  - AGP 9 ya incluye Kotlin, así que se quita el complemento `kotlin-android`.
  - **JNA 5.17.0** se pide en formato `aar`: `implementation(variantOf(libs.jna) { artifactType("aar") })`.
  - **`lazysodium-android` 5.2.0** se agrega sin la copia de JNA que trae, porque con las dos la aplicación no se construye: `implementation(libs.lazysodium.android) { exclude(group = "net.java.dev.jna", module = "jna") }`.
  - **`lazysodium-java` 5.2.0** se agrega solo con `testImplementation` y conserva su JNA en formato `jar`: es el que trae la parte para Windows y Linux, que el `aar` no tiene. Por eso la exclusión va solo en `lazysodium-android`, nunca en todo el proyecto.
  - Se da por bueno cuando `assembleDebug` termina bien y una prueba en `test/` calcula Argon2id con libsodium. T10 reemplaza esa prueba por las suyas.
- [x] **T9. Proteger lo que Android guarda por su cuenta**: `app/src/main/AndroidManifest.xml`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`, `res/values/themes.xml`, `androidTest/…/PlatformProtectionTest.kt`. Cubre: REG-02, RNF-08. Pruebas: QA-16, QA-18. Sin copia de seguridad ni traspaso a otro teléfono, y sin el permiso `INTERNET`.
- [x] **T10. Construir la bóveda cifrada y el historial**: `main/…/Result.kt`, `ErrorCode.kt`, `ErrorMessages.kt`, `history/`, `vaultfile/`. Cubre: CA-05, CA-06, REG-01, REG-07. Pruebas: QA-14, QA-15, QA-17, en `test/…/vaultfile/VaultFileTest.kt` y `SharedVaultCasesTest.kt`; y `androidTest/…/vaultfile/SharedVaultCasesTest.kt`, que abre los mismos casos con `lazysodium-android`. El máximo de pasadas y `ErrorMessages.kt`, como en T3.
- [x] **T11. Construir el almacén, el acceso y el estado del dispositivo**: `main/…/storage/`, `access/`, `device/`. Cubre: CA-01 a CA-06, CA-08, CA-09, RES-02. Pruebas: QA-02, QA-04, QA-05, QA-08, QA-09, QA-12, QA-15, QA-16, QA-19, en `test/…/storage/`, `access/` y `device/`, con los mismos nombres que en Windows. El almacén recibe su carpeta por constructor, para probarlo en el PC. El máximo de pasadas, como en T5.
- [x] **T12. Construir las pantallas**: `main/…/MainActivity.kt`, `composition/`, `screens/`, `app/src/main/res/values/strings.xml`, `test/…/screens/`, `androidTest/…/AppFlowTest.kt`. Cubre: CA-01 a CA-06. Pruebas: QA-01, QA-02, QA-03, QA-05, QA-06, QA-07, QA-08, QA-12, QA-15.
  - La lista de pantallas es propia y no se guarda. Girar el teléfono no bloquea.
  - Se bloquea cuando la Activity termina y también cuando empieza una nueva sin estado anterior: quitarla de recientes puede dejar vivo el proceso, con la bóveda en la memoria.
  - El botón de atrás en la primera pantalla y en la lista deja la aplicación en segundo plano. En Android 8 la cerraría, y CA-04 no lo cuenta como cerrar.
  - Pantallas sin capturas; campos que piden al teclado no aprender.
  - Los textos son los de 1.4. `AppFlowTest` los compara letra por letra, escritos en la prueba y no leídos de `strings.xml`.
- [x] **T22. Comprobar Android con dos comandos**: `app/build.gradle.kts` y, en la raíz, `scripts/android/verificar.ps1`, `recorrer.ps1` y `Emulator.ps1`. Cubre: CA-01, CA-04, CA-05, CA-09, RNF-10. Pruebas: QA-01, QA-05 (memoria), QA-06, QA-07, QA-12 y QA-19 en el emulador. Va antes de T13. Sigue las reglas de T21 y usa `scripts/CheckReport.ps1`.
  - **Datos separados:** Debug lleva `applicationIdSuffix = ".debug"`, así que se instala junto a la real. Los scripts solo manejan esa y solo un emulador, con `adb -s emulator-…`: si el único dispositivo es un teléfono, se detienen.
  - **`verificar.ps1`:** ktlint, Android Lint, pruebas en el PC y los dos APK. Fija `JAVA_HOME` en el JDK 21 solo para ese proceso.
  - **`recorrer.ps1`:** enciende el emulador de Android 8 con un puerto fijo y sin guardar cambios (`-read-only -no-snapshot`), comprueba antes que haya memoria libre, instala, ejecuta `connectedDebugAndroidTest` y recorre los casos. Apaga solo lo que encendió.
  - **Casos:** QA-05, `am kill` con la aplicación en segundo plano; QA-06, pantalla de inicio, otra aplicación y apagar y encender la pantalla; QA-07, sin wifi ni datos (`svc`); QA-12, llenar el almacenamiento con un archivo propio y borrarlo; QA-19, `am force-stop` en 10 momentos del guardado y uno al ver la lista.
  - Lee la pantalla con `uiautomator dump`. Las capturas salen en negro, porque T12 las bloquea: si algo falla, guarda ese texto y `logcat`.
- [x] **T13. Comprobar Android completo**: `androidTest/…/access/KeyTimingMeasurement.kt`. Cubre: CA-08, RNF-15. Pruebas: `scripts/android/` en verde, que incluye `connectedDebugAndroidTest` en el emulador con Android 8. No espera ninguna comprobación a mano.
  - La medida es la misma de Windows: 10 comprobaciones con la frase A, 10 con la frase B y una con 512 pasadas. Se ejecuta una vez en el emulador para comprobar que funciona; ese tiempo no vale para QA-11, que se mide en el teléfono en T24.
  - Deja escrita en 4.2 la orden exacta para ejecutarla en el teléfono.

### CON-03: Aplicación web

- [x] **T14. Preparar el proyecto**: `package.json`, `package-lock.json`, `angular.json`, los `tsconfig`, `.prettierrc`, `eslint.config.js`, `playwright.config.ts`, `src/index.html`, `src/main.ts`, `src/app/app.config.ts`. Cubre: RNF-16. Pruebas: los comandos de la web de los estándares (1.2) terminan bien, y una importación prohibida hace fallar el lint.
  - Primero se comprueba que compila con las versiones del blueprint.
  - La página queda en español y `main.ts` deja de escribir en la consola.
- [x] **T15. Construir la bóveda cifrada, el historial y el almacén**: `src/app/shared/result/`, `src/app/features/vault/history/`, `vault-file/` y `storage/`. Cubre: CA-05, CA-06, CA-09, REG-01, REG-02, REG-07. Pruebas: QA-12, QA-14, QA-15, QA-17, en `vault-file.spec.ts` y `shared-vault-cases.spec.ts`; QA-12 y QA-19 con IndexedDB real, en `e2e/storage.spec.ts`. El máximo de pasadas y los textos "ERR" de 1.4, como en T3.
- [x] **T16. Construir el acceso y el estado del dispositivo**: `src/app/features/access/shared/`, `src/app/features/device/shared/`. Cubre: CA-01 a CA-09, RES-02. Pruebas: QA-02, QA-04, QA-05, QA-08, QA-09, QA-10, QA-12, QA-15, en `access.spec.ts`, `key-calibration.spec.ts` y `device.spec.ts`. El máximo de pasadas, como en T5.
- [x] **T17. Construir las pantallas y la pestaña única**: `src/app/app.ts`, `app.routes.ts`, `core/`, `shared/`, `features/access/components/`, `features/credentials/components/credential-list/`. Cubre: CA-01 a CA-07, CA-09, CA-10. Pruebas: QA-01 a QA-10, QA-12, QA-13, QA-15, QA-16, QA-18, en los `.spec.ts` de cada pantalla y en `e2e/create-and-unlock.spec.ts`, `e2e/single-tab.spec.ts` y `e2e/stored-data.spec.ts`.
  - La pestaña única usa Web Locks: la primera conserva el bloqueo hasta cerrarse; la que no lo obtiene solo muestra el mensaje y no lee la bóveda.
  - El control de ruta lleva a la apertura, o a la bienvenida, si la bóveda no está abierta.
  - Los textos son los de 1.4, y las pruebas los comparan letra por letra.
- [x] **T23. Comprobar la web con dos comandos**: en la raíz, `scripts/web/verificar.ps1` y `recorrer.ps1`; `e2e/killed-browser.ts`. Cubre: CA-04, CA-05, CA-10, RNF-08, RNF-10, RNF-16. Pruebas: las de `e2e/`, y QA-06 (otra aplicación) y QA-19 (navegador terminado) en navegadores reales. Va antes de T18. Sigue las reglas de T21 y usa `scripts/CheckReport.ps1`.
  - **Datos separados:** cada recorrido usa perfiles de navegador nuevos, en una carpeta propia que borra al final. Nunca abre el perfil del usuario ni la página publicada.
  - **`verificar.ps1`:** Prettier, ESLint, pruebas y build. Usa Node.js 24 solo para ese proceso.
  - **`recorrer.ps1`:** sirve la página, ejecuta `e2e/` en Chromium, Edge y Firefox, y presenta una línea por caso. Las capturas de Playwright se guardan solo si algo falla.
  - **QA-06:** con el navegador visible, pasa otra ventana al frente y vuelve, como en Windows. **QA-19:** termina de golpe los procesos del navegador que inició, 5 veces en cada uno, y vuelve a abrir el mismo perfil.
  - **Chrome anterior:** repite QA-01 y QA-07 con la versión anterior de Chrome for Testing, que se descarga aparte y se indica con `executablePath`.
- [x] **T18. Comprobar la web completa**: `e2e/key-timing.measurement.ts`. Cubre: CA-08, RNF-16. Pruebas: `scripts/web/` en verde y QA-11 en un navegador de este PC, con la medida, que se ejecuta aparte. No espera ninguna comprobación a mano.

### Común: recorridos, copia alterada y logo

Va antes del cierre común. Las rutas de T25 parten de la raíz, salvo `e2e/`, `src/` y `playwright.config.ts`, que son de la web.

- [x] **T25. Recorrer solo lo necesario**: `scripts/CaseSelection.ps1`, `scripts/windows/recorrer.ps1`, `scripts/android/recorrer.ps1` y `Emulator.ps1`, `scripts/web/recorrer.ps1`, `playwright.config.ts`, `e2e/`, `src/app/features/access/components/create-vault/create-vault.spec.ts` y `unlock-vault/unlock-vault.spec.ts`, `.claude/skills/comprobar-aplicaciones/SKILL.md`. Cubre: EST-35 y los estándares (1.2); en la web, CA-02, CA-06 y CA-07 pasan a probarse sin navegador. Pruebas: QA-02, QA-08 y QA-10 de la web en `src/`, y los recorridos de "Se da por hecha".
  - **Parámetros:** `-Casos "US-001 QA-05,US-001 QA-07"` y `-Rapido` (US-001 QA-01 y QA-07) en los tres `recorrer.ps1`; `-DejarEncendido`, solo en Android y combinable con los otros dos. Los interpreta `CaseSelection.ps1`. Sin parámetros, el recorrido sigue completo. `scripts/comprobar.ps1` no cambia.
  - **Reglas comunes:** los casos se llaman `US-001 QA-NN` en los tres scripts y corren en el orden del script. Uno que no existe da `FALLA` y los demás siguen. `-Casos` junto con `-Rapido` termina con código 2, sin compilar nada. Si un caso elegido necesita una bóveda y QA-01 no está entre los elegidos, el script la crea antes; si no puede, da `FALLA`.
  - **Windows:** QA-18 deja de exigir 8 ejecuciones: abre y cierra la bóveda por su cuenta, y exige haber observado al menos la creación y esa apertura, todas sin red. QA-15 repone `vault.wlp` y `device.json` al terminar, para que QA-18 pueda abrirla después.
  - **Android, casos:** con `-Casos` o `-Rapido` no corre `connectedDebugAndroidTest` ni se construye su APK.
  - **Android, emulador:** `-DejarEncendido` anota el proceso y su hora de inicio en `scripts/registros/emulador.json`. La siguiente ejecución usa ese emulador solo si coinciden proceso, hora, puerto y nombre; cualquier otro se rechaza, como antes. La primera sin el parámetro lo apaga y borra la anotación. Se inicia oculto y sin guardar su salida: si no, dejaría abierta la salida del script, y su registro bloquearía la limpieza de la ejecución siguiente. Al reutilizarlo se restablecen la red, el espacio y la pantalla, y no se exigen los 4 GB de memoria libre. Si no logra encender, se apaga aunque lleve el parámetro.
  - **Web, casos que salen:** QA-02, QA-08 y QA-10 no necesitan un navegador real. Primero se agregan dos pruebas: en `create-vault.spec.ts`, cancelar con Escape (evento `cancel` del diálogo) y reiniciar sin bóveda; en `unlock-vault.spec.ts`, volver a advertir después de aceptar y reiniciar. Después se quitan sus tres pruebas de `e2e/` y sus filas de `$Cases`.
  - **Web, títulos:** los otros 15 títulos de `e2e/` empiezan por `US-001 QA-NN`. También cambian `$Cases`, su búsqueda y los filtros de `playwright.config.ts` (QA-01, QA-07 y QA-12). Los comentarios de `src/` no cambian.
  - **Web, selección:** el filtro para Playwright va sin espacios (`US-001.QA-05\b`), porque `Start-Process` partiría el texto. Solo se preparan los navegadores que pidan los casos elegidos; `-Rapido` usa solo Chromium.
  - **Skill:** se corrige con `elipse-crear-skill`. Pruebas de un archivo al terminar una tarea, "Verificar todo" al terminar un grupo, parámetros, tiempos máximos y casos con su historia.
  - **Se da por hecha** cuando en cada aplicación pasan el recorrido completo, `-Rapido` y un `-Casos` sin QA-01, y en Windows también QA-18 solo; un caso inexistente da rojo; en Android, dos ejecuciones seguidas con `-DejarEncendido` usan el mismo emulador y una sin él lo apaga; y `-Rapido` tarda 1 minuto o menos por aplicación, en Android con el emulador ya encendido. Los tiempos se anotan en el cierre.
  - Al terminar, se anota en "Correcciones pendientes" del índice una fila para `definir-estandares`: quitar de los estándares (1 y 1.2) que los parámetros todavía no existen.
- [x] **T26. Guardar la copia alterada antes de mostrarla**: en Windows, `Core/Access/Access.cs`, `Tests/Access/AccessTests.cs` y `Tests/Storage/InMemoryDeviceStorage.cs`; en Android, `main/…/access/Access.kt`, `test/…/access/AccessTest.kt` y `test/…/storage/InMemoryDeviceStorage.kt`. Cubre: alcance, copia alterada hasta US-014. Pruebas: QA-15.
  - **Primero la prueba, que debe fallar (EST-33):** al guardar el estado, el acceso todavía es `LOCKED`; después es `TAMPERED_COPY`. Es la de `access.spec.ts`, "given a tampered copy, when it is shown, then it is already saved". Para eso, cada `InMemoryDeviceStorage` avisa al escribir los datos del dispositivo.
  - **Después la corrección:** `MarkAsTampered` y `markAsTampered` guardan y luego cambian el estado. Si no se puede guardar, el mensaje se muestra igual.
  - Termina con `verificar.ps1` de Windows y Android en verde, y `pwsh scripts/windows/recorrer.ps1 -Casos "US-001 QA-15"`. En Android, QA-15 se prueba sin el recorrido.

- [x] **T27. Poner el logo y el icono**: `scripts/logo/logo.jpeg` y `convertir.ps1`; en Windows, `App/Assets/`, `App/App.csproj`, `App/MainWindow.xaml.cs` y `App/Screens/WelcomePage.xaml`; en Android, `app/src/main/res/` y `main/…/screens/access/WelcomeScreen.kt`; en la web, `public/`, `src/index.html` y la pantalla `welcome`; y los recorridos de Windows y la web. Cubre: lo que pidió el usuario el 2027-01-02; ningún criterio de la historia lo menciona. Pruebas: QA-01. Agregada a petición del usuario.
  - **Original:** `docs/temp/logo.jpeg`, de 2048 × 2048 píxeles, se copia a `scripts/logo/logo.jpeg`, porque Git ignora `docs/temp/`. El de `docs/temp/` no se toca.
  - **Conversión:** `convertir.ps1` genera todos los PNG e ICO con `System.Drawing`, sin instalar nada. Si cambia el logo, se vuelve a ejecutar. Se conserva el fondo rojo.
  - **Recorte para los ICO y la bienvenida:** un cuadrado de 1480 píxeles con centro en (1024, 1018). Con la imagen completa, la llave casi no se vería a 16 píxeles.
  - **Windows:** `Assets/AppIcon.ico`, con 16, 20, 24, 32, 40, 48, 64 y 256 píxeles, va en el programa (`ApplicationIcon`) y en la ventana y la barra de tareas (`AppWindow.SetIcon`), y se copia junto al programa. `Assets/Logo.png`, de 256 píxeles, va en la bienvenida. Se quitan los 7 PNG de la plantilla y sus líneas del `.csproj`: solo sirven para aplicaciones empaquetadas.
  - **Android, icono:** `drawable-nodpi/ic_launcher_foreground.png`, de 432 píxeles, lleva la imagen completa al 85 %, centrada y con los bordes extendidos, para que ningún recorte del teléfono corte la llave. El fondo es el color `#440C0F`. `drawable/ic_launcher_monochrome.xml` es la silueta de la llave en un color, la única pieza redibujada: la usan los iconos temáticos de Android 13, y Lint la pide. `ic_launcher.xml` e `ic_launcher_round.xml` usan las tres piezas.
  - **Android, lo demás:** `drawable-nodpi/logo.png`, de 384 píxeles, va en la bienvenida. Se quitan `drawable/ic_launcher_background.xml`, `drawable/ic_launcher_foreground.xml` y los 10 `.webp` de `mipmap-*dpi`: desde Android 8 siempre se usa el icono adaptable.
  - **Web:** `public/favicon.ico`, con 16, 32 y 48 píxeles, reemplaza al de Angular. `public/logo.png`, de 256 píxeles, va en la bienvenida, servido desde la propia página (QA-18).
  - **En la bienvenida:** va encima del título, mide 96 (píxeles en la web, unidades propias en Windows y Android) y tiene esquinas redondeadas. Es decorativo: los lectores de pantalla lo ignoran y los textos de 1.4 no cambian.
  - **Pruebas:** QA-01 comprueba además, en Windows, que la ventana tiene icono, y en la web, que el logo carga y el icono responde. En Android, el build y Lint, y una captura de la pantalla de inicio del emulador, porque la aplicación no permite capturas propias.
  - **Termina** con `verificar.ps1` y `recorrer.ps1 -Rapido` en verde en las tres, y después de mostrar al usuario los tamaños de 16 y 32 píxeles y esa captura.

### Común: cierre

- [x] **T19. Comprobar las copias cruzadas**: `shared-test-cases/vault-file/created-by-windows/`, `created-by-android/` y `created-by-web/`. Cubre: CA-05, CA-06, RNF-17. Pruebas: QA-17, QA-20. Las copias se crean con las aplicaciones reales y la frase A, y las pruebas de T3, T10 y T15 las recorren sin cambios. Cada `recorrer.ps1` agrega `US-001 QA-20`, con las reglas de T25: pone en la carpeta de desarrollo las copias de las otras dos aplicaciones, entrega la frase B y después la A. En Android, con `adb push` y `run-as`; en la web, escribiendo en IndexedDB desde Playwright.
- [ ] **T20. Ejecutar todo en GitHub Actions**: `.github/workflows/ci.yml`. Cubre: EST-40. Pruebas: los tres trabajos terminan en verde en un envío hecho por el usuario. Con cada envío, lint, pruebas y build de las tres aplicaciones en paralelo, con los comandos de los estándares; Android incluye un emulador con Android 8, y la web, Chromium, Edge y Firefox. No publica nada ni ejecuta QA-11. Cada trabajo tiene un límite de 60 minutos, por si una prueba se queda calculando.
- [ ] **T24. Medir QA-11 en el teléfono y en el otro PC**: sin archivos nuevos; usa las medidas de T7 y T13. Cubre: CA-08. Pruebas: QA-11, con los pasos de 4.2. La hace el usuario y es lo único a mano antes de cerrar la historia. Los tiempos se anotan en el cierre. Si alguna de las 20 comprobaciones baja de 0,5 s, o la de 512 pasadas tarda más de 60 s, la historia no se cierra y se corrige este plan con `planear-historia`.

### 4.1. Prueba automática de cada caso

"Acceso" es `AccessTests`, `AccessTest` o `access.spec.ts`. "Pantallas" son las pruebas de los ViewModel, o las de cada pantalla en la web. "Casos" es la prueba que recorre `shared-test-cases/vault-file/`. "Recorrido" es el `recorrer.ps1` de cada aplicación (T21 a T23). "A mano" remite a 4.2.

| Caso | Windows | Android | Web |
|------|---------|---------|-----|
| QA-01 | Pantallas y recorrido, también el icono de la ventana | Pantallas y `AppFlowTest` | `create-and-unlock.spec.ts`, también el logo y el icono |
| QA-02 | Acceso y pantallas | Acceso, pantallas y `AppFlowTest` | Acceso y pantallas |
| QA-03 | Pantallas, una prueba por fila | Pantallas, una por fila | Pantallas, una por fila |
| QA-04 | Acceso, una prueba por frase | Acceso, una por frase | Acceso, una por frase |
| QA-05 | Acceso, con una instancia nueva sobre el mismo almacén; recorrido | `AppFlowTest`: cierra la Activity y la vuelve a iniciar; recorrido, memoria; a mano, recientes | `create-and-unlock.spec.ts`: cerrar, recargar, atrás y escribir la dirección |
| QA-06 | Recorrido | `AppFlowTest`: pasa a segundo plano y vuelve; recorrido, la pantalla apagada; a mano en el teléfono | `create-and-unlock.spec.ts`: otra pestaña; recorrido, otra aplicación |
| QA-07 | Pantallas: aviso de trabajo y segunda pulsación ignorada; recorrido, que comprueba que no usa la red; a mano, sin conexión | Pantallas; recorrido, sin conexión | `create-and-unlock.spec.ts`, sin conexión |
| QA-08 | Acceso y pantallas, una por frase | Acceso y pantallas, una por frase | Acceso y pantallas, una por frase |
| QA-09 | Acceso | Acceso | Acceso |
| QA-10 | Acceso: la advertencia del navegador no aparece | Acceso: no aparece | Acceso y pantallas: aparece cada vez, también después de aceptarla y de reiniciar |
| QA-11 | `KeyTimingMeasurement`, aparte; en el otro PC, T24 | `KeyTimingMeasurement`, aparte; en el teléfono, T24 | `key-timing.measurement.ts`, aparte |
| QA-12 | Acceso y pantallas con almacén que falla; `FileDeviceStorageTests` con una escritura real que falla; a mano sin espacio | Igual que Windows; recorrido, sin espacio | Acceso y pantallas; `storage.spec.ts` con la cuota reducida, en Chromium |
| QA-13 | Recorrido | No aplica: CA-10 no incluye Android | `single-tab.spec.ts` |
| QA-14 | Casos y acceso, en los dos sentidos | Casos y acceso | Casos y acceso |
| QA-15 | Casos, acceso con almacén real, pantallas y recorrido | Casos, acceso con almacén real y pantallas | Casos, acceso y `stored-data.spec.ts` |
| Propio del plan: `keyPasses` mayor que 512 | Casos y acceso | Casos y acceso | Casos y acceso |
| QA-16 | `StoredSecretsTests`: busca en la carpeta, en UTF-8 y UTF-16; recorrido, tras usar la aplicación | `StoredSecretsTest`, y `PlatformProtectionTest` en toda la carpeta privada | `stored-data.spec.ts`: IndexedDB, almacenamiento local y de sesión, cookies y caché |
| QA-17 | `VaultFileTests` y casos | `VaultFileTest` y casos | `vault-file.spec.ts` y casos |
| QA-18 | `DependencyTests`: ningún componente construido usa la red; recorrido | `PlatformProtectionTest`: la aplicación no tiene el permiso `INTERNET` | `create-and-unlock.spec.ts`: toda petición va a la propia página |
| QA-19 | `CrashDuringSaveTests`: otro proceso guarda y se mata en momentos distintos | `CrashDuringSaveTest`, igual, en el PC; recorrido, en el emulador | `storage.spec.ts`: cierra la página en momentos distintos; recorrido, matar el navegador |
| QA-20 | Casos de T19 y recorrido | Casos de T19, en el PC y en el emulador, y recorrido | Casos de T19 y recorrido |

El caso propio del plan amplía QA-15: aquel cambia un byte del contenido, y este, las pasadas de la cabecera.

`AppFlowTest` se ejecuta en el emulador con Android 8. Las pruebas `e2e/`, en Chrome, Edge y Firefox. Las medidas de QA-11 y la prueba sin espacio de Windows se saltan solas si no está la variable de entorno `WLP_MANUAL_CHECKS`, así que no entran en los comandos normales (EST-38).

### 4.2. Comprobaciones a mano

Solo queda a mano lo que un script no puede comprobar. Como fijan los estándares (1.2), antes de cerrar la historia se hace solo lo que puede cambiar el diseño; lo demás, al final de todas las historias. Ninguna otra tarea las espera.

Los pasos suponen Visual Studio 2026, con `WhiteLightPassDesktop/WhiteLightPassDesktop.slnx` abierto, y Android Studio, con `WhiteLightPassMobile` abierto. "Terminal" es su ventana de terminal: en Visual Studio, Ver > Terminal, y antes del primer comando, `cd` a la raíz del repositorio. Ejecutar con F5 o con Run usa la versión Debug, que nunca toca la bóveda real (1.3).

#### Antes de cerrar la historia: T24

El resultado se anota en el cierre.

| Caso | Por qué a mano | Pasos | Se espera |
|------|----------------|-------|-----------|
| QA-11, en el otro PC | El tiempo depende del equipo | 1. En Terminal: `$env:WLP_MANUAL_CHECKS = '1'`. 2. `dotnet test --project WhiteLightPassDesktop/Tests --filter-class "*.KeyTimingMeasurement" --output Detailed`. | Ninguna de las 20 baja de 0,5 s. La de 512 pasadas termina en 60 s o menos; si no, el máximo se corrige en este plan antes de cerrar la historia |
| QA-11, en el teléfono | El tiempo depende del equipo | 1. Conectar el teléfono por USB, sin otro teléfono ni emulador encendido, y dejar la pantalla encendida. 2. En Terminal, en la raíz del repositorio, con `JAVA_HOME` en el JDK 21: `WhiteLightPassMobile/gradlew -p WhiteLightPassMobile installDebug installDebugAndroidTest`. Instala la versión de desarrollo, que no toca la bóveda real. 3. `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am instrument -w -e WLP_MANUAL_CHECKS 1 -e class com.estebancoloradogonzalez.whitelightpassmobile.access.KeyTimingMeasurement com.estebancoloradogonzalez.whitelightpassmobile.debug.test/androidx.test.runner.AndroidJUnitRunner`. Tarda alrededor de un minuto. | Termina en `OK (1 test)` y muestra los tiempos. Lo demás, igual que en Windows |

#### Al terminar todas las historias

No impiden cerrar esta historia. El resultado se anota aquí cuando se hagan. Si una falla, se registra como bug.

**Windows**

| Caso | Por qué a mano | Pasos | Se espera |
|------|----------------|-------|-----------|
| Todos los de `recorrer.ps1`, en el otro PC | Un script solo comprueba el equipo donde corre | 1. Abrir la solución en ese PC. 2. En Terminal: `pwsh scripts/windows/verificar.ps1`. 3. `pwsh scripts/windows/recorrer.ps1`, sin usar el teclado ni el ratón mientras corre. | Los dos terminan en `EN VERDE` |
| QA-07, sin conexión | Un script que corte la red deja sin conexión a todo el equipo. El recorrido ya comprueba que abrir no usa la red. | 1. Con conexión, ejecutar una vez `recorrer.ps1`, para que todo quede compilado. 2. Activar el modo avión. 3. En Terminal: `pwsh scripts/windows/recorrer.ps1`. 4. Desactivarlo. | `EN VERDE`, y la línea de QA-07 dice "el equipo no tenía internet" |
| QA-12, sin espacio | Necesita un disco lleno de verdad, y crear uno virtual exige ser administrador | 1. Conectar una memoria USB vacía. 2. En Terminal: `$env:WLP_MANUAL_CHECKS = '1'` y `$env:WLP_FULL_DISK_DIR = 'E:\wlp'`, con la letra de la memoria. 3. `dotnet test --project WhiteLightPassDesktop/Tests --filter-class "*.FileDeviceStorageTests"`. La prueba la llena con un archivo propio, intenta guardar, lo borra y repite. Nunca usar el disco del sistema. | Ninguna falla |

**Android, en el teléfono**

Se conecta por USB, se elige en la lista de dispositivos de Android Studio y se pulsa Run.

| Caso | Por qué a mano | Pasos | Se espera |
|------|----------------|-------|-----------|
| QA-05, recientes | La lista de recientes es del fabricante, y el emulador no la tiene | 1. Crear la bóveda con la frase A. 2. Quitar la aplicación de recientes. 3. Entrar enseguida; abrirla y repetir esperando un minuto. 4. Pulsar atrás. | Apertura las dos veces; atrás no lleva a la lista |
| QA-06, pantalla apagada | El ahorro de energía es del fabricante | 1. Abrir la bóveda. 2. Apagar y encender la pantalla. 3. Volver antes de un minuto. | Sigue abierta |
| QA-07, sin conexión | Los scripts no manejan el teléfono, donde está la aplicación real | 1. Activar el modo avión. 2. Entregar la frase A y pulsar "Abrir" varias veces. | Dice que está trabajando, ignora las demás pulsaciones y abre |

**Web**

| Caso | Por qué a mano | Pasos | Se espera |
|------|----------------|-------|-----------|
| QA-01 y QA-07, versión anterior de Edge y Firefox | Edge no se puede tener en dos versiones a la vez, y Playwright no maneja el Firefox que se publica | 1. En un equipo con la versión principal anterior, abrir la página. 2. Hacer los dos casos. | Igual que en la vigente |

### 4.3. Notas de specification.md

| Nota | Tarea |
|------|-------|
| Comprobar primero que compilan con las versiones del blueprint | T2, T8, T14 |
| Archivos de configuración y comandos | T2, T8, T14 |
| ktlint-gradle 15.0.1 con Kotlin 2.5.0 | T8 |
| `App` sin empaquetar | T2 |
| Orden exacto de los bytes en `FORMAT.md` | T1, con 1.1 |
| Todos los datos de EST-41 desde ya, y su caso compartido | T1, T3 |
| GitHub Actions | T20 |

## 5. Riesgos y decisiones

**Decisiones**

- **Cifrado de Android en el PC:** el usuario eligió `lazysodium-java` 5.2.0 solo para pruebas, y ya está en el blueprint (3). `lazysodium-android` 5.2.0 solo trae libsodium para Android, comprobado en el paquete publicado, y EST-37 pide usar el cifrado real. Las dos librerías convivieron en una prueba mínima en este PC: calcularon Argon2id, cifraron, y el APK no incluyó `lazysodium-java`. La alternativa era probar en emulador o teléfono todo lo que cifra, más lento en cada historia.
- **Pasadas de Argon2id:** `KeyCalibration` mide 3 pasadas dos veces, toma la más rápida y calcula las necesarias para 0,8 s, con mínimo de 3. Después calcula la clave definitiva y, si tardó menos de 0,6 s, aumenta y repite, hasta cinco veces o hasta llegar a 512. El margen evita que una comprobación posterior baje de 0,5 s. Vive en COM-03 porque COM-11 no puede usar el reloj (EST-18).
- **Máximo de 512 pasadas:** `keyPasses` se lee antes de saber si la copia es auténtica, así que quien la altere y recalcule la suma elige cuánto trabaja el equipo. Con 2.147.483.647, este PC tardaría más de un año.

  Medido el 2026-12-31 en este PC (Intel i7-1270P), con libsodium y 64 MiB: unos 20 ms por pasada en nativo y unos 39 ms en el navegador, simulado con Node.js.

  | Pregunta | Con 512 pasadas |
  |----------|-----------------|
  | ¿Cuánto espera el usuario en el peor caso? | Unos 10 s en este PC y 20 s en la web. En el teléfono falta medirlo: se hace en T24. |
  | ¿Cuántas usa hoy este PC para tardar 0,8 s? | Unas 41. El máximo es 12 veces más. |
  | ¿Cuándo dejaría de alcanzar para los 0,5 s de RNF-03? | Con un equipo unas 20 veces más rápido que este. |
  | ¿Qué límite llega antes al reforzar (US-035)? | RNF-11: para abrir en 3 s con 512 pasadas, todos los dispositivos del usuario, también el teléfono, tendrían que ser más de 3 veces más rápidos que este PC. |

  Alcanza para reforzar durante años. Con 256 el margen sería la mitad, y con 1.024 la espera, el doble. Subir el máximo exige una versión nueva del formato, porque las aplicaciones anteriores darían por alterada una copia sana. Ahí también se podría subir la memoria, que frena más a quien adivina.

  El máximo limita la espera, pero no descubre toda alteración: si alguien cambia las pasadas por otro valor de 3 a 512 y recalcula la suma, la frase correcta parece incorrecta. El blueprint (7.2) ya lo acepta.
- **Cálculo en la web:** se hace en la página, que queda quieta mientras dura. Antes se pinta el aviso de trabajo y se desactiva el botón. Un proceso aparte del navegador sería más fluido, pero agrega una pieza que las pruebas de pantalla no pueden ejecutar.
- **`Result`, `ErrorCode` y `ErrorMessages` en la web:** van en `shared/`, como indica el blueprint 5.3, porque es la única carpeta que pueden usar todas las features.

**Riesgos**

- **Versión más nueva del formato:** el contrato no tiene ese error, y el índice ya lo anota para antes de US-014. Mientras tanto se responde como indica 1.2.
- **Memoria protegida en la web:** el navegador no la ofrece. Allí la clave solo se borra al bloquear.
- **Quitar de recientes en HyperOS:** puede no avisar a la aplicación. Por eso T12 bloquea también al empezar de nuevo. En el teléfono se prueba al terminar todas las historias (4.2).
- **Lo que se sabrá tarde:** hasta T24 no se sabe si 512 pasadas sirven en el teléfono y en el otro PC; cambiar el máximo obligaría a corregir `FORMAT.md`, los casos compartidos y las tres aplicaciones. Y, salvo la medida de T24, la aplicación no se prueba con Android 16 hasta el final de todas las historias.
- **jsdom y libsodium:** pueden no reconocer como iguales sus tipos de bytes. Si pasa, las pruebas de `vault-file/` se ejecutan en el entorno de Node de Vitest.
- **Recorrido rápido en la web:** puede pasar de 1 minuto, porque antes construye la página. Si pasa, se busca la causa; no se sube el límite.
- **Logo:** se usa PNG y no SVG, porque el original es un JPEG con resplandor y degradados, y habría que redibujarlo. A 16 píxeles se pierden los rayos y el adorno dorado: si la llave no se reconoce, se recorta más cerca solo en los tamaños pequeños.
- **Casos elegidos en Android:** `-Casos` no ejecuta `AppFlowTest`. Lo que solo se prueba ahí se comprueba en el recorrido completo, al cerrar la historia.
- **Emulador en GitHub Actions:** puede fallar por causas ajenas. Un fallo se revisa; no se repite hasta que pase ni se desactiva la prueba.

**Lo que le falta a este PC**

Comprobado el 2026-12-31, y de nuevo el 2027-01-01 tras el cambio de discos. Nada de esto exige cambiar la configuración de todo el equipo.

| Falta | Situación | Cómo resolverlo solo para este proyecto |
|-------|-----------|------------------------------------------|
| JDK 21 para Gradle | Resuelto el 2027-01-01: `JAVA_HOME` apunta al JDK 21. | Nada más que hacer en la terminal. `gradle/gradle-daemon-jvm.properties` fija la versión 21 para construir. En Android Studio, elegir el 21 en "Gradle JDK" de este proyecto. |
| Node.js 24 | Resuelto el 2027-01-01: `nvm` tiene el 24.24.0. Sigue activo el 22.24.0. | No usar `nvm use`, que lo cambiaría para todo el equipo. En la ventana de trabajo: `$env:Path = "$((Get-Item "$env:NVM_HOME\v24.*" \| Select-Object -Last 1).FullName);$env:Path"`. |
| Plataforma 37 de Android | Resuelto el 2027-01-01: están `android-37.0` y las build-tools 36.0.0. | Nada más que hacer. |
| Emulador con Android 8 | Resuelto el 2027-01-01: está `WhiteLightPass_API_26`, con Android 8 y x86_64. | Arranca con `-no-window -no-snapshot -read-only -gpu swiftshader_indirect` y tarda entre 60 y 90 segundos. `recorrer.ps1` lo enciende y lo apaga solo. |

## Dudas abiertas

Sin dudas abiertas

## Cierre

En curso: están construidos el formato común (T1), Windows (T2 a T7 y T21), Android (T8 a T13 y T22) la web (T14 a T18 y T23), los recorridos, la copia alterada y el logo (T25 a T27), y las copias cruzadas (T19). De T20 está escrito `.github/workflows/ci.yml`: falta verlo en verde en un envío del usuario. Falta T24, que hace el usuario.

**Desviaciones del plan, hasta T7:**

- **Formato, para Android y la web:** `FORMAT.md` precisa dos puntos que 1.1 dejaba abiertos. Qué cuenta como valor fuera de la tabla (fila 3): un UUID que no sea versión 4, `protectionLevel` o `protectionNumber` en 0, o un ID previo que no sea UTF-8. Y qué se exige al JSON (fila 7): todos los nombres, sin repetir ni sobrar; el orden no se comprueba al leer.
- **Caso `all-names`:** se generó con un programa aparte en Python, escrito solo desde `FORMAT.md`, y no con la aplicación de Windows. Así comprueba el formato con dos implementaciones. El programa no queda en el repositorio.
- **`AccessState` y `ConnectionState`** están en la raíz de `Core`, con `Result`, y no en `Storage/`: las pantallas los necesitan y EST-15 no les permite usar COM-12.
- **Importaciones dentro del `namespace`**, fijado en `.editorconfig`. Cada carpeta tiene un tipo con su mismo nombre, como `Access/Access.cs`, y fuera del `namespace` C# lo confunde con la carpeta.
- **`App` lleva consigo Windows App SDK** (`WindowsAppSDKSelfContained`), como pide ADR-006, y el programa se llama `WhiteLightPass.exe`.
- **Al crear la bóveda** se vacían los datos de protección y los pendientes que hubiera de otra, como pide el modelo (2.5).

**Comprobado en Windows el 2027-01-01, en este PC** (QA-11, el 2026-12-31)**:**

| Comprobación | Comando | Resultado |
|--------------|---------|-----------|
| Todo lo anterior al recorrido | `pwsh scripts/windows/verificar.ps1` | En verde: build, formato, lint y pruebas |
| Ventana real | `pwsh scripts/windows/recorrer.ps1` | En verde: QA-01, QA-05, QA-06, QA-07 (con internet en el equipo), QA-13, QA-15, QA-16 y QA-18 |
| Pruebas | Incluido en `verificar.ps1` | 166 pasan, 0 fallan, 3 se saltan: dos medidas a mano y el proceso auxiliar de QA-19 |
| Lint | Incluido en `verificar.ps1` | Sin cambios pendientes |
| Build | Incluido en `verificar.ps1` | 0 advertencias y 0 errores |
| QA-11 | `KeyTimingMeasurement` | 33 pasadas; las 20 comprobaciones, entre 0,648 y 0,746 s; con 512 pasadas, 12,6 s |

De las cuatro comprobaciones a mano de Windows (4.2), QA-11 en el otro PC se hace en T24, y las otras tres, al terminar todas las historias.

**Desviaciones del plan, en Android (T8 a T13 y T22):**

- **Compose:** se usa el BOM 2026.09.00 y no el 2026.12.00 del blueprint, que exige compilar contra Android 37.1. Lo eligió el usuario el 2027-01-01. El índice lo anota para corregir el blueprint.
- **`lazysodium-android` no entra en las pruebas del PC:** tiene las mismas clases que `lazysodium-java`, y con las dos no se encuentra el libsodium del PC. La exclusión está en `app/build.gradle.kts`. Por eso `Libsodium`, en `vaultfile/`, recibe la librería por constructor.
- **El contenido de la copia se lee con una pieza propia,** `StrictObjectSerializer`, sobre kotlinx-serialization: el código que genera la librería acepta un nombre repetido, y el formato no lo permite (1.1, fila 7).
- **`WhiteLightPassApplication`** crea los componentes y vive en `composition/`. Las pruebas del emulador pueden reemplazarlos, para simular un proceso nuevo.
- **`scripts/android/Gradle.ps1`** es un archivo más que los de T22. Lo usan los dos scripts: busca el JDK 21, ejecuta Gradle y cuenta las pruebas.
- **Gradle guarda la configuración entre comandos** (`org.gradle.configuration-cache`), para que las tareas corran a la vez.
- **El recorrido usa la frase B** en sus propias bóvedas. La frase A, que lleva tilde, solo la escribe en QA-20.
- **QA-19 en el recorrido:** los 10 cortes se hacen con `kill -9` desde dentro del emulador, entre 0 y 80 ms después del primer archivo. `am force-stop` tarda más en arrancar que todo el guardado; se usa en el de la lista ya vista.
- **QA-12 y QA-07 en el recorrido** usan el usuario `root` del emulador. El de adb llega a su cuota antes de llenar el almacenamiento, y en Android 8 no puede apagar el wifi.
- **El recorrido se detiene también a mitad de camino** si el disco de Windows o el del emulador (`ANDROID_AVD_HOME`) baja de 5 GB: el archivo de memoria de Windows crece mientras corre. También se detiene si su puerto lo usa otro emulador.

**Comprobado en Android el 2027-01-01, en este PC y en el emulador con Android 8:**

| Comprobación | Comando | Resultado |
|--------------|---------|-----------|
| Todo lo anterior al recorrido | `pwsh scripts/android/verificar.ps1` | En verde: los dos APK, ktlint, Android Lint y 98 pruebas en el PC |
| Pruebas en el emulador | Incluido en `recorrer.ps1` | 12 pasan, 0 fallan y 1 se salta: la medida de QA-11 |
| Aplicación real | `pwsh scripts/android/recorrer.ps1` | En verde: QA-01, QA-05 (memoria), QA-06, QA-07 sin red, QA-12 con 0 KB libres y QA-19 |
| QA-19 | Incluido en `recorrer.ps1` | 7 cortes sin bóveda, 3 con ella completa y ninguna alterada |
| Medida de QA-11, solo para saber que funciona | La orden de 4.2, en el emulador | 18 pasadas; las 20 comprobaciones, entre 0,626 y 0,789 s; con 512 pasadas, 37,2 s. No vale para QA-11: falta el teléfono (T24). |

**Desviaciones del plan, en la web (T14 a T18 y T23):**

- **Versiones:** `@angular/build` y `@angular/cli` son 22.3.2, la última publicada de esos dos paquetes; el resto de Angular es 22.3.4. Funcionan juntos.
- **Sin servidor de Angular:** se quitaron los archivos de la plantilla que preparaban la página en un servidor. El límite de tamaño inicial sube a 2 MB, porque libsodium ocupa casi todo.
- **`AccessState` y `ConnectionState`** están en `shared/state/`, por el mismo motivo que en Windows: las pantallas los necesitan y no pueden usar el almacén.
- **`app.config.ts`** es el único archivo que puede unir todas las capas, y así lo permite ESLint. `core/` tiene además el arranque (`startup.ts`) y el cierre de la página (`page/page-closing.ts`).
- **Pantallas cargadas por adelantado,** para que crear y abrir funcionen si se pierde la conexión.
- **jsdom y libsodium:** las pruebas siguen en jsdom, con un archivo de preparación que iguala sus tipos de bytes, en vez de pasar `vault-file/` al entorno de Node.
- **Pestaña única:** el plan no decía cuánto esperar el bloqueo. La página solo avisa de otra pestaña si otra lo tiene de verdad; antes lo decía también si el navegador tardaba en responder. Salió en el recorrido.
- **Copia alterada:** el estado se guarda antes de mostrar el aviso. Al revés, recargar en ese instante volvía a pedir la frase. Salió en el recorrido.
- **`scripts/web/Node24.ps1` y `OtherWindow.ps1`** son dos archivos más que los de T23. El primero busca Node.js 24 sin cambiar la versión activa; el segundo pone otra ventana al frente. `scripts/CheckReport.ps1` admite ahora ejecutar un programa en una carpeta.
- **QA-06 en el recorrido:** en Chromium y Edge se comprueba que la página nota que deja de verse. En Firefox no se puede, porque Playwright le hace creer que siempre está a la vista: allí solo se comprueba que la ventana se tapa, se minimiza y vuelve.
- **QA-16 en el recorrido** es un caso más: busca las frases en todos los archivos del perfil del navegador.
- **QA-19 en el recorrido:** 5 cierres durante el guardado, entre 0 y 100 ms, y uno más con la bóveda ya creada, en cada navegador.
- **"Chromium"** es el que trae Playwright, versión 161, más nuevo que el Chrome publicado, el 159. El anterior es el 158.

**Comprobado en la web el 2027-01-02, en este PC:**

| Comprobación | Comando | Resultado |
|--------------|---------|-----------|
| Todo lo anterior al recorrido | `pwsh scripts/web/verificar.ps1` | En verde: Prettier, ESLint, tipos de `e2e/`, build sin advertencias y 212 pruebas |
| Navegadores | `pwsh scripts/web/recorrer.ps1` | En verde tres veces seguidas: QA-01, 02, 05, 06, 07, 08, 10, 12, 13, 15, 16, 18 y 19, en Chromium, Edge y Firefox; QA-12 solo en Chromium y Edge; QA-01 y QA-07 también en Chrome 158 |
| QA-19 | Incluido en `recorrer.ps1` | 18 navegadores terminados de golpe: 6 con la bóveda completa, 12 sin ella y ninguna alterada. Aparte, 48 cierres con la bóveda ya creada: las 48 siguen ahí |
| QA-11 | En `WhiteLightPassWeb`, con Node.js 24 y `WLP_MANUAL_CHECKS` en 1: `npx playwright test --project=Medida` | 22 pasadas; las 20 comprobaciones, entre 0,892 y 1,283 s; con 512 pasadas, 23,3 s |

**Desviaciones del plan, desde T25:**

- **Pestaña única, corregida durante T25:** la página esperaba 500 ms a que otra pestaña soltara el bloqueo. Con el equipo ocupado, Edge tardó hasta 0,9 s en soltar el de una pestaña ya cerrada, y la nueva decía por error que la aplicación seguía abierta en otra. Ahora espera 3 s (`core/single-tab/single-tab.ts`). Si de verdad hay otra pestaña, el aviso aparece a los 3 s. Con carga, QA-05, QA-13 y QA-19 en Edge pasaron de 8 fallos en 30 a ninguno.

- **Casos inexistentes:** se avisan antes de compilar. Si no queda ninguno por recorrer, el script termina ahí.
- **Emulador reutilizado:** además de la red, el espacio y la pantalla, se quita la aplicación que dejó la ejecución anterior. Sin eso, las pruebas de Gradle no se instalan.
- **Icono de 16, 20 y 24 píxeles:** usa un recorte más cercano, un cuadrado de 1200 píxeles con centro en (1040, 1128), como preveía la sección 5. Con el otro, el cuerpo de la llave casi no se veía.
- **Fondo del icono de Android:** el color va en `values/colors.xml`, un archivo nuevo.

**Comprobado el 2027-01-02, en este PC, tras T25 a T27:**

| Comprobación | Windows | Android | Web |
|--------------|---------|---------|-----|
| `verificar.ps1` | En verde, 37 s | En verde, 69 s | En verde, 38 s |
| `-Rapido` | En verde, 25 a 37 s | En verde, 30 s con el emulador encendido; 80 a 85 s si lo enciende | En verde, 15 s |
| `-Casos` sin QA-01 | QA-05 y QA-15; QA-18 sola | QA-05 | QA-13 |
| Caso inexistente | En rojo | En rojo | En rojo |
| Recorrido completo | En verde, 45 s, antes de T26 y T27 | En verde, 370 s, con T27 | En verde, 122 s, antes de T27 |

- **Emulador:** dos ejecuciones seguidas usaron el mismo proceso, la que no llevaba `-DejarEncendido` lo apagó, y una anotación que no coincide se rechazó.
- **Tiempo de Android:** los 370 s pasan el máximo de 6 minutos (360 s). Ese día había otro emulador ajeno encendido, con 4,6 GB de memoria; otra ejecución, en la que no corrieron las pruebas del emulador, tardó 221 s. Hay que volver a medirlo al cerrar la historia, sin ese emulador.
- **T26:** la prueba nueva falló en las dos aplicaciones antes de la corrección y pasa después.
- **Logo:** sin `SetIcon`, QA-01 falla en Windows. En Android se vio el icono en la lista de aplicaciones del emulador.

**Copias cruzadas y GitHub Actions (T19 y T20), el 2027-01-02:**

- **Copias:** las tres se crearon con la aplicación real de desarrollo y la frase A: 36 pasadas en Windows, 19 en Android (emulador) y 23 en la web (Chromium). Sus `case.json` salen de un programa aparte en Python, escrito desde `FORMAT.md`, que no queda en el repositorio. Cada uno lleva una alteración, un byte a la mitad, porque la prueba de la web exige al menos una.
- **Tilde en Android:** `input text` no conoce la "ó", pero sí la tecla de la tilde (U+0301), que va antes de la "o". Así el recorrido escribe la frase A.
- **Web:** QA-20 está en un archivo nuevo, `e2e/shared-copies.spec.ts`.
- **QA-20:** en verde en Windows, en Android y en Chromium, Edge y Firefox. Con un byte cambiado en las copias, falla en las tres.
- **Pruebas:** `verificar.ps1` en verde en las tres, con las copias nuevas. El recorrido completo, que incluye las pruebas del emulador con esas copias, se ejecuta al cerrar.
- **`ci.yml`:** ejecuta los comandos de los estándares uno por uno y no los scripts, que tienen límites de tiempo pensados para este PC y, en Android, son solo para Windows. Android y la web corren en Ubuntu, donde hay emulador con aceleración; Windows, en Windows Server 2025. Cada acción está fijada a su commit. El emulador usa `ReactiveCircus/android-emulator-runner`, versión 2.38.0, una acción de terceros que no está en el blueprint. El usuario la aprobó el 2027-01-02, y el índice anota agregarla al blueprint.
- **Sin comprobar:** `ci.yml` nunca se ha ejecutado. Solo se revisó que el YAML se entiende.

**Automatizado:**

| Qué | Qué reemplaza |
|-----|---------------|
| `scripts/comprobar.ps1` | Ejecutar y leer por separado los scripts de cada aplicación. Muestra una línea por script y solo lo que falla; con `-Recorrer`, también los recorridos. |
| `-Casos`, `-Rapido` y, en Android, `-DejarEncendido` (`scripts/CaseSelection.ps1`) | Hacer el recorrido completo para comprobar uno o dos casos, y encender el emulador en cada ejecución. |
| `scripts/logo/convertir.ps1` | Generar a mano los iconos y logos de las tres aplicaciones si cambia el logo. |
| Skill `comprobar-aplicaciones` | Volver a averiguar qué script usar según el cambio, dónde mirar si falla, las causas ya vistas en las tres aplicaciones y cómo agregar los casos de otra historia. |
