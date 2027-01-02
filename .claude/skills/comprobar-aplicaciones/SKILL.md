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
| Mientras se escribe código | Las pruebas de un archivo, en los estándares (1.2) | Segundos |
| Al terminar una tarea | `pwsh -NoProfile scripts/comprobar.ps1 web`, con la aplicación que cambió: `windows`, `android` o `web` | Menos de 1 minuto |
| Si cambió una pantalla, el almacén o el arranque | Lo mismo, con `-Recorrer` | De 2 a 6 minutos |
| Si cambió `shared-test-cases/`, `scripts/CheckReport.ps1` o antes de cerrar una historia | `pwsh -NoProfile scripts/comprobar.ps1 -Recorrer` | Unos 10 minutos |

- Con `-Recorrer`, usar un límite de tiempo de 10 minutos o ejecutarlo en segundo plano, y avisar al usuario de que no use el teclado ni el ratón: Windows y la web ponen ventanas al frente.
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
| La web dice "ya está abierto en otra pestaña" tras terminar el navegador de golpe | El navegador restauró la pestaña anterior, y esa tiene la bóveda. Hay que seguir en ella |
| Una prueba espera un evento de foco o de visibilidad y no llega | Playwright hace creer a la página que siempre está al frente. Ver `openInSight` en `WhiteLightPassWeb/e2e/killed-browser.ts` |
| `The property ... cannot be found` en un script | El modo estricto de PowerShell no deja pedir una propiedad a una lista vacía: usar `ForEach-Object Propiedad` |

## Agregar los casos de una historia

Cada aplicación prueba casi todo sin pantalla. El recorrido solo lleva lo que necesita la aplicación real.

| Aplicación | Dónde se agrega | Ayudas |
|---|---|---|
| Windows | Un `Test-Case` o `Test-CaseWithVault` en `scripts/windows/recorrer.ps1` | `scripts/windows/AppWindow.ps1` |
| Android | Lo mismo en `scripts/android/recorrer.ps1`, o una prueba del emulador | `scripts/android/Emulator.ps1` |
| Web | Una prueba en `WhiteLightPassWeb/e2e/` cuyo título empiece por `QA-NN`, y su fila en `$Cases` de `scripts/web/recorrer.ps1` | `e2e/vault-page.ts`, `stored-files.ts`, `save-moments.ts` |

La tabla de la web reconoce los casos solo por su número. Cuando otra historia agregue los suyos, hay que incluir el ID de la historia en los títulos y en la tabla, para que dos `QA-01` no se confundan.

Reglas de todos los scripts:

- Una línea por comprobación con `Add-Check` o `Add-ToolCheck`, de `scripts/CheckReport.ps1`; todo lo demás, con `Write-Log`.
- Esperar por una condición, nunca con una pausa fija, y con límite de tiempo.
- Usar datos y perfiles propios, que se borran al final. Nunca la bóveda real, el teléfono, el perfil del usuario ni la página publicada. Terminar solo los programas que el script inició.
- Si se busca que algo no aparece, comprobar también que la búsqueda encuentra lo que sí está.
- Probar una comprobación nueva en rojo antes de darla por buena.
