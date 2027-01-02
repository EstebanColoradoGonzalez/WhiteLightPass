# WhiteLightPass — Cliente Web (Angular)

Cliente web de **WhiteLightPass**, hecho con Angular 22 y TypeScript 6. Abre la bóveda cifrada desde un navegador, para usarla en un equipo donde no está la aplicación. Todo el cifrado se hace en el navegador, con libsodium; no hay servidor propio.

> **Estado actual:** crea la bóveda y la abre con la frase maestra (US-001). Todavía no está publicada.
>
> **Seguridad:** un navegador no puede garantizar que el equipo no guarde secretos descifrados. La página lo advierte cada vez que se crea o se abre la bóveda.

## Requisitos

- [Node.js](https://nodejs.org/) 24.15 o posterior, de la versión 24. Angular 22 no funciona con versiones anteriores de la 24.
- PowerShell 7.4 o posterior, para los scripts.

Si `nvm` tiene activa otra versión, no hace falta cambiarla. Los scripts buscan la 24 por su cuenta, y en una ventana de PowerShell basta con:

```powershell
$env:Path = "$((Get-Item "$env:NVM_HOME\v24.*" | Select-Object -Last 1).FullName);$env:Path"
```

## Comandos

Desde la raíz del repositorio:

| Propósito                           | Comando                                                                         |
| ----------------------------------- | ------------------------------------------------------------------------------- |
| Instalar dependencias               | `npm --prefix WhiteLightPassWeb ci`                                             |
| Ejecutar en `http://localhost:4200` | `npm --prefix WhiteLightPassWeb start`                                          |
| Formatear                           | `npm --prefix WhiteLightPassWeb run format`                                     |
| Lint                                | `npm --prefix WhiteLightPassWeb run lint`                                       |
| Todas las pruebas                   | `npm --prefix WhiteLightPassWeb test`                                           |
| Pruebas de un archivo               | `npm --prefix WhiteLightPassWeb run test:file src/app/ruta/nombre.spec.ts`      |
| Pruebas en los navegadores          | `npm --prefix WhiteLightPassWeb run e2e`                                        |
| Build                               | `npm --prefix WhiteLightPassWeb run build`                                      |
| Verificar todo                      | `pwsh scripts/web/verificar.ps1`                                                |
| Recorrer la aplicación              | `pwsh scripts/web/recorrer.ps1`, sin usar el teclado ni el ratón mientras corre |

Para medir cuánto tarda en comprobar la frase en este equipo (QA-11), desde `WhiteLightPassWeb`, con Node.js 24:

```powershell
$env:WLP_MANUAL_CHECKS = '1'; npx playwright test --project=Medida --reporter=list
```

## Estructura

| Carpeta             | Contenido                                                    |
| ------------------- | ------------------------------------------------------------ |
| `src/app/core/`     | Arranque, navegación y pestaña única                         |
| `src/app/features/` | `access`, `credentials`, `device` y `vault`                  |
| `src/app/shared/`   | Lo que usan varias: resultados, estados y piezas de pantalla |
| `src/app/testing/`  | Ayudas de las pruebas                                        |
| `e2e/`              | Pruebas en navegadores reales, con Playwright                |

ESLint limita qué carpeta puede usar a cuál. Las reglas están en los [estándares](../docs/architecture/coding-standards.md).

## Navegadores

Las dos últimas versiones de Chrome, Edge y Firefox. Safari no es requisito.

## Documentación

- [Estado del proyecto y todos los documentos](../docs/index.md)
- [Blueprint de arquitectura](../docs/architecture/architecture-blueprint.md)
