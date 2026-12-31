# Mapa de Navegación y Arquitectura de Interacción

## 1. Propósito

Este documento define la totalidad de los nodos de interacción (vistas, pantallas o estados) del sistema y las rutas de transición entre ellos. Actúa como el puente estructural entre las Historias de Usuario (qué se necesita hacer) y los Wireframes (cómo se verá la interfaz).

Ningún nodo de interacción puede existir si no está respaldado por al menos una Historia de Usuario, garantizando así que la interfaz contenga solo lo estrictamente necesario.

## 2. Nomenclatura y Convenciones

### 2.1. Esquema de Prefijos de Flujo

Cada nodo de interacción pertenece a un **flujo lógico** identificado por una letra mayúscula. Los flujos se alinean bidireccionalmente con las Fases del Viaje del Agente definidas en el Mapa de Historias de Usuario (§2 del User Story Mapping) y con las Historias de Usuario que los justifican.

| Prefijo | Nombre del Flujo | Fase del Viaje del Agente | HU Principales | Descripción |
| :---: | :--- | :--- | :--- | :--- |
| **A** | Génesis del Contenedor | Fase 1 — Configuración Inicial | HU-01 | Primer contacto del usuario con el sistema: creación de la bóveda, ingreso de frase de paso maestra, configuración opcional de archivo-llave, generación automática de parámetros criptográficos y transición a sesión activa vacía. Ocurre típicamente una sola vez. |
| **B** | Autenticación y Desbloqueo | Fase 2 — Resolución Criptográfica | HU-03 | Puerta de entrada obligatoria a toda sesión: pantalla de desbloqueo, inyección de entropía originaria, proceso de derivación KDF, validación AEAD/AAD, abort Fail-Closed, y resolución de estado remoto (descarga + fusión CRDT). |
| **C** | Panel Principal e Inventario | Fase 3 — Gestión del Inventario | HU-04 | Superficie principal de la sesión activa: listado jerárquico de grupos y activos, barra de búsqueda por coincidencia parcial, acciones rápidas de copia al portapapeles, y punto de entrada a todas las operaciones sobre activos y grupos. |
| **D** | Operación sobre Activos | Fases 3–4 — Gestión + Entrega Transitoria | HU-04, HU-05 | Ciclo completo de interacción con un activo individual: visualización con descifrado JIT, creación/edición de campos con registro de Deltas, eliminación como revocación, copia al portapapeles con auto-destrucción, y autocompletado del SO en plataformas nativas. |
| **E** | Generador de Contraseñas | Fase 3 — Gestión (sub-módulo) | HU-04 | Agente Generador Estocástico: configuración de longitud y composición, generación CSPRNG, indicador de fortaleza entrópica. Opera en modo independiente (sin asociar a activo) o en modo contextual (inyección en campo de activo desde Flujo D). |
| **F** | Configuración del Sistema | Transversal | HU-02, HU-05, HU-06, HU-07 | Panel de preferencias del sistema: vinculación/desvinculación de Google Drive vía OAuth, configuración de caducidad del portapapeles, timeout de bloqueo automático por inactividad, y frecuencia de Cover Traffic. |
| **G** | Mantenimiento Criptográfico | Transversal — Mantenimiento | HU-08 | Operaciones de resiliencia evolutiva ejecutables en cualquier momento de la sesión activa: cambio de frase de paso maestra con re-derivación completa, notificación de degradación KDF, y actualización de parámetros KDF con re-cifrado transparente. |

**Fases del viaje del agente sin flujo propio (absorción declarada):**

- **Fase 5 — Persistencia y Sincronización (HU-06):** No genera un flujo dedicado de navegación porque sus manifestaciones de interfaz carecen de nodos múltiples o navegación propia. El guardado explícito (RF-01.6) se modela como una **acción global** accesible desde cualquier estado de sesión activa (Flujos C, D, E, F, G), produciendo un Estado de Proceso `[EP]` transitorio (serialización en curso) y una Notificación `[N]` de resultado (éxito/fallo). La subida a Google Drive y el Cover Traffic (RF-05.5) son procesos de fondo sin superficie de interacción propia — sus notificaciones de estado (sync completa/fallida) se modelan como nodos `[N]` accesibles desde cualquier flujo activo. Los nodos concretos de guardado y sincronización se inventarían en la Sección 3 dentro de los flujos desde los cuales se invocan, y sus transiciones se documentan como **transiciones globales** en §4.1.
- **Fase 6 — Sellado y Protección (HU-07):** No genera un flujo dedicado porque el sellado es una **transición terminal** desde cualquier estado de sesión activa hacia la pantalla de desbloqueo (Flujo B). El cierre explícito (RF-01.3) se modela como una acción global que desencadena un Estado de Proceso `[EP]` de auto-guardado condicional (invocando el pipeline de HU-06) seguido de zeroing y retorno a `B1`. El bloqueo automático por inactividad (RF-10.5, solo `D M`) se modela como un evento del sistema (`auto:timeout-inactividad`) que dispara la misma transición terminal desde cualquier nodo de sesión activa hacia `B1`. Ambos mecanismos se documentan como **transiciones globales** en §4.1, no como flujo independiente.

### 2.2. Formato de Identificación de Nodos

Cada nodo se identifica con un código compuesto por el **prefijo de flujo** (letra mayúscula) y un **número de secuencia** (entero positivo), opcionalmente extendido con **sub-estados** mediante notación de punto.

| Formato | Uso | Ejemplo |
| :--- | :--- | :--- |
| `X#` | Nodo principal del flujo X, número secuencial # | `A1`, `B3`, `C2` |
| `X#.#` | Sub-estado o variante contextual de un nodo principal | `D2.1` (modo visualización), `D2.2` (modo edición) |

**Reglas de asignación:**

- La secuencia numérica dentro de cada flujo **no implica orden estricto de navegación** — refleja el orden lógico de inventario, no la ruta obligatoria del usuario. Las rutas de navegación se definen explícitamente en la Sección 4 (Matriz de Transiciones).
- Los sub-estados (`X#.#`) representan **modos o variantes de un mismo nodo** que comparten la misma superficie visual pero difieren en las acciones habilitadas o en el estado de los datos presentados (ej. vista de lectura vs. vista de edición de un activo).
- Todo nodo — principal o sub-estado — debe estar vinculado a al menos una Historia de Usuario en la Sección 3 (Inventario de Nodos).

### 2.3. Clasificación de Tipos de Nodo

Cada nodo del mapa pertenece a una de las siguientes categorías tipológicas. El tipo se declara en la columna "Propósito Lógico del Estado" del inventario (Sección 3), no como parte del identificador.

| Tipo | Abreviatura | Descripción | Ejemplo de uso |
| :--- | :---: | :--- | :--- |
| **Vista** | `[V]` | Pantalla completa o estado de interfaz que ocupa la totalidad del área principal de la aplicación. Es el tipo más común. | Pantalla de desbloqueo, panel principal de inventario, detalle de activo. |
| **Modal** | `[M]` | Diálogo superpuesto que bloquea la interacción con la vista subyacente hasta que el usuario ejecuta una acción deliberada (confirmar, cancelar, aceptar riesgo). Requiere cierre explícito. | Advertencia entrópica no descartable, confirmación de eliminación, advertencia de pérdida de archivo-llave. |
| **Panel** | `[P]` | Superficie contextual que se despliega dentro de una vista sin reemplazarla (panel lateral, cajón expandible, sección colapsable). No bloquea la interacción con el resto de la vista. | Panel de configuración del generador de contraseñas, panel de flujo OAuth. |
| **Estado de Proceso** | `[EP]` | Estado transitorio que representa una operación en curso del sistema con retroalimentación visual (indicador de progreso, spinner). El usuario no puede interactuar más allá de cancelar (si aplica). | Derivación KDF en progreso, creación de bóveda en progreso, guardado/sincronización en curso. |

> **Nota de rendimiento (RNF-06.3):** Los nodos `[EP]` siempre presentan un indicador de progreso visible dado que representan operaciones de duración perceptible. Toda transición entre nodos que **no** se modele como `[EP]` se considera _operación inmediata_: el sistema debe proveer retroalimentación visual al usuario en **≤ 200 ms** desde la acción del usuario (RNF-06.3). Si una operación requiere procesamiento superior a este umbral, debe modelarse como nodo `[EP]` con indicador de progreso.
| **Notificación** | `[N]` | Elemento efímero de retroalimentación (toast, snackbar, badge) que confirma una acción o informa de un evento sin interrumpir el flujo. Se auto-descarta o requiere un gesto mínimo. | Confirmación de copia al portapapeles, alerta de sincronización remota fallida, notificación de degradación KDF. |

### 2.4. Marcadores de Disponibilidad por Plataforma

WhiteLightPass opera en tres clientes entregados secuencialmente (§5 del User Story Mapping). Cada nodo del inventario debe declarar en qué plataformas está disponible usando los siguientes marcadores:

| Marcador | Plataforma | Release de Incorporación |
| :---: | :--- | :--- |
| **`D`** | Escritorio (Windows — .NET / WinUI) | Release 1 |
| **`M`** | Móvil (Android — Kotlin) | Release 2 |
| **`W`** | Web (Angular / TypeScript) | Release 3 |

**Convenciones de uso:**

- Un nodo disponible en todas las plataformas se marca `D M W` (o se omite el marcador cuando el contexto es inequívoco).
- Un nodo exclusivo de plataformas nativas se marca `D M` — aplica a funcionalidades como el bloqueo automático por inactividad (RF-10.5) y el autocompletado del SO (RF-04.3), que no están disponibles en Web.
- Un nodo excluido de una plataforma específica se documenta con la exclusión explícita y la justificación (ej. "No disponible en Web — RNF-02.5 / limitaciones inherentes de la plataforma").
- El marcador de plataforma se declara en la columna correspondiente del inventario de nodos (Sección 3) y en las restricciones de la matriz de transiciones (Sección 4).

**Exclusiones de plataforma conocidas (derivadas de las HU y el story map):**

| Funcionalidad | Nodos afectados | Excluida en | Justificación |
| :--- | :--- | :---: | :--- |
| Autocompletado / asistencia de llenado del SO (RF-04.3) | Nodos del Flujo D relacionados con inyección directa | `W` | Limitaciones inherentes de la plataforma web; solo aplica copia al portapapeles (RF-04.1, RF-04.2). |
| Bloqueo automático por inactividad (RF-10.5) | Nodos del Flujo F (configuración de timeout) y transición de sellado automático | `W` | Limitaciones inherentes de la plataforma web; solo aplica cierre explícito (RF-01.3) con zeroing. |
| Tokens OAuth persistentes (refresh token) | Nodos del Flujo F (estado de vinculación de Google Drive) | `W` | En Web, los tokens residen en memoria de sesión exclusivamente (RNF-02.6); se pierden al cerrar la pestaña. |
| OS Memory Lock — bloqueo de paginación a disco (RNF-02.2) | Región de material criptográfico en sesión activa: `B2` hasta `B4` (sesión iniciada vía autenticación), y `A5` hasta `B4` (sesión activa resultante de la génesis del Contenedor) | `W` | El cliente web no puede invocar `VirtualLock` (Windows) ni `mlock` (Android/Linux). Las páginas de RAM con material criptográfico son vulnerables a paginación al archivo de intercambio del SO. Esta limitación inherente del entorno web está documentada al usuario mediante el aviso en `B1` (RNF-02.5, Invariante 2 §4.1 del SDD). |

**Diferimientos de capacidad por release (disponibilidad temporal):**

Además de las exclusiones permanentes de plataforma, ciertas capacidades están **diferidas a un release posterior** dentro de una plataforma que sí las soporta (Story Map §5.1). Estos diferimientos no alteran los marcadores `D M W` del nodo — el nodo existe en la plataforma — pero afectan su release de primera implementación. La Sección 3 (Inventario de Nodos) declara el release de primera implementación de cada nodo en su columna correspondiente.

| Capacidad diferida | Plataforma | Release de diseño | Diferida a | Justificación (Story Map §5.1) |
| :--- | :---: | :---: | :---: | :--- |
| Autocompletado / asistencia de llenado del SO (RF-04.3) | `D M` | Release 1 | Release 2 | Requiere integración profunda con el SO; se implementa tras estabilizar el core. |
| Cover Traffic a frecuencia constante (RF-05.5) | `D M W` | Release 1 | Release 2 | Requiere el motor de sincronización estabilizado como prerequisito. |

### 2.5. Vocabulario Estándar de Eventos y Gatillos

Las transiciones entre nodos (Sección 4) se describen mediante un vocabulario controlado de eventos. Cada transición declara exactamente un evento que la dispara.

**Eventos del Agente Operador (acciones explícitas del usuario):**

| Evento | Semántica |
| :--- | :--- |
| `tap:[elemento]` | El usuario interactúa con un elemento de la interfaz (clic en escritorio, toque en móvil, clic en web). Es el evento más genérico de interacción deliberada. |
| `submit:[formulario]` | El usuario confirma un formulario (creación de bóveda, edición de activo, cambio de frase de paso). Implica validación previa. |
| `cancel` | El usuario cancela la operación en curso y retorna al estado anterior. No se produce ningún efecto secundario. |
| `input:[campo]` | El usuario ingresa o modifica texto en un campo de entrada (frase de paso, búsqueda, campo de activo). Puede disparar evaluaciones en tiempo real (indicador de fortaleza entrópica). |
| `select:[elemento]` | El usuario selecciona un ítem de una lista o estructura (un activo del inventario, un grupo, un archivo-llave del sistema de archivos). |
| `nav:[destino]` | El usuario navega explícitamente hacia una sección (menú, barra lateral, botón de retorno). |
| `usr:[acción]` | El usuario activa una función global persistente desde la barra de navegación principal o los controles persistentes de la aplicación (tab de inventario, engranaje de ajustes, botón de guardar, botón de cerrar sesión, ícono de generador). Disponible desde cualquier nodo de sesión activa. |

**Eventos del Sistema (procesos internos o automáticos):**

| Evento | Semántica |
| :--- | :--- |
| `auto:verificación-exitosa` | La validación AEAD/AAD de la Cabecera y/o la verificación HMAC del Payload se completó sin errores. |
| `auto:fail-closed` | Cualquier paso de verificación criptográfica ha fallado. Desencadena zeroing + *(D M)* liberación OS Memory Lock (`VirtualUnlock`/`munlock` — RNF-02.2, dado que fue activado al inicio de `B2` y toda ruta de salida debe liberarlo) y retorno a pantalla de desbloqueo (Invariantes 5 y 6, §4.1 del SDD). |
| `auto:sync-remota-completada` | La subida a Google Drive tras un guardado real del usuario se completó exitosamente; o la re-serialización completa del Contenedor por cambio de frase de paso o actualización KDF (HU-08 — G3/G6) fue persistida localmente y subida a Google Drive exitosamente; o la descarga + verificación de integridad criptográfica del Contenedor remoto (AEAD/AAD de la Cabecera + HMAC por bloque — misma cadena que HU-03 verifica; Invariante 1 §4.1 del SDD: el Canal Simétrico Ciego se asume comprometido y el Contenedor porta sus mecanismos intrínsecos) + fusión CRDT de la versión remota se completó en segundo plano. Las sincronizaciones de Cover Traffic no disparan este evento (silenciosas — RNF-08.2). |
| `auto:sync-remota-fallida` | La subida a Google Drive tras un guardado real del usuario falló; o la subida a Google Drive de la re-serialización por cambio de frase de paso / actualización KDF (HU-08 — G3/G6) falló; o la verificación de integridad del Contenedor remoto falló (se descarta la copia remota). Los fallos de Cover Traffic no disparan este evento (silenciosos). |
| `auto:timeout-inactividad` | El temporizador de inactividad ha expirado sin interacción del usuario. Solo en plataformas nativas (`D M`). |
| `auto:timeout-portapapeles` | El periodo de caducidad del portapapeles ha expirado. |
| `auto:guardado-completo` | El pipeline de serialización + persistencia local se completó exitosamente. |
| `auto:génesis-completa` | La generación de parámetros criptográficos y la serialización del Contenedor inicial se completaron exitosamente. Transición automática a sesión activa (`C1`). |
| `auto:génesis-fallida` | Error crítico durante el pipeline de génesis criptográfica (ej. fallo de escritura en disco, error de sistema, espacio insuficiente). La operación es atómica (HU-01 CA-10): no queda ningún archivo parcial en disco. *(D M)* El OS Memory Lock adquirido al inicio de `A5` se libera (`VirtualUnlock`/`munlock` — RNF-02.2). El sistema muestra una notificación de error genérica y retorna a `A2` para que el usuario pueda revisar la configuración y reintentar. |
| `auto:degradación-kdf-detectada` | La medición periódica del tiempo de derivación KDF ha determinado que el tiempo efectivo está consistentemente por debajo del umbral seguro (< 0.5 s), indicando que la protección temporal contra fuerza bruta se ha degradado en el hardware actual (HU-08, RF-08.1). |
| `auto:sellado-completado` | El pipeline de sellado (auto-guardado condicional + detención del Cover Traffic + limpieza inmediata del portapapeles WLP + zeroing completo de todo material criptográfico y datos sensibles en RAM + *(D M)* liberación explícita del bloqueo de páginas OS Memory Lock — `VirtualUnlock`/`munlock` — RNF-02.2) ha concluido exitosamente. Retorna el sistema a la pantalla de desbloqueo (`B1`). Disparado al completarse `B4`. |
| `auto:error-guardado-local` | La escritura local del Contenedor cifrado en disco falló (ej. disco lleno, permiso denegado). La subida remota no se ejecuta (RNF-04.4). |
| `auto:navegación-fuera-del-activo` | Cualquier transición que aleja al usuario del detalle de activo mientras la contraseña está revelada (desde `D2.1`). Desencadena zeroing automático del texto plano descifrado antes de ejecutar la transición de destino (§3.1 Fase 3 del SDD — Invariante 2). |
| `auto:recifrado-completado` | El pipeline completo de re-derivación criptográfica (nuevas Sales CSPRNG → Argon2id → HKDF → nuevas sub-llaves) + re-serialización del Contenedor con Nonce fresco tras un cambio de frase de paso (HU-08) ha concluido exitosamente. |
| `auto:actualización-kdf-completada` | El pipeline completo de re-derivación con nuevos parámetros KDF + Sales frescas CSPRNG + re-serialización del Contenedor (HU-08) ha concluido exitosamente. |
| `OAuth:éxito` | El flujo OAuth externo (Google) se completó exitosamente: los tokens fueron intercambiados con el proveedor, almacenados en el almacén seguro del SO, y la verificación básica de conectividad con Google Drive confirmó que el acceso es operativo (HU-02 paso 4). Solo cuando los tres sub-pasos concluyen exitosamente se dispara este evento. |
| `OAuth:cancelado` | El usuario cerró la ventana OAuth, denegó los permisos, o el flujo falló por error de red o de la API del proveedor de autenticación. Cubre todos los escenarios de resultado no-exitoso del flujo — tanto los iniciados por el usuario (cancelación manual, denegación de permisos) como los originados en la infraestructura (fallo de red, error de la API de Google). **También cubre el fallo de la verificación básica de conectividad con Google Drive ejecutada tras el intercambio exitoso de tokens** (HU-02 paso 4): si los tokens se obtuvieron pero Drive no es accesible, la vinculación se cancela, los tokens no se persisten en el almacén seguro del SO, la cuenta no se marca como vinculada, y se dispara este evento. |
| `auto:arranque-sin-bóveda` | La aplicación inicia y no detecta ningún Contenedor Criptográfico en el almacenamiento local (primer uso o bóveda eliminada). Enruta a `A1`. |
| `auto:arranque-con-bóveda` | La aplicación inicia y detecta un Contenedor Criptográfico válido en el almacenamiento local. Enruta directamente a `B1` sin mostrar `A1`. |

### 2.6. Reglas de Consistencia Cross-Platform

Para garantizar coherencia entre los tres clientes (Desktop, Mobile, Web) y la navegabilidad del mapa:

1. **Topología idéntica salvo exclusiones declaradas:** La estructura de nodos y transiciones es la misma en las tres plataformas. Las únicas diferencias permitidas son las **exclusiones de plataforma** documentadas en §2.4, derivadas estrictamente de las restricciones funcionales declaradas en las HU y el story map. Ningún nodo puede existir en una plataforma sin existir en el mapa general — la variación es por sustracción, nunca por adición.

2. **Adaptación de superficie, no de estructura:** Las diferencias entre plataformas son de **implementación visual** (ej. un panel lateral en escritorio puede ser un cajón deslizable en móvil, o un menú desplegable en web), no de estructura de navegación. Un nodo `C1` (inventario principal) existe en las tres plataformas con el mismo propósito lógico, las mismas transiciones posibles y las mismas HU vinculadas — aunque su representación visual difiera. Estas diferencias de superficie se resuelven en los wireframes (documento posterior), no en este mapa.

3. **Un solo mapa, tres marcadores:** Este documento define un **mapa unificado** con marcadores de plataforma por nodo. No se crean mapas separados por plataforma. La sección de transiciones (§4) utiliza la columna "Condición / Regla de Negocio" para documentar restricciones de plataforma en transiciones específicas.

4. **Orden de construcción de releases:** Los nodos marcados exclusivamente `D` se implementan en Release 1. Los nodos que agregan `M` se implementan en Release 2. Los nodos que agregan `W` se implementan en Release 3. Ningún nodo puede referenciar en su columna de releases un release anterior al de las HU que lo justifican.

## 3. Inventario de Nodos de Interacción (Vistas)

Cada nodo representa un estado de interfaz con un propósito lógico verificable contra al menos una Historia de Usuario. El inventario se organiza por flujos lógicos (§2.1). Cada tabla declara por nodo:

- **Tipo:** Categoría tipológica del nodo según §2.3 (`[V]` Vista, `[M]` Modal, `[P]` Panel, `[EP]` Estado de Proceso, `[N]` Notificación).
- **Plataformas:** Disponibilidad por cliente según §2.4 (`D` Escritorio, `M` Móvil, `W` Web).
- **Release:** Release de primera implementación. La mayoría de los nodos se implementan en R1 (Escritorio). Las excepciones se anotan explícitamente y corresponden a los diferimientos declarados en §2.4.

### Flujo A — Génesis del Contenedor

| ID Nodo | Nombre del Nodo | Tipo | Plataformas | Release | Propósito Lógico del Estado | HU Vinculadas |
| :---: | :--- | :---: | :---: | :---: | :--- | :--- |
| `A1` | Pantalla de Bienvenida | `[V]` | `D M W` | R1 | Primera pantalla que se muestra cuando no existe bóveda (primer uso) o cuando el usuario solicita crear una bóveda nueva. Presenta la opción de iniciar la creación. Si ya existe una bóveda, la aplicación muestra `B1` directamente. | HU-01 |
| `A2` | Formulario de Creación de Bóveda | `[V]` | `D M W` | R1 | Formulario de creación: campo de frase de paso maestra (con toggle mostrar/ocultar), campo de confirmación de frase de paso, indicador de fortaleza entrópica en tiempo real (RF-03.3, RNF-01.8), y opción para habilitar archivo-llave como segundo vector de entropía. Si se activa el archivo-llave, presenta selector de archivos del sistema. | HU-01 |
| `A3` | Advertencia de Pérdida de Archivo-Llave | `[M]` | `D M W` | R1 | Advertencia no descartable: la pérdida, modificación o corrupción del archivo-llave resulta en imposibilidad absoluta de abrir la bóveda, sin mecanismo de recuperación. Requiere confirmación explícita ("Entiendo la implicación") antes de proceder. Se muestra al activar la opción de archivo-llave en `A2`. | HU-01 |
| `A4` | Advertencia de Entropía Baja (Génesis) | `[M]` | `D M W` | R1 | Advertencia no descartable cuando la frase de paso está por debajo del umbral entrópico mínimo (RNF-01.8). Requiere acción deliberada ("Entiendo el riesgo, continuar"). **No bloquea** la creación — el usuario conserva la decisión final (soberanía individual). | HU-01 |
| `A5` | Génesis Criptográfica en Progreso | `[EP]` | `D M W` | R1 | *(Solo en `D M`)* Al iniciar el pipeline de generación de material criptográfico, la aplicación solicita OS Memory Lock (`VirtualLock` en `D`, `mlock` en `M` — RNF-02.2, Invariante 2 §4.1 del SDD) sobre las regiones de memoria que alojarán las sub-llaves derivadas y demás material criptográfico de la sesión activa resultante, impidiendo su paginación a disco hasta el zeroing en `B4`. Si el pipeline falla (`auto:génesis-fallida`), el OS Memory Lock se libera inmediatamente. Indicador de progreso durante: calibración de parámetros KDF al hardware local (0.5–1.5 s objetivo), generación de Sales/Seeds/Nonce ≥ 192 bits/Testigo de Verificación Temprana/Protected Stream Key/Magic Numbers, cadena de derivación (Argon2id → HKDF → sub-llaves) → **destrucción de vectores de entropía (frase de paso, archivo-llave si aplica, pre-llave, Llave Compuesta — RF-09.3)**, autenticación AEAD/AAD de la Cabecera, y serialización del Payload vacío (pipeline completo: compresión → padding → autenticación AEAD Cabecera con AAD → cifrado → HMAC). El Contenedor resultante tiene el tamaño del **primer escalón de padding** — independientemente de que el Payload esté vacío, un observador externo no puede inferir que la bóveda está vacía ni el número de activos a partir del tamaño del archivo (Invariante 3 SDD, HU-01 CA-14, RF-07.1). Al completarse, transición automática a `C1` (sesión activa con inventario vacío). | HU-01 |

### Flujo B — Autenticación y Desbloqueo

| ID Nodo | Nombre del Nodo | Tipo | Plataformas | Release | Propósito Lógico del Estado | HU Vinculadas |
| :---: | :--- | :---: | :---: | :---: | :--- | :--- |
| `B1` | Pantalla de Desbloqueo | `[V]` | `D M W` | R1 | Puerta de entrada obligatoria a toda sesión. Campo de frase de paso maestra (con toggle mostrar/ocultar) — modo de autenticación mínimo (RF-09.1). Si la bóveda fue creada con archivo-llave, muestra selector de archivo-llave como segundo vector de entropía (RF-09.2). Es también el destino de retorno tras Fail-Closed (`B3`), sellado explícito o bloqueo automático por inactividad (`B4`). *(Solo en `W`)* Muestra un aviso informativo visible al usuario sobre las garantías de aislamiento de memoria inferiores del entorno web respecto a los clientes nativos (RNF-02.5). | HU-03, HU-07 |
| `B2` | Resolución Criptográfica en Progreso | `[EP]` | `D M W` | R1 | *(Solo en `D M`)* Al iniciar la derivación, la aplicación activa el bloqueo de páginas de memoria del SO sobre las regiones que alojarán material criptográfico (`VirtualLock` en `D`, `mlock` en `M` — RNF-02.2, Invariante 2 §4.1 del SDD), impidiendo su paginación a disco hasta el zeroing — en `B4` si la apertura es exitosa (completando el ciclo de aislamiento volátil), o inmediatamente en `B3` si la verificación falla (Fail-Closed). Indicador de progreso durante la cadena completa de resolución: hasheo → pre-llave bruta → Argon2id (0.5–1.5 s) → HKDF sub-llaves → validación AEAD/AAD de la Cabecera con Testigo → **destrucción de vectores de entropía (frase de paso, archivo-llave si aplica, pre-llave, Llave Compuesta — RF-09.3) → carga de la Protected Stream Key desde la Cabecera descifrada (RNF-01.6)** → descifrado secuencial del Payload con verificación HMAC por bloque, con liberación iterativa de bloques de memoria conforme se consumen para evitar acumulación del Payload completo descifrado en RAM (§3.4 del SDD) (descifrado del Payload en **≤ 500 ms** para hasta 500 activos, excluyendo KDF — RNF-03.2) → eliminación del padding dinámico → descompresión determinista → carga del Log Mutacional en RAM (pipeline inverso completo — HU-03 CA-19). **Los campos de Cabecera desconocidos de versiones futuras no abortan la apertura: se leen, se preservan en memoria y se re-serializan intactos en operaciones de guardado posteriores (RF-08.3, RNF-07.1 — HU-03 CA-09).** El usuario no puede interactuar. Al completarse, transición a `C1`. | HU-03, HU-08 |
| `B3` | Error de Verificación (Fail-Closed) | `[N]` | `D M W` | R1 | Notificación genérica de error mostrada sobre `B1` tras abort Fail-Closed. Todo material criptográfico ha sido destruido (zeroing); *(solo en `D M`)* el OS Memory Lock activado al inicio de `B2` se libera explícitamente (`VirtualUnlock`/`munlock` — RNF-02.2) tras el zeroing, dado que toda ruta de salida de `B2` debe liberar el bloqueo. El mensaje **no revela** en qué etapa falló la verificación (Invariantes 5 y 6, §4.1 del SDD; RNF-04.3 — todo fallo en verificación AEAD de Cabecera, Testigo, o HMAC de bloque individual debe resultar en abort Fail-Closed con zeroing inmediato). Aplica ante: frase de paso incorrecta, archivo-llave incorrecto, Cabecera alterada (Downgrade Attack) o corrupción de bloque HMAC. | HU-03 |
| `B4` | Sellado en Progreso | `[EP]` | `D M W` | R1 | Indicador de progreso durante el cierre de sesión: auto-guardado de cambios pendientes (si existen, invocando pipeline de HU-06), detención del Cover Traffic (si activo), limpieza inmediata del portapapeles (si contiene contenido de WhiteLightPass), zeroing completo de todo material criptográfico y datos sensibles en RAM. *(Solo en `D M`)* Tras el zeroing, liberación explícita del bloqueo de páginas de memoria del SO (`VirtualUnlock` en `D`, `munlock` en `M` — RNF-02.2, Invariante 2 §4.1 del SDD), completando el ciclo de aislamiento volátil iniciado en `B2` (sesión de autenticación) o en `A5` (sesión post-génesis). Al completarse, retorno a `B1`. Disparado por cierre explícito del usuario o por `auto:timeout-inactividad` (solo `D M`). | HU-07, HU-06 |

### Flujo C — Panel Principal e Inventario

Los nodos `C6`–`C10` corresponden a la Fase 5 del viaje del agente (Persistencia y Sincronización — HU-06), absorbida en este flujo según §2.1 porque `C1` es la superficie principal de sesión desde la cual se invocan las operaciones de guardado y donde se reciben las notificaciones de sincronización. Sus transiciones se documentan como **transiciones globales** en §4.1, ya que son accesibles desde cualquier nodo de sesión activa (Flujos C, D, E, F, G).

| ID Nodo | Nombre del Nodo | Tipo | Plataformas | Release | Propósito Lógico del Estado | HU Vinculadas |
| :---: | :--- | :---: | :---: | :---: | :--- | :--- |
| `C1` | Inventario Principal | `[V]` | `D M W` | R1 | Superficie central de la sesión activa. Listado jerárquico de grupos y activos. Barra de búsqueda integrada por coincidencia parcial en título, usuario y URL (≤ 100 ms, RNF-03.3). Acciones rápidas por activo (copiar usuario, copiar contraseña). Punto de entrada a: crear activo (`→ D1`), detalle de activo (`→ D2`), gestión de grupos (`→ C2`–`C5`), generador independiente (`→ E1`), configuración (`→ F1`), mantenimiento criptográfico (`→ G1`, `G5`), guardado explícito (`→ C6`) y cierre de sesión (`→ B4`). | HU-04, HU-05 |
| `C2` | Crear Grupo | `[M]` | `D M W` | R1 | Diálogo para crear un nuevo grupo. Campo de nombre. Selección de grupo padre (raíz o grupo existente). La operación se registra como Delta individual en el Log Mutacional (RF-02.6, RF-06.1). | HU-04 |
| `C3` | Renombrar Grupo | `[M]` | `D M W` | R1 | Diálogo para cambiar el nombre de un grupo existente. Campo de nuevo nombre. Registrado como Delta individual. | HU-04 |
| `C4` | Mover Activo o Grupo | `[M]` | `D M W` | R1 | Diálogo para seleccionar grupo destino al mover un activo o un grupo dentro de la jerarquía. Muestra la estructura de grupos para selección de destino. Registrado como Delta individual. | HU-04 |
| `C5` | Confirmar Eliminación de Grupo | `[M]` | `D M W` | R1 | Diálogo de confirmación para eliminar un grupo. Define la política para los activos contenidos (reasignar al nivel superior o eliminar individualmente). Todas las operaciones resultantes se registran como Deltas individuales. | HU-04 |
| `C6` | Guardado en Progreso | `[EP]` | `D M W` | R1 | Indicador de progreso durante el pipeline de serialización: compresión → padding dinámico → autenticación AEAD de la Cabecera con AAD → cifrado → HMAC por bloques. Disparado por acción explícita de guardar. Persiste localmente el Contenedor cifrado y, si Google Drive está vinculado, inicia subida remota en segundo plano; tras cada subida exitosa el sistema asegura la retención de al menos las **5 últimas revisiones históricas** del Contenedor en el historial de revisiones de Google Drive (RNF-04.2, HU-06 CA-09 — API `keepForever` o equivalente; si la API no soporta la retención o falla, se registra la incidencia sin bloquear la subida). **Los campos de Cabecera desconocidos de versiones futuras preservados en memoria desde la apertura se mantienen intactos en la nueva Cabecera producida — la re-serialización nunca descarta metadatos de versiones futuras (RF-08.3, RNF-07.1 — HU-08 CA-12). Accesible desde cualquier nodo de sesión activa** (transición global, §4.1). | HU-06, HU-08 |
| `C7` | Guardado Completado | `[N]` | `D M W` | R1 | Notificación efímera confirmando que la persistencia local del Contenedor cifrado se completó exitosamente. Si Google Drive está vinculado, la subida remota continúa en segundo plano (resultado en `C9` o `C10`). | HU-06 |
| `C8` | Error de Guardado Local | `[N]` | `D M W` | R1 | Notificación de error: la escritura local del Contenedor cifrado falló (disco lleno, permiso denegado — RNF-04.4). Puede originarse desde el guardado explícito (`C6`) o desde la re-serialización de mantenimiento criptográfico (`G3`/`G6`). La subida remota no se ejecuta. En el contexto de `G3`/`G6`, las sub-llaves anteriores permanecen activas (el zeroing de las previas ocurre solo tras persistencia exitosa). El usuario puede reintentar la operación de guardado desde `C1`. | HU-06, HU-08 |
| `C9` | Sincronización Remota Completada | `[N]` | `D M W` | R1 | Notificación de segundo plano: la subida a Google Drive se completó exitosamente, o la descarga + verificación de integridad criptográfica del Contenedor remoto (misma cadena AEAD/AAD + HMAC por bloque de HU-03 — RF-05.3, Invariante 1 §4.1 del SDD) + fusión CRDT de la versión remota se completó sin conflictos residuales. Puede aparecer durante cualquier flujo activo. | HU-06, HU-03 |
| `C10` | Sincronización Remota Fallida | `[N]` | `D M W` | R1 | Notificación de segundo plano: la subida a Google Drive falló, o la verificación de integridad del Contenedor remoto falló (se descartó la copia remota — Invariante 1 §4.1 del SDD: el Canal Simétrico Ciego y el Nodo de Almacenamiento Remoto se asumen inherentemente comprometidos; el Contenedor porta todos sus mecanismos de verificación de forma intrínseca y no requiere confianza en el canal — sesión local no afectada). | HU-06, HU-03 |

### Flujo D — Operación sobre Activos

| ID Nodo | Nombre del Nodo | Tipo | Plataformas | Release | Propósito Lógico del Estado | HU Vinculadas |
| :---: | :--- | :---: | :---: | :---: | :--- | :--- |
| `D1` | Crear Activo | `[V]` | `D M W` | R1 | Formulario de creación: título (obligatorio), nombre de usuario, contraseña, URL, notas de texto libre (RF-02.1). El alcance de los campos se limita estrictamente a texto estructurado — sin soporte para adjuntos binarios en el ciclo inicial (RF-02.7, HU-04 CA-21). El campo de contraseña soporta ingreso manual (con **indicador de fortaleza entrópica en tiempo real** — RF-03.3, HU-04 CA-19) o generación vía `E1` en modo contextual. Al confirmar, el activo recibe UUID, la creación se registra como Delta de Suma (RF-06.1), y la contraseña se almacena cifrada JIT en RAM con IV único. El sistema soporta hasta **10,000 activos** por bóveda como techo de diseño (RNF-03.6); al alcanzar ese límite, la creación se rechaza con notificación informativa inline — el usuario puede cancelar o eliminar activos existentes. | HU-04 |
| `D2` | Detalle de Activo | `[V]` | `D M W` | R1 | Vista de lectura de un activo individual. Campos no sensibles visibles en texto plano. Contraseña ofuscada (asteriscos o equivalente). Acciones disponibles: revelar contraseña (`→ D2.1`), copiar campo al portapapeles (`→ D5`), editar (`→ D3`), eliminar (`→ D4`), autocompletado del SO (`→ D6`, solo `D M`, R2). | HU-04, HU-05 |
| `D2.1` | Detalle de Activo — Contraseña Revelada | `[V]` | `D M W` | R1 | Sub-estado de `D2`. Contraseña descifrada JIT (XChaCha20 con Protected Stream Key + IV único derivado del hash de identidad del Delta, RNF-01.6). El texto plano se destruye de memoria al ocultar la contraseña o al navegar fuera del activo. Ventana de exposición mínima (Invariante 2, §4.1 del SDD). | HU-04, HU-05 |
| `D3` | Editar Activo | `[V]` | `D M W` | R1 | Formulario de edición de los campos de un activo existente (texto estructurado: título, usuario, contraseña, URL y notas — sin adjuntos binarios, RF-02.7, HU-04 CA-21). Cada cambio de campo se registra como Delta de Modificación individual en el Log Mutacional — no como sobrescritura monolítica (RF-02.3, RF-06.1). El campo de contraseña soporta ingreso manual (con indicador de fortaleza entrópica en tiempo real — RF-03.3, HU-04 CA-19) o generación vía `E1` en modo contextual. Si la contraseña se modifica, se re-cifra en RAM con IV renovado derivado del hash del nuevo Delta. | HU-04 |
| `D4` | Confirmar Eliminación de Activo | `[M]` | `D M W` | R1 | Diálogo de confirmación para eliminar un activo. La eliminación se registra como Delta de Revocación — sin borrado físico del historial (RF-02.4). El activo desaparece del inventario visible pero su cadena de Deltas se preserva para resolución CRDT y compactación eventual. | HU-04 |
| `D5` | Confirmación de Copia al Portapapeles | `[N]` | `D M W` | R1 | Notificación efímera confirmando que el campo sensible fue copiado al portapapeles del SO. La operación de copia previa (descifrado JIT + escritura al portapapeles) se completa en **≤ 50 ms** desde la acción del usuario (RNF-03.5). El temporizador de auto-destrucción se inicia (configurable en `F1`, por defecto 10–30 s, RF-04.2). Antes de limpiar, el sistema verifica que el contenido del portapapeles sigue siendo el de WhiteLightPass. | HU-05 |
| `D6` | Autocompletado del SO Ejecutado | `[N]` | `D M` | R2 | Notificación efímera confirmando que las credenciales fueron inyectadas en el campo de autenticación externo del SO vía mecanismo nativo (Autofill Framework en Android, APIs de automatización en Windows). Descifrado JIT exclusivo para el instante de inyección, zeroing inmediato posterior. No disponible en Web (§2.4). | HU-05 |

### Flujo E — Generador de Contraseñas

| ID Nodo | Nombre del Nodo | Tipo | Plataformas | Release | Propósito Lógico del Estado | HU Vinculadas |
| :---: | :--- | :---: | :---: | :---: | :--- | :--- |
| `E1` | Generador de Contraseñas | `[P]` | `D M W` | R1 | Configuración: longitud y composición de caracteres (mayúsculas, minúsculas, dígitos, símbolos). Generación exclusivamente vía CSPRNG del SO local (RNF-01.7, Invariante 7). Indicador de fortaleza entrópica en tiempo real (RF-03.3). Opera en dos modos: **(a) independiente** — invocado desde `C1` o menú, la contraseña generada se muestra para copia manual, sin asociar a activo; **(b) contextual** — invocado desde `D1` o `D3`, inyecta el resultado directamente en el campo de contraseña del activo. | HU-04 |

### Flujo F — Configuración del Sistema

| ID Nodo | Nombre del Nodo | Tipo | Plataformas | Release | Propósito Lógico del Estado | HU Vinculadas |
| :---: | :--- | :---: | :---: | :---: | :--- | :--- |
| `F1` | Panel de Configuración | `[V]` | `D M W` | R1 | Panel central de preferencias del sistema. Contiene: duración de caducidad del portapapeles (RF-04.2, por defecto 10–30 s), timeout de bloqueo automático por inactividad (RF-10.5, RNF-03.8 — rango 1–30 min, por defecto 5 min, sin opción "nunca" — solo `D M`). **A partir de R2** se incorpora el control de frecuencia de Cover Traffic (RF-05.5); en R1, este control no se muestra en la interfaz. El Cover Traffic ejecuta re-serializaciones periódicas a **frecuencia constante configurable** ($t = \text{constante}$): cada ciclo produce un Contenedor con **Nonce CSPRNG fresco y bytes de padding aleatorios nuevos**, generando un binario criptográficamente distinto pero de tamaño idéntico al escalón de padding vigente — indistinguible de un guardado real tanto en tamaño como en cadencia temporal (RNF-08.2, HU-06 CA-18/CA-19). Cuando un guardado real del usuario coincide o se intercepta con el ciclo de Cover Traffic, el sistema integra ambas operaciones y **recalcula el próximo ciclo desde ese punto** para mantener la cadencia constante sin irregularidades observables (HU-06 §Cover Traffic). Punto de entrada a la gestión de vinculación de Google Drive (`→ F2`). | HU-02, HU-05, HU-06, HU-07 |
| `F2` | Estado de Vinculación Google Drive | `[P]` | `D M W` | R1 | Muestra el estado actual: vinculada (correo de la cuenta + opción de desvincular) o no vinculada (opción de vincular). Punto de entrada al flujo OAuth (`→ F3`) o a la confirmación de desvinculación (`→ F6`). Los tokens no se almacenan dentro del Contenedor Criptográfico — en `D` y `M` existen en el almacén seguro del SO (Credential Manager/DPAPI en `D`; Android Keystore en `M`); en `W` residen en memoria de sesión exclusivamente y se pierden al cerrar la pestaña del navegador (RNF-02.6; ver §2.4). | HU-02 |
| `F3` | Flujo OAuth en Progreso | `[EP]` | `D M W` | R1 | El sistema ha redirigido al usuario al endpoint de autorización de Google: mediante el **navegador del sistema** en `D`; mediante el **WebView / Chrome Custom Tabs del SO** en `M`; o mediante **redirección de página o ventana emergente del propio navegador** en `W` (sin WebView independiente — el cliente web ya corre dentro del browser). WhiteLightPass solicita los scopes mínimos necesarios y espera el código de autorización. La autenticación ocurre íntegramente en el dominio de Google — WhiteLightPass nunca captura la contraseña de Google. Tras recibir el código de autorización, el sistema ejecuta en este mismo estado EP: **(1)** el intercambio del código por tokens (access token + refresh token) mediante el flujo OAuth 2.0 estándar; y **(2)** una verificación básica de conectividad con Google Drive para confirmar que los tokens son funcionales y el acceso al directorio de sincronización es operativo (HU-02 paso 4). Solo si ambos sub-pasos concluyen exitosamente se dispara `OAuth:éxito`; cualquier fallo en cualquier sub-paso dispara `OAuth:cancelado`. | HU-02 |
| `F4` | Vinculación Exitosa | `[N]` | `D M W` | R1 | Notificación confirmando que Google Drive se vinculó exitosamente. Muestra el correo de la cuenta vinculada. El canal de sincronización queda habilitado. | HU-02 |
| `F5` | Vinculación Cancelada o Fallida | `[N]` | `D M W` | R1 | Notificación informando que el flujo OAuth fue cancelado por el usuario o falló. No se almacenó ningún token. Sin efectos secundarios. | HU-02 |
| `F6` | Confirmar Desvinculación de Google Drive | `[M]` | `D M W` | R1 | Diálogo de confirmación para desvincular. Informa que: toda sincronización se detendrá, la copia local permanece intacta, los tokens serán revocados (best-effort) y eliminados explícitamente del almacén seguro del SO. Permite vincular otra cuenta posteriormente. | HU-02 |

### Flujo G — Mantenimiento Criptográfico

| ID Nodo | Nombre del Nodo | Tipo | Plataformas | Release | Propósito Lógico del Estado | HU Vinculadas |
| :---: | :--- | :---: | :---: | :---: | :--- | :--- |
| `G1` | Cambiar Frase de Paso | `[V]` | `D M W` | R1 | Formulario: nueva frase de paso maestra **(con toggle mostrar/ocultar)** + campo de confirmación + indicador de fortaleza entrópica en tiempo real (RNF-01.8). Si la bóveda tiene archivo-llave configurado, se muestra como contexto informativo (no modificable desde aquí). Validación: ambos campos deben coincidir. | HU-08 |
| `G2` | Advertencia de Entropía Baja (Cambio de Frase de Paso) | `[M]` | `D M W` | R1 | Misma mecánica que `A4`: advertencia no descartable sin acción deliberada de confirmación cuando la nueva frase de paso está por debajo del umbral entrópico mínimo. **No bloquea** el cambio — principio de soberanía individual. | HU-08 |
| `G3` | Re-cifrado en Progreso | `[EP]` | `D M W` | R1 | Indicador de progreso durante: generación de nuevas Sales CSPRNG, re-derivación completa (Argon2id → HKDF → nuevas sub-llaves) → destrucción de vectores de entropía de la re-derivación (nueva frase de paso, archivo-llave si aplica, pre-llave, Llave Compuesta — RF-09.3), re-serialización invocando el pipeline completo de HU-06 con Nonce fresco ≥ 192 bits — los campos de Cabecera desconocidos preservados en memoria desde la apertura se mantienen intactos en la nueva Cabecera producida (RF-08.3, HU-08 CA-12). Al completarse la persistencia local exitosa, las sub-llaves **anteriores** también se destruyen (zeroing) y las nuevas reemplazan como material activo de la sesión. | HU-08 |
| `G4` | Notificación de Degradación KDF | `[N]` | `D M W` | R1 | Notificación proactiva no bloqueante: la medición periódica determinó que el tiempo de derivación KDF cayó consistentemente por debajo de 0.5 s en el hardware actual (RF-08.1). Sugiere al usuario actualizar los parámetros KDF (`→ G5`). Informativa — no interrumpe operaciones en curso ni fuerza acción inmediata. | HU-08 |
| `G5` | Actualizar Parámetros KDF | `[V]` | `D M W` | R1 | Re-ingreso obligatorio de frase de paso maestra **(con toggle mostrar/ocultar, + archivo-llave si configurado)**, ya que ambos vectores fueron destruidos de RAM tras la derivación inicial (RF-09.3). Ajuste de parámetros KDF: rondas, memoria, paralelismo. El sistema puede sugerir valores óptimos para mantener el rango de 0.5–1.5 s (RNF-03.1). El usuario conserva la decisión final. | HU-08 |
| `G6` | Actualización KDF en Progreso | `[EP]` | `D M W` | R1 | Indicador de progreso durante re-derivación con nuevos parámetros KDF + Sales frescas CSPRNG → nuevas sub-llaves → destrucción de vectores de entropía de la re-derivación (frase de paso re-ingresada, archivo-llave si aplica, pre-llave, Llave Compuesta — RF-09.3) → re-serialización completa del Contenedor. Mismo pipeline que `G3` — los campos de Cabecera desconocidos preservados en memoria desde la apertura se mantienen intactos en la nueva Cabecera producida (RF-08.3, HU-08 CA-12). Al completarse la persistencia local exitosa, sub-llaves del material criptográfico anterior destruidas (zeroing). | HU-08 |

### Resumen del Inventario

| Flujo | Nodos | Tipos |
| :--- | :---: | :--- |
| **A** — Génesis del Contenedor | 5 | 2 `[V]`, 2 `[M]`, 1 `[EP]` |
| **B** — Autenticación y Desbloqueo | 4 | 1 `[V]`, 2 `[EP]`, 1 `[N]` |
| **C** — Panel Principal e Inventario | 10 | 1 `[V]`, 4 `[M]`, 1 `[EP]`, 4 `[N]` |
| **D** — Operación sobre Activos | 7 | 4 `[V]`, 1 `[M]`, 2 `[N]` |
| **E** — Generador de Contraseñas | 1 | 1 `[P]` |
| **F** — Configuración del Sistema | 6 | 1 `[V]`, 1 `[P]`, 1 `[EP]`, 2 `[N]`, 1 `[M]` |
| **G** — Mantenimiento Criptográfico | 6 | 2 `[V]`, 1 `[M]`, 2 `[EP]`, 1 `[N]` |
| **Total** | **39** | 11 `[V]`, 9 `[M]`, 2 `[P]`, 7 `[EP]`, 10 `[N]` |

**Nodos exclusivos de plataformas nativas (`D M`):** `D6` (Autocompletado del SO — RF-04.3).
**Nodos con release diferido (R2):** `D6` (Autocompletado del SO — Story Map §5.1).
**Todos los demás nodos:** `D M W`, R1.

## 4. Matriz de Transiciones (Rutas de Navegación)

*Define todas las conexiones posibles entre los nodos inventariados. Esta tabla es el mapa de rutas estricto; si una conexión no está aquí, el agente no podrá realizar ese movimiento en el sistema real.*

### 4.1. Navegación Global o Transversal

*Define las transiciones que pueden invocarse desde cualquier nodo de sesión activa, con independencia del flujo en curso. Se organizan en dos categorías: **(1) transiciones iniciadas por el usuario** vía elementos de navegación persistentes (barra de navegación, menú principal, atajos de teclado); y **(2) transiciones iniciadas por el sistema** como notificaciones automáticas o eventos de estado. Toda transición de esta sección presupone sesión activa — los estados no autenticados (`A1`–`A5`, `B1`–`B3`) quedan fuera del alcance salvo que se indique explícitamente lo contrario.*

*Las **transacciones activas sin punto seguro de interrupción** (`A5`, `B2`, `C6`, `G3`, `G6`) bloquean todas las transiciones iniciadas por el usuario listadas a continuación. Las notificaciones de sistema (`C9`, `C10`, `G4`) pueden aparecer durante cualquier proceso activo sin interrumpirlo — son overlays no bloqueantes.*

| Destino Global | Evento / Gatillo | Restricciones o Excepciones |
| :--- | :--- | :--- |
| `C1` — Inventario Principal | `usr:ir-a-inventario` · Elemento de navegación persistente (ícono / tab "Inicio" en barra de navegación principal) | **Sin sesión activa:** no disponible desde `A1`–`A5`, `B1`–`B3`. **Bloqueado durante:** `C6`, `G3`, `G6` (transacciones activas). **Desde `D1` o `D3`** con cambios pendientes sin confirmar: el sistema solicita confirmación de descarte antes de navegar. `D M W`. |
| `F1` — Panel de Configuración | `usr:abrir-configuración` · Elemento de navegación persistente (ícono de engranaje / menú de ajustes) | **Sin sesión activa:** no disponible desde `A1`–`A5`, `B1`–`B3`. **Bloqueado durante:** `C6`, `F3` (OAuth en curso), `G3`, `G6`. **Desde `D1` o `D3`** con cambios pendientes sin confirmar: el sistema solicita confirmación de descarte antes de navegar (coherente con la regla aplicada a `C1`). `D M W`. |
| `E1` — Generador de Contraseñas *(modo independiente)* | `usr:abrir-generador` · Elemento de navegación persistente (ícono de generador / FAB / acción rápida). Este gatillo es distinto del modo contextual `tap:abrir-generador-contextual` invocado desde `D1` y `D3` (§4.2). | **Sin sesión activa:** no disponible desde `A1`–`A5`, `B1`–`B3`. **Bloqueado durante:** `C6`, `G3`, `G6`. **Desde `D1` o `D3`** con cambios pendientes sin confirmar: el sistema solicita confirmación de descarte antes de navegar (coherente con la regla aplicada a `C1` y `F1` — `E1` en modo independiente retorna a `C1` al cerrarse, lo que implica abandono del formulario activo). `D M W`. |
| `B4` → `B1` — Sellado explícito de sesión | `usr:cerrar-sesion` · Elemento de acción persistente (ícono de candado / botón "Bloquear" / atajo de teclado). El destino inmediato es `B4` (auto-guardado condicional + detención del Cover Traffic (si activo) + limpieza del portapapeles WLP (si aplica) + zeroing completo en RAM + *(D M)* liberación OS Memory Lock — `VirtualUnlock`/`munlock` — RNF-02.2); al completarse, retorno automático a `B1`. | **Sin sesión activa:** no disponible desde `A1`–`A5`, `B1`–`B3`. **Bloqueado durante:** `A5`, `B2`, `C6`, `G3`, `G6` (operaciones sin punto de interrupción seguro). `D M W`. |
| `B4` → `B1` — Bloqueo automático por inactividad | `auto:timeout-inactividad` · Evento del sistema al expirar el temporizador de inactividad configurado en `F1` (RF-10.5, RNF-03.8; rango 1–30 min, por defecto 5 min, sin opción "nunca"). Misma cadena que el sellado explícito: `B4` (auto-guardado condicional + detención del Cover Traffic (si activo) + limpieza del portapapeles WLP (si aplica) + zeroing + *(D M)* liberación OS Memory Lock — `VirtualUnlock`/`munlock` — RNF-02.2) → `B1`. Sin confirmación de usuario previa. | **Solo `D M`** — excluido en `W` (limitaciones de plataforma; ver §2.4). Se dispara desde cualquier nodo de sesión activa, sin bloqueo por transacciones activas: si `C6`, `G3` o `G6` están en curso cuando el temporizador expira, el bloqueo automático se ejecuta **inmediatamente al completarse dicha operación** (no se reinicia el contador — Invariante 2 del SDD). Si el temporizador aún no ha expirado cuando la operación termina, continúa contando normalmente desde donde estaba. |
| `C6` → `C7` / `C8` — Guardado explícito | `usr:guardar-explícito` · Atajo global de guardado (Ctrl+S en `D W` / gesto equivalente en `M` / botón "Guardar" en barra de acciones persistente) | **Sin sesión activa:** no disponible desde `A1`–`A5`, `B1`–`B3`. **Idempotente:** si `C6` ya está activo, la acción se ignora silenciosamente. El proceso corre en segundo plano; el nodo activo no cambia durante `C6`. `D M W`. |
| `C9` — Sincronización Remota Completada | `auto:sync-remota-completada` · Evento del sistema tras subida exitosa a Google Drive originada por un **guardado real del usuario** (explícito o auto-guardado al cerrar — RF-05.2), tras re-serialización completa del Contenedor por cambio de frase de paso o actualización KDF (HU-08 — G3/G6) subida exitosamente a Google Drive, o tras descarga + verificación de integridad criptográfica del Contenedor remoto (AEAD/AAD + HMAC por bloque — RF-05.3) + fusión CRDT sin conflictos residuales al abrir la sesión. **Las sincronizaciones de Cover Traffic (RF-05.5) son completamente silenciosas y no disparan este evento** — revelar su cadencia al usuario violaría RNF-08.2. | Visible desde cualquier nodo de sesión activa, **únicamente si Google Drive está vinculado**. Se auto-descarta sin requerir acción. No bloquea ninguna interacción en curso. `D M W`. |
| `C10` — Sincronización Remota Fallida | `auto:sync-remota-fallida` · Evento del sistema si la subida a Google Drive falla tras un **guardado real del usuario** (RF-05.2), si la subida a Google Drive de la re-serialización por cambio de frase de paso / actualización KDF (HU-08 — G3/G6) falla, o si la verificación de integridad del Contenedor remoto detecta corrupción al descargarlo (descartando la copia remota, RF-05.3). **Los fallos de sincronizaciones de Cover Traffic (RF-05.5) son silenciosos y no disparan este evento.** | Visible desde cualquier nodo de sesión activa, **únicamente si Google Drive está vinculado**. Requiere reconocimiento explícito del usuario (no se auto-descarta). La sesión y la copia local no se ven afectadas. `D M W`. |
| `G4` — Degradación KDF Detectada | `auto:degradación-kdf-detectada` · Evento del sistema evaluado y emitido **una única vez por sesión**, inmediatamente tras la resolución criptográfica exitosa en `B2` (RF-08.1). No se emite si no hay degradación detectada. | Visible desde cualquier nodo de sesión activa (se superpone sobre el primer nodo activo post-`B2`, típicamente `C1`). Overlay no bloqueante — no interrumpe operaciones en curso. Desde `G4` el usuario puede confirmar navegación a `G5` o descartar la notificación hasta la próxima sesión. `D M W`. |
| `D5` — Limpieza Automática del Portapapeles | `auto:timeout-portapapeles` · Evento del sistema al expirar el temporizador de caducidad del portapapeles configurado en `F1` (RF-04.2; por defecto 10–30 s). Se dispara desde cualquier nodo de sesión activa en que se haya copiado contenido de WhiteLightPass al portapapeles y éste aún no haya sido limpiado. | **Silencioso — no genera navegación.** El sistema verifica que el contenido actual del portapapeles coincide con el copiado por WhiteLightPass antes de limpiarlo, para no borrar contenido ajeno copiado posteriormente por otra aplicación (HU-05 CA-06). La notificación `D5` habrá expirado visualmente antes de este evento (la duración del overlay `D5` es independiente del periodo de caducidad del portapapeles). Opera desde cualquier nodo de sesión activa. `D M W`. |

### 4.2. Transiciones Específicas por Nodo

*Detalla los movimientos exactos desde cada nodo inventariado en §3 hacia otros nodos. Las transiciones globales (sellado, guardado explícito, navegación a C1/F1/E1 independiente, sincronización en segundo plano, degradación KDF, limpieza automática del portapapeles) ya están declaradas en §4.1 y **no se repiten aquí**. Esta sección solo documenta las transiciones locales de cada nodo — aquellas que existen exclusivamente en el contexto de ese nodo específico.*

*Los nodos de tipo `[N]` (Notificación) se documentan como **destinos** de las transiciones que los disparan. Su dismissal (auto-descarte o reconocimiento mínimo) no genera navegación — el usuario permanece en el nodo subyacente sobre el que se superponen.*

---

#### Enrutamiento Inicial de la Aplicación

| Nodo Origen | Nodo Destino | Evento / Gatillo | Condición / Regla de Negocio |
| :--- | :--- | :--- | :--- |
| *(arranque)* | `A1` | `auto:arranque-sin-bóveda` | La aplicación inicia y **no** detecta un Contenedor Criptográfico en el almacenamiento local. Primera apertura o bóveda eliminada. |
| *(arranque)* | `B1` | `auto:arranque-con-bóveda` | La aplicación inicia y detecta un Contenedor Criptográfico válido en el almacenamiento local. Flujo de desbloqueo inmediato. `A1` nunca se muestra. `D M W`. |

---

#### Flujo A — Génesis del Contenedor

| Nodo Origen | Nodo Destino | Evento / Gatillo | Condición / Regla de Negocio |
| :--- | :--- | :--- | :--- |
| `A1` | `A2` | `tap:crear-bóveda` | Usuario inicia la creación de una nueva bóveda. No hay condición de negocio; si no existe bóveda, esta es la única acción disponible desde `A1`. |
| `A2` | `A3` | `tap:activar-archivo-llave` | Usuario activa el toggle de archivo-llave en el formulario de creación. `A3` se muestra como modal antes de habilitar la opción y el selector de archivo. |
| `A2` | `A4` | `submit:formulario-génesis` | **Condición:** la frase de paso tiene entropía evaluada **por debajo** del umbral mínimo (RNF-01.8). Los dos campos deben coincidir para que `submit` se habilite; si la entropía es baja, se muestra `A4` antes de proceder. |
| `A2` | `A5` | `submit:formulario-génesis` | **Condición:** la frase de paso tiene entropía evaluada **igual o superior** al umbral mínimo, o el usuario ya confirmó `A4`. Los dos campos coinciden. Si el archivo-llave está activo, el archivo ha sido seleccionado y `A3` fue confirmada. Toda la validación previa es exitosa — inicia la génesis criptográfica. |
| `A3` | `A2` | `cancel` | Usuario cancela la advertencia de pérdida de archivo-llave. La opción de archivo-llave se **desactiva** automáticamente en `A2`; el selector desaparece. Retorno al formulario. |
| `A3` | `A2` | `tap:confirmar-riesgo-archivo-llave` | Usuario acepta ("Entiendo la implicación"). La opción de archivo-llave queda **habilitada** en `A2` y aparece el selector de archivo del sistema. Retorno al formulario para seleccionar el archivo. |
| `A4` | `A2` | `cancel` | Usuario decide mejorar su frase de paso. La modal se cierra; retorno a `A2` con foco en el campo de frase de paso. Sin cambios de datos. |
| `A4` | `A5` | `tap:confirmar-riesgo-entropía` | Usuario acepta el riesgo entrópico ("Entiendo el riesgo, continuar"). La génesis inicia inmediatamente. El Agente Operador ejerce soberanía individual (RNF-01.8, §4.2.1 del SDD). |
| `A5` | `C1` | `auto:génesis-completa` | La calibración KDF, generación de parámetros criptográficos y serialización del Contenedor vacío completaron exitosamente. La sesión activa inicia con inventario vacío (HU-01 CA-01). Si GDrive vinculado, hay conectividad y **≥ R2**: el proceso de Cover Traffic inicia en segundo plano (RF-05.5 — permanece activo durante toda la sesión hasta `B4`). `D M W`. |
| `A5` | `A2` | `auto:génesis-fallida` | Error crítico durante el pipeline de génesis (fallo de escritura en disco, error de sistema, espacio insuficiente). La operación es atómica — no queda ningún archivo parcial en disco (HU-01 CA-10). *(Solo en `D M`)* El OS Memory Lock adquirido al inicio de `A5` se libera (`VirtualUnlock`/`munlock` — RNF-02.2). El sistema muestra una notificación de error genérica superpuesta sobre `A2` y retorna al formulario de creación para que el usuario pueda revisar la configuración y reintentar. `D M W`. |
| `A2` | `A1` | `cancel` | Usuario cancela el formulario de creación de bóveda sin completarlo. Aplica exclusivamente en el escenario de **primer uso** (sin bóveda existente); al no existir sesión activa, `A1` es la única pantalla disponible. Si el usuario llega a `A2` desde otra ruta (ej. menú avanzado en sesión activa), retorna a su nodo origen. `D M W`. |

---

#### Flujo B — Autenticación y Desbloqueo

| Nodo Origen | Nodo Destino | Evento / Gatillo | Condición / Regla de Negocio |
| :--- | :--- | :--- | :--- |
| `B1` | `B2` | `submit:formulario-desbloqueo` | Usuario confirma su frase de paso (y archivo-llave si la bóveda fue creada con él). La cadena de resolución criptográfica inicia. `D M W`. |
| `B2` | `C1` | `auto:verificación-exitosa` | La cadena completa: hasheo → pre-llave bruta → Argon2id → HKDF → validación AEAD/AAD → Testigo → destrucción de vectores de entropía (RF-09.3) → carga de la Protected Stream Key desde la Cabecera descifrada (RNF-01.6) → descifrado secuencial + HMAC por bloque → eliminación de padding → descompresión determinista, completó sin errores. Log Mutacional cargado en RAM. Si hay conectividad y GDrive vinculado: descarga + verificación de integridad criptográfica del Contenedor remoto (AEAD/AAD + HMAC por bloque antes de extraer ningún Delta — RF-05.3) + fusión CRDT (Invariante 4 §4.1 del SDD — Resolución de Conflictos Determinista Descentrada: ningún cliente aplica política de última escritura gana destruyendo deltas asíncronos) completada (o en curso en segundo plano — resultado en `C9` o `C10`) (fusión CRDT: ≤ 2 s para hasta 1.000 Deltas combinados — RNF-03.4). Si GDrive vinculado, hay conectividad y **≥ R2**: el proceso de Cover Traffic inicia en segundo plano (RF-05.5 — permanece activo durante toda la sesión hasta `B4`). `D M W`. |
| `B2` | `B3` | `auto:fail-closed` | Cualquier fallo en la cadena de verificación: frase de paso incorrecta, archivo-llave incorrecto/ausente, Cabecera alterada (Downgrade Attack), o HMAC de bloque inválido. Abort Fail-Closed: zeroing inmediato de todo material criptográfico en RAM + *(solo en `D M`)* liberación OS Memory Lock — `VirtualUnlock`/`munlock` — RNF-02.2. `B3` se muestra como notificación superpuesta sobre `B1` — el sistema ya está en `B1`. El mensaje no revela en qué etapa falló (HU-03 CA-04, Invariantes 5 y 6 del SDD, RNF-04.3). `D M W`. |
| `B4` | `B1` | `auto:sellado-completado` | Auto-guardado condicional (si había cambios pendientes, invoca pipeline HU-06) + detención del Cover Traffic (si activo) + limpieza inmediata del portapapeles (si contiene contenido de WhiteLightPass) + zeroing completo de todo material criptográfico y datos sensibles en RAM + *(Solo en `D M`)* liberación explícita del bloqueo de páginas OS Memory Lock (`VirtualUnlock` en `D`, `munlock` en `M` — RNF-02.2) completaron. Retorno al estado de reposo. Disparado por `usr:cerrar-sesion` o `auto:timeout-inactividad` (§4.1). `D M W`. |

---

#### Flujo C — Panel Principal e Inventario

| Nodo Origen | Nodo Destino | Evento / Gatillo | Condición / Regla de Negocio |
| :--- | :--- | :--- | :--- |
| `C1` | `D1` | `tap:crear-activo` | Usuario inicia la creación de un nuevo activo desde el inventario. Navegación hacia formulario de creación. `D M W`. |
| `C1` | `D2` | `select:activo` | Usuario selecciona un activo existente del listado. Navegación hacia el detalle del activo. `D M W`. |
| `C1` | `C2` | `tap:crear-grupo` | Usuario inicia la creación de un nuevo grupo. `C2` se muestra como modal sobre `C1`. `D M W`. |
| `C1` | `C3` | `tap:renombrar-grupo` | Usuario selecciona la acción de renombrar sobre un grupo existente. `C3` se muestra como modal sobre `C1`. `D M W`. |
| `C1` | `C4` | `tap:mover-elemento` | Usuario activa la acción de mover sobre un activo o grupo. `C4` se muestra como modal sobre `C1`. `D M W`. |
| `C1` | `C5` | `tap:eliminar-grupo` | Usuario solicita eliminar un grupo. `C5` se muestra como modal de confirmación sobre `C1`. `D M W`. |
| `C1` | `D5` | `tap:copiar-campo-rápido` | Usuario usa la acción rápida de copia al portapapeles directamente desde el listado del inventario (sin abrir D2). `D5` se muestra como notificación sobre `C1`. El temporizador de auto-destrucción inicia (RF-04.2). `D M W`. |
| `C1` | `G1` | `nav:cambiar-frase-paso` | Usuario accede a la función de cambio de frase de paso desde el menú de mantenimiento/ajustes avanzados. `D M W`. |
| `C1` | `G5` | `nav:actualizar-parámetros-kdf` | Usuario accede manualmente a la actualización de parámetros KDF (sin necesidad de que `G4` lo sugiera). `D M W`. |
| `C2` | `C1` | `submit:formulario-crear-grupo` | Grupo creado; operación registrada como Delta en el Log Mutacional (RF-02.6, RF-06.1). Modal `C2` se cierra; retorno a `C1` con el nuevo grupo visible. `D M W`. |
| `C2` | `C1` | `cancel` | Usuario cancela sin crear. Modal `C2` se cierra; `C1` sin cambios. `D M W`. |
| `C3` | `C1` | `submit:formulario-renombrar-grupo` | Grupo renombrado; Delta registrado. Modal `C3` se cierra; retorno a `C1` con el nombre actualizado. `D M W`. |
| `C3` | `C1` | `cancel` | Usuario cancela sin renombrar. Modal `C3` se cierra; `C1` sin cambios. `D M W`. |
| `C4` | `C1` | `submit:selección-destino-movimiento` | Activo o grupo movido al destino seleccionado; Delta registrado. Modal `C4` se cierra; retorno a `C1` con la jerarquía actualizada. `D M W`. |
| `C4` | `C1` | `cancel` | Usuario cancela el movimiento. Modal `C4` se cierra; `C1` sin cambios. `D M W`. |
| `C5` | `C1` | `submit:confirmar-eliminar-grupo` | Grupo y su política de activos contenidos aplicada; operaciones registradas como Deltas individuales (RF-02.6). Modal `C5` se cierra; retorno a `C1` con el grupo eliminado. `D M W`. |
| `C5` | `C1` | `cancel` | Usuario cancela la eliminación. Modal `C5` se cierra; `C1` sin cambios. `D M W`. |
| `C6` | `C7` | `auto:guardado-completo` | El pipeline de serialización completo (compresión → padding → autenticación AEAD Cabecera → cifrado → HMAC por bloque) y la persistencia local completaron y fueron verificados exitosamente (RNF-04.4 — la persistencia local debe completarse y verificarse antes de iniciar cualquier subida remota). `C7` se muestra como notificación sobre el nodo activo del usuario (que no cambió durante `C6`). Si GDrive está vinculado, la subida remota inicia en segundo plano (resultado en `C9` o `C10`). `D M W`. |
| `C6` | `C8` | `auto:error-guardado-local` | La escritura local del Contenedor cifrado falló (ej. disco lleno, permiso denegado). `C8` se muestra como notificación sobre el nodo activo. La subida remota no se ejecuta (RNF-04.4). El usuario debe reintentar. `D M W`. |

---

#### Flujo D — Operación sobre Activos

| Nodo Origen | Nodo Destino | Evento / Gatillo | Condición / Regla de Negocio |
| :--- | :--- | :--- | :--- |
| `D1` | `D1` + `E1` | `tap:abrir-generador-contextual` | El generador `E1` se despliega como panel contextual **dentro** de `D1` sin reemplazarlo (`E1` es `[P]`). `D1` permanece activo detrás. `D M W`. |
| `D1` | `D1` | `tap:aplicar-contraseña-generada` | Resultado del generador inyectado en el campo de contraseña de `D1`. Panel `E1` se cierra; `D1` recupera el foco con el campo poblado. |
| `D1` | `D1` | `cancel` *(desde E1 contextual)* | Usuario cierra `E1` sin aplicar resultado. Panel `E1` se cierra; `D1` recupera el foco sin cambios en el campo de contraseña. |
| `D1` | `C1` | `submit:formulario-crear-activo` | **Condición:** el número de activos en el inventario está **por debajo del techo de 10,000** (RNF-03.6). Activo creado: UUID asignado, Delta de Suma registrado en el Log Mutacional, contraseña almacenada en RAM con JIT-encryption (RNF-01.6). Retorno a `C1`; el nuevo activo aparece en el inventario. `D M W`. |
| `D1` | `D1` | `submit:formulario-crear-activo` | **Condición:** el inventario ha alcanzado el **techo de 10,000 activos** (RNF-03.6). La creación se rechaza con una notificación informativa inline sobre el formulario. El usuario puede cancelar o eliminar activos existentes para liberar espacio. `D M W`. |
| `D1` | `C1` | `cancel` | Usuario descarta el formulario de creación sin crear ningún activo. Sin Deltas generados. Retorno a `C1` sin cambios. `D M W`. |
| `D2` | `D2.1` | `tap:revelar-contraseña` | Descifrado JIT de la contraseña del activo: XChaCha20 con Protected Stream Key + IV único derivado del hash de identidad del Delta. Ventana de exposición mínima (Invariante 2, RNF-01.6). `D M W`. |
| `D2` | `D3` | `tap:editar-activo` | Usuario navega al formulario de edición del activo. `D M W`. |
| `D2` | `D4` | `tap:eliminar-activo` | Usuario solicita eliminar el activo. `D4` se muestra como modal de confirmación sobre `D2`. `D M W`. |
| `D2` | `D5` | `tap:copiar-campo` | Usuario copia un campo sensible (usuario, contraseña, notas) al portapapeles. `D5` se muestra como notificación sobre `D2`. El temporizador de auto-destrucción inicia (RF-04.2, configurable en `F1`). `D M W`. |
| `D2` | `D6` | `tap:autocompletar` | Usuario inyecta credenciales en el campo de autenticación externo del SO. `D6` se muestra como notificación sobre `D2`. Descifrado JIT exclusivo para el instante de inyección; zeroing inmediato posterior. **Solo `D M`, R2.** |
| `D2` | `C1` | `nav:volver-al-inventario` | Usuario navega de vuelta al inventario sin ejecutar ninguna acción sobre el activo. No genera Delta. `D M W`. |
| `D2.1` | `D2` | `tap:ocultar-contraseña` | Usuario oculta la contraseña. El texto plano descifrado se destruye de RAM (zeroing inmediato). Retorno al sub-estado ofuscado. `D M W`. |
| `D2.1` | `C1` | `nav:volver-al-inventario` | Usuario navega de vuelta al inventario desde el sub-estado de contraseña revelada. `auto:navegación-fuera-del-activo` dispara zeroing automático del texto plano descifrado antes de ejecutar la navegación — mismo patrón que `tap:editar-activo` y `tap:eliminar-activo`. No genera Delta. `D M W`. |
| `D2.1` | `D2` | `auto:navegación-fuera-del-activo` | Mecanismo defensivo de interceptación: cualquier transición iniciada desde la barra de navegación global (ej. `usr:ir-a-inventario`, `usr:abrir-configuración`, `usr:cerrar-sesion`) mientras la contraseña está revelada dispara zeroing automático del texto plano y colapsa `D2.1` al sub-estado ofuscado `D2` antes de que la transición global de destino se ejecute (§3.1 Fase 3 del SDD — Invariante 2). Las navegaciones locales explícitas (`nav:volver-al-inventario`, `tap:editar-activo`, `tap:eliminar-activo`) están documentadas individualmente en las filas anteriores y posteriores. `D M W`. |
| `D2.1` | `D3` | `tap:editar-activo` | Igual que desde `D2`. Zeroing del texto plano antes de la transición. `D M W`. |
| `D2.1` | `D4` | `tap:eliminar-activo` | Igual que desde `D2`. Zeroing del texto plano antes de abrir la modal de confirmación. `D M W`. |
| `D2.1` | `D5` | `tap:copiar-campo` | Usuario copia un campo (incluyendo la contraseña en texto plano) al portapapeles. Zeroing del campo copiado de la vista JIT posterior a la copia. `D5` notificación. `D M W`. |
| `D2.1` | `D6` | `tap:autocompletar` | Usuario inyecta credenciales en el campo de autenticación externo del SO desde el sub-estado de contraseña revelada. El sistema ejecuta descifrado JIT propio para la inyección (independiente del texto plano ya visible en pantalla); zeroing inmediato del buffer de inyección posterior. `D6` se muestra como notificación sobre `D2.1`. **Solo `D M`, R2.** |
| `D3` | `D3` + `E1` | `tap:abrir-generador-contextual` | Mismo comportamiento que desde `D1`: `E1` como panel contextual dentro de `D3`. `D M W`. |
| `D3` | `D3` | `tap:aplicar-contraseña-generada` | Resultado del generador inyectado. Panel `E1` se cierra; campo de contraseña de `D3` poblado. Cuando el usuario confirme `D3`, el cambio se registrará como Delta de Modificación. |
| `D3` | `D3` | `cancel` *(desde E1 contextual)* | Panel `E1` se cierra sin aplicar; `D3` recupera foco sin cambios. |
| `D3` | `D2` | `submit:formulario-editar-activo` | Cada campo modificado registrado como Delta individual de Modificación en el Log Mutacional (RF-02.3, RF-06.1). Si el campo de contraseña fue modificado, re-cifrado en RAM con IV renovado. Retorno a `D2` mostrando el activo con los datos actualizados. `D M W`. |
| `D3` | `D2` | `cancel` | Usuario descarta todos los cambios del formulario de edición. Sin Deltas generados. Retorno a `D2` con datos sin modificar. `D M W`. |
| `D4` | `C1` | `submit:confirmar-eliminar-activo` | Delta de Revocación registrado en el Log Mutacional (RF-02.4). El activo desaparece del inventario visible pero su cadena de Deltas se preserva para resolución CRDT y compactación eventual. Retorno a `C1`. `D M W`. |
| `D4` | `D2` | `cancel` | Usuario cancela la eliminación. Modal `D4` se cierra; retorno a `D2` con el activo intacto. `D M W`. |

---

#### Flujo E — Generador de Contraseñas

| Nodo Origen | Nodo Destino | Evento / Gatillo | Condición / Regla de Negocio |
| :--- | :--- | :--- | :--- |
| `E1` *(modo independiente)* | `D5` | `tap:copiar-resultado-generado` | Usuario copia la contraseña generada al portapapeles del SO. El sistema escribe el valor en el portapapeles, destruye el buffer interno, inicia el temporizador de auto-destrucción (RF-04.1, RF-04.2 — configurable en `F1`, por defecto 10–30 s), y muestra `D5` como notificación sobre `C1` (nodo subyacente en modo independiente). `D M W`. |
| `E1` *(modo independiente)* | `C1` | `cancel` | Usuario cierra el generador sin copiar ni aplicar ningún resultado. Panel `E1` se cierra; `C1` sin cambios. Las transiciones de apertura de `E1` independiente están en §4.1 (`usr:abrir-generador`). `D M W`. |

*Nota: `E1` en modo **contextual** (invocado desde `D1` o `D3`) no genera navegación a otro nodo — sus transiciones de aplicación/cierre están documentadas en las filas correspondientes de los Flujos D (ver arriba).*

---

#### Flujo F — Configuración del Sistema

| Nodo Origen | Nodo Destino | Evento / Gatillo | Condición / Regla de Negocio |
| :--- | :--- | :--- | :--- |
| `F1` | `F2` | `tap:gestionar-google-drive` | Usuario accede a la sección de vinculación de Google Drive. `F2` se despliega como panel `[P]` dentro de `F1`, mostrando el estado actual de vinculación (vinculada o no vinculada). `D M W`. |
| `F2` | `F1` | `cancel` | Usuario cierra el panel de gestión de Google Drive sin vincular ni desvincular. El panel `F2` se colapsa; retorno a la vista principal de `F1`. Sin efectos sobre tokens ni estado de vinculación. `D M W`. |
| `F2` | `F3` | `tap:vincular-google-drive` | **Condición:** Google Drive está actualmente **no vinculado**. El sistema redirige al usuario al endpoint de autorización de Google (navegador del sistema en `D`; WebView / Chrome Custom Tabs del SO en `M`; redirección del navegador en `W` — el cliente web ya corre dentro del navegador, por lo que el flujo OAuth se ejecuta mediante redirección de página o ventana emergente, sin WebView embebido). `D M W`. |
| `F2` | `F6` | `tap:desvincular-google-drive` | **Condición:** Google Drive está actualmente **vinculado**. `F6` se muestra como modal de confirmación sobre `F1`/`F2`. `D M W`. |
| `F3` | `F4` | `OAuth:éxito` | Google authoriza el acceso. Los tokens se almacenan en el almacén seguro del SO (Credential Manager/DPAPI en `D`, Android Keystore en `M`, memoria de sesión en `W` — RNF-02.6). El canal de sincronización queda habilitado. `F4` notificación sobre `F2` (estado actualizado a "vinculado"). `D M W`. |
| `F3` | `F5` | `OAuth:cancelado` | El usuario cerró la ventana OAuth, denegó permisos, o el flujo OAuth falló por error de red/API; **o bien los tokens se obtuvieron exitosamente pero la verificación básica de conectividad con Google Drive falló** (HU-02 paso 4 — en este sub-caso los tokens se descartan sin persistir en el almacén seguro del SO). En cualquier sub-caso: ningún token queda persistido, la cuenta no se marca como vinculada, sin efectos secundarios. `F5` notificación sobre `F2` (estado sin cambios — "no vinculado"). `D M W`. |
| `F6` | `F2` | `submit:confirmar-desvinculación` | El sistema revoca los tokens ante Google (best-effort — sin bloquear si la revocación remota falla; si no hay conectividad, la desvinculación local procede igualmente y la revocación remota se omite — HU-02 CA-10) y los elimina explícitamente del almacén seguro del SO (no solo desreferencia — RF-05.1b, RNF-02.6). Toda sincronización automática se detiene — incluyendo subida, descarga y Cover Traffic (si activo — RF-05.5, HU-02 CA-05). `F2` muestra estado "no vinculado". `D M W`. |
| `F6` | `F2` | `cancel` | Usuario cancela la desvinculación. Modal `F6` se cierra; `F2` muestra el estado original (vinculado). Sin efectos sobre tokens ni canal de sincronización. `D M W`. |

---

#### Flujo G — Mantenimiento Criptográfico

| Nodo Origen | Nodo Destino | Evento / Gatillo | Condición / Regla de Negocio |
| :--- | :--- | :--- | :--- |
| `G1` | `G2` | `submit:formulario-cambio-frase` | **Condición:** la nueva frase de paso tiene entropía evaluada **por debajo** del umbral mínimo (RNF-01.8). Los dos campos deben coincidir para que el `submit` se habilite. Si la entropía es baja, se muestra `G2` antes de proceder con el re-cifrado. |
| `G1` | `G3` | `submit:formulario-cambio-frase` | **Condición:** entropía **igual o superior** al umbral mínimo, o el usuario ya confirmó `G2`. Los campos coinciden. Re-cifrado inicia inmediatamente. `D M W`. |
| `G1` | `C1` | `cancel` | Usuario cancela el cambio de frase de paso. Sin generación de nuevas Sales ni re-derivación. Retorno al inventario. `D M W`. |
| `G2` | `G1` | `cancel` | Usuario decide mejorar su frase de paso. Modal se cierra; retorno a `G1` con foco en el campo de nueva frase de paso. Sin cambios criptográficos. `D M W`. |
| `G2` | `G3` | `tap:confirmar-riesgo-entropía` | Usuario acepta el riesgo ("Entiendo el riesgo, continuar"). Re-cifrado inicia. Soberanía individual preservada (igual que `A4` en génesis). `D M W`. |
| `G3` | `C1` | `auto:recifrado-completado` | Generación de nuevas Sales CSPRNG + re-derivación completa (Argon2id → HKDF → nuevas sub-llaves) + destrucción de vectores de entropía de la re-derivación (nueva frase de paso, archivo-llave si aplica, pre-llave, Llave Compuesta — RF-09.3) + re-serialización completa del Contenedor con Nonce fresco (HU-08). **Persistencia local del nuevo Contenedor verificada antes de subida (RNF-04.4):** solo si la escritura local es exitosa se destruyen las sub-llaves anteriores (zeroing) y las nuevas reemplazan la sesión criptográfica sin requerir re-autenticación. Si GDrive está vinculado y hay conectividad: subida automática a Google Drive en segundo plano + retención de ≥ 5 últimas revisiones históricas en GDrive (RNF-04.2, HU-08 CA-15); resultado en `C9` (subida exitosa) o `C10` (subida fallida). Retorno al inventario. `D M W`. |
| `G3` | `C8` | `auto:error-guardado-local` | La persistencia local del Contenedor re-cifrado falló (disco lleno, permiso denegado — RNF-04.4); la subida remota no se ejecuta. Las sub-llaves anteriores **no han sido destruidas** (el zeroing de las sub-llaves previas solo ocurre tras persistencia local exitosa); la sesión continúa con el material criptográfico derivado de la frase de paso anterior como activo. El Contenedor en disco permanece cifrado con las llaves anteriores. El usuario puede reintentar el guardado (acción global de guardado desde `C1`) para persistir el re-cifrado. `D M W`. |
| `G4` | `G5` | `tap:ir-a-actualizar-kdf` | Usuario confirma desde la notificación que desea proceder con la actualización de parámetros KDF. `G4` se descarta; navegación a `G5`. El re-ingreso de la frase de paso es obligatorio en `G5` (RF-09.3: los vectores de entropía se destruyeron tras la derivación inicial en `B2`). `D M W`. |
| `G4` | *(nodo activo)* | `cancel` *(descartar notificación)* | Usuario descarta `G4` sin actuar. La notificación se cierra; el usuario permanece en el nodo en el que estaba. La degradación no se vuelve a notificar en esta sesión (se reevalúa al inicio de la siguiente sesión, en `B2`). `D M W`. |
| `G5` | `G6` | `submit:formulario-actualizar-kdf` | **Condición:** la verificación de la frase de paso re-ingresada (+ archivo-llave si aplica) es **exitosa** — verificación rápida contra el Contenedor actual sin reabrir sesión completa, solo verificar la derivación. Los nuevos parámetros KDF están configurados. Re-derivación inicia. `D M W`. |
| `G5` | `G5` | `submit:formulario-actualizar-kdf` | **Condición:** la verificación de la frase de paso re-ingresada **falló**. El sistema muestra notificación genérica de error (mismo tipo que `B3` — sin revelar etapa de fallo — HU-08 CA-08). El usuario puede reintentar desde `G5` con la frase de paso correcta. `D M W`. |
| `G5` | `C1` | `cancel` | Usuario cancela la actualización de parámetros KDF. Sin re-derivación ni re-serialización. Retorno al inventario. `D M W`. |
| `G6` | `C1` | `auto:actualización-kdf-completada` | Re-derivación con nuevos parámetros KDF + Sales frescas CSPRNG + destrucción de vectores de entropía de la re-derivación (frase de paso re-ingresada, archivo-llave si aplica, pre-llave, Llave Compuesta — RF-09.3) + re-serialización completa del Contenedor. **Persistencia local del nuevo Contenedor verificada antes de subida (RNF-04.4):** solo si la escritura local es exitosa se destruye el material criptográfico anterior (sub-llaves previas — zeroing) y las nuevas sub-llaves quedan activas en sesión. Si GDrive está vinculado y hay conectividad: subida automática a Google Drive en segundo plano + retención de ≥ 5 últimas revisiones históricas en GDrive (RNF-04.2, HU-08 CA-15); resultado en `C9` (subida exitosa) o `C10` (subida fallida). Retorno al inventario (sesión continúa — no se requiere re-autenticación). `D M W`. |
| `G6` | `C8` | `auto:error-guardado-local` | La persistencia local del Contenedor re-derivado con nuevos parámetros KDF falló (disco lleno, permiso denegado — RNF-04.4); la subida remota no se ejecuta. El material criptográfico anterior (sub-llaves previas) **no ha sido destruido** (el zeroing solo ocurre tras persistencia local exitosa); la sesión continúa con los parámetros KDF y sub-llaves anteriores como activos. El Contenedor en disco permanece cifrado con las llaves anteriores. El usuario puede reintentar el guardado desde `C1` para persistir la actualización KDF. `D M W`. |

## 5. Trazabilidad Inversa (Historias de Usuario $\rightarrow$ Vistas)

*Matriz de control de calidad que verifica que el 100% de las Historias de Usuario tienen al menos un nodo en el mapa donde se manifiesta o ejecuta su valor. La columna "Rol de los nodos" describe brevemente qué función cumple cada nodo en el contexto de esa HU — distinción relevante porque un mismo nodo puede aparecer en múltiples HU con roles diferentes.*

| ID Historia | Nodos donde se manifiesta o ejecuta | Rol de los nodos en esta HU |
| :--- | :--- | :--- |
| **HU-01** — Génesis del Contenedor | `A1`, `A2`, `A3`, `A4`, `A5` | `A1` — Punto de entrada al flujo de creación. `A2` — Formulario de frase de paso, archivo-llave e indicador de fortaleza. `A3` — Advertencia de pérdida de archivo-llave (modal no descartable). `A4` — Advertencia de entropía baja (modal de soberanía individual). `A5` — Pipeline de calibración KDF + generación de parámetros criptográficos + serialización del Contenedor vacío. *(D M)* activación OS Memory Lock (`VirtualLock`/`mlock` — RNF-02.2) al inicio del pipeline; el ciclo de aislamiento volátil permanece activo hasta `B4` (sellado de la sesión post-génesis). |
| **HU-02** — Vincular/Desvincular Google Drive | `F1`, `F2`, `F3`, `F4`, `F5`, `F6` | `F1` — Punto de acceso persistente a la gestión de Google Drive. `F2` — Estado de vinculación (vinculado/no vinculado) y acciones disponibles. `F3` — Ejecución del flujo OAuth en el dominio de Google. `F4` — Confirmación de vinculación exitosa con tokens almacenados en almacén seguro del SO. `F5` — Notificación de cancelación/fallo OAuth sin efectos secundarios. `F6` — Confirmación modal de desvinculación con revocación de tokens e información de consecuencias. |
| **HU-03** — Resolución Criptográfica y de Estado | `B1`, `B2`, `B3`, `C9`, `C10` | `B1` — Interfaz de inyección de entropía originaria (frase de paso + archivo-llave opcional); también destino de retorno tras el sellado (HU-07), lo que inicia un nuevo ciclo de HU-03. `B2` — Pipeline completo de desbloqueo: *(D M)* activación OS Memory Lock (`VirtualLock`/`mlock` — RNF-02.2) al inicio de la derivación + hasheo → KDF → HKDF → AEAD/AAD → Testigo → descifrado HMAC por bloque + fusión CRDT (Invariante 4 §4.1 del SDD) si hay divergencia remota. `B3` — Abort Fail-Closed genérico ante cualquier fallo de verificación (sin revelar etapa); *(D M)* liberación OS Memory Lock (`VirtualUnlock`/`munlock` — RNF-02.2) tras el zeroing. `C9` — Notificación de fusión CRDT completada en segundo plano (descarga + verificación + merge). `C10` — Notificación de verificación de integridad del Contenedor remoto fallida (copia remota descartada). |
| **HU-04** — Gestión del Inventario | `C1`, `C2`, `C3`, `C4`, `C5`, `D1`, `D2`, `D2.1`, `D3`, `D4`, `E1` | `C1` — Superficie principal de la sesión: listado jerárquico, búsqueda parcial, acciones rápidas. `C2`–`C5` — Modales de CRUD de grupos (crear, renombrar, mover, eliminar) con registro de Deltas. `D1` — Formulario de creación de activo con Delta de Suma. `D2` — Vista de lectura con contraseña ofuscada y acciones disponibles. `D2.1` — Sub-estado de `D2` con contraseña descifrada JIT (XChaCha20 + Protected Stream Key + IV único). `D3` — Formulario de edición con registro granular de Deltas de Modificación campo-a-campo. `D4` — Confirmación modal de eliminación con Delta de Revocación (sin borrado físico). `E1` — Generador estocástico CSPRNG con indicador de fortaleza, modo independiente y modo contextual (inyección en D1/D3). |
| **HU-05** — Entrega Transitoria | `C1`, `D2`, `D2.1`, `D5`, `D6`, `F1` | `C1` — Superficie de acción rápida de copia al portapapeles sin abrir el detalle del activo (`tap:copiar-campo-rápido` → `D5`, RF-04.1). `D2` / `D2.1` — Superficies de origen de la acción de copia al portapapeles desde el detalle del activo (campos visibles u ofuscados). `D5` — Notificación de copia con inicio del temporizador de auto-destrucción (RF-04.1, RF-04.2). `D6` — Notificación de inyección de credenciales vía autocompletado del SO (RF-04.3 — solo `D M`, R2) con descifrado JIT + zeroing inmediato. `F1` — Configuración del periodo de caducidad del portapapeles (control de la duración del temporizador de `D5`). |
| **HU-06** — Persistencia, Sincronización y Homeostasis Volumétrica | `C6`, `C7`, `C8`, `C9`, `C10`, `B4`, `F1` | `C6` — Pipeline serialización completo: compresión → padding → autenticación AEAD Cabecera (anti-Downgrade) → cifrado → HMAC por bloque. Transición global desde cualquier nodo de sesión activa (§4.1). `C7` — Confirmación de persistencia local exitosa; subida remota inicia en segundo plano. `C8` — Error de persistencia local; subida no ejecutada (RNF-04.4). `C9` — Confirmación de subida remota exitosa (guardado real) o fusión CRDT en segundo plano. `C10` — Error de subida remota o verificación de integridad remota fallida. `B4` — El auto-guardado condicional al cerrar la sesión invoca el pipeline de HU-06 antes del zeroing; adicionalmente, el Cover Traffic activo (RF-05.5) se detiene en este nodo — ningún ciclo de cobertura se ejecuta después de destruir el material criptográfico. `F1` — Control de frecuencia de Cover Traffic (RF-05.5, disponible desde R2); la configuración inline en F1 activa el proceso de fondo que ejecuta las sincronizaciones periódicas de cobertura durante la sesión. |
| **HU-07** — Sellado y Protección | `B1`, `B4`, `F1` | `B4` — Pipeline de sellado: auto-guardado condicional (invoca HU-06 si hay cambios) + stop Cover Traffic + limpieza inmediata del portapapeles WLP + zeroing completo de todo material criptográfico en RAM + *(D M)* liberación OS Memory Lock (`VirtualUnlock`/`munlock` — RNF-02.2), completando el ciclo de aislamiento volátil iniciado en `B2` (sesión de autenticación) o en `A5` (sesión post-génesis). Disparado por `usr:cerrar-sesion` (acción explícita global — §4.1) o por `auto:timeout-inactividad` (`D M` únicamente, RF-10.5). `B1` — Destino de retorno tras el sellado; exige re-autenticación completa para reabrir la sesión. `F1` — Configuración del timeout de bloqueo automático por inactividad (RF-10.5, RNF-03.8 — rango 1–30 min, sin opción "nunca", solo `D M`). |
| **HU-08** — Mantenimiento Criptográfico | `G1`, `G2`, `G3`, `G4`, `G5`, `G6`, `B2`, `C6`, `C8` | `G1` — Formulario de nueva frase de paso con confirmación e indicador de fortaleza entrópica (advertencia si baja). `G2` — Modal de advertencia entrópica no descartable (principio de soberanía individual — sin bloqueo). `G3` — Pipeline de re-derivación completa: nuevas Sales CSPRNG → Argon2id → HKDF → nuevas sub-llaves → re-serialización con Nonce fresco; los campos de Cabecera desconocidos se preservan intactos en la re-serialización (RF-08.3); sub-llaves anteriores se zeorizan solo tras persistencia local exitosa. `G4` — Notificación proactiva no bloqueante de degradación KDF detectada (< 0.5 s en hardware actual, RF-08.1). Emitida una vez por sesión, inmediatamente post-`B2`. `G5` — Formulario de actualización de parámetros KDF con re-ingreso obligatorio de frase de paso (RF-09.3 — vectores destruidos en `B2`) + sugerencia de valores óptimos para rango 0.5–1.5 s. `G6` — Pipeline de re-derivación con nuevos parámetros + Sales frescas + re-serialización completa; los campos de Cabecera desconocidos se preservan intactos en la re-serialización (RF-08.3); sub-llaves anteriores se zeorizan solo tras persistencia local exitosa. `B2` — Forward-compatibility al abrir: los campos de Cabecera desconocidos de versiones futuras no abortan la apertura y se preservan en memoria para re-serialización futura (RF-08.3, RNF-07.1 — HU-03 CA-09). `C6` — Forward-compatibility al re-serializar: los campos de Cabecera desconocidos preservados en memoria se mantienen intactos en la nueva Cabecera producida, nunca se descartan (RF-08.3, RNF-07.1 — HU-08 CA-12). `C8` — Notificación de error de persistencia local cuando la escritura del Contenedor re-cifrado/re-derivado (G3/G6) falla; en este caso las sub-llaves anteriores permanecen activas (zeroing diferido — HU-08 CA-15). |

---

**Validación de cobertura:** **8 / 8** HU mapeadas = **100%** de cobertura.

| Métrica | Valor |
| :--- | :---: |
| Total de Historias de Usuario (Story Map §3) | 8 |
| HU con al menos un nodo asignado | 8 |
| Cobertura | **100%** |
| Nodos del inventario sin HU vinculada | 0 |
| HU sin nodo asignado | 0 |

**Trazabilidad cruzada de nodos compartidos entre múltiples HU:**

Los siguientes nodos son **puntos de convergencia** — superficies donde más de una HU deposita valor. Son críticos para la consistencia del mapa porque sus transiciones deben respetar las restricciones de todas las HU que los referencian simultáneamente:

| Nodo | HU que lo referencian | Motivo de convergencia |
| :---: | :--- | :--- |
| `B1` | HU-03, HU-07 | Es a la vez puerta de entrada a la sesión (HU-03) y destino de retorno tras el sellado (HU-07). |
| `B4` | HU-06, HU-07 | El sellado (HU-07) invoca el pipeline de serialización de HU-06 como sub-operación condicional. |
| `C1` | HU-04, HU-05 | Es la superficie principal de gestión del inventario (HU-04) y también punto de entrega transitoria vía acción rápida de copia al portapapeles sin abrir el detalle (HU-05, RF-04.1). |
| `C9` | HU-03, HU-06 | Notifica tanto la fusión CRDT al abrir (HU-03) como la subida remota tras guardado (HU-06). |
| `C10` | HU-03, HU-06 | Notifica tanto el fallo de verificación de integridad remota al abrir (HU-03) como el fallo de subida (HU-06). |
| `D2` | HU-04, HU-05 | Es la superficie de visualización de activo (HU-04) y también el origen de las acciones de entrega transitoria — copia y autocompletado (HU-05). |
| `D2.1` | HU-04, HU-05 | Es el sub-estado de `D2` con contraseña descifrada JIT en texto plano (HU-04 — descifrado JIT en el detalle del activo), y al mismo tiempo la superficie más crítica de entrega transitoria (HU-05 — copia al portapapeles con texto plano visible, autocompletado). La regla de zeroing en cualquier transición de salida la hace el nodo con mayor densidad de invariantes de seguridad del mapa (Invariante 2 del SDD). |
| `F1` | HU-02, HU-05, HU-06, HU-07 | Concentra la configuración del canal remoto (HU-02), la caducidad del portapapeles (HU-05), la frecuencia de Cover Traffic (HU-06 — desde R2), y el timeout de auto-lock (HU-07). |
| `B2` | HU-03, HU-08 | Es el nodo de resolución criptográfica completa (HU-03 — pipeline KDF/HKDF/descifrado) y también el punto donde HU-08 ejerce forward-compatibility en lectura: los campos de Cabecera desconocidos de versiones futuras se toleran, se leen sin abortar la apertura y se preservan en memoria para futuras re-serializaciones (RF-08.3, RNF-07.1). |
| `C6` | HU-06, HU-08 | Es el nodo de serialización del Contenedor (HU-06 — pipeline compresión → padding → AEAD → cifrado → HMAC) y también el punto donde HU-08 ejerce forward-compatibility en re-serialización: los campos de Cabecera desconocidos preservados en memoria desde la apertura se mantienen intactos en la nueva Cabecera producida, sin pérdida de metadatos de versiones futuras (RF-08.3, RNF-07.1). |
| `C8` | HU-06, HU-08 | Es la notificación de error de guardado local genérica: disparada por `C6` ante escritura fallida (HU-06 — RF-01.6 + RNF-04.4) y también por `G3`/`G6` ante fallo de persistencia del Contenedor re-cifrado o re-derivado (HU-08 — CA-15). En el contexto de `G3`/`G6`, las sub-llaves anteriores permanecen activas porque el zeroing de las previas ocurre solo tras persistencia local exitosa — la sesión no se degrada y el usuario puede reintentar el guardado desde `C1`. |

## 6. Diagramas de Flujo de Navegación

*Representación visual estandarizada de las matrices anteriores, mostrando la red de nodos y sus direcciones.*

### 6.1. Diagrama Macro (Topología General)

*Representa la topología de conexiones entre los siete flujos lógicos del sistema. No se detallan los nodos individuales de cada flujo — ese nivel de detalle se documenta en §3 (inventario) y §4.2 (transiciones específicas). El diagrama muestra cuatro capas de la topología:*

1. *Enrutamiento inicial: el camino al arrancar según si existe o no una bóveda local.*
2. *Pre-Sesión → Sesión Activa: las dos únicas puertas de entrada a la sesión (génesis completada / verificación criptográfica exitosa).*
3. *Hub y Spokes: el Flujo C (Panel Principal e Inventario) actúa como hub central; los flujos D, E, F y G son spokes que se invocan desde C y retornan a él.*
4. *Sellado Global: cualquier flujo de sesión activa puede disparar el sellado (explícito `usr:cerrar-sesion` o automático `auto:timeout-inactividad` en D·M), que ejecuta B4 y retorna a B1 — reiniciando el ciclo desde Pre-Sesión.*

*Línea continua (→): transición iniciada por el usuario. Línea punteada (⋯▶): evento automático del sistema sin interacción directa del usuario. D·M·W: plataformas Desktop, Mobile, Web.*

```mermaid
flowchart TD
    %% ── Arranque ────────────────────────────────────────────────────
    INICIO(["Inicio de la Aplicación"])

    INICIO -.->|"auto:arranque-sin-bóveda"| FA
    INICIO -.->|"auto:arranque-con-bóveda"| FB

    %% ── Pre-Sesión ──────────────────────────────────────────────────
    subgraph PRE["Pre-Sesión"]
        direction LR
        FA["Flujo A\nGénesis del Contenedor"]
        FB["Flujo B\nAutenticación y Desbloqueo"]
    end

    %% ── Sesión Activa ───────────────────────────────────────────────
    subgraph SESION["Sesión Activa · D · M · W"]
        direction TB
        FC(["Flujo C\nPanel Principal e Inventario\n─── Hub de Navegación ───"])
        FD["Flujo D\nOperación sobre Activos"]
        FE["Flujo E\nGenerador de Contraseñas"]
        FF["Flujo F\nConfiguración del Sistema"]
        FG["Flujo G\nMantenimiento Criptográfico"]
    end

    %% ── Notificaciones del sistema (overlay no bloqueante) ──────────
    NOTIF(["Notificaciones del Sistema\nC9 · Sync remota OK\nC10 · Sync remota fallida\nG4 · Degradación KDF detectada\n─ overlay · cualquier flujo activo ─"])

    %% ── Pre-Sesión → Sesión Activa ──────────────────────────────────
    FA -.->|"auto:génesis-completa → C1\nInventario vacío · sesión activa"| FC
    FB -.->|"auto:verificación-exitosa → C1\nLog Mutacional en RAM\nfusión CRDT si hay divergencia remota"| FC

    %% ── Hub (C) ↔ Spokes ────────────────────────────────────────────
    FC <-->|"D1 crear activo · D2 seleccionar activo\nretorno D → C1 vía submit / cancel"| FD
    FC <-->|"E1 generador independiente\ncancel → C1"| FE
    FC <-->|"F1 configuración global\nretorno F → sesión activa"| FF
    FC <-->|"G1 cambio frase de paso · G5 actualiz. KDF\nG3 / G6 re-cifrado completo → C1"| FG

    %% ── Generador contextual D ↔ E ──────────────────────────────────
    FD <-->|"E1 generador contextual\nD1 / D3 ↔ E1 · aplicar / cancel"| FE

    %% ── Notificaciones automáticas del sistema ──────────────────────
    SESION -.->|"eventos automáticos del sistema\ndurante cualquier flujo activo"| NOTIF
    NOTIF -.->|"tap:ir-a-actualizar-kdf → G5"| FG

    %% ── Sellado Global ──────────────────────────────────────────────
    SESION -->|"SELLADO EXPLÍCITO · D·M·W\nusr:cerrar-sesion\nB4: auto-guardado + stop CT + limpieza portapapeles + zeroing + (D·M) OS Lock release → B1"| FB
    SESION -.->|"BLOQUEO AUTOMÁTICO · D·M\nauto:timeout-inactividad\nB4: auto-guardado + stop CT + limpieza portapapeles + zeroing + (D·M) OS Lock release → B1"| FB

    %% ── Estilos ─────────────────────────────────────────────────────
    classDef hubStyle   fill:#e8f0fe,stroke:#3367d6,stroke-width:2px,color:#1a1a2e
    classDef flowStyle  fill:#fafafa,stroke:#757575,color:#212121
    classDef preStyle   fill:#fff8e1,stroke:#f9a825,color:#3e2723
    classDef notifStyle fill:#fce4ec,stroke:#c62828,stroke-dasharray:4 4,color:#b71c1c
    classDef startStyle fill:#e8f5e9,stroke:#2e7d32,color:#1b5e20

    class INICIO startStyle
    class FA,FB preStyle
    class FC hubStyle
    class FD,FE,FF,FG flowStyle
    class NOTIF notifStyle
```

### 6.2. Diagramas de Flujo Específicos

*Se diagraman los cuatro flujos de mayor densidad de bifurcaciones condicionales y sub-estados: Génesis (A), Autenticación (B), Operación sobre Activos (D) y Mantenimiento Criptográfico (G). Los flujos C (Panel Principal e Inventario), E (Generador de Contraseñas) y F (Configuración del Sistema) no se diagraman individualmente — su topología está completamente expresada en §4.2 sin ambigüedad estructural que un diagrama adicional resuelva.*

*Convenciones aplicadas en todos los diagramas:*
- *Línea continua (→): transición iniciada por el usuario (`usr:*`, `tap:*`, `submit`, `cancel`, `select:*`, `nav:*`).*
- *Línea punteada (⋯▶): evento automático del sistema (`auto:*`, `OAuth:*`).*
- *Los nodos `[N]` (Notificación) son overlays no bloqueantes — el usuario permanece en el nodo subyacente tras descartarlos.*
- *Las transiciones globales declaradas en §4.1 (C1, F1, E1 independiente, sellado, guardado explícito) no se repiten en estos diagramas.*

---

#### 6.2.1. Flujo A — Génesis del Contenedor

*Flujo de primer uso. Las bifurcaciones del archivo-llave (`A3`) y de entropía baja (`A4`) son modales no descartables que preservan la soberanía del operador: no bloquean la creación, pero requieren acción deliberada. Ambas modales retornan siempre a `A2` independientemente de la decisión del usuario.*

```mermaid
flowchart TD
    START(["★ Arranque · sin bóveda existente"])
    START -.->|"auto:arranque-sin-bóveda"| A1

    A1["A1 · Pantalla de Bienvenida [V] · D·M·W · R1"]
    A1 -->|"tap:crear-bóveda"| A2

    A2["A2 · Formulario de Creación de Bóveda [V] · D·M·W · R1\nFrase de paso + confirmación\nIndicador de fortaleza entrópica en tiempo real"]
    A2 -->|"cancel · solo primer uso\n(sin bóveda existente)"| A1
    A2 -->|"tap:activar-archivo-llave"| A3
    A2 -->|"submit · entropía < umbral mínimo (RNF-01.8)"| A4
    A2 -->|"submit · entropía ≥ umbral\n(o A4 ya confirmada)"| A5

    A3["A3 · Advertencia Pérdida Archivo-Llave [M] · D·M·W · R1\nModal no descartable\nPérdida o modificación del archivo = imposibilidad\nabsoluta de apertura · sin mecanismo de recuperación"]
    A3 -->|"cancel\nArchivo-llave desactivado en A2"| A2
    A3 -->|"tap:confirmar-riesgo-archivo-llave\nArchivo-llave habilitado · selector visible en A2"| A2

    A4["A4 · Advertencia Entropía Baja [M] · D·M·W · R1\nModal no descartable\nSoberanía individual — no bloquea la creación"]
    A4 -->|"cancel · mejorar frase de paso"| A2
    A4 -->|"tap:confirmar-riesgo-entropía"| A5

    A5["A5 · Génesis Criptográfica en Progreso [EP] · D·M·W · R1\n(D·M) OS Memory Lock activo — VirtualLock/mlock (RNF-02.2)\nCalibración KDF al hardware · Sales/Seeds/Nonce ≥ 192 bits\nTestigo de Verificación Temprana · Protected Stream Key\nArgon2id → HKDF → sub-llaves de dominio aislado\n→ Vectores de entropía destruidos inmediatamente (RF-09.3)\nAEAD/AAD Cabecera · pipeline payload vacío\n(compresión → padding → autenticación AEAD Cabecera con AAD → cifrado → HMAC)"]
    A5 -.->|"auto:génesis-completa\nSesión activa · inventario vacío\n(≥ R2) Cover Traffic inicia si GDrive vinculado (RF-05.5)"| C1
    A5 -.->|"auto:génesis-fallida · sin archivo parcial (HU-01 CA-10)\n(D·M) liberación OS Memory Lock — VirtualUnlock/munlock (RNF-02.2)\nError crítico · retorna a formulario"| A2

    C1(["C1 · Inventario Principal [V] · sesión activa"])
```

---

#### 6.2.2. Flujo B — Autenticación y Desbloqueo

*Flujo de resolución criptográfica crítica. La cadena de derivación es un proceso atómico (`B2`) con dos únicos resultados: éxito (`C1`) o Fail-Closed (`B3`). El comportamiento post-éxito se ramifica en segundo plano según la configuración de GDrive y la disponibilidad de conectividad — el usuario transiciona directamente a `C1` sin esperar esas operaciones de fondo. `C9`, `C10` y `G4` son los eventos automáticos que pueden aparecer como overlay sobre `C1` inmediatamente después de la resolución exitosa.*

```mermaid
flowchart TD
    B4["B4 · Sellado en Progreso [EP] · D·M·W · R1\nAuto-guardado condicional + stop Cover Traffic\n+ limpieza portapapeles WLP + zeroing RAM completo\n(D·M) liberación OS Memory Lock — VirtualUnlock/munlock (RNF-02.2)"]
    B4 -.->|"auto:sellado-completado\n(desde cualquier flujo de sesión activa)"| B1

    B1["B1 · Pantalla de Desbloqueo [V] · D·M·W · R1\nFrase de paso · archivo-llave si configurado\nDestino de retorno tras sellado o Fail-Closed"]
    B1 -->|"submit:formulario-desbloqueo"| B2

    B2["B2 · Resolución Criptográfica en Progreso [EP] · D·M·W · R1\n(D·M) OS Memory Lock activo — VirtualLock/mlock (RNF-02.2)\nHasheo inputs → pre-llave bruta compuesta\n→ Argon2id (0.5-1.5 s) → HKDF sub-llaves de dominio aislado\n→ AEAD/AAD Cabecera + Testigo de Verificación Temprana\n→ Vectores de entropía destruidos inmediatamente (RF-09.3)\n→ Carga Protected Stream Key desde Cabecera descifrada (RNF-01.6)\n→ Descifrado secuencial + HMAC por bloque + liberación iterativa de bloques (§3.4 SDD)\n(≤ 500 ms — RNF-03.2)\n→ Strip padding + descompresión determinista (pipeline inverso — HU-03 CA-19)\n→ Log Mutacional cargado en RAM\n→ Campos de Cabecera desconocidos preservados (RF-08.3)"]
    B2 -.->|"auto:verificación-exitosa\nSi GDrive vinculado y hay conectividad:\ndescarga + verificación + fusión CRDT en segundo plano\n(≥ R2) Cover Traffic inicia en segundo plano (RF-05.5)"| C1
    B2 -.->|"auto:fail-closed · zeroing inmediato\n(D·M) liberación OS Memory Lock — VirtualUnlock/munlock (RNF-02.2)\nFrase incorrecta · archivo-llave incorrecto\nDowngrade Attack · HMAC inválido\nEtapa de fallo no revelada (Invariante 5 SDD)"| B3

    B3["B3 · Error de Verificación Fail-Closed [N] · D·M·W · R1\nOverlay sobre B1 · sistema ya está en B1\nTodo material criptográfico destruido (zeroing)\n(D·M) liberación OS Memory Lock — VirtualUnlock/munlock (RNF-02.2)\nMensaje genérico · etapa de fallo no revelada (Invariante 5 SDD)\nEl usuario puede reintentar directamente en B1"]

    C1(["C1 · Inventario Principal [V] · sesión activa"])
    C1 -.->|"auto:sync-remota-completada\n(fusión CRDT sin conflictos residuales)"| C9
    C1 -.->|"auto:sync-remota-fallida\n(fallo de integridad · copia remota descartada\nsesión local no afectada)"| C10
    C1 -.->|"auto:degradación-kdf-detectada\n(tiempo KDF < 0.5 s · una sola vez por sesión)"| G4

    C9["C9 · Sync Remota Completada [N] · D·M·W · R1\nOverlay auto-descartable"]
    C10["C10 · Sync Remota Fallida [N] · D·M·W · R1\nOverlay · requiere reconocimiento del usuario\nSesión local intacta · bóveda local no afectada"]
    G4["G4 · Degradación KDF Detectada [N] · D·M·W · R1\nOverlay no bloqueante\ntap:ir-a-actualizar-kdf → G5\ncancel → descartar hasta próxima sesión"]
```

---

#### 6.2.3. Flujo D — Operación sobre Activos

*Flujo de mayor densidad de nodos. La complejidad reside en el sub-estado JIT `D2.1` (contraseña revelada), cuya regla invariante es que todo texto plano descifrado debe destruirse mediante zeroing en cualquier transición de salida — modelado mediante `auto:navegación-fuera-del-activo`. El generador `E1` opera como panel contextual `[P]` embebido dentro de `D1` y `D3` sin reemplazar el nodo activo. `D5` y `D6` son notificaciones sin arco de retorno explícito — el usuario permanece en el nodo subyacente.*

```mermaid
flowchart TD
    C1(["C1 · Inventario Principal [V]"])
    C1 -->|"tap:crear-activo"| D1
    C1 -->|"select:activo"| D2
    C1 -->|"tap:copiar-campo-rápido\n(acción rápida · sin abrir D2)"| D5

    D1["D1 · Crear Activo [V] · D·M·W · R1\nTítulo / usuario / contraseña / URL / notas\nIndicador de fortaleza entrópica en tiempo real"]
    D1 -->|"tap:abrir-generador-contextual\nE1 [P] se abre dentro de D1"| E1D1
    E1D1["E1 contextual [P] dentro de D1\nGenerador CSPRNG · indicador de fortaleza"]
    E1D1 -->|"tap:aplicar-contraseña-generada\nCampo de contraseña poblado"| D1
    E1D1 -->|"cancel"| D1
    D1 -->|"submit · inventario < 10,000 activos (RNF-03.6)\nDelta de Suma · UUID · JIT-encrypt en RAM"| C1
    D1 -->|"submit · techo de 10,000 alcanzado\nNotificación informativa inline · sin Delta generado"| D1
    D1 -->|"cancel · sin Delta generado"| C1

    D2["D2 · Detalle de Activo [V] · D·M·W · R1\nCampos visibles · contraseña ofuscada"]
    D2 -->|"tap:revelar-contraseña\nXChaCha20 JIT · Protected Stream Key + IV único"| D21
    D2 -->|"tap:copiar-campo"| D5
    D2 -->|"tap:editar-activo"| D3
    D2 -->|"tap:eliminar-activo"| D4
    D2 -->|"tap:autocompletar · solo D·M · R2"| D6
    D2 -->|"nav:volver-al-inventario"| C1

    D21["D2.1 · Detalle · Contraseña Revelada [V] · D·M·W · R1\nTexto plano descifrado JIT activo\nVentana de exposición mínima (Invariante 2 SDD §3.1)"]
    D21 -->|"tap:ocultar-contraseña\nZeroing texto plano"| D2
    D21 -->|"tap:copiar-campo\nZeroing campo copiado post-copia"| D5
    D21 -->|"tap:autocompletar · solo D·M · R2\nDescifrado JIT independiente · zeroing buffer inyección"| D6
    D21 -->|"tap:editar-activo\nauto:navegación-fuera-del-activo · zeroing"| D3
    D21 -->|"tap:eliminar-activo\nauto:navegación-fuera-del-activo · zeroing"| D4
    D21 -->|"nav:volver-al-inventario\nauto:navegación-fuera-del-activo · zeroing"| C1

    D3["D3 · Editar Activo [V] · D·M·W · R1\nDelta de Modificación por campo individual\nRe-cifrado IV renovado si contraseña cambia"]
    D3 -->|"tap:abrir-generador-contextual\nE1 [P] se abre dentro de D3"| E1D3
    E1D3["E1 contextual [P] dentro de D3\nGenerador CSPRNG · indicador de fortaleza"]
    E1D3 -->|"tap:aplicar-contraseña-generada"| D3
    E1D3 -->|"cancel"| D3
    D3 -->|"submit:formulario-editar-activo\nDeltas de Modificación campo a campo"| D2
    D3 -->|"cancel · sin Deltas"| D2

    D4["D4 · Confirmar Eliminación [M] · D·M·W · R1\nModal de confirmación"]
    D4 -->|"submit:confirmar-eliminar-activo\nDelta de Revocación · sin borrado físico del historial"| C1
    D4 -->|"cancel"| D2

    D5["D5 · Confirmación Copia Portapapeles [N] · D·M·W · R1\nTemporizador auto-destrucción activo\n(configurable en F1 · por defecto 10-30 s)"]
    D6["D6 · Autocompletado SO Ejecutado [N] · D·M · R2 solamente\nDescifrado JIT + zeroing inmediato post-inyección"]
```

---

#### 6.2.4. Flujo G — Mantenimiento Criptográfico

*El flujo expone dos rutas de re-derivación independientes que convergen en `C1`: cambio de frase de paso (`G1`→`G3`) y actualización de parámetros KDF (`G5`→`G6`). La ruta de `G5` admite dos entradas — manual desde `C1` y automática desde la notificación de degradación `G4`. En `G5`, el re-ingreso obligatorio de la frase de paso se debe a que los vectores de entropía fueron destruidos de RAM tras la derivación inicial en `B2` (RF-09.3). En ninguna de las dos rutas se requiere re-autenticación al completarse — la sesión criptográfica continúa con las nuevas sub-llaves activas.*

```mermaid
flowchart TD
    C1(["C1 · Inventario Principal [V]"])
    C1 -.->|"auto:degradación-kdf-detectada\n(post-B2 · evaluado una vez por sesión)"| G4

    G4["G4 · Degradación KDF Detectada [N] · D·M·W · R1\nOverlay no bloqueante · no interrumpe operaciones en curso"]
    G4 -->|"tap:ir-a-actualizar-kdf"| G5
    G4 -->|"cancel · descartar hasta próxima sesión"| CURR(["(nodo activo)"])

    %% ── Ruta A: Cambio de frase de paso ────────────────────────────
    C1 -->|"nav:cambiar-frase-paso"| G1

    G1["G1 · Cambiar Frase de Paso [V] · D·M·W · R1\nNueva frase + confirmación + indicador de fortaleza\nArchivo-llave como contexto informativo (no modificable aquí)"]
    G1 -->|"submit · entropía < umbral mínimo"| G2
    G1 -->|"submit · entropía ≥ umbral\n(o G2 ya confirmada)"| G3
    G1 -->|"cancel"| C1

    G2["G2 · Advertencia Entropía Baja [M] · D·M·W · R1\nModal no descartable · misma mecánica que A4\nSoberanía individual preservada"]
    G2 -->|"cancel · mejorar frase de paso"| G1
    G2 -->|"tap:confirmar-riesgo-entropía"| G3

    G3["G3 · Re-cifrado en Progreso [EP] · D·M·W · R1\nNuevas Sales CSPRNG → Argon2id → HKDF\n→ nuevas sub-llaves\n→ Vectores de entropía destruidos (RF-09.3)\n→ re-serialización completa + Nonce fresco ≥ 192 bits\n→ Campos de Cabecera desconocidos preservados (RF-08.3)\n→ Sub-llaves anteriores zeorizadas solo tras persistencia local exitosa"]
    G3 -.->|"auto:recifrado-completado · persistencia local exitosa\nNuevas sub-llaves activas · sesión continúa"| C1
    G3 -.->|"auto:error-guardado-local · disco lleno / permiso denegado\nSub-llaves anteriores permanecen activas (zeroing diferido — HU-08 CA-15)"| C8

    %% ── Ruta B: Actualización de parámetros KDF ────────────────────
    C1 -->|"nav:actualizar-parámetros-kdf"| G5

    G5["G5 · Actualizar Parámetros KDF [V] · D·M·W · R1\nRe-ingreso obligatorio de frase de paso\n(+ archivo-llave si configurado)\nRF-09.3: vectores destruidos en B2\nAjuste: rondas / memoria / paralelismo\nSistema sugiere valores para rango 0.5-1.5 s"]
    G5 -->|"submit · verificación EXITOSA\nnuevos parámetros configurados"| G6
    G5 -->|"submit · verificación FALLIDA\nnotificación genérica tipo B3 · reintento"| G5
    G5 -->|"cancel"| C1

    G6["G6 · Actualización KDF en Progreso [EP] · D·M·W · R1\nNuevos parámetros KDF + Sales CSPRNG frescas\n→ nuevas sub-llaves\n→ Vectores de entropía destruidos (RF-09.3)\n→ re-serialización completa\n→ Campos de Cabecera desconocidos preservados (RF-08.3)\nMaterial criptográfico anterior zeorizado solo tras persistencia local exitosa"]
    G6 -.->|"auto:actualización-kdf-completada · persistencia local exitosa\nNuevas sub-llaves activas · sesión continúa"| C1
    G6 -.->|"auto:error-guardado-local · disco lleno / permiso denegado\nMaterial criptográfico anterior permanece activo (zeroing diferido — HU-08 CA-15)"| C8

    C8(["C8 · Error Guardado Local [N] · D·M·W · R1\nFallo de escritura del Contenedor re-cifrado/re-derivado · subida no ejecutada\nSub-llaves/material criptográfico anterior permanece activo · el usuario puede\nreintentar guardado desde C1 para persistir el cambio"])
```
