---
estado: aprobado
actualizado: 2026-12-31
aprobado: 2026-12-31
pasos-completados: []
---

# Especificación de requisitos: WhiteLightPass

> Traduce la [definición del sistema](./system-definition-document.md) en requisitos que se pueden comprobar.

**Prioridad:** `esencial`, sin él no se cumple la misión; `posterior`, puede esperar.

## 1. Requisitos funcionales

### 1.1. Acceso a la bóveda

| ID | Requisito | Origen | Prioridad |
|----|-----------|--------|-----------|
| RF-01 | **Crear la bóveda:** el sistema debe crear la única bóveda del usuario, protegida con la frase maestra que el usuario elija. | 4.1, RES-02 | esencial |
| RF-02 | **Usar un archivo-llave:** el sistema debe permitir que, al crear la bóveda, el usuario agregue un archivo-llave que se exija siempre junto con la frase maestra. | 3.1, 4.1, REG-07 | esencial |
| RF-03 | **Advertir que no hay recuperación:** el sistema debe advertir, antes de crear la bóveda, que sin la frase maestra, y sin el archivo-llave si se usa, nadie podrá recuperarla. | 4.2, REG-07 | esencial |
| RF-64 | **Buscar una bóveda existente:** el sistema debe ofrecer, antes de crear la bóveda, conectar la nube personal por si ya hay una en ella. | RES-02 | esencial |
| RF-04 | **Abrir la bóveda:** el sistema debe abrir la bóveda solo con la frase maestra correcta y con el archivo-llave correcto si se usa. | 4.1, REG-07 | esencial |
| RF-05 | **Permitir otro intento:** el sistema debe mantener cerrada la bóveda cuando la frase maestra o el archivo-llave son incorrectos y dejar que el usuario vuelva a intentarlo. | 4.2 | esencial |
| RF-06 | **Rechazar una copia alterada:** el sistema debe negarse a abrir una copia de la bóveda alterada o dañada en cualquiera de sus partes, e informar al usuario. | 4.2, REG-05 | esencial |
| RF-07 | **Bloquear a mano:** el sistema debe bloquear la bóveda cuando el usuario lo pida. | 2.1, 4.1 | esencial |
| RF-08 | **Bloquear por inactividad:** el sistema debe bloquear la bóveda tras un tiempo sin uso, también en el navegador web. | 4.1 | esencial |
| RF-09 | **Cambiar la frase maestra:** el sistema debe permitir que el usuario cambie la frase maestra con la bóveda abierta. | 2.1, 4.1 | esencial |
| RF-10 | **Dejar sin efecto la frase anterior:** el sistema debe impedir que la frase maestra anterior o una copia antigua abran lo que se guarde con la frase nueva. | REG-08 | esencial |
| RF-11 | **Advertir al cambiar la frase maestra:** el sistema debe advertir que las copias antiguas siguen abriendo con la frase anterior y que, si alguien la descubrió, hay que cambiar las contraseñas de los servicios. | 4.1, RES-05 | esencial |
| RF-12 | **Reforzar la protección:** el sistema debe permitir que la protección de una bóveda existente contra quien intente adivinar la frase maestra aumente con el tiempo, sin perder su contenido. | 2.1 | posterior |
| RF-13 | **Advertir en el navegador web:** el sistema debe advertir, antes de abrir la bóveda en un navegador web, que no puede garantizar que el equipo no guarde secretos descifrados. | REG-02 | posterior |
| RF-14 | **Orientar ante un dispositivo perdido:** el sistema debe decir que no puede borrar la copia de un dispositivo perdido o robado y mostrar los pasos para proteger la bóveda. | 4.2, RES-05 | posterior |
| RF-56 | **Agregar un archivo-llave después:** el sistema debe permitir que el usuario agregue un archivo-llave a una bóveda que no lo usa. | 3.1, REG-07 | posterior |
| RF-57 | **Cambiar el archivo-llave:** el sistema debe permitir que el usuario reemplace el archivo-llave por otro con la bóveda abierta. | 3.1, REG-07 | posterior |
| RF-58 | **Quitar el archivo-llave:** el sistema debe permitir que el usuario deje de usar el archivo-llave y abra la bóveda solo con la frase maestra. | 3.1, REG-07 | posterior |
| RF-59 | **Dejar sin efecto el archivo-llave anterior:** el sistema debe impedir que un archivo-llave reemplazado sirva para abrir lo que se guarde después del cambio. | 3.1, REG-07 | posterior |
| RF-60 | **Advertir al cambiar el archivo-llave:** el sistema debe advertir, al agregar, cambiar o quitar el archivo-llave, que las copias antiguas siguen abriendo como antes del cambio. | RES-05 | posterior |

### 1.2. Credenciales

| ID | Requisito | Origen | Prioridad |
|----|-----------|--------|-----------|
| RF-15 | **Crear una credencial:** el sistema debe guardar una credencial nueva con título, usuario, contraseña, URL y notas. | 2.1, 3.1 | esencial |
| RF-16 | **Consultar una credencial:** el sistema debe mostrar los datos de una credencial cuando el usuario la elija. | Misión, 4.1 | esencial |
| RF-17 | **Modificar una credencial:** el sistema debe permitir que el usuario cambie cualquier dato de una credencial. | 2.2, 3.1 | esencial |
| RF-18 | **Borrar una credencial:** el sistema debe quitar de la vista la credencial que el usuario borre, sin quitarla del historial de cambios. | 2.1, 3.1 | esencial |
| RF-19 | **Buscar credenciales:** el sistema debe encontrar credenciales por una parte de su título, usuario o URL. | 2.1, 4.1 | esencial |
| RF-20 | **Crear grupos:** el sistema debe permitir que el usuario cree grupos. | 2.1, 3.1 | esencial |
| RF-21 | **Cambiar el nombre de un grupo:** el sistema debe permitir que el usuario cambie el nombre de un grupo. | 2.1, 3.1 | esencial |
| RF-22 | **Mover una credencial de grupo:** el sistema debe permitir que el usuario ponga una credencial en un grupo o la pase a otro. | 2.1, 3.1 | esencial |
| RF-63 | **Borrar un grupo:** el sistema debe quitar el grupo que el usuario borre y conservar sus credenciales, que quedan sin grupo. | 2.1, 3.1 | esencial |
| RF-23 | **Copiar un dato:** el sistema debe copiar el dato de una credencial que el usuario elija para usarlo en otra aplicación. | 2.1, 4.1 | esencial |
| RF-24 | **Limpiar lo copiado:** el sistema debe quitar automáticamente el dato copiado después de un tiempo breve. En un navegador web debe intentarlo, pero no puede garantizarlo. | 2.1 | esencial |
| RF-77 | **Avisar que el dato sigue copiado:** el sistema debe avisar al usuario cuando no pudo quitar a tiempo el dato copiado. | 2.1 | esencial |
| RF-78 | **Limpiar más tarde lo copiado:** el sistema debe quitar el dato que no pudo limpiar a tiempo en la siguiente acción del usuario en el sistema. | 2.1 | esencial |
| RF-79 | **Advertir al copiar en el navegador web:** el sistema debe advertir, cada vez que el usuario copie un dato en un navegador web, que ese dato puede quedar copiado. | 2.1 | posterior |
| RF-25 | **Autocompletar:** el sistema debe entregar el usuario y la contraseña de una credencial a otra aplicación sin que el usuario los copie. | 2.1 | posterior |

### 1.3. Historial y eliminación definitiva

| ID | Requisito | Origen | Prioridad |
|----|-----------|--------|-----------|
| RF-26 | **Conservar el historial de cambios:** el sistema debe conservar todos los cambios desde que se creó la bóveda, sin recortarlos por sí solo. | 3.2, RES-04 | esencial |
| RF-27 | **Ver valores anteriores:** el sistema debe mostrar los valores anteriores de una credencial. | 3.2, 4.2 | esencial |
| RF-28 | **Recuperar una credencial borrada:** el sistema debe permitir que el usuario encuentre una credencial borrada y la devuelva a su vista. | 3.1 | esencial |
| RF-29 | **Eliminar una credencial para siempre:** el sistema debe quitar para siempre de la bóveda y del historial de cambios la credencial que el usuario elija. | 2.1, 3.1 | posterior |
| RF-30 | **Eliminar valores anteriores para siempre:** el sistema debe quitar para siempre los valores anteriores de una credencial que el usuario elija, sin tocar los actuales. | 2.1, 3.1 | posterior |
| RF-31 | **Confirmar la eliminación definitiva:** el sistema debe pedir confirmación antes de una eliminación definitiva y advertir que las copias antiguas pueden conservar lo eliminado. | 4.1, RES-05 | posterior |
| RF-32 | **Impedir que reaparezca lo eliminado:** el sistema debe mantener fuera de la bóveda y del historial de cambios lo eliminado para siempre, aunque otro dispositivo aún lo tenga al sincronizar. | 4.1, REG-09 | posterior |

### 1.4. Contraseñas seguras

| ID | Requisito | Origen | Prioridad |
|----|-----------|--------|-----------|
| RF-33 | **Generar una contraseña:** el sistema debe generar contraseñas impredecibles, que no dependan de la hora, del usuario ni de contraseñas anteriores. | 2.1, REG-06 | esencial |
| RF-34 | **Ajustar la contraseña generada:** el sistema debe permitir que el usuario elija la longitud y los tipos de caracteres de la contraseña generada. | 2.1 | esencial |
| RF-35 | **Avisar de una frase maestra débil:** el sistema debe avisar al crear o cambiar la frase maestra si es débil, y dejar que el usuario decida si la usa. | 2.1, 2.2 | esencial |
| RF-36 | **Avisar de una contraseña débil:** el sistema debe avisar si la contraseña de una credencial es débil, y dejar que el usuario decida si la usa. | 2.1, 2.2 | posterior |

### 1.5. Importación desde KeePass2

| ID | Requisito | Origen | Prioridad |
|----|-----------|--------|-----------|
| RF-37 | **Importar las credenciales:** el sistema debe traer a la bóveda las credenciales que el usuario tiene en KeePass2, con su título, usuario, contraseña, URL y notas. | 2.1, 4.1 | esencial |
| RF-38 | **Conservar los grupos:** el sistema debe mantener en la bóveda los grupos en que estaban las credenciales importadas; si un grupo estaba dentro de otro, llega como un solo grupo con el nombre completo, como "Trabajo / Servidores". | 2.1, 3.1 | esencial |
| RF-39 | **Continuar ante una falla:** el sistema debe importar las demás credenciales cuando alguna no se pueda importar. | 4.2 | esencial |
| RF-40 | **Mostrar lo que faltó:** el sistema debe mostrar al usuario qué credenciales no se importaron y cuáles tenían datos que la bóveda no admite, como archivos adjuntos. | 2.1, 4.2 | esencial |

### 1.6. Sincronización

| ID | Requisito | Origen | Prioridad |
|----|-----------|--------|-----------|
| RF-41 | **Conectar la nube personal:** el sistema debe permitir que el usuario conecte su nube personal. | 4.1, RES-01 | esencial |
| RF-42 | **Desconectar la nube personal:** el sistema debe permitir que el usuario desconecte su nube personal de un dispositivo sin perder la copia que hay en él. | 2.2 | posterior |
| RF-74 | **Quitar la bóveda de un dispositivo:** el sistema debe permitir que el usuario quite de cualquier dispositivo, también al usarlo desde un navegador web, todo lo que el sistema guardó en él, incluidas la copia de la bóveda y la conexión con la nube personal, sin tocar la copia de la nube personal ni las de los demás dispositivos. | 2.1 | posterior |
| RF-75 | **Cuidar los cambios pendientes al quitar la bóveda:** el sistema debe intentar enviar los cambios pendientes antes de quitar la bóveda de un dispositivo; si no puede, debe decir cuántos se perderán y no quitarla sin la confirmación del usuario. | 2.1, REG-04 | posterior |
| RF-76 | **Advertir antes de quitar la única copia:** el sistema debe advertir, cuando no pueda comprobar que hay una copia sana en la nube personal, que quitar la bóveda de ese dispositivo puede hacer que se pierda para siempre, y no quitarla sin la confirmación del usuario. | Misión, REG-07 | posterior |
| RF-43 | **Sumar un dispositivo:** el sistema debe obtener la bóveda existente desde la nube personal en un dispositivo que aún no la tiene. | Misión, RES-02 | esencial |
| RF-65 | **Pasar una segunda bóveda a la existente:** cuando un dispositivo con su propia bóveda se conecta a una nube personal donde ya hay otra, el sistema debe avisar, pedir lo que abre la bóveda de la nube personal y, si el usuario acepta, pasar a ella todas las credenciales del dispositivo, incluidas las repetidas, con sus grupos y su historial de cambios. Queda solo la bóveda de la nube personal. | Misión, RES-02, REG-04 | esencial |
| RF-66 | **Dejar intacta la segunda bóveda si no se pasa:** el sistema debe dejar sin conectar el dispositivo, con su bóveda sin cambios, cuando el usuario cancela ese paso o no puede abrir la bóveda de la nube personal. | Misión, REG-04, REG-07 | esencial |
| RF-44 | **Trabajar sin conexión:** el sistema debe permitir abrir la bóveda y consultar y cambiar su contenido sin conexión en un dispositivo que ya tiene una copia. | 2.1, 4.2 | esencial |
| RF-45 | **Enviar los cambios:** el sistema debe enviar a la nube personal los cambios de cada dispositivo sin que el usuario intervenga. | 1.3, 4.1 | esencial |
| RF-46 | **Recibir los cambios:** el sistema debe traer a cada dispositivo los cambios de los demás sin que el usuario intervenga. | 1.3, 4.1 | esencial |
| RF-47 | **Mostrar los cambios pendientes:** el sistema debe mostrar al usuario que hay cambios pendientes mientras no lleguen a la nube personal. | 3.2, 4.2 | esencial |
| RF-48 | **Reintentar el envío:** el sistema debe conservar los cambios pendientes y enviarlos cuando la nube personal vuelva a aceptarlos, tras una falla, falta de conexión o falta de espacio. | 4.2, RES-03 | esencial |
| RF-49 | **Unir los cambios:** el sistema debe unir los cambios hechos por separado en varios dispositivos, sin que el usuario intervenga ni se descarte alguno en silencio. | 4.2, REG-04 | esencial |
| RF-50 | **Resolver cambios del mismo dato:** el sistema debe dejar el valor más reciente cuando dos dispositivos cambian el mismo dato, y conservar el otro como valor anterior. | 4.2, REG-04 | esencial |
| RF-51 | **Conservar lo modificado frente a un borrado:** el sistema debe conservar la credencial con su modificación cuando un dispositivo la borra y otro la modifica. | 4.2, REG-04 | esencial |
| RF-52 | **Respetar la eliminación definitiva:** el sistema debe mantener eliminada la credencial que un dispositivo eliminó para siempre y otro modificó, y avisar al usuario. | 4.2, REG-04, REG-09 | posterior |
| RF-53 | **Admitir ausencias largas:** el sistema debe unir los cambios de un dispositivo sin importar cuánto tiempo pasó sin conectarse. | 4.2 | esencial |
| RF-54 | **Apartar una copia alterada:** el sistema debe excluir de la unión una copia alterada o dañada, informar al usuario y dejar intactas las copias sanas. | 4.2, REG-05 | esencial |
| RF-67 | **Reemplazar la copia alterada de un dispositivo:** el sistema debe permitir que el usuario reemplace la copia alterada de un dispositivo por la de su nube personal, si esta está sana. | Misión, 4.2 | esencial |
| RF-68 | **Reemplazar la copia alterada de la nube personal:** el sistema debe permitir que el usuario reemplace la copia alterada de la nube personal por la de un dispositivo, si esta está sana. | Misión, 4.2 | esencial |
| RF-69 | **Confirmar el reemplazo de una copia alterada:** el sistema debe advertir, antes de reemplazar una copia alterada, que se pierden los cambios que solo estaban en ella, y no reemplazarla sin la confirmación del usuario. | 4.2, REG-04 | esencial |
| RF-70 | **Empezar de nuevo sin copias sanas:** el sistema debe permitir que el usuario cree una bóveda nueva en lugar de una copia alterada cuando no tiene ninguna copia sana, después de advertirle que revise antes sus demás dispositivos y su nube personal y que perderá el contenido de la copia alterada, y de que lo confirme. | 4.2, RES-02, REG-04 | posterior |
| RF-71 | **Avisar que falta la copia de la nube personal:** el sistema debe informar al usuario cuando la copia de la bóveda que había en su nube personal ya no está, al sincronizar o al volver a conectarla, y conservar intactos la copia del dispositivo y sus cambios pendientes. | Misión, RES-03 | esencial |
| RF-72 | **Reponer la copia de la nube personal:** el sistema debe permitir que el usuario ponga la copia sana de un dispositivo en la nube personal cuando la que había ya no está, y no hacerlo sin su confirmación. | Misión, RES-03 | esencial |
| RF-73 | **Impedir que vuelva una frase maestra anterior:** el sistema debe exigir una frase maestra nueva antes de reemplazar o reponer la copia de la nube personal desde un dispositivo, si la frase maestra o el archivo-llave se cambió en otro y ese dispositivo aún usa lo anterior. Si no puede saberlo, debe preguntarlo al usuario; si el usuario no está seguro, debe exigirla también. | REG-08 | esencial |
| RF-55 | **Pedir la frase maestra nueva:** el sistema debe pedir la frase maestra nueva al sincronizar en los demás dispositivos después de un cambio, y conservar sus cambios pendientes. | 4.1 | esencial |
| RF-62 | **Resolver dos cambios de la frase maestra:** el sistema debe dejar la frase maestra que llegue primero a la nube personal cuando dos dispositivos la cambian por separado; en el otro, avisar que su cambio no quedó, pedir la frase vigente y conservar sus cambios pendientes. | 4.1, REG-04 | esencial |
| RF-61 | **Sincronizar un cambio del archivo-llave:** el sistema debe aplicar a un cambio del archivo-llave el mismo trato que a uno de la frase maestra: los demás dispositivos piden lo que ahora abre la bóveda, conservan sus cambios pendientes y, si dos lo cambian por separado, queda el primero que llegue a la nube personal. | 4.1, REG-04 | posterior |

## 2. Requisitos no funcionales

**Bóveda de referencia** para las medidas: 1.000 credenciales y 10.000 cambios en el historial.

| ID | Categoría | Requisito | Origen | Prioridad |
|----|-----------|-----------|--------|-----------|
| RNF-01 | Seguridad | Al inspeccionar cualquier copia guardada de la bóveda, en un dispositivo o en la nube personal, no se puede leer ningún dato de las credenciales, los grupos ni el historial de cambios. | REG-01 | esencial |
| RNF-02 | Seguridad | Después de usar y bloquear la bóveda, ningún archivo escrito por el sistema contiene un secreto descifrado. En un navegador web se comprueba lo mismo sobre lo que guarda el sistema, no sobre lo que guarde el equipo. | REG-02 | esencial |
| RNF-03 | Seguridad | Comprobar una frase maestra tarda al menos 0,5 segundos en el dispositivo donde se creó o se reforzó la bóveda, para frenar a quien intente adivinarla. | REG-07 | esencial |
| RNF-04 | Seguridad | Se considera débil una contraseña o frase maestra que, según una estimación, se adivina en menos de 100 billones (10^14) de intentos. | 2.1 | esencial |
| RNF-05 | Seguridad | La bóveda se bloquea tras 5 minutos sin uso. El usuario puede ajustar ese tiempo entre 1 y 30 minutos, pero no desactivarlo. | 4.1 | esencial |
| RNF-06 | Seguridad | El dato copiado se limpia a los 20 segundos. El usuario puede ajustar ese tiempo entre 10 y 60 segundos. En un navegador web, ese plazo se intenta cumplir, pero no se garantiza. En cualquier plataforma, si la limpieza falla, el aviso está a la vista cuando el usuario vuelve al sistema y el dato se limpia en su primera acción. | 2.1 | esencial |
| RNF-07 | Privacidad | El tamaño visible de la bóveda solo cambia por escalones. Dos bóvedas del mismo escalón tienen exactamente el mismo tamaño, aunque contengan distinta cantidad de credenciales. | REG-03 | esencial |
| RNF-08 | Privacidad | El sistema solo se comunica con la nube personal del usuario y no envía datos a ningún otro servicio. | Misión, RES-01 | esencial |
| RNF-09 | Integridad | Cambiar un solo byte en cualquier parte de una copia de la bóveda basta para que esa copia no se abra ni se una. | REG-05 | esencial |
| RNF-10 | Integridad | Si el sistema se cierra de golpe o el equipo se apaga mientras guarda, la bóveda abre después con todos los cambios que ya se habían confirmado al usuario. | Misión | esencial |
| RNF-11 | Rendimiento | La bóveda de referencia abre en 3 segundos o menos desde que el usuario entrega la frase maestra, en sus PC y en su teléfono. | 1.3, RES-04 | esencial |
| RNF-12 | Rendimiento | Una búsqueda en la bóveda de referencia muestra resultados en 0,2 segundos o menos. | 1.3 | esencial |
| RNF-13 | Rendimiento | Con conexión y la bóveda abierta, un cambio llega a la nube personal en 30 segundos o menos, y otro dispositivo con la bóveda abierta lo recibe en 2 minutos o menos. | 1.3 | esencial |
| RNF-14 | Portabilidad | El sistema funciona en Windows 11. | 1.3, 2.1 | esencial |
| RNF-15 | Portabilidad | El sistema funciona en Android 8 o superior. | 1.3, 2.1 | esencial |
| RNF-16 | Portabilidad | El sistema funciona en las dos últimas versiones principales de Chrome, Edge y Firefox. | 2.1 | posterior |
| RNF-17 | Portabilidad | Una bóveda guardada en una plataforma abre en las demás con el mismo contenido, sin convertirla. | Misión, RES-02 | esencial |
| RNF-18 | Privacidad | Después de quitar la bóveda de un dispositivo, al revisar lo que el sistema guardó en él no aparece la copia de la bóveda, el permiso de acceso a la nube personal, los cambios pendientes ni los ajustes. No incluye lo que el equipo haya guardado por su cuenta ni lo que se pueda rescatar del disco con herramientas de recuperación. | 2.1, REG-02 | posterior |

## 3. Glosario del dominio

| Término | Definición | No usar |
|---------|------------|---------|
| Bóveda | Conjunto cifrado de todas las credenciales del usuario, con sus grupos y su historial de cambios. Hay una sola. | Base de datos, contenedor, archivo de contraseñas |
| Copia de la bóveda | Ejemplar de la bóveda guardado en un dispositivo o en la nube personal. | Respaldo, réplica |
| Copia antigua | Copia que quedó fuera del alcance del sistema, como la de un dispositivo robado o una versión anterior en la nube personal. | Respaldo |
| Copia alterada | Copia dañada o modificada por algo distinto del sistema. | Copia corrupta |
| Copia sana | Copia de la bóveda que no está alterada. Puede no tener los cambios más recientes. | Copia buena, copia válida |
| Credencial | Datos para entrar a un servicio: título, usuario, contraseña, URL y notas. | Entrada, registro, cuenta, activo |
| Contraseña | Secreto de una credencial, con el que se entra a un servicio. No abre la bóveda. | Clave, password |
| Grupo | Conjunto de credenciales con el que el usuario las organiza. No contiene otros grupos. | Carpeta, categoría, etiqueta |
| Frase maestra | Secreto que el usuario memoriza y que abre la bóveda. | Contraseña maestra, clave maestra |
| Archivo-llave | Archivo opcional que, si se usa, se exige junto con la frase maestra. | Archivo de clave, key file |
| Secreto | Frase maestra, contenido del archivo-llave o cualquier dato de una credencial. | Dato sensible |
| Débil | Fácil de adivinar, según la medida de RNF-04. Se dice de una contraseña o de la frase maestra. | Insegura |
| Usuario | Única persona que usa el sistema y dueña de la bóveda. Como dato de una credencial, es el nombre con el que esa persona entra al servicio. | Cliente, titular |
| Dispositivo | Equipo desde el que el usuario abre la bóveda. | Terminal, cliente |
| Nube personal | Cuenta de Google Drive del usuario, donde vive la copia remota. | Servidor, remoto |
| Bloquear | Cerrar la bóveda de modo que haga falta la frase maestra para volver a abrirla. | Cerrar sesión |
| Cambio | Alta, modificación, borrado o eliminación definitiva hecha en un dispositivo. | Evento, edición |
| Cambios pendientes | Cambios de un dispositivo que aún no llegan a la nube personal. | Cola |
| Historial de cambios | Todos los cambios hechos en la bóveda desde que se creó, salvo lo eliminado para siempre. | Registro, log, papelera |
| Valor anterior | Valor que tuvo un dato de una credencial antes del actual. | Versión |
| Sincronizar | Enviar los cambios propios a la nube personal, recibir los de otros dispositivos y unirlos. | Respaldar, subir |
| Unir | Combinar los cambios hechos por separado en varios dispositivos. | Fusionar, mezclar |
| Borrar | Quitar de la vista una credencial o un grupo. Una credencial borrada se puede recuperar desde el historial de cambios. | Eliminar, a secas |
| Eliminar para siempre | Quitar una credencial o sus valores anteriores también del historial de cambios, sin vuelta atrás. Su nombre es "eliminación definitiva". | Borrar, purgar |
| Quitar la bóveda | Retirar de un dispositivo todo lo que el sistema guardó en él, incluidas su copia de la bóveda y su conexión con la nube personal. Las demás copias siguen igual. | Borrar la bóveda, eliminar la bóveda, cerrar sesión |
| Importar | Traer una sola vez las credenciales de KeePass2. | Migrar, sincronizar con KeePass2 |

## Dudas abiertas

Sin dudas abiertas
