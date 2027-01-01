---
estado: aprobado
actualizado: 2026-12-31
aprobado: 2026-12-31
pasos-completados: []
---

# Modelo de dominio y estado: WhiteLightPass

> Define qué información maneja el sistema, cómo se relaciona y cómo cambia. Parte de la [definición del sistema](../domain/definition/system-definition-document.md) y de los [requisitos](../domain/definition/requirements-specification.md).

## 1. Convenciones de datos

- **Fechas y horas:** se guardan en UTC, con milisegundos, y se muestran en la hora local del dispositivo.
- **Valores vacíos:** un dato de texto sin valor se guarda como texto vacío. Un sí/no nunca queda vacío. Una referencia opcional vacía significa "ninguno".
- **Valores exactos:** los textos se guardan tal como se escribieron, sin quitar espacios ni cambiar mayúsculas. Las duraciones son enteros, en la unidad que indica el nombre del campo.
- **Identificadores:** se crean al azar en cada dispositivo, sin conexión y sin repetirse. No cambian, no se reutilizan y no revelan nada del contenido.
- **Límites de texto:** se cuentan en caracteres. Lo que los supera se rechaza con un aviso y nunca se recorta. En la importación, esa credencial aparece entre las que no se importaron (RF-40).
- **Datos sensibles:** se marcan con `[sensible]` en el comentario del campo.

## 2. Entidades

Conceptos de la definición (3.1 y 3.2) que no son entidades, y por qué:

- **Frase maestra y archivo-llave:** abren la bóveda, pero su contenido nunca se guarda (REG-02, REG-07). La bóveda solo registra si se exige un archivo-llave.
- **Borrado y eliminación definitiva:** son tipos de cambio. La marca sin contenido que deja una eliminación definitiva es ese mismo cambio.
- **Historial de cambios:** es el conjunto de todos los cambios de la bóveda.
- **Valor anterior:** se obtiene de los cambios de una credencial.
- **Cambios pendientes:** son cambios que el dispositivo señala como no enviados.

Tampoco lo son la **nube personal**, que es un agente externo (la conexión con ella es un dato del dispositivo), ni el **resultado de la importación** (RF-40), que se muestra y no se guarda.

REG-06 no se asigna a ninguna entidad: trata de cómo se genera una contraseña, no de un dato guardado.

### 2.1. Bóveda

- **Qué representa:** el conjunto cifrado de todas las credenciales del usuario, con sus grupos y su historial de cambios. Incluye cómo está protegida: si exige un archivo-llave, qué tan reforzada está y qué cambio de protección es el vigente.
- **Origen:** definición 3.1, RES-02, RF-01, RF-02, RF-09, RF-10, RF-12, RF-55 a RF-62, RF-65.
- **Reglas que hace cumplir:** REG-01, REG-03, REG-05, REG-07, REG-08.

```text
entidad Bóveda {
  id:                 identificador  obligatorio, único         // Distingue esta bóveda de otra que ya exista en la nube personal (RF-65).
  exigeArchivoLlave:  si-no          obligatorio, inicial = no  // Si es sí, el archivo-llave se exige junto con la frase maestra.
  nivelProteccion:    entero         obligatorio, inicial = 1   // Resistencia contra quien intente adivinar la frase maestra (RF-12). Nunca baja.
  proteccion:         identificador  obligatorio, único         // Se renueva al cambiar la frase maestra o el archivo-llave, o al reforzar la protección.
  numeroProteccion:   entero         obligatorio, inicial = 1   // Al renovar proteccion, queda uno por encima del mayor que el dispositivo conozca: este o su numeroSinAdoptar (2.5). Permite reconocer una copia antigua en la nube personal, que no reemplaza a la vigente (REG-08). Ver 5.4.
}
```

Un cambio de protección no es un cambio del historial. Si dos dispositivos la cambian por separado, queda la primera que llega a la nube personal (RF-61, RF-62).

### 2.2. Credencial

- **Qué representa:** los datos para entrar a un servicio: título, usuario, contraseña, URL y notas.
- **Origen:** definición 3.1, RF-15 a RF-19, RF-22, RF-28, RF-29, RF-37.
- **Reglas que hace cumplir:** ninguna propia; sus datos quedan cubiertos por las de Bóveda y Cambio.

```text
entidad Credencial {
  id:          identificador     obligatorio, único            // Identifica la credencial en todos los dispositivos.
  titulo:      texto             opcional                      // [sensible] Hasta 500 caracteres. Se puede repetir.
  usuario:     texto             opcional                      // [sensible] Nombre con el que se entra al servicio. Hasta 500 caracteres.
  contraseña:  texto             opcional                      // [sensible] Hasta 1.000 caracteres.
  url:         texto             opcional                      // [sensible] Hasta 2.000 caracteres. No se exige un formato.
  notas:       texto             opcional                      // [sensible] Hasta 10.000 caracteres. Admite varias líneas.
  grupo:       -> Grupo          opcional                      // Vacío: sin grupo. Si el grupo está borrado, la credencial se trata como sin grupo.
  estado:      EstadoCredencial  obligatorio, inicial = ACTIVA // Ver sección 5.
}
```

Al menos uno de los cinco datos de texto debe tener valor, salvo en una credencial ELIMINADA, que no conserva ninguno. Todos los campos, salvo `id`, son el resultado de aplicar los cambios de la credencial. Se describen aquí porque son lo que el usuario ve; si no coincidieran, mandan los cambios.

### 2.3. Grupo

- **Qué representa:** un conjunto de credenciales con el que el usuario las organiza. No contiene otros grupos.
- **Origen:** definición 3.1, RF-20 a RF-22, RF-38, RF-63.
- **Reglas que hace cumplir:** ninguna propia; sus datos quedan cubiertos por las de Bóveda y Cambio.

```text
entidad Grupo {
  id:      identificador  obligatorio, único            // Identifica el grupo en todos los dispositivos.
  nombre:  texto          obligatorio                   // [sensible] De 1 a 500 caracteres. No se repite entre grupos activos, sin distinguir mayúsculas.
  estado:  EstadoGrupo    obligatorio, inicial = ACTIVO // Ver sección 5.
}
```

Igual que en la credencial, `nombre` y `estado` son el resultado de aplicar los cambios del grupo.

Si al unir copias o al pasar una segunda bóveda (RF-65) quedan dos grupos activos con el mismo nombre, se juntan en uno: se conserva el que se creó primero, las credenciales del otro pasan a él y el otro se borra. Todo queda registrado como cambios.

### 2.4. Cambio

- **Qué representa:** un alta, una modificación, un borrado o una eliminación definitiva de una credencial o de un grupo, hecha en un dispositivo. Los cambios forman el historial y permiten unir las copias.
- **Origen:** definición 3.1 y 3.2, RF-26 a RF-32, RF-45 a RF-53.
- **Reglas que hace cumplir:** REG-04, REG-09.

```text
entidad Cambio {
  id:                 identificador          obligatorio, único  // Identifica el cambio en todas las copias; al unir, evita aplicarlo dos veces.
  tipo:               TipoCambio             obligatorio         // Ver sección 4.
  credencial:         -> Credencial          opcional            // Credencial afectada. Todo cambio tiene credencial o grupo, nunca ambos.
  grupo:              -> Grupo               opcional            // Grupo afectado.
  momento:            fecha-hora             obligatorio         // Hora del dispositivo, pero siempre posterior a la de todo cambio que ya conocía.
  anteriores:         lista<-> Cambio>       obligatorio         // Últimos cambios del mismo elemento que el dispositivo conocía. Vacía en un alta. Permite saber si un borrado se hizo sin conocer una modificación (RF-51). En el borrado de un grupo incluye también los de las credenciales que estaban en él. No cita eliminaciones definitivas.
  valores:            lista<Valor>           obligatorio         // Solo los datos que se fijan. Vacía en borrados y eliminaciones definitivas.
  valoresEliminados:  lista<ValorEliminado>  obligatorio         // Valores anteriores que se quitan para siempre (RF-30). Vacía en los demás tipos.
}

parte Valor {                                                    // Existe solo dentro de un cambio.
  dato:       DatoModificable  obligatorio                       // Qué dato se fija. Ver sección 4.
  contenido:  texto            opcional                          // [sensible] Valor nuevo. Para el dato GRUPO, el id del grupo, o vacío si queda sin grupo.
}

parte ValorEliminado {                                           // Existe solo dentro de un cambio. No guarda el contenido.
  cambio:  -> Cambio        obligatorio                          // Cambio del que se quita el valor.
  dato:    DatoModificable  obligatorio                          // Dato que se quita. Nunca es un valor actual.
}
```

- **Valor más reciente:** es el del cambio con `momento` mayor. Si coinciden, decide el `id`, para que todos los dispositivos lleguen al mismo resultado.
- **Un cambio no se modifica después de hecho.** Solo una eliminación definitiva le quita contenido.
- **Un cambio no guarda en qué dispositivo se hizo:** ningún requisito lo necesita.

### 2.5. Dispositivo

- **Qué representa:** un equipo desde el que el usuario abre la bóveda, con su propia copia si ya la tiene, su conexión con la nube personal, sus ajustes de bloqueo y de limpieza de lo copiado, y si queda un dato copiado por limpiar.
- **Origen:** definición 3.1, RF-07, RF-08, RF-24, RF-41 a RF-48, RF-54, RF-55, RF-62, RF-66 a RF-78, RNF-05, RNF-06, RNF-18.
- **Reglas que hace cumplir:** REG-02, REG-08.

```text
entidad Dispositivo {
  acceso:                EstadoAcceso      obligatorio, inicial = SIN_BOVEDA    // Ver 5.3. ABIERTA nunca se guarda: al iniciar el sistema, la bóveda está BLOQUEADA.
  conexion:              EstadoConexion    obligatorio, inicial = SIN_CONECTAR  // Ver 5.4.
  minutosBloqueo:        entero            obligatorio, inicial = 5   // Tiempo sin uso antes de bloquear. De 1 a 30.
  segundosLimpieza:      entero            obligatorio, inicial = 20  // Tiempo antes de limpiar lo copiado. De 10 a 60.
  copiadoPorLimpiar:     si-no             obligatorio, inicial = no  // Sí: el sistema copió un dato y todavía no consta que se haya limpiado. No guarda el contenido, ni qué dato es, ni de qué credencial.
  accesoNube:            texto             opcional                   // [sensible] Permiso que da la nube personal a este dispositivo. Vacío si no está conectado.
  proteccionConfirmada:  identificador     opcional                   // Última proteccion que este dispositivo usó y que estaba también en la nube personal. Si la de la nube ya es otra, alguien la cambió antes.
  numeroConfirmado:      entero            opcional                   // numeroProteccion de proteccionConfirmada. Si el de la nube es menor, esa copia es antigua. Vacío si proteccionConfirmada lo está.
  numeroSinAdoptar:      entero            opcional                   // numeroProteccion que este dispositivo vio en la nube personal y todavía no usa. Con valor, sabe que lo que abre su copia ya se cambió en otro dispositivo (RF-73).
  pendientes:            lista<-> Cambio>  obligatorio                // Cambios que aún no llegan a la nube personal. Vacía si no hay. Se guarda para poder mostrarlos sin conexión (RF-47).
}
```

- **`numeroSinAdoptar` se conserva** aunque la nube personal se desconecte, o su copia falte o se altere. Se vacía al quitar la bóveda del dispositivo, y también cuando el dispositivo adopta una protección de la nube con ese número o uno mayor, o cuando su copia queda como la vigente en la nube con una frase maestra nueva.
- **`copiadoPorLimpiar` se guarda** para que un cierre de golpe no haga olvidar que quedó un dato copiado (RF-77, RF-78, RNF-06):
  - **Pasa a sí** justo antes de copiar. Si se marcara después, un cierre de golpe entre los dos pasos dejaría el dato copiado sin que el sistema lo supiera. Si la copia no llega a hacerse, vuelve al valor que tenía.
  - **Sigue en sí** si la limpieza falla o si el usuario copia otro dato desde el sistema.
  - **Vuelve a no** cuando el dato se limpia, o cuando se comprueba que el usuario copió otra cosa después.
  - **No dice si el plazo ya venció.** Mientras el sistema funciona, lo sabe sin guardarlo. Si al iniciar encuentra el valor en sí, da el plazo por vencido: avisa y limpia en la primera acción del usuario.
  - **No depende de la bóveda:** se conserva al bloquearla, al empezar una nueva o al pasar a otra.
- **Al empezar una bóveda nueva o pasar a otra,** `proteccionConfirmada`, `numeroConfirmado` y `numeroSinAdoptar` de la anterior se vacían, porque no sirven para comparar con otra bóveda.
- **Al quitar la bóveda del dispositivo** (RF-74) no queda en él ningún dato de esta entidad, tampoco los ajustes ni `accesoNube` (RNF-18). Si se vuelve a usar el sistema, empieza con los datos iniciales de 6.1. Antes se intenta enviar los `pendientes`; los que no se puedan enviar se pierden, si el usuario lo confirma (RF-75).

Estos datos viven solo en el dispositivo: no se sincronizan y los demás no los conocen. Por eso no tiene identificador: cada equipo solo se conoce a sí mismo.

## 3. Relaciones

| Entidad origen | Cardinalidad | Entidad destino | Relación | Al eliminar el origen |
|----------------|--------------|-----------------|----------|-----------------------|
| Bóveda | 1 : N | Credencial | contiene | La bóveda no se elimina, con tres excepciones: una segunda bóveda desaparece cuando todo su contenido ya pasó a la existente (RF-65), una sin copias sanas se pierde con todo su contenido cuando el usuario empieza una nueva en su lugar (RF-70), y una cuya única copia estaba en un dispositivo se pierde cuando el usuario la quita de él, después de la advertencia (RF-76). |
| Bóveda | 1 : N | Grupo | contiene | Igual que la anterior. |
| Bóveda | 1 : N | Cambio | conserva en su historial | Igual que la anterior. |
| Bóveda | 0..1 : N | Dispositivo | tiene una copia en | Un dispositivo puede no tener bóveda todavía (SIN_BOVEDA, ver 5.3). Al eliminarla, igual que la anterior; el dispositivo pasa a tener la bóveda existente o la nueva, o queda sin bóveda si el usuario la quitó. Quitar la bóveda de un dispositivo no la elimina mientras quede otra copia: la de la nube personal y las de los demás dispositivos no se tocan (RF-74). |
| Grupo | 0..1 : N | Credencial | organiza | Al borrar el grupo, sus credenciales se conservan y quedan sin grupo (RF-63). Si otro dispositivo, sin conocer el borrado, le cambió el nombre o le agregó credenciales, el grupo se conserva. |
| Credencial | 1 : N | Cambio | es afectada por | Al borrarla, se conservan sus cambios. Al eliminarla para siempre, se quitan todos y queda solo la marca sin contenido (RF-29). |
| Grupo | 1 : N | Cambio | es afectado por | Al borrarlo, se conservan sus cambios. Un grupo no se elimina para siempre. |
| Grupo | 0..1 : N | Cambio | es el valor fijado en | Al borrar el grupo, el cambio se conserva igual. |
| Cambio | N : M | Cambio | conoce como anterior a | Un cambio solo se quita al eliminar para siempre su credencial. Se quitan también las citas a él, incluidas las de los cambios pendientes. |
| Cambio | N : M | Cambio | quita valores de | Los cambios afectados se conservan sin esos valores. |
| Dispositivo | 1 : N | Cambio | tiene pendientes | Si se pierde el dispositivo, se pierden sus cambios pendientes. Si se quita de él la bóveda, se pierden solo los que no se pudieron enviar, con la confirmación del usuario (RF-75). Los ya enviados siguen en la bóveda. |

## 4. Catálogos

```text
catálogo TipoCambio {
  ALTA                    // Crea una credencial o un grupo, también al importar.
  MODIFICACION            // Fija uno o más datos. Sin valores, solo recupera una credencial borrada (RF-28).
  BORRADO                 // Quita de la vista una credencial o un grupo.
  ELIMINACION_CREDENCIAL  // Quita para siempre una credencial y todos sus cambios. Solo queda este, como marca (RF-29).
  ELIMINACION_VALORES     // Quita para siempre valores anteriores de una credencial (RF-30). No altera su estado.
}

catálogo DatoModificable {
  TITULO      // De una credencial.
  USUARIO     // De una credencial.
  CONTRASEÑA  // De una credencial.
  URL         // De una credencial.
  NOTAS       // De una credencial.
  GRUPO       // De una credencial: el grupo en que está.
  NOMBRE      // De un grupo.
}

catálogo EstadoCredencial {
  ACTIVA     // El usuario la ve y la usa.
  BORRADA    // Fuera de la vista. Se puede recuperar.
  ELIMINADA  // Eliminada para siempre. Solo conserva su id, sin ningún dato.
}

catálogo EstadoGrupo {
  ACTIVO   // El usuario lo ve y lo usa.
  BORRADO  // Fuera de la vista. Sus credenciales se tratan como sin grupo.
}

catálogo EstadoAcceso {
  SIN_BOVEDA      // El dispositivo no tiene una copia de la bóveda.
  BLOQUEADA       // Hay una copia y hace falta la frase maestra, y el archivo-llave si se usa.
  ABIERTA         // El usuario puede consultar y cambiar el contenido.
  COPIA_ALTERADA  // La copia de este dispositivo está alterada: no se abre ni se une.
  QUITANDO        // El usuario confirmó quitar la bóveda y falta terminar de quitar lo guardado. No se abre ni sincroniza.
}

catálogo EstadoConexion {
  SIN_CONECTAR       // No hay una nube personal conectada.
  CONECTADA          // Sincroniza sin que el usuario intervenga.
  ESPERA_PROTECCION  // La nube personal tiene otra protección: falta que el usuario entregue lo que ahora abre la bóveda. No sincroniza.
  NUBE_ALTERADA      // La copia de la nube personal está alterada: no se une ni se reemplaza sin el usuario. No sincroniza.
  NUBE_SIN_COPIA     // La copia que había en la nube personal ya no está: no se repone sin el usuario. No sincroniza.
}
```

No tener conexión a internet no es un estado: el dispositivo sigue `CONECTADA`, conserva sus cambios pendientes y reintenta (RF-48).

## 5. Ciclos de vida

Bóveda y Cambio no tienen estados: la bóveda se comporta igual desde que se crea y un cambio no varía después de hecho. Que la bóveda esté abierta o bloqueada depende de cada dispositivo.

### 5.1. Credencial

- **Estado inicial:** ACTIVA
- **Estados finales:** ELIMINADA

| Desde | Evento | Hacia | Condición |
|-------|--------|-------|-----------|
| (nueva) | El usuario la crea o la importa | ACTIVA | Tiene al menos un dato de texto. |
| ACTIVA | El usuario la modifica o la mueve de grupo | ACTIVA | Conserva al menos un dato de texto. |
| ACTIVA | El usuario la borra | BORRADA | Ninguna. |
| BORRADA | El usuario la recupera | ACTIVA | Ninguna. Vuelve a su grupo si sigue activo; si no, queda sin grupo. |
| BORRADA | Al unir, llega una modificación que el borrado no conocía | ACTIVA | RF-51. |
| ACTIVA o BORRADA | El usuario elimina valores anteriores para siempre | El mismo | El usuario confirma (RF-31). |
| ACTIVA o BORRADA | El usuario la elimina para siempre | ELIMINADA | El usuario confirma (RF-31). |
| ACTIVA o BORRADA | Al unir, llega su eliminación definitiva | ELIMINADA | Siempre gana. Si había cambios que la eliminación no conocía, se avisa al usuario (RF-52). |

El estado se obtiene de los últimos cambios de la credencial: los que ningún otro cita como anterior. Para esto se ignoran las eliminaciones de valores, como si no existieran. Está `ACTIVA` si alguno es un alta o una modificación, y `BORRADA` si todos son borrados.

### 5.2. Grupo

- **Estado inicial:** ACTIVO
- **Estados finales:** ninguno

| Desde | Evento | Hacia | Condición |
|-------|--------|-------|-----------|
| (nuevo) | El usuario lo crea o llega en la importación | ACTIVO | El nombre no se repite entre grupos activos. En la importación, si ya existe uno igual, se usa ese. |
| ACTIVO | El usuario le cambia el nombre | ACTIVO | El nombre nuevo no se repite entre grupos activos. |
| ACTIVO | El usuario lo borra | BORRADO | Ninguna. |
| ACTIVO | Al unir, se junta con otro del mismo nombre | BORRADO | Es el más nuevo de los dos; sus credenciales activas pasaron al otro. Las borradas no se mueven, porque ese cambio las recuperaría. |
| BORRADO | Al unir, llega un cambio de nombre o una credencial agregada que el borrado no conocía | ACTIVO | Vuelve con las credenciales que tenía, salvo las que ya se movieron a otro grupo. |

El usuario no puede recuperar a mano un grupo borrado: ningún requisito lo pide. Puede crear otro con el mismo nombre.

### 5.3. Dispositivo: acceso a la bóveda

- **Estado inicial:** SIN_BOVEDA
- **Estados finales:** ninguno

| Desde | Evento | Hacia | Condición |
|-------|--------|-------|-----------|
| SIN_BOVEDA | El usuario crea la bóveda | ABIERTA | Se le ofreció antes buscar una en la nube personal (RF-64) y se le advirtió que no hay recuperación (RF-03). Si la copia de la nube está alterada, rigen además las condiciones de RF-70. |
| SIN_BOVEDA | Obtiene la bóveda de la nube personal | BLOQUEADA | La copia llegó completa. Si se interrumpe, sigue SIN_BOVEDA. |
| BLOQUEADA | El usuario entrega lo que abre la bóveda | ABIERTA | Es correcto y la copia no está alterada. |
| BLOQUEADA | Al abrirla, se descubre que la copia está alterada | COPIA_ALTERADA | Se informa al usuario (RF-06). |
| COPIA_ALTERADA | El usuario la reemplaza por la de la nube personal | BLOQUEADA | La de la nube está sana y llegó completa, y el usuario confirmó que se pierden los cambios que solo estaban aquí (RF-67, RF-69). Los pendientes quedan vacíos. |
| COPIA_ALTERADA | El reemplazo se cancela, falla o se interrumpe | COPIA_ALTERADA | La copia alterada no se toca hasta tener completa la sana. |
| COPIA_ALTERADA | El usuario empieza con una bóveda nueva | ABIERTA | No se conoce ninguna copia sana, se le advirtió que revise sus demás dispositivos y su nube personal, y confirmó que pierde el contenido (RF-70). |
| BLOQUEADA | El usuario falla al abrirla | BLOQUEADA | Puede volver a intentarlo, sin límite de intentos (RF-05). |
| ABIERTA | El usuario la bloquea, pasa el tiempo sin uso o se cierra el sistema | BLOQUEADA | Los cambios confirmados ya están guardados (RNF-10). |
| ABIERTA, BLOQUEADA o COPIA_ALTERADA | El usuario quita la bóveda de este dispositivo | QUITANDO | Se cumple la regla para quitar la bóveda, abajo. |
| ABIERTA, BLOQUEADA o COPIA_ALTERADA | El usuario cancela antes de confirmar | El mismo | No se quita nada. Los cambios que ya se enviaron quedan enviados. |
| QUITANDO | Termina de quitarse lo guardado | SIN_BOVEDA | No queda nada de lo que el sistema guardó (RNF-18). Antes se cumple la regla de lo copiado al quitar, abajo. |
| QUITANDO | El proceso falla o se interrumpe | QUITANDO | No se puede cancelar. Al volver a iniciar el sistema, se termina antes de permitir otra cosa. |
| SIN_BOVEDA | El usuario quita lo que quede guardado, como la conexión o los ajustes | SIN_BOVEDA | No hay copia ni cambios que perder. Se cumple la regla de lo copiado al quitar, abajo. |

**Regla para quitar la bóveda.** Antes de pasar a QUITANDO (RF-74 a RF-76):

- **Cambios pendientes:** si la bóveda está ABIERTA y el dispositivo CONECTADA, se intenta enviarlos. En los demás casos no se pueden enviar: si está BLOQUEADA, se ofrece abrirla antes; con COPIA_ALTERADA no hay forma. Si queda alguno, se dice cuántos se perderán y el usuario debe confirmarlo.
- **Única copia:** si no se puede comprobar en ese momento que hay una copia sana de esta bóveda en la nube personal, se advierte que puede perderse para siempre y el usuario debe confirmarlo. Pasa sin conexión a internet, o si la conexión está SIN_CONECTAR, NUBE_ALTERADA o NUBE_SIN_COPIA.
- **Sin frase maestra:** quitar la bóveda no exige entregarla, porque no muestra ningún secreto.

**Regla de lo copiado al quitar.** Si `copiadoPorLimpiar` está en sí cuando el usuario confirma que quita la bóveda o lo que quede guardado:

- **Se limpia en ese momento,** sin esperar el plazo.
- **Si la limpieza falla,** se termina de quitar todo igual y se avisa al usuario que el dato puede seguir copiado, para que copie otra cosa encima. El sistema ya no lo recuerda ni lo vuelve a intentar.
- **`copiadoPorLimpiar` es lo último que se quita.** Así, si el proceso se interrumpe, al volver a iniciar el sistema todavía se intenta limpiar.

### 5.4. Dispositivo: conexión con la nube personal

- **Estado inicial:** SIN_CONECTAR
- **Estados finales:** ninguno

| Desde | Evento | Hacia | Condición |
|-------|--------|-------|-----------|
| SIN_CONECTAR | El usuario conecta la nube personal | CONECTADA | En la nube está la misma bóveda; o no hay ninguna y no había una copia, según la regla de abajo; o hay una y el dispositivo no tiene bóveda o la suya está alterada. |
| SIN_CONECTAR | El usuario conecta la nube personal y la copia que había ya no está | NUBE_SIN_COPIA | Había una copia, según la regla de abajo. Se informa al usuario (RF-71). |
| SIN_CONECTAR | El usuario conecta una nube personal con otra bóveda | CONECTADA | Aceptó pasar su contenido, abrió la de la nube y todo llegó a ella (RF-65). |
| SIN_CONECTAR | El paso a la otra bóveda se cancela, falla o se interrumpe | SIN_CONECTAR | La bóveda del dispositivo queda intacta (RF-66). |
| CONECTADA o ESPERA_PROTECCION | Al sincronizar, encuentra en la nube otra bóveda | SIN_CONECTAR | Ocurre si dos dispositivos crean la suya casi a la vez, o si en otro se empezó una bóveda nueva (RF-70). Se avisa y se ofrece RF-65. |
| CONECTADA | Al sincronizar, el dispositivo tiene una protección nueva sin enviar | CONECTADA | La de la nube sigue siendo `proteccionConfirmada`. La copia de la nube se reemplaza y la protección nueva queda confirmada. |
| CONECTADA | Al sincronizar, la protección de la nube ya es otra | ESPERA_PROTECCION | No es `proteccionConfirmada` y su número no es menor que `numeroConfirmado`. Si también la había cambiado aquí, se avisa que ese cambio no quedó (RF-62). |
| ESPERA_PROTECCION | El usuario entrega lo que ahora abre la bóveda | CONECTADA | Es correcto. El dispositivo adopta la protección vigente y envía sus cambios pendientes. |
| ESPERA_PROTECCION | El usuario no lo entrega o falla | ESPERA_PROTECCION | Su copia sigue abriendo con lo anterior y admite cambios, que quedan pendientes (RF-55). |
| CONECTADA | Al sincronizar, la protección de la nube es más antigua que la confirmada | CONECTADA | Su número es menor que `numeroConfirmado`. El dispositivo vuelve a poner su copia, que es la vigente, y avisa al usuario. Los cambios que solo estaban en la antigua llegan desde el dispositivo que los hizo, cuando el usuario entregue en él lo que ahora abre la bóveda. |
| SIN_CONECTAR, CONECTADA, ESPERA_PROTECCION o NUBE_SIN_COPIA | Al conectar o sincronizar, la copia de la nube está alterada | NUBE_ALTERADA | Se informa al usuario. La copia del dispositivo no se toca (RF-54). |
| NUBE_ALTERADA | El usuario la reemplaza por la de este dispositivo | CONECTADA | La bóveda está ABIERTA aquí, el usuario confirmó que se pierden los cambios que solo estaban en la nube (RF-68, RF-69) y se cumple la regla de la frase anterior, abajo. |
| NUBE_ALTERADA | El reemplazo se cancela, falla o se interrumpe | NUBE_ALTERADA | El usuario puede volver a intentarlo. |
| NUBE_ALTERADA | La copia de la nube vuelve a estar sana, porque otro dispositivo la reemplazó | CONECTADA | Después rigen las filas de CONECTADA: puede haber otra protección u otra bóveda. |
| NUBE_ALTERADA | El usuario empieza con una bóveda nueva | CONECTADA | El dispositivo está SIN_BOVEDA o con COPIA_ALTERADA, y se cumple RF-70. La nueva reemplaza también la copia de la nube. |
| CONECTADA, ESPERA_PROTECCION o NUBE_ALTERADA | Al sincronizar, la copia que había en la nube ya no está | NUBE_SIN_COPIA | El dispositivo tiene una copia, sana o alterada, y había otra en la nube, según la regla de abajo. Se informa al usuario; la copia del dispositivo y sus cambios pendientes no se tocan (RF-71). |
| NUBE_ALTERADA | Al sincronizar, la copia alterada de la nube ya no está | CONECTADA | El dispositivo está SIN_BOVEDA: no tiene nada que reponer. Se informa al usuario. |
| NUBE_SIN_COPIA | El usuario repone la copia con la de este dispositivo | CONECTADA | La bóveda está ABIERTA aquí, la nube sigue sin copia en ese momento, el usuario confirmó (RF-72) y se cumple la regla de la frase anterior, abajo. |
| NUBE_SIN_COPIA | La reposición se cancela, falla o se interrumpe | NUBE_SIN_COPIA | El usuario puede volver a intentarlo. Una copia a medias en la nube no cuenta como copia. |
| NUBE_SIN_COPIA | Vuelve a haber una copia sana en la nube, porque otro dispositivo la repuso o el usuario la recuperó | CONECTADA | Después rigen las filas de CONECTADA: puede haber otra protección, una más antigua u otra bóveda. |
| NUBE_SIN_COPIA | El usuario empieza con una bóveda nueva | CONECTADA | El dispositivo está con COPIA_ALTERADA y se cumple RF-70. La nueva queda también en la nube. |
| ESPERA_PROTECCION | El usuario reemplaza la copia alterada de este dispositivo por la de la nube | CONECTADA | La copia que llega ya trae la protección vigente. |
| CONECTADA, ESPERA_PROTECCION, NUBE_ALTERADA o NUBE_SIN_COPIA | El usuario desconecta la nube o esta retira el permiso | SIN_CONECTAR | La copia y los cambios pendientes se conservan (RF-42). |
| Cualquiera | El usuario quita la bóveda de este dispositivo o, si no la tiene, lo que quede guardado | SIN_CONECTAR | Se cumple lo que indica 5.3. Se quita `accesoNube`; la copia de la nube no se toca (RF-74). |

**Cuándo había una copia.** El dispositivo sabe que había una copia en la nube personal si `proteccionConfirmada` o `numeroSinAdoptar` tienen valor, o si estaba en NUBE_ALTERADA. Si no, es la primera vez que la bóveda llega a la nube y se envía sin preguntar. La copia solo falta cuando la nube responde que no la tiene: si no responde o no hay conexión, el estado no cambia (RF-48).

**Regla de la frase anterior.** Antes de reemplazar una copia alterada de la nube personal o de reponer la que falta, el sistema evita que vuelva a servir una frase maestra o un archivo-llave que ya se cambió (REG-08, RF-73):

- Si `numeroSinAdoptar` tiene valor, el dispositivo sabe que la protección cambió y exige elegir una frase maestra nueva, distinta de la que abre su copia. Eso renueva la protección.
- Si está vacío, pregunta al usuario si cambió la frase maestra o el archivo-llave en otro dispositivo. Si responde que sí o que no está seguro, exige lo mismo. Si responde que no, sigue con la frase maestra actual.

Si otro dispositivo tenía una protección con un número mayor, que este no llegó a ver, al sincronizar vuelve a poner la suya y avisa, como indica la fila de la protección más antigua. Este dispositivo pasa entonces a ESPERA_PROTECCION y conserva sus cambios.

Un dispositivo con COPIA_ALTERADA no envía ni une cambios, sea cual sea su conexión. Si después de empezar una bóveda nueva aparece un dispositivo con una copia sana de la anterior, la encuentra como otra bóveda y se le ofrece pasar su contenido (RF-65).

Al sincronizar se comparan los cambios de las dos copias: todo el que falte en la nube personal vuelve a quedar pendiente, aunque ya se hubiera enviado.

## 6. Datos iniciales y retención

### 6.1. Datos iniciales

- **Bóveda, Credencial, Grupo y Cambio:** ninguno. La bóveda nace vacía, sin grupos de ejemplo.
- **Dispositivo:** uno, con bloqueo a los 5 minutos, limpieza a los 20 segundos, nada copiado por limpiar, SIN_BOVEDA y SIN_CONECTAR.

### 6.2. Volumen y retención

- **Volumen esperado:** el de la bóveda de referencia, 1.000 credenciales y 10.000 cambios, con decenas de grupos y menos de diez dispositivos.
- **Retención:** todo se conserva sin límite de tiempo. Solo una eliminación definitiva quita contenido, y su marca se conserva siempre, para que lo eliminado no reaparezca (REG-09).

## Dudas abiertas

Sin dudas abiertas
