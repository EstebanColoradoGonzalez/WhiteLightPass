---
estado: aprobado
actualizado: 2026-12-31
aprobado: 2026-12-31
pasos-completados: []
---

# Definición del sistema: WhiteLightPass

> Un gestor de contraseñas personal que guarda las credenciales de un solo usuario en una bóveda cifrada y la mantiene igual en todos sus dispositivos, sin que nadie más pueda leerla.

## 1. Visión y propósito

### 1.1. Contexto y problema

- **Problema actual:** las contraseñas terminan repetidas, dispersas o en manos de un tercero. El usuario trabaja con KeePass2, que le da el control de su bóveda, pero lo obliga a llevarla a mano entre sus dispositivos y no une los cambios hechos por separado en cada uno.
- **Impacto de no intervenir:** el usuario pierde tiempo copiando y comparando versiones, puede perder contraseñas al sobrescribir una versión con otra y no tiene acceso a ellas cuando está lejos de sus dispositivos.

### 1.2. Misión

Mantener las credenciales del usuario completas, disponibles en todos sus dispositivos y legibles solo para el usuario.

### 1.3. Indicadores de éxito

- El 100 % de las credenciales activas del usuario está en WhiteLightPass y KeePass2 ya no se abre.
- El usuario usa el sistema cada semana en su PC personal, su PC de trabajo y su teléfono Android.
- El usuario hace cero acciones manuales por semana para sincronizar o unir cambios.

## 2. Entorno y fronteras

### 2.1. Fronteras

- **Dentro del sistema:**
  - Crear, abrir y bloquear la bóveda, y cambiar la frase maestra.
  - Guardar, organizar en grupos, buscar y borrar credenciales.
  - Eliminar para siempre una credencial o sus valores anteriores.
  - Importar una sola vez las credenciales que el usuario tiene en KeePass2.
  - Generar contraseñas y avisar si una contraseña o la frase maestra es débil.
  - Entregar una credencial al usuario: copiarla con limpieza automática y, más adelante, autocompletarla.
  - Trabajar sin conexión, sincronizar la bóveda y unir los cambios de varios dispositivos.
  - Reforzar la protección de la bóveda con el tiempo.
  - Uso en Windows, en Android y desde un navegador web para emergencias o equipos ajenos.
- **Fuera del sistema:**
  - Uso empresarial y bóvedas compartidas entre personas.
  - Servidores propios: la copia remota vive en la nube personal del usuario.
  - Códigos de verificación en dos pasos, inicio de sesión único y archivos adjuntos.
  - Compatibilidad con KeePass más allá de esa importación: no se exporta a KeePass ni se trabaja sobre sus archivos.
  - Ocultar cuándo se usa la bóveda: la nube personal puede ver a qué horas cambia el archivo, pero no su contenido.
  - Sincronización directa entre dispositivos o por USB.
  - Borrar a distancia la copia de un dispositivo perdido o robado.
  - Extensiones de navegador e iOS, por ahora.

### 2.2. Agentes y roles

- **Usuario:** única persona que usa el sistema y dueña de la bóveda. Busca tener sus credenciales a mano sin confiarlas a nadie. Decide qué se guarda, cambia o borra, y es la única que conoce la frase maestra.
- **Nube personal:** cuenta de Google Drive del usuario. Guarda la copia remota de la bóveda cifrada. No decide nada, no puede leer el contenido y no se confía en ella.
- **KeePass2:** gestor de contraseñas que el usuario tiene hoy. Entrega sus credenciales una sola vez, en la importación, y después deja de usarse.

## 3. Entidades centrales

### 3.1. Entidades

- **Bóveda:** conjunto cifrado de todas las credenciales del usuario. Hay una sola, con una copia en cada dispositivo y otra en la nube personal.
- **Credencial:** datos para entrar a un servicio: título, usuario, contraseña, URL y notas.
- **Grupo:** conjunto de credenciales con el que el usuario las organiza.
- **Frase maestra:** secreto que el usuario memoriza y que abre la bóveda.
- **Archivo-llave:** archivo opcional que, si se usa, se exige junto con la frase maestra.
- **Dispositivo:** equipo desde el que el usuario abre la bóveda.
- **Cambio:** cada alta, modificación, borrado o eliminación definitiva hecha en un dispositivo, que debe llegar a los demás.
- **Borrado:** quita una credencial de la vista del usuario. Se puede recuperar desde el historial de cambios.
- **Eliminación definitiva:** quita para siempre una credencial o sus valores anteriores, también del historial de cambios. Deja solo una marca sin contenido.

### 3.2. Acumulaciones

- **Cambios pendientes:** cambios hechos en un dispositivo que aún no llegan a la nube personal. Se miden en cantidad de cambios.
- **Historial de cambios:** todos los cambios hechos en la bóveda desde que se creó. Permite unir las copias y ver los valores anteriores de una credencial. Incluye las contraseñas anteriores y las credenciales borradas, siempre cifradas: quien abra la bóveda puede verlas. Crece con cada cambio, solo baja con una eliminación definitiva y se mide en cantidad de cambios.

## 4. Dinámica

### 4.1. Flujos y bucles

- **Flujos principales:**
  - Inicio: el usuario crea la bóveda con su frase maestra y, si quiere, un archivo-llave; importa sus credenciales de KeePass2 y conecta su nube personal.
  - Uso: el usuario abre la bóveda, busca una credencial, la copia y la bóveda se bloquea a mano o por inactividad, también en el navegador web.
  - Sincronización: un cambio se guarda en el dispositivo, llega cifrado a la nube personal y los demás dispositivos lo unen con los suyos.
  - Cambio de la frase maestra: el usuario la cambia en un dispositivo y la copia de la nube personal se reemplaza. Los demás dispositivos piden la frase nueva al sincronizar y conservan sus cambios pendientes; hasta entonces, su copia abre con la anterior. El sistema advierte que las copias antiguas siguen abriendo con la frase anterior y que, si alguien la descubrió, hay que cambiar las contraseñas de los servicios.
  - Eliminación definitiva: el usuario elige qué eliminar y lo confirma; al sincronizar, desaparece también de los demás dispositivos.
- **Bucles de refuerzo:** No aplica. El historial de cambios crece con el uso, pero ese crecimiento no provoca más cambios.
- **Bucles de balance:** No aplica. Nada reduce el historial de cambios por sí solo: se conserva, porque con un solo usuario ocupa poco, y solo el usuario decide qué eliminar.

### 4.2. Fallas esperadas y respuesta

- **No hay conexión, o la nube personal no responde o está llena:** el usuario sigue trabajando y ve que hay cambios pendientes; se sincronizan cuando la nube vuelve a aceptarlos.
- **Dos dispositivos cambian la bóveda por separado:** los cambios se unen sin intervención del usuario.
- **Dos dispositivos cambian el mismo dato de una credencial:** queda el valor más reciente y el otro se puede ver en el historial de cambios, como valor anterior de esa credencial.
- **Un dispositivo borra una credencial y otro la modifica:** la credencial se conserva con la modificación.
- **Un dispositivo elimina para siempre una credencial y otro la modifica:** gana la eliminación definitiva y se avisa al usuario.
- **Un dispositivo pasa mucho tiempo sin conectarse:** al volver, recibe los cambios que le faltan y entrega los suyos, sin límite de tiempo.
- **Una copia de la bóveda fue alterada o está dañada:** esa copia no se abre ni se une con las demás, y se informa al usuario. Las copias sanas no se tocan.
- **La frase maestra o el archivo-llave son incorrectos:** la bóveda no se abre y el usuario puede volver a intentarlo.
- **Alguna credencial de KeePass2 no se puede importar:** se importan las demás y el usuario ve cuáles faltaron.
- **El usuario pierde o le roban un dispositivo:** el sistema no puede borrar esa copia, que sigue protegida por la frase maestra y por el archivo-llave si se usa y no estaba en ese dispositivo. El sistema lo dice y da los pasos: quitar a ese dispositivo el acceso a la nube personal, cambiar la frase maestra y, si pudo quedar expuesta, cambiar las contraseñas de los servicios.
- **Se pierde la frase maestra o el archivo-llave en uso:** no hay recuperación.

## 5. Reglas y restricciones

### 5.1. Reglas absolutas

- **[REG-01]** Toda copia guardada de la bóveda está cifrada, en los dispositivos y en la nube personal.
- **[REG-02]** Los secretos descifrados nunca se guardan en el almacenamiento permanente de un dispositivo. Única excepción: en un navegador web el sistema no los guarda, pero no puede garantizar que el equipo no lo haga; por eso lo advierte antes de abrir la bóveda.
- **[REG-03]** El tamaño visible de la bóveda no permite saber cuántas credenciales contiene; como mucho, deja ver un rango amplio.
- **[REG-04]** Ningún conflicto se resuelve descartando cambios en silencio.
- **[REG-05]** Si cualquier parte de una copia de la bóveda fue alterada, esa copia no se abre.
- **[REG-06]** Las contraseñas generadas son impredecibles: no dependen de la hora, del usuario ni de contraseñas anteriores.
- **[REG-07]** Sin la frase maestra, y sin el archivo-llave si se usa, nadie puede abrir ni recuperar la bóveda.
- **[REG-08]** Después de cambiar la frase maestra, ni la frase anterior ni una copia antigua permiten abrir lo que se guarde desde ese momento con la frase nueva.
- **[REG-09]** Lo eliminado para siempre no vuelve a aparecer en la bóveda ni en su historial de cambios, aunque un dispositivo todavía lo tenga al sincronizar.

### 5.2. Restricciones

- **[RES-01]** El sistema opera sin servidores propios.
- **[RES-02]** Hay un solo usuario y una sola bóveda, con varios dispositivos.
- **[RES-03]** La copia remota depende de la disponibilidad y del espacio de la nube personal.
- **[RES-04]** El historial de cambios no se recorta solo, así que el tamaño de la bóveda tiende a crecer.
- **[RES-05]** El sistema no alcanza las copias antiguas de la bóveda, como las de un dispositivo robado o las versiones anteriores que conserve la nube personal. Siguen abriendo con la frase maestra que tenían y contienen lo que se eliminó después.

## Dudas abiertas

Sin dudas abiertas
