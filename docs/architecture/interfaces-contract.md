---
estado: aprobado
actualizado: 2026-12-31
aprobado: 2026-12-31
pasos-completados: []
---

# Contrato de interfaces: WhiteLightPass

> Define cómo se interactúa con el sistema: qué recibe y qué responde. Parte de los [requisitos](../domain/definition/requirements-specification.md) y del [modelo de dominio](./domain-and-state-model.md). La forma técnica de cada interacción se decide en el [blueprint](./architecture-blueprint.md).

## 1. Canales

| Canal | Tipo | Quién lo usa | Para qué |
|-------|------|--------------|----------|
| Aplicación | persona en pantalla | Usuario | Usar la bóveda desde un dispositivo con Windows o Android. |
| Navegador web | persona en pantalla | Usuario | Usar la bóveda en emergencias o en equipos ajenos. |
| Nube personal | otro sistema | El sistema, con el permiso del usuario | Leer y guardar la copia remota de la bóveda cifrada. |
| Archivo de KeePass2 | otro sistema | Usuario, que elige el archivo | Entregar una sola vez las credenciales que se importan. |
| Otra aplicación | otro sistema | La aplicación en la que el usuario quiere entrar | Recibir un dato copiado o autocompletado. |
| Tarea automática | tarea programada | El sistema | Bloquear por inactividad, limpiar lo copiado, sincronizar y terminar de quitar la bóveda de un dispositivo si el proceso se interrumpió. |

## 2. Permisos

Hay un solo usuario, así que no hay datos de otra persona que proteger dentro del sistema. Lo que se puede hacer depende de quién lo pide y de si la bóveda está abierta en ese dispositivo.

- **Usuario, con la bóveda abierta:** puede hacer todo lo que permite el estado de su dispositivo.
- **Usuario, desde el navegador web:** puede hacer lo mismo que en la aplicación, con los mismos límites según esté abierta o no la bóveda, menos importar desde KeePass2 y autocompletar en otra aplicación. Allí los datos se copian.
- **Usuario, sin la bóveda abierta:** no puede ver ni cambiar credenciales, grupos, historial ni ajustes. Solo puede consultar el estado del dispositivo, crear, obtener o abrir la bóveda, conectar o desconectar la nube personal, reemplazar la copia alterada de su dispositivo, empezar con una bóveda nueva cuando no hay copias sanas, saber si la frase maestra que elige es débil, quitar la bóveda del dispositivo y ver los pasos ante un dispositivo perdido. Quitar la bóveda no exige la frase maestra, porque no muestra ningún secreto.
- **Nube personal:** solo guarda y entrega la copia cifrada. No puede leer su contenido ni pedir nada al sistema.
- **KeePass2:** solo entrega credenciales. El sistema no cambia su archivo.
- **Otra aplicación:** solo recibe el dato que el usuario eligió. No puede buscar en la bóveda ni saber qué contiene. Para autocompletar, el usuario elige la credencial cada vez; nunca se entrega sola.
- **Tarea automática:** no puede eliminar para siempre por iniciativa propia, ni reemplazar una copia alterada, ni reponer la que falta, ni quitar la bóveda de un dispositivo. Solo termina de quitarla si el usuario ya lo había confirmado.

## 3. Interacciones

Dos requisitos no tienen una interacción propia, porque se cumplen dentro de las demás:

- **RF-26, conservar el historial:** todo cambio de una credencial o de un grupo queda en él.
- **RF-44, trabajar sin conexión:** toda interacción que no usa la nube personal funciona sin conexión.

Valen para todas las interacciones:

- **Tipos:** son los del modelo de dominio. Se agrega `archivo`: el contenido de un archivo que el usuario elige. Se usa y no se guarda. El archivo-llave es cualquier archivo no vacío que el usuario elija; el sistema no lo crea.
- **Confirmaciones:** los campos que empiezan por `acepta` dicen que el usuario leyó una advertencia y sigue adelante. Si falta uno que hace falta, no cambia nada y se responde ERR-FALTA-CONFIRMAR, con las advertencias en `detalle`.
- **Volver a pedir lo que abre la bóveda:** INT-07, INT-08 e INT-09 lo piden aunque esté abierta, para que alguien que encuentre el dispositivo abierto no pueda dejar fuera al usuario.
- **Todo o nada:** si una interacción termina en error, no cambia nada, salvo los cambios que ella misma indique para ese caso.
- **Guardado:** una interacción que cambia algo solo responde bien cuando el cambio ya quedó guardado en el dispositivo (RNF-10).
- **Bóveda a medio quitar:** mientras el acceso es QUITANDO, solo responden INT-01 y INT-42, y sigue funcionando la limpieza de lo copiado (INT-22). Las demás responden ERR-ESTADO-NO-PERMITE.

### 3.1. Acceso a la bóveda

#### INT-01: Consultar el estado del dispositivo

- **Qué hace:** dice si hay una bóveda en el dispositivo, si está abierta, cómo está la conexión con la nube personal, cuántos cambios faltan por enviar y si quedó un dato copiado sin limpiar.
- **Origen:** RF-06, RF-47, RF-54, RF-55, RF-71, RF-77
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta o no
- **Se activa cuando:** el usuario entra al sistema o cambia alguno de esos datos.
- **Cambios en el modelo:** Ninguno.
- **Si se repite:** solo consulta; responde el estado de ese momento.
- **Errores:** Ninguno.

```text
entrada: nada

salida {
  acceso:             EstadoAcceso    // Ver el modelo, sección 4.
  conexion:           EstadoConexion  // Ver el modelo, sección 4.
  exigeArchivoLlave:  si-no           // Si hay que pedir el archivo-llave para abrir. Vacío si no hay bóveda o la copia está alterada.
  aperturaCambiada:   si-no           // Sí: el dispositivo sabe que lo que abre la bóveda cambió en otro (numeroSinAdoptar tiene valor). Aquí se abre todavía con lo anterior.
  cambiosPendientes:  entero          // Cuántos cambios no han llegado a la nube personal. No dice cuáles.
  copiadoSinLimpiar:  si-no           // Sí: pasó el tiempo y no se pudo quitar el dato copiado, o al iniciar el sistema quedaba uno por limpiar. Se avisa hasta que se limpie (INT-22). No dice qué dato es.
}
```

#### INT-02: Crear la bóveda

- **Qué hace:** crea la única bóveda del usuario, vacía, y la deja abierta.
- **Origen:** RF-01, RF-02, RF-03, RF-13, RF-35, RF-64
- **Canal y rol:** Aplicación y navegador web, usuario, sin bóveda en el dispositivo
- **Se activa cuando:** el usuario elige crear una bóveda nueva.
- **Cambios en el modelo:** se crea la Bóveda. El acceso pasa de SIN_BOVEDA a ABIERTA. Si la nube personal está conectada, la bóveda llega a ella con INT-35.
- **Si se repite:** la segunda vez responde ERR-YA-HAY-BOVEDA y la primera queda intacta.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-FRASE-DEBIL, ERR-FALTA-CONFIRMAR, ERR-YA-HAY-BOVEDA, ERR-ESTADO-NO-PERMITE, ERR-NUBE-NO-RESPONDE, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

Con la nube personal conectada, antes de crear se comprueba que siga sin tener una bóveda. Si la copia de la nube está alterada (NUBE_ALTERADA), responde ERR-ESTADO-NO-PERMITE: corresponde INT-03.

```text
entrada {
  fraseMaestra:            texto    obligatorio  // [sensible] Al menos un carácter.
  archivoLlave:            archivo  opcional     // [sensible] No puede estar vacío. Si se entrega, se exigirá siempre.
  aceptaFraseDebil:        si-no    opcional     // Hace falta si la frase maestra es débil (RNF-04).
  aceptaSinRecuperacion:   si-no    obligatorio  // Sin la frase maestra, y sin el archivo-llave si se usa, nadie podrá recuperar la bóveda. Si el archivo-llave cambia, aunque sea un poco, deja de servir.
  aceptaSinBuscarEnNube:   si-no    opcional     // Hace falta si la nube personal no está conectada: se ofreció conectarla por si ya hay una bóveda.
  aceptaRiesgoNavegador:   si-no    opcional     // Hace falta en el navegador web (RF-13).
}

salida {
  acceso:  EstadoAcceso  // ABIERTA.
}
```

#### INT-03: Empezar con una bóveda nueva sin copias sanas

- **Qué hace:** crea una bóveda nueva en lugar de una copia alterada, cuando no se conoce ninguna copia sana.
- **Origen:** RF-70, RF-03, RF-13, RF-35
- **Canal y rol:** Aplicación y navegador web, usuario, sin la bóveda abierta
- **Se activa cuando:** el usuario decide empezar de nuevo porque la copia del dispositivo, la de la nube personal o ambas están alteradas.
- **Cambios en el modelo:** la bóveda nueva reemplaza la copia alterada del dispositivo, si la hay. El acceso pasa de COPIA_ALTERADA o SIN_BOVEDA a ABIERTA. La conexión pasa de NUBE_ALTERADA o NUBE_SIN_COPIA a CONECTADA, y la bóveda nueva queda también en la nube; si era SIN_CONECTAR, sigue igual. Se vacían los cambios pendientes y los datos de protección de la bóveda anterior.
- **Si se repite:** la segunda vez responde ERR-ESTADO-NO-PERMITE, porque ya hay una bóveda sana.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-FRASE-DEBIL, ERR-FALTA-CONFIRMAR, ERR-HAY-COPIA-SANA, ERR-ESTADO-NO-PERMITE, ERR-NUBE-NO-RESPONDE, ERR-NUBE-LLENA, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

Si el dispositivo no tiene bóveda, solo aplica con NUBE_ALTERADA; en los demás casos corresponde INT-02, y se responde ERR-ESTADO-NO-PERMITE. Si la nube personal está conectada, se mira qué hay en ella justo antes de reemplazar: con una copia sana se responde ERR-HAY-COPIA-SANA; si nunca tuvo una, la bóveda nueva también llega a ella y la conexión sigue CONECTADA.

```text
entrada {
  fraseMaestra:            texto    obligatorio  // [sensible] Al menos un carácter.
  archivoLlave:            archivo  opcional     // [sensible] No puede estar vacío.
  aceptaFraseDebil:        si-no    opcional     // Hace falta si la frase maestra es débil.
  aceptaSinRecuperacion:   si-no    obligatorio  // Igual que en INT-02.
  aceptaPerderContenido:   si-no    obligatorio  // Revisó sus demás dispositivos y su nube personal, y acepta perder el contenido de la copia alterada.
  aceptaRiesgoNavegador:   si-no    opcional     // Hace falta en el navegador web.
}

salida {
  acceso:    EstadoAcceso    // ABIERTA.
  conexion:  EstadoConexion  // CONECTADA o SIN_CONECTAR.
}
```

#### INT-04: Abrir la bóveda

- **Qué hace:** abre la copia del dispositivo con la frase maestra y, si se usa, el archivo-llave. Funciona sin conexión.
- **Origen:** RF-04, RF-05, RF-06, RF-13, RF-55
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda bloqueada
- **Se activa cuando:** el usuario entrega lo que abre la bóveda.
- **Cambios en el modelo:** el acceso pasa de BLOQUEADA a ABIERTA. Si la copia está alterada, pasa a COPIA_ALTERADA y se responde ERR-COPIA-ALTERADA.
- **Si se repite:** si ya está abierta, responde lo mismo y no cambia nada. Tras un error se puede volver a intentar, sin límite de intentos.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-APERTURA-INCORRECTA, ERR-APERTURA-CAMBIADA, ERR-COPIA-ALTERADA, ERR-FALTA-CONFIRMAR, ERR-ESTADO-NO-PERMITE

Si lo entregado no es correcto y el dispositivo sabe que lo que abre la bóveda cambió en otro (`numeroSinAdoptar` tiene valor), responde ERR-APERTURA-CAMBIADA en lugar de ERR-APERTURA-INCORRECTA. El detalle dice:

- **Qué usar:** en este dispositivo la bóveda se abre todavía con la frase maestra y el archivo-llave anteriores. Después de abrirla, con la nube personal conectada, se pedirá lo nuevo (INT-36).
- **Si no se recuerda lo anterior:** quitar la bóveda de este dispositivo (INT-42), volver a conectar la nube personal (INT-31), obtener la bóveda (INT-32) y abrirla con lo nuevo.
- **Qué se pierde en ese caso:** los cambios pendientes de este dispositivo, con su cantidad, y sus ajustes. Lo que ya llegó a la nube personal se conserva.
- **Cuándo no hacerlo todavía:** si no se puede comprobar que hay una copia sana en la nube personal, primero hay que recuperarla desde otro dispositivo (INT-38 o INT-39). Si esta fuera la única copia, quitarla pierde la bóveda para siempre.

No dice si lo escrito es lo nuevo, porque aquí no se comprueba. Si el dispositivo aún no sabe del cambio, por ejemplo por falta de conexión, responde ERR-APERTURA-INCORRECTA.

```text
entrada {
  fraseMaestra:           texto    obligatorio  // [sensible]
  archivoLlave:           archivo  opcional     // [sensible] Obligatorio si la bóveda lo exige.
  aceptaRiesgoNavegador:  si-no    opcional     // Hace falta en el navegador web: no se puede garantizar que el equipo no guarde secretos descifrados.
}

salida {
  acceso:            EstadoAcceso  // ABIERTA.
  aperturaCambiada:  si-no         // Sí: después se pedirá lo que ahora abre la bóveda (INT-36).
}
```

#### INT-05: Bloquear la bóveda

- **Qué hace:** cierra la bóveda, de modo que haga falta la frase maestra para volver a abrirla.
- **Origen:** RF-07
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario lo pide o cierra el sistema.
- **Cambios en el modelo:** el acceso pasa de ABIERTA a BLOQUEADA. Los cambios confirmados ya estaban guardados.
- **Si se repite:** si ya está bloqueada, responde lo mismo.
- **Errores:** ERR-ESTADO-NO-PERMITE

```text
entrada: nada

salida {
  acceso:  EstadoAcceso  // BLOQUEADA.
}
```

#### INT-06: Bloquear por inactividad

- **Qué hace:** bloquea la bóveda cuando el usuario deja de usarla, también en el navegador web.
- **Origen:** RF-08, RNF-05
- **Canal y rol:** Tarea automática
- **Se activa cuando:** pasan `minutosBloqueo` sin que el usuario haga algo en el sistema. Escribir cuenta como uso; sincronizar no.
- **Cambios en el modelo:** el acceso pasa de ABIERTA a BLOQUEADA. Lo que el usuario estaba escribiendo sin guardar se pierde, porque no puede quedar descifrado en el dispositivo (REG-02).
- **Si se repite:** si ya está bloqueada, no hace nada.
- **Errores:** Ninguno.

```text
entrada: nada

salida {
  acceso:           EstadoAcceso  // BLOQUEADA.
  habiaSinGuardar:  si-no         // Si se perdió algo que el usuario escribía, para decírselo. No dice qué.
}
```

#### INT-07: Cambiar la frase maestra

- **Qué hace:** reemplaza la frase maestra por una nueva.
- **Origen:** RF-09, RF-10, RF-11, RF-35
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario pide cambiarla.
- **Cambios en el modelo:** en la Bóveda se renuevan `proteccion` y `numeroProteccion`. La copia de la nube personal se reemplaza con INT-35.
- **Si se repite:** la segunda vez responde ERR-APERTURA-INCORRECTA, porque la frase actual ya es la nueva. El primer cambio queda.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-APERTURA-INCORRECTA, ERR-FRASE-DEBIL, ERR-FALTA-CONFIRMAR, ERR-BOVEDA-CERRADA, ERR-ESTADO-NO-PERMITE, ERR-NO-SE-GUARDO

Si la conexión es ESPERA_PROTECCION, responde ERR-ESTADO-NO-PERMITE: otro dispositivo ya cambió lo que abre la bóveda y primero hay que entregarlo (INT-36).

```text
entrada {
  fraseMaestraActual:     texto    obligatorio  // [sensible]
  archivoLlave:           archivo  opcional     // [sensible] El vigente. Obligatorio si la bóveda lo exige.
  fraseMaestraNueva:      texto    obligatorio  // [sensible] Al menos un carácter y distinta de la actual.
  aceptaFraseDebil:       si-no    opcional     // Hace falta si la nueva es débil.
  aceptaCopiasAntiguas:   si-no    obligatorio  // Las copias antiguas abren con la frase anterior; si alguien la descubrió, hay que cambiar las contraseñas de los servicios.
}

salida: nada
```

#### INT-08: Agregar, cambiar o quitar el archivo-llave

- **Qué hace:** deja la bóveda con un archivo-llave nuevo o sin ninguno.
- **Origen:** RF-56, RF-57, RF-58, RF-59, RF-60
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario pide agregar, cambiar o quitar el archivo-llave.
- **Cambios en el modelo:** en la Bóveda cambia `exigeArchivoLlave`, si corresponde, y se renuevan `proteccion` y `numeroProteccion`. La copia de la nube personal se reemplaza con INT-35.
- **Si se repite:** al agregar o cambiar, la segunda vez responde ERR-APERTURA-INCORRECTA, porque el archivo-llave vigente ya es el nuevo. Al quitar, responde lo mismo y no cambia nada.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-APERTURA-INCORRECTA, ERR-FALTA-CONFIRMAR, ERR-BOVEDA-CERRADA, ERR-ESTADO-NO-PERMITE, ERR-NO-SE-GUARDO

Con la conexión en ESPERA_PROTECCION responde ERR-ESTADO-NO-PERMITE, igual que INT-07.

```text
entrada {
  fraseMaestra:           texto    obligatorio  // [sensible] La vigente.
  archivoLlaveActual:     archivo  opcional     // [sensible] Obligatorio si la bóveda ya exige uno.
  exigeArchivoLlave:      si-no    obligatorio  // Cómo debe quedar: sí para agregarlo o cambiarlo, no para quitarlo.
  archivoLlaveNuevo:      archivo  opcional     // [sensible] Obligatorio si exigeArchivoLlave es sí. No vacío y distinto del actual.
  aceptaCopiasAntiguas:   si-no    obligatorio  // Las copias antiguas siguen abriendo como antes del cambio.
  aceptaSinRecuperacion:  si-no    opcional     // Hace falta al agregarlo o cambiarlo: si se pierde o cambia el archivo, no hay recuperación.
}

salida {
  exigeArchivoLlave:  si-no  // Cómo quedó.
}
```

#### INT-09: Reforzar la protección

- **Qué hace:** hace más lento adivinar la frase maestra, según la capacidad de este dispositivo, sin cambiar la frase ni el contenido.
- **Origen:** RF-12, RNF-03
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario lo pide.
- **Cambios en el modelo:** si en este dispositivo comprobar la frase maestra tarda menos de 0,5 segundos, sube `nivelProteccion` lo necesario y se renuevan `proteccion` y `numeroProteccion`. Si ya los cumple, ninguno.
- **Si se repite:** responde que ya no hacía falta y no cambia nada.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-APERTURA-INCORRECTA, ERR-BOVEDA-CERRADA, ERR-ESTADO-NO-PERMITE, ERR-NO-SE-GUARDO

Con la conexión en ESPERA_PROTECCION responde ERR-ESTADO-NO-PERMITE, igual que INT-07.

```text
entrada {
  fraseMaestra:  texto    obligatorio  // [sensible] La vigente.
  archivoLlave:  archivo  opcional     // [sensible] Obligatorio si la bóveda lo exige.
}

salida {
  reforzada:  si-no  // No: ya tenía la protección que corresponde a este dispositivo.
}
```

#### INT-10: Cambiar los ajustes del dispositivo

- **Qué hace:** muestra o cambia los tiempos de bloqueo y de limpieza de este dispositivo. No afecta a los demás.
- **Origen:** RF-08, RF-24, RNF-05, RNF-06
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario consulta o cambia un ajuste.
- **Cambios en el modelo:** en el Dispositivo cambian los datos que se entregan. Si no se entrega ninguno, solo consulta.
- **Si se repite:** queda el mismo valor.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

```text
entrada {
  minutosBloqueo:    entero  opcional  // De 1 a 30.
  segundosLimpieza:  entero  opcional  // De 10 a 60.
}

salida {
  minutosBloqueo:    entero  // Valor vigente.
  segundosLimpieza:  entero  // Valor vigente.
}
```

#### INT-11: Ver los pasos ante un dispositivo perdido

- **Qué hace:** explica que el sistema no puede borrar la copia de un dispositivo perdido o robado y qué hacer para proteger la bóveda.
- **Origen:** RF-14
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta o no
- **Se activa cuando:** el usuario lo consulta.
- **Cambios en el modelo:** Ninguno.
- **Si se repite:** solo consulta.
- **Errores:** Ninguno.

```text
entrada: nada

salida {
  advertencia:  texto         // Esa copia no se puede borrar a distancia; sigue protegida por la frase maestra y por el archivo-llave, si se usa y no estaba en ese dispositivo.
  pasos:        lista<texto>  // En orden: quitarle el acceso a la nube personal, cambiar la frase maestra y, si pudo quedar expuesta, cambiar las contraseñas de los servicios.
}
```

### 3.2. Credenciales

Todas necesitan la bóveda abierta, salvo INT-22. Las que cambian algo agregan un Cambio al historial, que queda entre los pendientes hasta llegar a la nube personal. Si no hay nada distinto que guardar, no agregan ninguno.

#### INT-12: Crear una credencial

- **Qué hace:** guarda una credencial nueva, en un grupo o sin él.
- **Origen:** RF-15, RF-22, RF-36
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario guarda una credencial nueva.
- **Cambios en el modelo:** se crea una Credencial en ACTIVA, con un Cambio de tipo ALTA.
- **Si se repite:** con el mismo `id`, responde lo mismo y no crea otra. Dos credenciales con los mismos datos y distinto `id` sí se admiten.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-CONTRASEÑA-DEBIL, ERR-NO-EXISTE, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

```text
entrada {
  id:                     identificador  obligatorio  // Se crea al empezar a escribir la credencial. Evita duplicarla si se guarda dos veces.
  titulo:                 texto          opcional     // [sensible] Hasta 500 caracteres.
  usuario:                texto          opcional     // [sensible] Hasta 500 caracteres.
  contraseña:             texto          opcional     // [sensible] Hasta 1.000 caracteres.
  url:                    texto          opcional     // [sensible] Hasta 2.000 caracteres. No se exige un formato.
  notas:                  texto          opcional     // [sensible] Hasta 10.000 caracteres.
  grupo:                  -> Grupo       opcional     // Un grupo activo. Vacío: sin grupo.
  aceptaContraseñaDebil:  si-no          opcional     // Hace falta si la contraseña es débil (RNF-04). Una vacía no se evalúa.
}                                                     // Al menos uno de los cinco textos debe tener valor.

salida {
  id:  identificador  // El de la credencial creada.
}
```

#### INT-13: Buscar credenciales

- **Qué hace:** encuentra credenciales por una parte de su título, usuario o URL. Sin texto, las muestra todas.
- **Origen:** RF-19, RF-28
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario escribe en la búsqueda, elige un grupo o pide ver las borradas.
- **Cambios en el modelo:** Ninguno.
- **Si se repite:** solo consulta.
- **Errores:** ERR-NO-EXISTE, ERR-BOVEDA-CERRADA

No distingue mayúsculas ni tildes: "categoria" encuentra "Categoría". La lista llega completa, porque se esperan unas 1.000 credenciales, ordenada por título; las que no tienen título van al final.

```text
entrada {
  texto:         texto     opcional  // [sensible] Parte del título, el usuario o la URL. Vacío: todas.
  grupo:         -> Grupo  opcional  // Solo las de ese grupo. Vacío: de cualquiera.
  soloSinGrupo:  si-no     opcional  // Solo las que no tienen grupo. No se combina con grupo.
  borradas:      si-no     opcional  // Sí: busca solo entre las borradas. Si no se entrega, solo entre las activas.
}

salida {
  credenciales: lista {
    id:       identificador
    titulo:   texto     // [sensible]
    usuario:  texto     // [sensible]
    url:      texto     // [sensible]
    grupo:    -> Grupo  // Vacío: sin grupo.
  }                     // Vacía si no hay resultados. Nunca incluye la contraseña ni las notas.
}
```

#### INT-14: Consultar una credencial

- **Qué hace:** muestra los datos de una credencial, activa o borrada. La contraseña solo se entrega si el usuario pide verla.
- **Origen:** RF-16, RF-36
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario elige una credencial o pide ver su contraseña.
- **Cambios en el modelo:** Ninguno.
- **Si se repite:** solo consulta.
- **Errores:** ERR-NO-EXISTE, ERR-BOVEDA-CERRADA

```text
entrada {
  id:             identificador  obligatorio
  verContraseña:  si-no          opcional  // Sí: la respuesta incluye la contraseña.
}

salida {
  id:               identificador
  titulo:           texto             // [sensible]
  usuario:          texto             // [sensible]
  tieneContraseña:  si-no
  contraseña:       texto             // [sensible] Solo si se pidió verla.
  contraseñaDebil:  si-no             // Aviso de RF-36. También sirve para las importadas.
  url:              texto             // [sensible]
  notas:            texto             // [sensible]
  grupo:            -> Grupo          // Vacío: sin grupo.
  estado:           EstadoCredencial  // ACTIVA o BORRADA.
}
```

#### INT-15: Modificar una credencial o moverla de grupo

- **Qué hace:** cambia los datos que se entregan y deja los demás como están. Los valores anteriores quedan en el historial.
- **Origen:** RF-17, RF-22, RF-36
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario guarda una modificación o mueve la credencial a otro grupo.
- **Cambios en el modelo:** la Credencial sigue ACTIVA, con un Cambio de tipo MODIFICACION que fija solo los datos que cambiaron.
- **Si se repite:** los valores ya son esos, así que responde lo mismo y no agrega otro cambio.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-CONTRASEÑA-DEBIL, ERR-NO-EXISTE, ERR-BORRADA, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

Si mientras el usuario escribía llegó de otro dispositivo un valor para el mismo dato, queda el que se guarda ahora y el otro pasa a ser un valor anterior.

```text
entrada {
  id:                     identificador  obligatorio
  titulo:                 texto          opcional  // [sensible] Mismos límites que en INT-12. No entregar un dato lo deja igual;
  usuario:                texto          opcional  // [sensible] entregarlo vacío le quita el valor.
  contraseña:             texto          opcional  // [sensible]
  url:                    texto          opcional  // [sensible]
  notas:                  texto          opcional  // [sensible]
  grupo:                  -> Grupo       opcional  // Un grupo activo. Entregarlo vacío la deja sin grupo.
  aceptaContraseñaDebil:  si-no          opcional  // Hace falta si se cambia la contraseña y la nueva es débil.
}                                                  // Debe quedar al menos un texto con valor.

salida {
  id:  identificador
}
```

#### INT-16: Borrar una credencial

- **Qué hace:** quita la credencial de la vista. Se puede recuperar con INT-25, así que no pide confirmación.
- **Origen:** RF-18
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario borra una credencial.
- **Cambios en el modelo:** la Credencial pasa de ACTIVA a BORRADA, con un Cambio de tipo BORRADO.
- **Si se repite:** si ya está borrada, responde lo mismo y no cambia nada.
- **Errores:** ERR-NO-EXISTE, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

```text
entrada {
  id:  identificador  obligatorio
}

salida {
  estado:  EstadoCredencial  // BORRADA.
}
```

#### INT-17: Consultar los grupos

- **Qué hace:** muestra los grupos activos y cuántas credenciales activas tiene cada uno.
- **Origen:** RF-20, RF-21, RF-22, RF-63
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario ve sus grupos o elige uno para una credencial.
- **Cambios en el modelo:** Ninguno.
- **Si se repite:** solo consulta.
- **Errores:** ERR-BOVEDA-CERRADA

La lista llega completa, porque se esperan decenas de grupos, ordenada por nombre.

```text
entrada: nada

salida {
  grupos: lista {
    id:            identificador
    nombre:        texto   // [sensible]
    credenciales:  entero  // Cuántas activas tiene.
  }
  sinGrupo:  entero        // Cuántas credenciales activas no tienen grupo.
}
```

#### INT-18: Crear un grupo

- **Qué hace:** crea un grupo vacío.
- **Origen:** RF-20
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario guarda un grupo nuevo.
- **Cambios en el modelo:** se crea un Grupo en ACTIVO, con un Cambio de tipo ALTA.
- **Si se repite:** con el mismo `id`, responde lo mismo y no crea otro.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-NOMBRE-REPETIDO, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

```text
entrada {
  id:      identificador  obligatorio  // Se crea al empezar a escribir el grupo.
  nombre:  texto          obligatorio  // [sensible] De 1 a 500 caracteres. No se repite entre grupos activos, sin distinguir mayúsculas.
}

salida {
  id:  identificador
}
```

#### INT-19: Cambiar el nombre de un grupo

- **Qué hace:** cambia el nombre de un grupo sin tocar sus credenciales.
- **Origen:** RF-21
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario guarda el nombre nuevo.
- **Cambios en el modelo:** el Grupo sigue ACTIVO, con un Cambio de tipo MODIFICACION.
- **Si se repite:** el nombre ya es ese, así que responde lo mismo y no agrega otro cambio.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-NOMBRE-REPETIDO, ERR-NO-EXISTE, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

```text
entrada {
  id:      identificador  obligatorio
  nombre:  texto          obligatorio  // [sensible] De 1 a 500 caracteres. No puede ser el de otro grupo activo.
}

salida {
  id:  identificador
}
```

#### INT-20: Borrar un grupo

- **Qué hace:** quita el grupo y conserva sus credenciales, que quedan sin grupo.
- **Origen:** RF-63
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario borra un grupo.
- **Cambios en el modelo:** el Grupo pasa de ACTIVO a BORRADO, con un Cambio de tipo BORRADO.
- **Si se repite:** si ya está borrado, responde lo mismo y no cambia nada.
- **Errores:** ERR-FALTA-CONFIRMAR, ERR-NO-EXISTE, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

```text
entrada {
  id:                  identificador  obligatorio
  aceptaDejarSinGrupo: si-no          opcional  // Hace falta si tiene credenciales activas: quedan sin grupo y el grupo no se puede recuperar. El detalle dice cuántas son.
}

salida {
  estado:  EstadoGrupo  // BORRADO.
}
```

#### INT-21: Copiar un dato

- **Qué hace:** copia un dato de una credencial activa, con su valor actual o uno anterior, para que el usuario lo pegue en otra aplicación.
- **Origen:** RF-23, RF-27, RF-79
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta. El dato lo recibe la otra aplicación.
- **Se activa cuando:** el usuario pide copiar un dato.
- **Cambios en el modelo:** en el Dispositivo, `copiadoPorLimpiar` pasa a sí justo antes de copiar. Si la copia no llega a hacerse, vuelve al valor que tenía.
- **Si se repite:** lo copiado se reemplaza y el tiempo de limpieza vuelve a empezar. Si había un dato sin limpiar, el nuevo ocupa su lugar: el aviso se quita y `copiadoPorLimpiar` sigue en sí.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-NO-EXISTE, ERR-BORRADA, ERR-BOVEDA-CERRADA, ERR-NO-SE-ENTREGO, ERR-NO-SE-GUARDO

Si `copiadoPorLimpiar` no se puede guardar, no copia nada y responde ERR-NO-SE-GUARDO: sin esa marca, un cierre de golpe dejaría el dato copiado sin que el sistema lo supiera. El usuario puede ver el dato en la credencial (INT-14).

```text
entrada {
  id:      identificador    obligatorio  // De la credencial.
  dato:    DatoModificable  obligatorio  // TITULO, USUARIO, CONTRASEÑA, URL o NOTAS. Debe tener valor.
  cambio:  -> Cambio        opcional     // Para copiar un valor anterior: el cambio que lo identifica en INT-24. Vacío: el valor actual.
}

salida al usuario {
  segundosLimpieza:  entero  // En cuánto tiempo se limpiará. En el navegador web, en cuánto se intentará.
  puedeQuedar:       si-no   // Sí en el navegador web, cada vez: se advierte que el dato puede quedar copiado. No pide confirmación.
}

salida a la otra aplicación {
  contenido:  texto  // [sensible] Solo el dato elegido.
}
```

#### INT-22: Limpiar lo copiado

- **Qué hace:** quita el dato que copió el sistema. Si no lo logra a tiempo, avisa al usuario y lo intenta de nuevo en su siguiente acción.
- **Origen:** RF-24, RF-77, RF-78, RNF-06
- **Canal y rol:** Tarea automática, con la bóveda abierta o no
- **Se activa cuando:** pasan `segundosLimpieza` desde la copia, aunque la bóveda se haya bloqueado antes; cuando se cierra el sistema; cuando el usuario confirma que quita la bóveda (INT-42); o, si quedó un dato sin limpiar, en la siguiente acción del usuario en el sistema.
- **Cambios en el modelo:** en el Dispositivo, `copiadoPorLimpiar` pasa a no cuando el dato se limpia o se comprueba que el usuario copió otra cosa después. Si la limpieza falla, sigue en sí.
- **Si se repite:** no hay nada que limpiar y no hace nada.
- **Errores:** Ninguno.

Qué se limpia:

- **Lo copiado sigue siendo del sistema:** se quita.
- **El usuario copió otra cosa después:** no se toca, y ya no queda nada por limpiar.
- **No se puede saber:** se quita de todos modos. Es peor dejar una contraseña copiada que borrar otro texto.

Si la limpieza falla, INT-01 responde `copiadoSinLimpiar` en sí, y el aviso está a la vista cuando el usuario vuelve al sistema. Cuenta como acción cualquier pulsación o tecla dentro del sistema, también con la bóveda bloqueada; volver a él sin tocar nada no cuenta. Si esa limpieza también falla, el aviso sigue y se intenta en la acción siguiente.

Si el sistema se cierra de golpe antes de limpiar, al volver encuentra `copiadoPorLimpiar` en sí: sabe que quedó algo por limpiar, pero no qué dato era, porque nunca lo guarda. Avisa y lo limpia igual que cuando la limpieza falla. Como no puede saber si lo copiado sigue siendo suyo, lo quita de todos modos.

Si el dato se limpia pero no se puede guardar que ya no queda nada, `copiadoPorLimpiar` sigue en sí. Al volver a iniciar el sistema, se avisa y se limpia otra vez.

Al quitar la bóveda no hay reintentos: si la limpieza falla, avisa INT-42.

```text
entrada: nada

salida {
  limpiado:  si-no  // Sí: el dato del sistema ya no está copiado. No: el equipo no dejó limpiarlo; se avisa y se reintenta.
}
```

#### INT-23: Autocompletar

- **Qué hace:** entrega el usuario y la contraseña de una credencial activa a otra aplicación, sin copiarlos.
- **Origen:** RF-25
- **Canal y rol:** Aplicación, usuario, con la bóveda abierta. Los datos los recibe la otra aplicación.
- **Se activa cuando:** el usuario pide autocompletar y elige la credencial, que puede buscar con INT-13.
- **Cambios en el modelo:** Ninguno.
- **Si se repite:** entrega los datos otra vez.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-NO-EXISTE, ERR-BORRADA, ERR-BOVEDA-CERRADA, ERR-NO-SE-ENTREGO

```text
entrada {
  id:  identificador  obligatorio  // La credencial elegida. Debe tener usuario o contraseña.
}

salida al usuario: nada

salida a la otra aplicación {
  usuario:     texto  // [sensible] Vacío si no tiene.
  contraseña:  texto  // [sensible] Vacía si no tiene.
}
```

### 3.3. Historial y eliminación definitiva

Todas necesitan la bóveda abierta. Las que cambian algo agregan un Cambio al historial, que queda entre los pendientes hasta llegar a la nube personal.

#### INT-24: Ver los valores anteriores de una credencial

- **Qué hace:** muestra los valores que tuvo cada dato de una credencial activa o borrada, también los que quedaron atrás al unir cambios de dos dispositivos.
- **Origen:** RF-27, RF-50
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario pide ver el historial de una credencial o una contraseña anterior.
- **Cambios en el modelo:** Ninguno.
- **Si se repite:** solo consulta.
- **Errores:** ERR-NO-EXISTE, ERR-BOVEDA-CERRADA

La lista llega completa, del valor más reciente al más antiguo. Las contraseñas anteriores solo se entregan de una en una, cuando el usuario pide verlas.

```text
entrada {
  id:               identificador  obligatorio  // De la credencial.
  verContraseñaDe:  -> Cambio      opcional     // El cambio cuya contraseña anterior se quiere ver.
}

salida {
  valores: lista {
    cambio:     -> Cambio        // Con dato, identifica el valor. Sirve para copiarlo en INT-21 o eliminarlo en INT-27.
    dato:       DatoModificable  // TITULO, USUARIO, CONTRASEÑA, URL, NOTAS o GRUPO.
    contenido:  texto            // [sensible] Para GRUPO, el nombre del grupo. Para CONTRASEÑA, solo si se pidió verla.
    vacio:      si-no            // Sí: en ese momento el dato no tenía valor.
    momento:    fecha-hora       // Cuándo se fijó ese valor.
  }                              // Vacía si no hay valores anteriores.
}
```

#### INT-25: Recuperar una credencial borrada

- **Qué hace:** devuelve a la vista una credencial borrada, que se encuentra con INT-13.
- **Origen:** RF-28
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario pide recuperarla.
- **Cambios en el modelo:** la Credencial pasa de BORRADA a ACTIVA, con un Cambio de tipo MODIFICACION sin valores.
- **Si se repite:** si ya está activa, responde lo mismo y no cambia nada.
- **Errores:** ERR-NO-EXISTE, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

```text
entrada {
  id:  identificador  obligatorio
}

salida {
  estado:  EstadoCredencial  // ACTIVA.
  grupo:   -> Grupo          // El que tenía, si sigue activo. Vacío: quedó sin grupo.
}
```

#### INT-26: Eliminar una credencial para siempre

- **Qué hace:** quita la credencial de la bóveda y de su historial de cambios. No tiene vuelta atrás.
- **Origen:** RF-29, RF-31
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario pide eliminarla para siempre, esté activa o borrada.
- **Cambios en el modelo:** la Credencial pasa de ACTIVA o BORRADA a ELIMINADA. Se quitan todos sus Cambios y queda solo el de tipo ELIMINACION_CREDENCIAL, como marca sin contenido. Al sincronizar desaparece también de los demás dispositivos.
- **Si se repite:** si ya está eliminada, responde lo mismo y no cambia nada.
- **Errores:** ERR-FALTA-CONFIRMAR, ERR-NO-EXISTE, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

```text
entrada {
  id:                      identificador  obligatorio
  aceptaEliminarSiempre:   si-no          obligatorio  // No se puede recuperar, y las copias antiguas pueden conservarla.
}

salida {
  estado:  EstadoCredencial  // ELIMINADA.
}
```

#### INT-27: Eliminar valores anteriores para siempre

- **Qué hace:** quita del historial los valores anteriores que el usuario elija, sin tocar los actuales.
- **Origen:** RF-30, RF-31
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario elige uno o varios valores de INT-24 y pide eliminarlos para siempre.
- **Cambios en el modelo:** los Cambios elegidos pierden esos valores y se agrega uno de tipo ELIMINACION_VALORES. El estado de la Credencial no cambia.
- **Si se repite:** los valores que ya no están se pasan por alto. Si no queda ninguno por eliminar, no cambia nada.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-FALTA-CONFIRMAR, ERR-NO-EXISTE, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

Si alguno de los elegidos es un valor actual, responde ERR-DATOS-INVALIDOS y no elimina ninguno.

```text
entrada {
  id:       identificador  obligatorio  // De la credencial.
  valores: lista {         obligatorio  // Al menos uno.
    cambio:  -> Cambio        obligatorio
    dato:    DatoModificable  obligatorio
  }
  aceptaEliminarSiempre:  si-no  obligatorio  // No se pueden recuperar, y las copias antiguas pueden conservarlos.
}

salida {
  eliminados:  entero  // Cuántos valores se quitaron.
}
```

### 3.4. Contraseñas seguras

#### INT-28: Generar una contraseña

- **Qué hace:** propone una contraseña impredecible con la longitud y los tipos de caracteres elegidos. No la guarda: el usuario decide si la usa en INT-12 o INT-15.
- **Origen:** RF-33, RF-34
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** el usuario pide una contraseña o cambia sus opciones.
- **Cambios en el modelo:** Ninguno.
- **Si se repite:** entrega otra contraseña distinta, que no depende de la anterior.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-BOVEDA-CERRADA

La contraseña tiene al menos un carácter de cada tipo elegido. Las opciones no se guardan: cada vez empiezan con los valores iniciales.

```text
entrada {
  longitud:    entero  obligatorio, inicial = 20  // De 4 a 128 caracteres.
  mayusculas:  si-no   obligatorio, inicial = sí
  minusculas:  si-no   obligatorio, inicial = sí
  numeros:     si-no   obligatorio, inicial = sí
  simbolos:    si-no   obligatorio, inicial = sí
}                                                 // Al menos un tipo debe ser sí.

salida {
  contraseña:  texto  // [sensible]
  debil:       si-no  // Según RNF-04. Pasa, por ejemplo, con un PIN de 4 números.
}
```

#### INT-29: Evaluar si una contraseña o frase maestra es débil

- **Qué hace:** dice si lo que el usuario escribe es débil, antes de guardarlo. Lo calcula el dispositivo: no se guarda ni se envía a ningún lugar.
- **Origen:** RF-35, RF-36, RNF-04, RNF-08
- **Canal y rol:** Aplicación y navegador web, usuario. Una frase maestra se puede evaluar sin la bóveda abierta, porque hace falta al crearla.
- **Se activa cuando:** el usuario escribe una frase maestra nueva o la contraseña de una credencial.
- **Cambios en el modelo:** Ninguno.
- **Si se repite:** el mismo texto da la misma respuesta.
- **Errores:** ERR-DATOS-INVALIDOS

```text
entrada {
  texto:  texto  obligatorio  // [sensible] Al menos un carácter.
}

salida {
  debil:  si-no  // Sí: se adivina en menos de 100 billones de intentos, según una estimación.
}
```

### 3.5. Importación desde KeePass2

#### INT-30: Importar las credenciales de KeePass2

- **Qué hace:** trae a la bóveda las credenciales de un archivo de KeePass2, con sus grupos, y dice qué no se pudo traer. No cambia ese archivo.
- **Origen:** RF-37, RF-38, RF-39, RF-40
- **Canal y rol:** Aplicación, usuario, con la bóveda abierta. Las credenciales llegan del archivo de KeePass2.
- **Se activa cuando:** el usuario elige el archivo y entrega lo que lo abre.
- **Cambios en el modelo:** por cada credencial importada se crea una Credencial en ACTIVA, y por cada grupo que no existía, un Grupo en ACTIVO. Cada uno lleva un Cambio de tipo ALTA, que queda pendiente.
- **Si se repite:** una credencial con los mismos cinco textos y el mismo grupo que otra que ya estaba activa en la bóveda no se importa de nuevo; se cuenta en `yaEstaban`. Las demás sí se importan.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-ARCHIVO-NO-VALIDO, ERR-APERTURA-INCORRECTA, ERR-BOVEDA-CERRADA, ERR-NO-SE-GUARDO

Reglas de la importación:

- **Fallas sueltas:** si una credencial no se puede importar, las demás siguen. Pasa si un dato supera los límites del modelo o si no tiene ningún texto.
- **Interrupción:** si el proceso completo falla o se cancela, no queda importada ninguna.
- **Grupos:** un grupo dentro de otro llega con el nombre completo, como "Trabajo / Servidores", sin el nombre del grupo principal del archivo. Lo que estaba directamente en el principal queda sin grupo. Si ya hay un grupo activo con ese nombre, se usa ese. Los grupos sin credenciales no se traen.
- **Papelera:** lo que está en la papelera de KeePass2 no se importa; se dice cuántas eran.
- **Datos que toma de otra credencial:** si en KeePass2 un dato apunta al de otra credencial, llega el valor y no la referencia.
- **Datos que la bóveda no admite:** no se traen los archivos adjuntos, los campos adicionales, los códigos de verificación en dos pasos ni los valores anteriores. La credencial se importa sin ellos y aparece en el resultado.
- **Resultado:** se muestra y no se guarda. Repetir la importación lo vuelve a mostrar.

```text
entrada {
  archivo:       archivo  obligatorio  // [sensible] El archivo de KeePass2.
  contraseña:    texto    opcional     // [sensible] La que abre ese archivo, si la usa.
  archivoLlave:  archivo  opcional     // [sensible] El que exige ese archivo, si lo usa. No es el de la bóveda.
}                                      // Hace falta al menos uno de los dos últimos.

salida {
  importadas:     entero  // Cuántas credenciales se trajeron.
  yaEstaban:      entero  // Cuántas no se repitieron.
  gruposCreados:  entero
  enPapelera:     entero  // Cuántas no se trajeron por estar en la papelera.
  noImportadas: lista {
    titulo:  texto        // [sensible]
    grupo:   texto        // [sensible] Nombre completo. Vacío: sin grupo.
    motivo:  texto        // Por ejemplo, "Las notas superan los 10.000 caracteres".
  }
  conDatosNoAdmitidos: lista {
    id:      identificador  // De la credencial en la bóveda.
    titulo:  texto          // [sensible]
    datos:   lista<texto>   // Qué clase de datos quedó por fuera, sin su contenido. Por ejemplo, "2 archivos adjuntos".
  }
}
```

### 3.6. Sincronización

Reglas comunes de este módulo:

- **Antes de reemplazar algo en la nube personal** se vuelve a mirar qué hay en ella, por si otro dispositivo la cambió. Una copia a medias no cuenta como copia.
- **Si la nube personal retira el permiso,** la conexión pasa a SIN_CONECTAR, la copia y los cambios pendientes se conservan y se responde ERR-NUBE-SIN-PERMISO.
- **Si la nube personal no responde,** el estado no cambia y se responde ERR-NUBE-NO-RESPONDE.
- **Regla de la frase anterior** (RF-73, modelo 5.4), para INT-38 e INT-39: si el dispositivo sabe que lo que abre la bóveda se cambió en otro, exige una frase maestra nueva. Si no lo sabe, hace falta `cambioEnOtro`; con SI o NO_SEGURO, también la exige. Si falta la frase nueva, responde ERR-FALTA-FRASE-NUEVA.

#### INT-31: Conectar la nube personal

- **Qué hace:** guarda el permiso que el usuario da en su nube personal y dice qué encontró en ella.
- **Origen:** RF-41, RF-64, RF-71
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta o no. El permiso llega de la nube personal.
- **Se activa cuando:** el usuario pide conectarla y la autoriza.
- **Cambios en el modelo:** la conexión pasa de SIN_CONECTAR a la que indica la tabla. Salvo si hay otra bóveda, se guarda `accesoNube`.
- **Si se repite:** si ya está conectada, responde el estado actual. Para usar otra cuenta hay que desconectar antes (INT-34).
- **Errores:** ERR-ESTADO-NO-PERMITE, ERR-NUBE-NO-RESPONDE, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

| Qué hay en la nube personal | Conexión | Qué sigue |
|-----------------------------|----------|-----------|
| Ninguna bóveda, y no había una de este dispositivo | CONECTADA | Crear la bóveda (INT-02); si ya hay una sana aquí, enviarla (INT-35); si la de aquí está alterada, empezar de nuevo (INT-03). |
| La misma bóveda | CONECTADA | Sincronizar (INT-35). |
| Una bóveda, y el dispositivo no tiene o la suya está alterada | CONECTADA | Obtenerla (INT-32) o reemplazar la alterada (INT-37). |
| Otra bóveda, y la del dispositivo está sana | SIN_CONECTAR | Pasar la del dispositivo a ella (INT-33). El permiso se usa solo mientras dura ese paso. |
| Una copia alterada | NUBE_ALTERADA | Reemplazarla (INT-38) o, sin copias sanas, empezar de nuevo (INT-03). |
| Ya no está la copia que había | NUBE_SIN_COPIA | Reponerla (INT-39) o, sin copias sanas, empezar de nuevo (INT-03). |

```text
entrada {
  permiso:  texto  obligatorio  // [sensible] Lo entrega la nube personal cuando el usuario la autoriza. Pasa a accesoNube.
}

salida {
  conexion:           EstadoConexion
  hayBoveda:          si-no  // Si la nube personal tiene una copia sana.
  esOtraBoveda:       si-no  // Sí: es distinta de la del dispositivo.
  exigeArchivoLlave:  si-no  // Si la bóveda de la nube lo exige. Vacío si no hay una sana.
}
```

#### INT-32: Obtener la bóveda de la nube personal

- **Qué hace:** trae la bóveda existente a un dispositivo que no la tiene.
- **Origen:** RF-43
- **Canal y rol:** Aplicación y navegador web, usuario, sin bóveda en el dispositivo y con la nube personal conectada
- **Se activa cuando:** el usuario pide usar la bóveda que hay en su nube personal.
- **Cambios en el modelo:** el acceso pasa de SIN_BOVEDA a BLOQUEADA cuando la copia llega completa, y su protección queda como la confirmada. Si está alterada, la conexión pasa a NUBE_ALTERADA.
- **Si se repite:** responde ERR-YA-HAY-BOVEDA y no cambia nada. Si se interrumpió, empieza otra vez.
- **Errores:** ERR-YA-HAY-BOVEDA, ERR-NUBE-SIN-BOVEDA, ERR-COPIA-ALTERADA, ERR-ESTADO-NO-PERMITE, ERR-NUBE-NO-RESPONDE, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

```text
entrada: nada

salida {
  acceso:             EstadoAcceso  // BLOQUEADA. Sigue INT-04.
  exigeArchivoLlave:  si-no         // Si hay que pedirlo para abrirla.
}
```

#### INT-33: Pasar una segunda bóveda a la existente

- **Qué hace:** pasa a la bóveda de la nube personal todo el contenido de la del dispositivo, incluidas las credenciales repetidas, los grupos y el historial. Queda solo la de la nube.
- **Origen:** RF-65, RF-66
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda del dispositivo abierta
- **Se activa cuando:** INT-31 o INT-35 encuentra otra bóveda en la nube personal y el usuario acepta el paso.
- **Cambios en el modelo:** los Cambios de la bóveda del dispositivo pasan a la de la nube. Los grupos activos con el mismo nombre se juntan. Cuando todo llegó a la nube, la copia del dispositivo se reemplaza por esa bóveda, que queda ABIERTA, y la conexión pasa de SIN_CONECTAR a CONECTADA.
- **Si se repite:** si ya terminó, responde ERR-ESTADO-NO-PERMITE. Si se interrumpió, empieza otra vez sin duplicar, porque cada cambio conserva su `id`.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-FALTA-CONFIRMAR, ERR-APERTURA-INCORRECTA, ERR-COPIA-ALTERADA, ERR-NUBE-SIN-BOVEDA, ERR-BOVEDA-CERRADA, ERR-ESTADO-NO-PERMITE, ERR-NUBE-NO-RESPONDE, ERR-NUBE-LLENA, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

Si se cancela o termina en error, la bóveda del dispositivo queda intacta y sin conectar.

```text
entrada {
  permiso:           texto    obligatorio  // [sensible] El que dio la nube personal al conectar.
  fraseMaestra:      texto    obligatorio  // [sensible] La de la bóveda de la nube personal.
  archivoLlave:      archivo  opcional     // [sensible] Obligatorio si esa bóveda lo exige.
  aceptaPasarTodo:   si-no    obligatorio  // Todo pasa a la bóveda de la nube y desde ahora se abre con lo que abre esa.
}

salida {
  conexion:      EstadoConexion  // CONECTADA.
  credenciales:  entero          // Cuántas activas pasaron.
}
```

#### INT-34: Desconectar la nube personal

- **Qué hace:** deja de usar la nube personal en este dispositivo, sin perder su copia ni sus cambios pendientes. No toca la copia de la nube.
- **Origen:** RF-42
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta o no
- **Se activa cuando:** el usuario lo pide. Funciona sin conexión.
- **Cambios en el modelo:** la conexión pasa a SIN_CONECTAR y `accesoNube` queda vacío.
- **Si se repite:** si ya está sin conectar, responde lo mismo.
- **Errores:** ERR-ESTADO-NO-PERMITE, ERR-NO-SE-GUARDO

```text
entrada: nada

salida {
  conexion:           EstadoConexion  // SIN_CONECTAR.
  cambiosPendientes:  entero          // Quedan en el dispositivo hasta que se vuelva a conectar.
}
```

#### INT-35: Sincronizar

- **Qué hace:** recibe los cambios de los demás dispositivos, los une con los de este y envía los pendientes, sin que el usuario intervenga.
- **Origen:** RF-32, RF-45, RF-46, RF-48, RF-49, RF-50, RF-51, RF-52, RF-53, RF-54, RF-62, RF-71, RNF-13
- **Canal y rol:** Tarea automática
- **Se activa cuando:** se inicia el sistema, falla un intento de abrir la bóveda, se abre, se guarda un cambio, vuelve la conexión, se conecta la nube personal o pasa el tiempo necesario para cumplir RNF-13. Tras una falla, se reintenta sola.
- **Cambios en el modelo:** los de la tabla. Al unir se aplican las reglas del modelo (2.3, 2.4, 5.1 y 5.2) y los cambios que llegan a la nube salen de `pendientes`.
- **Si se repite:** cada Cambio se aplica una sola vez, por su `id`. Sin novedades, no cambia nada.
- **Errores:** ERR-NUBE-NO-RESPONDE, ERR-NUBE-LLENA, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

Solo une y envía con la bóveda ABIERTA y la conexión CONECTADA. En los demás casos solo mira cómo está la copia de la nube, para actualizar la conexión. Al bloquear la bóveda, termina el envío de una copia cifrada que ya había empezado; lo que falte queda pendiente hasta que se vuelva a abrir.

| Qué encuentra en la nube personal | Qué hace |
|-----------------------------------|----------|
| La misma bóveda y la misma protección | Une los cambios y envía los que falten en la nube. Si aquí se cambió la protección, reemplaza la copia de la nube con la nueva. |
| Ninguna copia, y nunca la hubo | Envía la bóveda por primera vez. |
| Otra protección, igual o más nueva | Pasa a ESPERA_PROTECCION y avisa PROTECCION_CAMBIADA. Si aquí también se había cambiado, avisa CAMBIO_DESCARTADO. |
| Una protección más antigua que la confirmada | Vuelve a poner la copia de este dispositivo y avisa COPIA_ANTIGUA. |
| Otra bóveda | Si el dispositivo tiene una, pasa a SIN_CONECTAR, avisa OTRA_BOVEDA y ofrece INT-33. |
| Una copia alterada | Pasa a NUBE_ALTERADA y avisa COPIA_ALTERADA. No la une. |
| Ya no está la copia que había | Pasa a NUBE_SIN_COPIA y avisa COPIA_FALTANTE. Si el dispositivo no tiene bóveda, pasa a CONECTADA y avisa lo mismo. |
| Una copia sana, después de NUBE_ALTERADA o NUBE_SIN_COPIA | Pasa a CONECTADA y sigue con las filas anteriores. |

```text
entrada: nada

salida {
  conexion:           EstadoConexion
  cambiosRecibidos:   entero
  cambiosPendientes:  entero
  exigeArchivoLlave:  si-no    // Solo en ESPERA_PROTECCION o con OTRA_BOVEDA: si la bóveda de la nube lo exige.
  avisos: lista {
    tipo:     texto            // Uno de los de la tabla, o ELIMINADA_CON_CAMBIOS: una credencial se eliminó para siempre y en otro dispositivo se había modificado (RF-52).
    mensaje:  texto            // Qué pasó y qué puede hacer el usuario.
    titulo:   texto            // [sensible] Solo en ELIMINADA_CON_CAMBIOS, si se conoce. Se muestra y no se guarda.
  }
}
```

Dos cambios del mismo dato no generan un aviso: queda el más reciente y el otro se ve en INT-24.

#### INT-36: Entregar lo que ahora abre la bóveda

- **Qué hace:** pone al día el dispositivo después de que la frase maestra o el archivo-llave se cambió, o la protección se reforzó, en otro.
- **Origen:** RF-55, RF-61, RF-62
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta con lo anterior
- **Se activa cuando:** la conexión está en ESPERA_PROTECCION y el usuario entrega lo vigente.
- **Cambios en el modelo:** la Bóveda de este dispositivo adopta la protección de la nube y desde entonces abre solo con lo vigente. La conexión pasa de ESPERA_PROTECCION a CONECTADA y los cambios pendientes se envían con INT-35.
- **Si se repite:** si ya está CONECTADA, responde lo mismo. Tras un error, sigue en ESPERA_PROTECCION, conserva sus cambios y se puede reintentar.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-APERTURA-INCORRECTA, ERR-COPIA-ALTERADA, ERR-NUBE-SIN-BOVEDA, ERR-BOVEDA-CERRADA, ERR-ESTADO-NO-PERMITE, ERR-NUBE-NO-RESPONDE, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

Con ERR-COPIA-ALTERADA la conexión pasa a NUBE_ALTERADA, y con ERR-NUBE-SIN-BOVEDA, a NUBE_SIN_COPIA.

```text
entrada {
  fraseMaestra:  texto    obligatorio  // [sensible] La vigente en la nube personal.
  archivoLlave:  archivo  opcional     // [sensible] Obligatorio si ahora se exige.
}

salida {
  conexion:  EstadoConexion  // CONECTADA.
}
```

#### INT-37: Reemplazar la copia alterada del dispositivo

- **Qué hace:** cambia la copia alterada de este dispositivo por la copia sana de la nube personal.
- **Origen:** RF-67, RF-69
- **Canal y rol:** Aplicación y navegador web, usuario, sin la bóveda abierta
- **Se activa cuando:** el acceso es COPIA_ALTERADA y el usuario pide el reemplazo.
- **Cambios en el modelo:** el acceso pasa de COPIA_ALTERADA a BLOQUEADA y los cambios pendientes quedan vacíos. Si la conexión era ESPERA_PROTECCION, pasa a CONECTADA.
- **Si se repite:** responde ERR-ESTADO-NO-PERMITE, porque la copia ya está sana. Si falla o se interrumpe, la alterada no se toca y se puede reintentar.
- **Errores:** ERR-FALTA-CONFIRMAR, ERR-COPIA-ALTERADA, ERR-NUBE-SIN-BOVEDA, ERR-ESTADO-NO-PERMITE, ERR-NUBE-NO-RESPONDE, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

Con ERR-COPIA-ALTERADA la conexión pasa a NUBE_ALTERADA, y con ERR-NUBE-SIN-BOVEDA, a NUBE_SIN_COPIA si había una copia; si nunca la hubo, sigue igual.

```text
entrada {
  aceptaPerderCambios:  si-no  obligatorio  // Se pierden los cambios que solo estaban en la copia alterada. El detalle dice cuántos estaban pendientes.
}

salida {
  acceso:             EstadoAcceso  // BLOQUEADA. Sigue INT-04.
  exigeArchivoLlave:  si-no
}
```

#### INT-38: Reemplazar la copia alterada de la nube personal

- **Qué hace:** cambia la copia alterada de la nube personal por la copia sana de este dispositivo.
- **Origen:** RF-68, RF-69, RF-73
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** la conexión es NUBE_ALTERADA y el usuario pide el reemplazo.
- **Cambios en el modelo:** la conexión pasa de NUBE_ALTERADA a CONECTADA y los cambios pendientes quedan enviados. Si se eligió una frase maestra nueva, se renuevan `proteccion` y `numeroProteccion`, solo si el reemplazo termina.
- **Si se repite:** responde ERR-HAY-COPIA-SANA y no cambia nada. Si falla o se interrumpe, sigue en NUBE_ALTERADA y se puede reintentar.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-FALTA-CONFIRMAR, ERR-FALTA-FRASE-NUEVA, ERR-FRASE-DEBIL, ERR-APERTURA-INCORRECTA, ERR-HAY-COPIA-SANA, ERR-NUBE-SIN-BOVEDA, ERR-BOVEDA-CERRADA, ERR-ESTADO-NO-PERMITE, ERR-NUBE-NO-RESPONDE, ERR-NUBE-LLENA, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

Con ERR-HAY-COPIA-SANA la conexión pasa a CONECTADA, y con ERR-NUBE-SIN-BOVEDA, a NUBE_SIN_COPIA.

```text
entrada {
  aceptaPerderCambios:   si-no    obligatorio  // Se pierden los cambios que solo estaban en la copia de la nube.
  cambioEnOtro:          texto    opcional     // SI, NO o NO_SEGURO: si cambió la frase maestra o el archivo-llave en otro dispositivo. Ver la regla de la frase anterior.
  fraseMaestraActual:    texto    opcional     // [sensible] Obligatoria si se elige una nueva.
  archivoLlave:          archivo  opcional     // [sensible] El que abre esta copia. Obligatorio si se elige una frase nueva y la bóveda lo exige.
  fraseMaestraNueva:     texto    opcional     // [sensible] Distinta de la que abre esta copia.
  aceptaFraseDebil:      si-no    opcional     // Hace falta si la nueva es débil.
  aceptaCopiasAntiguas:  si-no    opcional     // Hace falta si se elige una nueva. Igual que en INT-07.
}

salida {
  conexion:  EstadoConexion  // CONECTADA.
}
```

#### INT-39: Reponer la copia de la nube personal

- **Qué hace:** pone la copia sana de este dispositivo en la nube personal cuando la que había ya no está.
- **Origen:** RF-72, RF-73
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta
- **Se activa cuando:** la conexión es NUBE_SIN_COPIA y el usuario pide reponerla.
- **Cambios en el modelo:** la conexión pasa de NUBE_SIN_COPIA a CONECTADA y los cambios pendientes quedan enviados. Con una frase maestra nueva, igual que en INT-38.
- **Si se repite:** responde ERR-HAY-COPIA-SANA y no cambia nada. Si falla o se interrumpe, sigue en NUBE_SIN_COPIA y se puede reintentar.
- **Errores:** ERR-DATOS-INVALIDOS, ERR-FALTA-CONFIRMAR, ERR-FALTA-FRASE-NUEVA, ERR-FRASE-DEBIL, ERR-APERTURA-INCORRECTA, ERR-HAY-COPIA-SANA, ERR-COPIA-ALTERADA, ERR-BOVEDA-CERRADA, ERR-ESTADO-NO-PERMITE, ERR-NUBE-NO-RESPONDE, ERR-NUBE-LLENA, ERR-NUBE-SIN-PERMISO, ERR-NO-SE-GUARDO

Con ERR-HAY-COPIA-SANA la conexión pasa a CONECTADA, y con ERR-COPIA-ALTERADA, a NUBE_ALTERADA.

```text
entrada {
  aceptaReponer:         si-no    obligatorio  // La copia de este dispositivo pasa a ser la de la nube personal.
  cambioEnOtro:          texto    opcional     // Este dato y los siguientes, igual que en INT-38.
  fraseMaestraActual:    texto    opcional     // [sensible]
  archivoLlave:          archivo  opcional     // [sensible]
  fraseMaestraNueva:     texto    opcional     // [sensible]
  aceptaFraseDebil:      si-no    opcional
  aceptaCopiasAntiguas:  si-no    opcional
}

salida {
  conexion:  EstadoConexion  // CONECTADA.
}
```

#### INT-40: Leer la copia de la nube personal

- **Qué hace:** pide a la nube personal la copia cifrada de la bóveda.
- **Origen:** RF-43, RF-46, RNF-08
- **Canal y rol:** Nube personal, el sistema con el permiso del usuario
- **Se activa cuando:** la necesita otra interacción de este módulo, INT-02 o INT-03.
- **Cambios en el modelo:** Ninguno. Si la copia está sana o alterada lo decide el sistema al recibirla.
- **Si se repite:** solo consulta.
- **Errores:** ERR-NUBE-NO-RESPONDE, ERR-NUBE-SIN-PERMISO

```text
entrada {
  accesoNube:  texto  obligatorio  // [sensible]
}

salida {
  hayCopia:  si-no    // No: la nube respondió que no la tiene. No es lo mismo que no responder.
  copia:     archivo  // La bóveda cifrada completa. Vacía si no hay.
  version:   texto    // Marca que cambia cada vez que se guarda la copia. Vacía si no hay.
}
```

#### INT-41: Guardar la copia en la nube personal

- **Qué hace:** pone una copia cifrada en la nube personal, solo si nadie la cambió desde que se leyó.
- **Origen:** RF-45, RF-48, RF-62, RNF-01, RNF-07, RNF-08
- **Canal y rol:** Nube personal, el sistema con el permiso del usuario
- **Se activa cuando:** la necesita otra interacción de este módulo o INT-03.
- **Cambios en el modelo:** los que indica la interacción que la usa.
- **Si se repite:** si la copia guardada ya es esa misma, responde lo mismo.
- **Errores:** ERR-NUBE-CAMBIO, ERR-NUBE-NO-RESPONDE, ERR-NUBE-LLENA, ERR-NUBE-SIN-PERMISO

La copia queda completa o no queda: si se interrumpe, sigue la anterior. ERR-NUBE-CAMBIO no llega al usuario; el sistema vuelve a leer y a unir.

```text
entrada {
  accesoNube:    texto    obligatorio  // [sensible]
  copia:         archivo  obligatorio  // La bóveda cifrada. Su tamaño solo cambia por escalones (RNF-07).
  versionLeida:  texto    opcional     // La que entregó INT-40. Vacía si no había copia.
}

salida {
  version:  texto  // La de la copia que quedó guardada.
}
```

#### INT-42: Quitar la bóveda del dispositivo

- **Qué hace:** quita de este dispositivo todo lo que el sistema guardó en él. No toca la copia de la nube personal ni las de los demás dispositivos.
- **Origen:** RF-24, RF-74, RF-75, RF-76, RF-77, RNF-18
- **Canal y rol:** Aplicación y navegador web, usuario, con la bóveda abierta o no y sin pedir la frase maestra. Tarea automática, solo para terminar lo que se interrumpió.
- **Se activa cuando:** el usuario lo pide, o se inicia el sistema y el acceso es QUITANDO.
- **Cambios en el modelo:** el acceso pasa a QUITANDO y, al terminar, a SIN_BOVEDA. La conexión pasa a SIN_CONECTAR. Se quitan la copia, `accesoNube`, los cambios pendientes, los ajustes y, al final, `copiadoPorLimpiar`.
- **Si se repite:** si no queda nada guardado, responde lo mismo. En QUITANDO, continúa donde iba.
- **Errores:** ERR-FALTA-CONFIRMAR, ERR-NO-SE-QUITO

Antes de quitar nada se intenta enviar los cambios pendientes, si la bóveda está ABIERTA y la conexión CONECTADA. Lo que se envíe queda enviado aunque el usuario cancele. Si está BLOQUEADA y hay pendientes, el detalle de ERR-FALTA-CONFIRMAR ofrece abrirla primero.

Si `copiadoPorLimpiar` está en sí cuando el usuario confirma, lo copiado se limpia en ese momento, sin esperar el plazo. Si la limpieza falla, no es un error: se termina de quitar todo y la salida lo avisa, porque el sistema ya no lo recordará ni lo volverá a intentar. Si el proceso se interrumpió antes, la limpieza se intenta al volver a iniciar el sistema y el aviso se muestra entonces.

```text
entrada {
  aceptaQuitar:            si-no  obligatorio  // Se quita todo lo guardado en este dispositivo.
  aceptaPerderPendientes:  si-no  opcional     // Hace falta si quedan cambios sin enviar. El detalle dice cuántos.
  aceptaPerderUnicaCopia:  si-no  opcional     // Hace falta si no se puede comprobar que hay una copia sana en la nube personal: la bóveda puede perderse para siempre.
}

salida {
  acceso:              EstadoAcceso  // SIN_BOVEDA.
  puedeQuedarCopiado:  si-no         // Sí: no se pudo limpiar el dato copiado. Se pide al usuario que copie otra cosa encima. No dice qué dato es.
}
```

## 4. Errores

### 4.1. Estructura

```text
error {
  codigo:  texto         obligatorio  // Código del diccionario.
  mensaje: texto         obligatorio  // Explicación para quien usa el sistema, en español. Nunca incluye un secreto.
  detalle: lista<texto>  opcional     // Qué datos fallaron y por qué, o qué advertencias faltan por aceptar. Nunca incluye un secreto.
}
```

### 4.2. Diccionario

| Código | Cuándo ocurre | Qué debe hacer quien lo recibe |
|--------|---------------|--------------------------------|
| ERR-DATOS-INVALIDOS | Falta un dato o no cumple sus límites. | Corregir los datos que indica el detalle y reintentar. |
| ERR-FALTA-CONFIRMAR | Falta aceptar una advertencia. | Leer las advertencias del detalle y aceptarlas, o cancelar. |
| ERR-FRASE-DEBIL | La frase maestra elegida es débil y el usuario no ha aceptado usarla. | Elegir otra más larga o aceptar usarla así. |
| ERR-FALTA-FRASE-NUEVA | La frase maestra o el archivo-llave se cambió, o pudo cambiarse, en otro dispositivo, y hay que elegir una frase maestra nueva antes de seguir. | Elegir una frase maestra distinta de la que abre esta copia. |
| ERR-CONTRASEÑA-DEBIL | La contraseña de la credencial es débil y el usuario no ha aceptado usarla. | Elegir otra, generar una (INT-28) o aceptar usarla así. |
| ERR-APERTURA-INCORRECTA | La frase maestra o el archivo-llave no son los correctos, o no lo es lo que abre el archivo de KeePass2. No se dice cuál falló. | Revisar ambos y volver a intentarlo. |
| ERR-APERTURA-CAMBIADA | Lo entregado no abre la bóveda, y el dispositivo sabe que lo que la abre cambió en otro. Aquí se abre todavía con lo anterior. | Abrirla con lo anterior y después entregar lo nuevo (INT-36). Si no se recuerda lo anterior, seguir los pasos del detalle, que dice qué se pierde. |
| ERR-BOVEDA-CERRADA | La interacción necesita la bóveda abierta. | Abrir la bóveda (INT-04) y reintentar. |
| ERR-ESTADO-NO-PERMITE | El estado del dispositivo o de su conexión no admite la interacción. | Consultar el estado (INT-01) y seguir lo que indica el detalle. |
| ERR-NO-EXISTE | La credencial, el grupo o el valor anterior no existe o se eliminó para siempre, o el grupo está borrado. | Actualizar la lista (INT-13, INT-17 o INT-24) y elegir otro. |
| ERR-BORRADA | La credencial está borrada, quizá desde otro dispositivo. | Recuperarla (INT-25) y reintentar. |
| ERR-NOMBRE-REPETIDO | Ya hay un grupo activo con ese nombre. | Elegir otro nombre o usar el grupo que ya existe. |
| ERR-YA-HAY-BOVEDA | Ya hay una bóveda en el dispositivo o en la nube personal. | Abrir la del dispositivo (INT-04) u obtener la de la nube personal (INT-32). |
| ERR-COPIA-ALTERADA | La copia que se quiso usar está alterada o dañada. | Reemplazarla por una sana (INT-37 o INT-38) o, si no hay ninguna, empezar de nuevo (INT-03). |
| ERR-HAY-COPIA-SANA | Se quiso empezar de nuevo, o reemplazar o reponer la copia de la nube personal, pero en ella hay una copia sana. | Usar esa copia: sincronizar (INT-35), obtenerla (INT-32) o reemplazar con ella la alterada del dispositivo (INT-37). |
| ERR-NUBE-NO-RESPONDE | No hay conexión o la nube personal no responde. | Reintentar cuando haya conexión. |
| ERR-NUBE-LLENA | La nube personal no tiene espacio. | Liberar espacio en ella y reintentar. |
| ERR-NUBE-SIN-PERMISO | El usuario no autorizó la conexión, o la nube personal retiró el permiso a este dispositivo. La conexión queda en SIN_CONECTAR. | Volver a conectarla (INT-31). |
| ERR-ARCHIVO-NO-VALIDO | El archivo elegido no es de KeePass2, está dañado o se protege de una forma que el sistema no puede abrir. | Elegir otro archivo o, en KeePass2, guardar una copia protegida solo con contraseña o archivo-llave. |
| ERR-NO-SE-ENTREGO | El equipo o la otra aplicación no aceptó el dato. | Reintentar o ver el dato en la credencial (INT-14). |
| ERR-NUBE-SIN-BOVEDA | La nube personal respondió que no tiene una copia de la bóveda. | Crear la bóveda (INT-02), reponer la copia (INT-39) o, sin copias sanas, empezar de nuevo (INT-03). |
| ERR-NUBE-CAMBIO | Otro dispositivo cambió la copia de la nube personal mientras se guardaba esta. | El sistema vuelve a leer, une y reintenta. El usuario no hace nada. |
| ERR-NO-SE-QUITO | No se pudo terminar de quitar lo guardado. El acceso sigue en QUITANDO. | Cerrar y volver a iniciar el sistema, que termina de quitarlo. |
| ERR-NO-SE-GUARDO | El dispositivo no pudo guardar el cambio, por ejemplo por falta de espacio. | Liberar espacio en el dispositivo y reintentar. |

## 5. Límites de uso

| Interacción | Límite | Qué pasa al superarlo | Origen |
|-------------|--------|-----------------------|--------|
| INT-04, INT-07, INT-08, INT-09, INT-36 | Comprobar una frase maestra tarda al menos 0,5 segundos en el dispositivo donde se creó o se reforzó la bóveda. | No se puede acelerar. No hay un máximo de intentos (RF-05). | RNF-03 |
| INT-10 | Bloqueo de 1 a 30 minutos. | Se rechaza con ERR-DATOS-INVALIDOS. | RNF-05 |
| INT-10 | Limpieza de 10 a 60 segundos. | Se rechaza con ERR-DATOS-INVALIDOS. | RNF-06 |
| INT-22 | El dato copiado se limpia a los `segundosLimpieza`. En el navegador web se intenta, pero no se garantiza. | Se avisa con INT-01 y se limpia en la siguiente acción del usuario. | RNF-06 |
| INT-35 | Con conexión y la bóveda abierta, un cambio llega a la nube personal en 30 segundos o menos, y a otro dispositivo con la bóveda abierta en 2 minutos o menos. | El cambio sigue pendiente, se muestra en INT-01 y se reintenta. | RNF-13 |

Los tiempos de abrir (RNF-11) y de buscar (RNF-12) son metas de rendimiento, no límites de uso: superarlos no cambia la respuesta.

## Dudas abiertas

Sin dudas abiertas
