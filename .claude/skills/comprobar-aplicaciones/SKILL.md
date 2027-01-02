---
name: comprobar-aplicaciones
description: "Comprueba las aplicaciones de Windows, Android y la web con los scripts del proyecto, y explica cómo agregarles los casos de una historia nueva. Usar al terminar una tarea, antes de cerrar una historia, cuando el usuario pida probar, verificar, compilar o recorrer una aplicación, y cuando un script de scripts/ falle o haya que cambiarlo."
---

# Comprobar las aplicaciones

No ejecutar a mano los comandos de formato, lint, pruebas y build uno por uno: estos scripts ya lo hacen y muestran solo lo que importa.

## Qué ejecutar

Desde la raíz del repositorio:

| Cuándo | Comando | Tarda |
|---|---|---|
| Mientras se escribe código y al terminar una tarea | Solo las pruebas de los archivos que cambiaron, en los estándares (1.2) | Segundos |
| Al terminar una tarea que cambió una pantalla, el almacén o el arranque | Además, `pwsh -NoProfile scripts/web/recorrer.ps1 -Rapido`, con la carpeta de la aplicación: `windows`, `android` o `web` | 1 minuto o menos |
| Al terminar un grupo de tareas | `pwsh -NoProfile scripts/comprobar.ps1 web`, con las aplicaciones que cambiaron, como `"windows,web"`, y después el recorrido de los casos tocados: `pwsh -NoProfile scripts/web/recorrer.ps1 -Casos "US-001 QA-05,US-001 QA-07"` | 2 minutos por aplicación, más los casos |
| Si cambió `shared-test-cases/` o un script común de `scripts/`, y antes de cerrar una historia | `pwsh -NoProfile scripts/comprobar.ps1 -Recorrer`, con las aplicaciones tocadas | Unos 10 minutos las tres |

- **`-Casos`** ejecuta solo esos casos, completos y en el orden del script. Si necesitan una bóveda, la crea antes. Un caso que no existe da `FALLA`. **`-Rapido`** es US-001 QA-01 y QA-07. No se usan juntos.
- **En Android,** con `-Casos` y `-Rapido` no corren las pruebas del emulador. Si se va a repetir, agregar `-DejarEncendido`: el emulador sigue encendido para la siguiente ejecución, y la primera que no lo lleve lo apaga. No terminar el trabajo con el emulador encendido.
- **Tiempo máximo:** los de la tabla de los estándares (1.2). Si un script lo pasa, buscar qué lo alarga antes de agregarle casos.
- Nunca dos trabajos pesados a la vez: ni dos scripts, ni un script y un build.
- Con `-Recorrer`, usar un límite de tiempo de 10 minutos o ejecutarlo en segundo plano. En cualquier recorrido de Windows o de la web, avisar al usuario de que no use el teclado ni el ratón: ponen ventanas al frente.
- Código 0 y `EN VERDE` significan que todo pasó. `SIN PROBAR` cuenta como fallo.
- No hay que cambiar `JAVA_HOME` ni la versión activa de `nvm`: cada script busca el JDK 21 y Node.js 24 solo para su proceso.

## Si algo falla

1. Leer las líneas que mostró. Si no alcanzan, buscar en `scripts/registros/<aplicación>-<script>/registro.log`, sin leerlo completo. Las capturas y los textos de pantalla de cada fallo están en esa carpeta.
2. Buscar la causa en la aplicación antes que en la prueba. No repetir hasta que pase, ni quitar o debilitar la prueba.
3. Causas ya vistas:

| Síntoma | Causa |
|---|---|
| Android se detiene por espacio | Quedan menos de 5 GB en el disco de Windows o en el del emulador (`ANDROID_AVD_HOME`) |
| Falta Node.js 24 o las dependencias | El mensaje trae la orden. Nunca `nvm use` |
| Una prueba de Vitest dice que los bytes no son `Uint8Array` | jsdom tiene su propio tipo; lo iguala `WhiteLightPassWeb/src/app/testing/setup.ts` |
| Android dice que el puerto 5640 lo usa otro emulador | Hay uno que estos scripts no anotaron en `scripts/registros/emulador.json`. Preguntar al usuario antes de cerrarlo |
| La web dice "ya está abierto en otra pestaña" tras terminar el navegador de golpe | El navegador restauró la pestaña anterior, y esa tiene la bóveda. Hay que seguir en ella |
| Una prueba espera un evento de foco o de visibilidad y no llega | Playwright hace creer a la página que siempre está al frente. Ver `openInSight` en `WhiteLightPassWeb/e2e/killed-browser.ts` |
| `The property ... cannot be found` en un script | El modo estricto de PowerShell no deja pedir una propiedad a una lista vacía: usar `ForEach-Object Propiedad` |
| `input text` no escribe una letra con tilde en el emulador | No conoce esa letra, pero sí la tecla de la tilde, que va antes: ver `$TypePhraseA` en `scripts/android/recorrer.ps1` |

## Agregar los casos de una historia

Cada aplicación prueba casi todo sin pantalla. El recorrido solo lleva lo que necesita la aplicación real.

| Aplicación | Dónde se agrega | Ayudas |
|---|---|---|
| Windows | Un `Test-Case` o `Test-CaseWithVault` en `scripts/windows/recorrer.ps1` | `scripts/windows/AppWindow.ps1` |
| Android | Lo mismo en `scripts/android/recorrer.ps1`, o una prueba del emulador | `scripts/android/Emulator.ps1` |
| Web | Una prueba en `WhiteLightPassWeb/e2e/` cuyo título empiece por `US-NNN QA-NN`, y su fila en `$Cases` de `scripts/web/recorrer.ps1` | `e2e/vault-page.ts`, `stored-files.ts`, `save-moments.ts` |

En los tres scripts un caso se llama con su historia, como `US-001 QA-05`. `scripts/CaseSelection.ps1` interpreta `-Casos` y `-Rapido`, y toma los nombres de `$Cases` en la web. En Windows y Android los aprende recorriendo `Invoke-Walk` sin ejecutar nada: dentro de esa función, todo va en un `Test-Case` o `Test-CaseWithVault`. Un caso que cambia la bóveda la repone al terminar, o va después de los que la usan.

Reglas de todos los scripts:

- Una línea por comprobación con `Add-Check` o `Add-ToolCheck`, de `scripts/CheckReport.ps1`; todo lo demás, con `Write-Log`.
- No depender de que otro caso haya corrido antes: con `-Casos` puede ir solo.
- Esperar por una condición, nunca con una pausa fija, y con límite de tiempo.
- Usar datos y perfiles propios, que se borran al final. Nunca la bóveda real, el teléfono, el perfil del usuario ni la página publicada. Terminar solo los programas que el script inició.
- Si se busca que algo no aparece, comprobar también que la búsqueda encuentra lo que sí está.
- Probar una comprobación nueva en rojo antes de darla por buena.
