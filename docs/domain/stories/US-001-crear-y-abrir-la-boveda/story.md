# Historia US-001: Crear la bóveda y abrirla con la frase maestra

## 1. Narrativa

- **Como** usuario
- **Quiero** crear mi bóveda con una frase maestra que solo yo conozco y volver a abrirla con ella
- **Para** tener un lugar propio, que nadie más pueda leer, donde guardar mis credenciales

Es la primera historia del sistema. Al terminarla, cada dispositivo puede tener su propia bóveda, todavía vacía, que se crea, queda guardada y se abre solo con su frase maestra. Las credenciales llegan con US-002.

## 2. Alcance

- **Requisitos que cubre:** RF-01, RF-03, RF-04, RF-05, RF-13, RNF-03
- **Incluye:**
  - La pantalla de bienvenida, cuando el dispositivo no tiene bóveda.
  - Crear la bóveda con una frase maestra, después de la advertencia de que no hay recuperación.
  - Abrir la bóveda con su frase maestra y volver a intentarlo si es incorrecta.
  - La advertencia del navegador web antes de crear y de abrir la bóveda.
  - La lista de credenciales vacía, que se ve con la bóveda abierta.
  - El formato de la copia de la bóveda, completo e igual en las tres aplicaciones.
  - La puesta al día de los tres proyectos, que indica [specification.md](./specification.md).
- **No incluye:**
  - Guardar credenciales: US-002.
  - Bloquear con un botón o por inactividad: US-003. Hasta entonces, la bóveda se bloquea solo al cerrar el sistema, como indica CA-04. Pasar a otra aplicación o a otra pestaña no la bloquea.
  - Avisar que la frase maestra es débil: US-012. Hasta entonces, se acepta sin aviso.
  - El archivo-llave: US-013. Hasta entonces, no se ofrece.
  - La pantalla y los avisos de una copia alterada: US-014. Hasta entonces, una copia alterada no se abre ni se modifica, y la pantalla de apertura muestra el mensaje de ERR-COPIA-ALTERADA, también al volver a iniciar el sistema.
  - Ofrecer la nube personal antes de crear la bóveda: US-018. Hasta entonces, no se ofrece ni se pide aceptar `aceptaSinBuscarEnNube`, porque todavía no se puede conectar.
- **Depende de:** Ninguna

## 3. Criterios de aceptación

### CA-01: Crear la bóveda

- **Dado** un dispositivo sin bóveda
- **Cuando** el usuario escribe una frase maestra, la repite igual y acepta las advertencias
- **Entonces** la bóveda queda guardada en el dispositivo y abierta, y el usuario ve la lista de credenciales vacía

### CA-02: Advertir que no hay recuperación

- **Dado** un usuario que escribió su frase maestra para crear la bóveda
- **Cuando** pide crearla
- **Entonces** el sistema advierte que sin la frase maestra nadie podrá recuperarla, y no crea nada si el usuario no lo acepta

### CA-03: Rechazar una frase maestra vacía o mal repetida

- **Dado** un usuario que está creando la bóveda
- **Cuando** deja vacía la frase maestra o la repite de otra manera
- **Entonces** la bóveda no se crea y el motivo aparece junto al campo

### CA-04: Encontrar la bóveda cerrada al volver

- **Dado** un dispositivo con una bóveda
- **Cuando** el sistema se cierra y el usuario vuelve a entrar
- **Entonces** ve la pantalla de apertura, sin ningún contenido de la bóveda ni la opción de crear otra

Qué cuenta como cerrar:

| Aplicación | Cierra el sistema | No lo cierra |
|------------|-------------------|--------------|
| Windows | Cerrar la ventana | Minimizarla o pasar a otra |
| Android | Quitarlo de las aplicaciones recientes, o que el teléfono lo cierre por su cuenta | Pasar a otra aplicación, salir a la pantalla de inicio o apagar la pantalla |
| Navegador web | Cerrar o recargar la página | Pasar a otra pestaña o a otra aplicación |

### CA-05: Abrir la bóveda

- **Dado** una bóveda bloqueada
- **Cuando** el usuario entrega su frase maestra
- **Entonces** la bóveda se abre, también sin conexión, y el usuario ve la lista de credenciales

### CA-06: Permitir otro intento

- **Dado** una bóveda bloqueada
- **Cuando** el usuario entrega una frase maestra incorrecta
- **Entonces** la bóveda sigue cerrada, el usuario ve que la frase no es correcta y puede intentarlo de nuevo, sin límite de intentos

### CA-07: Advertir en el navegador web

- **Dado** un usuario en un navegador web
- **Cuando** pide crear o abrir la bóveda
- **Entonces** el sistema advierte cada vez que no puede garantizar que el equipo no guarde secretos descifrados, y no crea ni abre nada si el usuario no lo acepta

### CA-08: Frenar a quien intente adivinar

- **Dado** el dispositivo donde se creó la bóveda
- **Cuando** alguien entrega una frase maestra, correcta o no
- **Entonces** comprobarla tarda al menos 0,5 segundos

### CA-09: Avisar si la bóveda no se pudo guardar

- **Dado** un dispositivo que no puede guardar, por ejemplo por falta de espacio
- **Cuando** el usuario crea la bóveda
- **Entonces** ve que no se guardó, el dispositivo sigue sin bóveda y puede volver a intentarlo

### CA-10: Usar una sola ventana a la vez

- **Dado** el sistema abierto en una ventana de Windows o en una pestaña del navegador web
- **Cuando** el usuario lo abre otra vez en el mismo equipo y, en la web, en el mismo navegador
- **Entonces** en Windows pasa al frente la ventana que ya estaba, y en la web la pestaña nueva solo dice que el sistema ya está abierto en otra

## 4. Reglas

- REG-01: la copia guardada siempre está cifrada, aunque la bóveda esté vacía.
- REG-02: la frase maestra nunca se guarda, ni en la copia ni en otro archivo.
- REG-07: sin la frase maestra no se puede abrir ni recuperar la bóveda. El sistema no ofrece pistas ni preguntas de recuperación.
- RES-02: hay una sola bóveda. Con una en el dispositivo, no se puede crear otra.
- La frase maestra se usa tal como se escribe: cuentan las mayúsculas, las tildes y los espacios, también al principio y al final (modelo, sección 1). Una misma tilde vale igual en cualquier teclado (blueprint 7.1).

## 5. Dependencias técnicas

- **Interacciones:** INT-01, INT-02, INT-04. De INT-05, solo el bloqueo al cerrar el sistema.
- **Entidades y cambios de estado:** Bóveda, que se crea. Dispositivo, `acceso`: de SIN_BOVEDA a ABIERTA, de BLOQUEADA a ABIERTA, de ABIERTA a BLOQUEADA al cerrar el sistema y de BLOQUEADA a COPIA_ALTERADA si al abrirla se descubre que la copia está alterada.
- **Componentes:** COM-01, COM-02, COM-03, COM-10, COM-11, COM-12.
- **Sistemas externos:** Ninguno.
- **RNF propios:** RNF-03.

## 6. Interfaz

- **Dónde está y cómo se llega:** al iniciar el sistema. Sin bóveda, aparece la bienvenida; con una, la apertura. Después de crear o abrir, la lista de credenciales.
- **Qué muestra y qué permite hacer:**
  - **Bienvenida:** qué es el sistema, en una frase, y el botón "Crear bóveda".
  - **Creación:** frase maestra, repetir la frase maestra, "Crear" y "Volver". Cada campo oculta lo escrito y tiene un botón para verlo.
  - **Advertencias:** un diálogo con las que correspondan, "Aceptar" y "Cancelar". Al crear en el navegador web, las dos van en el mismo diálogo. Cancelar vuelve a la pantalla anterior.
  - **Apertura:** frase maestra, oculta y con un botón para verla, y "Abrir".
  - **Lista de credenciales:** solo un texto que dice que todavía no hay credenciales.
- **Estados y mensajes:**
  - **Trabajando:** mientras crea o abre, lo dice y no admite otra pulsación.
  - **Frase vacía o mal repetida:** el motivo, junto al campo.
  - **Frase incorrecta:** el mensaje de ERR-APERTURA-INCORRECTA. El campo queda vacío y listo para escribir.
  - **No se guardó:** el mensaje de ERR-NO-SE-GUARDO. Se sigue en la pantalla de creación.
  - **Otra pestaña en la web:** solo el mensaje de CA-10.
- **Referencia visual:** No hay. Las pantallas siguen el estilo propio de cada plataforma.

## Dudas abiertas

Sin dudas abiertas
