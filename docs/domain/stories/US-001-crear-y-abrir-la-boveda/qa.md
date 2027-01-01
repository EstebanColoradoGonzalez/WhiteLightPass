# Casos de prueba: US-001

> Comprueban lo que promete [story.md](./story.md).

## 1. Datos base

Salvo que el caso diga otra cosa, se ejecuta en las tres aplicaciones.

- **Frase A:** `Canción verde bajo la lluvia 27`
- **Frase B:** `Siete faros miran al norte`
- **Bóveda A:** creada con la frase A, vacía y bloqueada.
- **Advertencias:** las de CA-02 y, en el navegador web, también la de CA-07. "Aceptar las advertencias" es aceptar todas las que aparezcan.
- **Equipos:**

| Aplicación | Dónde se prueba |
|------------|-----------------|
| Windows | Windows 11 |
| Android | Un dispositivo o emulador con Android 8 y el teléfono con Android 16 |
| Navegador web | Las dos últimas versiones principales de Chrome, Edge y Firefox |

## 2. Cobertura

| Criterio o regla | Casos |
|------------------|-------|
| CA-01 | QA-01, QA-04 |
| CA-02 | QA-01, QA-02 |
| CA-03 | QA-03 |
| CA-04 | QA-05, QA-06 |
| CA-05 | QA-07, QA-08 |
| CA-06 | QA-08, QA-09 |
| CA-07 | QA-10 |
| CA-08 | QA-11 |
| CA-09 | QA-12 |
| CA-10 | QA-13 |
| Frase maestra tal como se escribe | QA-04, QA-08, QA-14 |
| Copia alterada hasta US-014 (alcance) | QA-15 |
| REG-01, RNF-01 | QA-16 |
| REG-02, RNF-02 | QA-16 |
| REG-07 | QA-02, QA-08 |
| RES-02 | QA-05 |
| RNF-07 | QA-17 |
| RNF-08 | QA-18 |
| RNF-10 | QA-19 |
| RNF-14, RNF-15, RNF-16 | QA-01 y QA-07, en todos los equipos de los datos base |
| RNF-17 | QA-14, QA-20 |

## 3. Casos

### QA-01: Crear la bóveda

- **Cubre:** CA-01, CA-02, RNF-14, RNF-15, RNF-16
- **Prioridad:** alta
- **Datos:** dispositivo sin bóveda; frase A.
- **Pasos:**
  1. Iniciar el sistema y elegir "Crear bóveda".
  2. Escribir la frase A en los dos campos y elegir "Crear".
  3. Aceptar las advertencias.
- **Resultado esperado:** al iniciar aparece la bienvenida. Antes de crear, se advierte que sin la frase maestra nadie podrá recuperar la bóveda. Después se ve la lista con el texto de que todavía no hay credenciales.

### QA-02: No crear si no se acepta la advertencia

- **Cubre:** CA-02, REG-07
- **Prioridad:** alta
- **Datos:** dispositivo sin bóveda; frase A.
- **Pasos:**
  1. Llegar a las advertencias como en QA-01 y elegir "Cancelar".
  2. Cerrar el sistema y volver a iniciarlo.
- **Resultado esperado:** al cancelar se vuelve a la creación. Al volver a iniciar aparece la bienvenida: no hay bóveda. Ninguna pantalla ofrece pistas ni otra forma de recuperación.

### QA-03: Rechazar una frase vacía o mal repetida

- **Cubre:** CA-03
- **Prioridad:** alta
- **Datos:**

| Frase maestra | Repetición | Motivo que se muestra |
|---------------|------------|-----------------------|
| (vacía) | (vacía) | Falta la frase maestra |
| `Siete faros miran al norte` | (vacía) | No coinciden |
| `Siete faros miran al norte` | `Siete faros miran al nrote` | No coinciden |
| `Siete faros miran al norte` | `siete faros miran al norte` | No coinciden |
| `Siete faros miran al norte` | `Siete faros miran al norte` y un espacio al final | No coinciden |

- **Pasos:** en la creación, escribir cada par y elegir "Crear".
- **Resultado esperado:** el motivo aparece junto al campo, no se muestran las advertencias y el dispositivo sigue sin bóveda.

### QA-04: Aceptar frases en el límite y poco comunes

- **Cubre:** CA-01, CA-05, frase maestra tal como se escribe
- **Prioridad:** normal
- **Datos:** una bóveda nueva con cada frase:

| Frase maestra | Qué comprueba |
|---------------|---------------|
| `a` | El mínimo de un carácter, sin aviso de debilidad |
| Un solo espacio | Un espacio cuenta como carácter |
| `  Siete faros  `, con dos espacios al principio y al final | No se quitan espacios |
| `Ñandú 🐎 çedilla` | Caracteres de otros teclados y emojis |
| `Siete faros miran al norte ` repetida hasta 1.000 caracteres | No se recorta una frase larga |

- **Pasos:**
  1. Crear la bóveda con la frase.
  2. Cerrar el sistema, volver a iniciarlo y abrirla con la misma frase.
- **Resultado esperado:** la bóveda se crea y se abre con cada una.

### QA-05: Encontrar la bóveda cerrada al volver

- **Cubre:** CA-04, RES-02
- **Prioridad:** alta
- **Datos:** bóveda A abierta; una forma de cerrar por fila:

| Aplicación | Forma de cerrar |
|------------|-----------------|
| Windows | Cerrar la ventana |
| Android | Quitarla de las aplicaciones recientes |
| Android | El teléfono la cierra por falta de memoria mientras se usa otra |
| Navegador web | Cerrar la página |
| Navegador web | Recargar la página |

- **Pasos:** cerrar el sistema y volver a entrar.
- **Resultado esperado:** aparece la apertura, sin contenido de la bóveda y sin opción de crear otra. Sin la frase maestra no se llega a la lista, tampoco con el botón de atrás ni, en la web, escribiendo su dirección.

### QA-06: No bloquear al pasar a otra aplicación

- **Cubre:** CA-04
- **Prioridad:** normal
- **Datos:** bóveda A abierta; una acción por fila:

| Aplicación | Acción |
|------------|--------|
| Windows | Minimizar la ventana, y pasar a otra |
| Android | Pasar a otra aplicación, salir a la pantalla de inicio, y apagar y encender la pantalla |
| Navegador web | Pasar a otra pestaña, y a otra aplicación |

- **Pasos:** hacer la acción y volver al sistema antes de un minuto.
- **Resultado esperado:** la bóveda sigue abierta. Este caso cambia con US-003.

### QA-07: Abrir con la frase correcta y sin conexión

- **Cubre:** CA-05, RNF-14, RNF-15, RNF-16
- **Prioridad:** alta
- **Datos:** bóveda A; dispositivo sin conexión a internet. En la web, la página se carga antes de quitar la conexión.
- **Pasos:** escribir la frase A, elegir "Abrir" y aceptar las advertencias.
- **Resultado esperado:** mientras comprueba la frase, lo dice y no admite otra pulsación. Después se ve la lista de credenciales vacía.

### QA-08: No abrir con una frase incorrecta

- **Cubre:** CA-06, REG-07, frase maestra tal como se escribe
- **Prioridad:** alta
- **Datos:** bóveda A; frases incorrectas:

| Frase entregada | En qué se diferencia |
|-----------------|----------------------|
| `Siete faros miran al norte` | Es otra |
| `canción verde bajo la lluvia 27` | Una mayúscula |
| `Cancion verde bajo la lluvia 27` | Una tilde |
| `Canción verde bajo la lluvia 27` y un espacio al final | Un espacio |
| `Canción verde bajo la lluvia 2` | Falta el último carácter |

- **Pasos:** entregar cada frase en la apertura.
- **Resultado esperado:** la bóveda sigue cerrada, se dice que la frase no es correcta sin explicar en qué falla, y el campo queda vacío y listo para escribir. Con el campo vacío, "Abrir" pide la frase y no la da por incorrecta.

### QA-09: Reintentar sin límite

- **Cubre:** CA-06
- **Prioridad:** normal
- **Datos:** bóveda A; frase B como incorrecta.
- **Pasos:**
  1. Entregar la frase B 20 veces seguidas.
  2. Entregar la frase A.
- **Resultado esperado:** los 20 intentos se rechazan igual, sin esperas añadidas ni bloqueo. La frase A abre la bóveda.

### QA-10: Advertir en el navegador web cada vez

- **Cubre:** CA-07
- **Prioridad:** alta
- **Datos:** navegador web; frase A.
- **Pasos:**
  1. Crear la bóveda, cancelar en las advertencias, repetir y aceptar.
  2. Recargar la página, pedir abrirla con la frase A y cancelar en la advertencia.
  3. Pedir abrirla otra vez y aceptar.
  4. Recargar la página y pedir abrirla de nuevo.
- **Resultado esperado:** la advertencia sobre el equipo aparece las cinco veces, también después de haberla aceptado. Al crear va en el mismo diálogo que la de CA-02. Cada vez que se cancela, no se crea ni se abre nada. En Windows y Android no aparece.

### QA-11: Tardar al menos 0,5 segundos en comprobar la frase

- **Cubre:** CA-08
- **Prioridad:** alta
- **Datos:** bóveda A creada en el mismo dispositivo donde se mide: cada PC, el teléfono y un navegador web.
- **Pasos:** medir 10 comprobaciones con la frase A y 10 con la frase B.
- **Resultado esperado:** ninguna de las 20 tarda menos de 0,5 segundos.

### QA-12: Avisar si la bóveda no se pudo guardar

- **Cubre:** CA-09
- **Prioridad:** alta
- **Datos:** dispositivo sin bóveda y sin espacio para guardar; frase A.
- **Pasos:**
  1. Crear la bóveda.
  2. Cerrar el sistema y volver a iniciarlo.
  3. Liberar espacio y crear la bóveda otra vez.
- **Resultado esperado:** la primera vez se dice que no se guardó y se sigue en la creación. Al volver a iniciar aparece la bienvenida. Con espacio, la bóveda se crea.

### QA-13: Usar una sola ventana a la vez

- **Cubre:** CA-10
- **Prioridad:** alta
- **Datos:** bóveda A, con el sistema ya abierto en una ventana de Windows o en una pestaña del navegador web.
- **Pasos:**
  1. Abrir el sistema otra vez. En Windows, con la primera ventana minimizada.
  2. En la web, cerrar la primera pestaña y recargar la segunda.
- **Resultado esperado:** en Windows no se abre otra ventana y la primera pasa al frente. En la web, la segunda pestaña solo dice que el sistema ya está abierto en otra, y la primera sigue igual. Después de cerrar la primera y recargar, la segunda muestra la apertura.

### QA-14: Abrir con la tilde escrita de otra manera

- **Cubre:** frase maestra tal como se escribe, RNF-17
- **Prioridad:** alta
- **Datos:** bóveda A, creada con la "ó" como un solo carácter. Para abrirla, la misma frase con la "ó" formada por una "o" y una tilde aparte. Después, al revés.
- **Pasos:** abrir la bóveda con la otra forma de la frase.
- **Resultado esperado:** la bóveda se abre en los dos sentidos.

### QA-15: No abrir ni tocar una copia alterada

- **Cubre:** alcance, copia alterada hasta US-014
- **Prioridad:** normal
- **Datos:** la copia de la bóveda A, con un byte cambiado a la mitad.
- **Pasos:**
  1. Iniciar el sistema y entregar la frase A.
  2. Cerrar el sistema y volver a iniciarlo.
- **Resultado esperado:** la bóveda no se abre, se ve el mensaje de copia alterada y no se ofrece crear otra. Al volver a iniciar, la apertura muestra el mismo mensaje. La copia guardada queda byte por byte igual que antes de intentarlo.

### QA-16: No dejar nada legible en el dispositivo

- **Cubre:** REG-01, REG-02, RNF-01, RNF-02
- **Prioridad:** alta
- **Datos:** frases A y B. En la copia de la bóveda A, las palabras `changes`, `CREATE` y `padding`.
- **Pasos:**
  1. Crear la bóveda A, cerrar el sistema, fallar una vez con la frase B y abrirla con la frase A.
  2. Cerrar el sistema.
  3. Buscar las frases y las palabras en todo lo que guardó el sistema, incluidos los archivos temporales.
- **Resultado esperado:** ninguna de las dos frases aparece en ningún lugar, y el contenido de la copia no se puede leer.

### QA-17: Dar el mismo tamaño a toda bóveda nueva

- **Cubre:** RNF-07
- **Prioridad:** normal
- **Datos:** una bóveda creada con la frase `a` y otra con la frase A, en cada aplicación.
- **Pasos:** medir las seis copias.
- **Resultado esperado:** todas miden exactamente 1 MiB, es decir, 1.048.576 bytes.

### QA-18: No comunicarse con nadie

- **Cubre:** RNF-08
- **Prioridad:** normal
- **Datos:** dispositivo con conexión y sin bóveda; frase A.
- **Pasos:** revisar las conexiones del sistema mientras se crea la bóveda, se cierra y se abre.
- **Resultado esperado:** Windows y Android no hacen ninguna conexión. La web solo carga los archivos de su propia página.

### QA-19: Sobrevivir a un cierre de golpe al crear

- **Cubre:** RNF-10
- **Prioridad:** alta
- **Datos:** dispositivo sin bóveda; frase A.
- **Pasos:**
  1. Crear la bóveda y cerrar el proceso de golpe en distintos momentos del guardado, y justo después de ver la lista.
  2. Volver a iniciar el sistema cada vez.
- **Resultado esperado:** si la lista ya se había visto, la bóveda está y abre con la frase A. Si no, hay una bóveda completa que abre con la frase A, o no hay ninguna y aparece la bienvenida. Nunca aparece una copia alterada.

### QA-20: Abrir en cada aplicación la copia creada en las otras dos

- **Cubre:** RNF-17
- **Prioridad:** alta
- **Datos:** una bóveda creada con la frase A en cada aplicación. Cada copia se lleva a las otras dos sin convertirla:

| Creada en | Se abre en |
|-----------|------------|
| Windows | Android y navegador web |
| Android | Windows y navegador web |
| Navegador web | Windows y Android |

- **Pasos:** en cada destino, poner la copia en el lugar de la suya, entregar primero la frase B y después la frase A.
- **Resultado esperado:** en las seis combinaciones, la frase B se rechaza y la frase A abre la bóveda, vacía. Además, las tres aplicaciones leen la copia del caso compartido de EST-41, que usa todos los datos del formato, y obtienen el mismo contenido.
