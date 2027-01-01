# Formato de la copia de la bóveda, versión 1

> Orden exacto de los bytes que las tres aplicaciones escriben y leen. Parte del [blueprint](../../docs/architecture/architecture-blueprint.md) (7.2) y de los nombres de los [estándares](../../docs/architecture/coding-standards.md) (EST-41). Cambiar algo de aquí exige una versión nueva del formato.

## Convenciones

- Los enteros no tienen signo y van con el byte mayor primero.
- Un UUID ocupa 16 bytes, en el mismo orden en que se lee su texto. En C#, `Guid.ToByteArray(bigEndian: true)`.
- "ASCII" es el texto sin comillas, sin byte final de cierre y sin su longitud delante.
- `‖` significa "seguido de". `BLAKE2b-256(clave, mensaje)` es BLAKE2b con 32 bytes de salida, sin sal ni personalización. "Sin clave" es la forma normal de la huella.

## Partes del archivo

| Posición | Bytes | Dato | Valor |
|----------|-------|------|-------|
| 0 | 8 | `signature` | ASCII `WLPVAULT`: `57 4C 50 56 41 55 4C 54` |
| 8 | 2 | `formatVersion` | 1 |
| 10 | 16 | `vaultId` | UUID versión 4 |
| 26 | 1 | `requiresKeyFile` | 0 no, 1 sí. Hasta US-013, siempre 0 |
| 27 | 4 | `protectionLevel` | Empieza en 1 |
| 31 | 16 | `protectionId` | UUID versión 4 |
| 47 | 4 | `protectionNumber` | Empieza en 1 |
| 51 | 4 | `replacedProtectionNumber` | 0 si no reemplazó ninguna |
| 55 | 16 | `keySalt` | Al azar, nuevo en cada protección |
| 71 | 4 | `keyPasses` | De 3 a 512. El máximo limita cuánto puede hacer trabajar al equipo quien altere la copia (plan de US-001, sección 5) |
| 75 | 32 | `keyCheck` | Ver "Claves" |
| 107 | 24 | `nonce` | Al azar, nuevo en cada guardado |
| 131 | 2 | Cantidad de `previousFileIds` | 0 mientras no haya sincronización |
| 133 | variable | Cada ID de `previousFileIds` | Longitud en bytes (2) ‖ ID en UTF-8 |
| `H` | `N` − `H` − 48 | Contenido cifrado | Ver "Contenido" |
| `N` − 48 | 16 | Código de autenticación | El que entrega XChaCha20-Poly1305 |
| `N` − 32 | 32 | `checksum` | Ver "Suma" |

- `H` es el tamaño de la marca y la cabecera: 133 más, por cada ID previo, 2 y sus bytes.
- `N` es el tamaño del archivo.

## Claves

1. **Frase:** cada sustituto Unicode suelto (medio carácter, entre U+D800 y U+DFFF) se cambia por U+FFFD; después se lleva a NFC y se codifica en UTF-8, sin marca inicial. No se quitan espacios. Se fija lo primero porque cada lenguaje trata distinto ese caso.
2. **`rootKey`** = Argon2id versión 1.3, con la frase como contraseña, `keySalt` como sal, `keyPasses` pasadas, 67.108.864 bytes de memoria, un hilo y 32 bytes de salida.
3. **`accessKey`:**
   - Sin archivo-llave: es `rootKey`.
   - Con archivo-llave: `BLAKE2b-256(rootKey, "WhiteLightPass/v1/key-file" ‖ BLAKE2b-256(sin clave, bytes del archivo-llave))`. Se construye en US-013.
4. **`encryptionKey`** = `BLAKE2b-256(accessKey, "WhiteLightPass/v1/encryption-key")`.
5. **`keyCheck`** = `BLAKE2b-256(accessKey, "WhiteLightPass/v1/key-check")`.

`keyPasses` se revisa antes del paso 2: si no está entre 3 y 512, la copia está alterada y no se calcula ninguna clave.

Las tres etiquetas van en ASCII. En los pasos 4 y 5 el mensaje es solo la etiqueta. `keyCheck` se compara en tiempo constante. `rootKey` y `accessKey` se borran en cuanto se usan.

## Contenido

- Es JSON en UTF-8, sin marca inicial ni espacios fuera de los textos, con dos miembros en este orden: `{"changes":[…],"padding":"…"}`.
- Cada cambio lleva siempre todos sus campos, en este orden: `id`, `type`, `credentialId`, `groupId`, `timestamp`, `previousChangeIds`, `values` (cada uno, `field` y `content`) y `erasedValues` (cada uno, `changeId` y `field`). Los UUID van en texto y minúsculas.
- Cada librería puede escapar los caracteres del JSON a su manera: lo que se compara son los datos leídos. Por eso el relleno se calcula después de escribir el JSON.

## Relleno

1. `B` son los bytes del JSON completo con `"padding":""`.
2. `N` es el menor entre 1.048.576, 2.097.152, 4.194.304 y así, al doble cada vez, que cumple `H + B + 48 ≤ N`.
3. `padding` es el carácter `0` (byte `30`) repetido `N − H − B − 48` veces. Puede ser cero.

Comprobación con una bóveda nueva: `H` = 133, `B` = 27 y `N` = 1.048.576, así que el relleno mide 1.048.368.

## Cifrado

- XChaCha20-Poly1305 en su forma IETF, la de `crypto_aead_xchacha20poly1305_ietf_encrypt`, con `encryptionKey` y `nonce`.
- **Datos autenticados sin cifrar:** los bytes de 0 a `H` − 1, tal como están en el archivo: marca, cabecera completa, `nonce` y archivos previos.
- El resultado es el contenido cifrado, del mismo largo que el JSON, y justo después sus 16 bytes de autenticación.

## Suma

`checksum` = `BLAKE2b-256(sin clave, bytes de 0 a N − 33)`. Incluye el código de autenticación. En toda versión futura seguirá siendo los últimos 32 bytes y cubriendo todo lo anterior, para distinguir un archivo dañado de uno más nuevo.

## Orden de lectura

La primera condición que se cumple decide:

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

**Qué cuenta como un valor fuera de la tabla (fila 3)**

- `vaultId` o `protectionId` no son UUID versión 4: el byte 6 no empieza por `4`, o el byte 8 no empieza por `8`, `9`, `a` o `b`.
- `requiresKeyFile` no es 0 ni 1.
- `protectionLevel` o `protectionNumber` es 0.
- `keyPasses` no está entre 3 y 512.
- Un ID de `previousFileIds` no es UTF-8 válido.

**Qué se exige al JSON (fila 7)**

- Cada objeto tiene todos sus nombres, sin repetir ninguno y sin otros. El orden obliga al escribir; al leer no se comprueba, porque no todas las librerías lo dejan ver.
- Los UUID van en minúsculas y con guiones, `timestamp` es un entero, y `type` y `field` son valores de EST-41.

## Casos compartidos

Cada caso es una carpeta con dos archivos. Las pruebas de las tres aplicaciones recorren todas las carpetas.

- `vault.wlp`: una copia sana.
- `case.json`: lo que se espera de ella.

| Nombre en `case.json` | Qué es |
|-----------------------|--------|
| `description` | Para qué sirve el caso. En inglés, como el código |
| `opensWith` | Frases que la abren |
| `doesNotOpenWith` | Frases que dan `WRONG_PASSPHRASE` |
| `header` | Marca y cabecera esperadas, con los nombres de EST-41. Los UUID van en texto y `keySalt`, `keyCheck` y `nonce`, en hexadecimal y minúsculas |
| `changes` | Cambios esperados, con la misma forma que en el contenido |
| `alterations` | Cambios que se hacen sobre los bytes de la copia, uno cada vez |

Así no se guarda un archivo de 1 MiB por cada alteración. Cada una tiene:

| Nombre | Qué es |
|--------|--------|
| `name` | Qué se altera |
| `position` | Posición del primer byte que se reemplaza |
| `value` | Bytes nuevos, en hexadecimal. El tamaño de la copia no cambia |
| `recalculateChecksum` | Si después se vuelve a calcular `checksum` |
| `expected` | Resultado al abrirla con la primera frase de `opensWith` |

| `expected` | Filas del orden de lectura |
|------------|----------------------------|
| `TAMPERED` | 1, 3, 6 y 7 |
| `NEEDS_NEWER_APP` | 2 y 4 |
| `WRONG_PASSPHRASE` | 5 |
| `OPEN` | 8 |
