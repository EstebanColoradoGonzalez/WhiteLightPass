# WhiteLightPass: aplicación de Windows

Aplicación de escritorio de [WhiteLightPass](../README.md), un gestor de contraseñas personal que guarda las credenciales en una bóveda cifrada. Está hecha con .NET 10 y WinUI 3. Todo el cifrado ocurre en el equipo: no hay servidor propio.

**Estado:** se puede crear la bóveda, cerrarla y abrirla con la frase maestra (US-001, en curso). El avance del proyecto está en [docs/index.md](../docs/index.md).

## Qué necesitas

- Windows 11.
- SDK de .NET 10.0.4xx, desde la 10.0.403. La versión está fijada en [global.json](../global.json).
- Visual Studio 2026, con la carga de trabajo de desarrollo de aplicaciones WinUI.
- PowerShell 7.4 o posterior, para los scripts.

## Ejecutar

**Con Visual Studio:** abre `WhiteLightPassDesktop.slnx`, elige la plataforma `x64`, marca `App` como proyecto de inicio y pulsa F5.

**Con un comando,** desde la raíz del repositorio:

```powershell
dotnet run --project WhiteLightPassDesktop/App -p:Platform=x64
```

## Dónde guarda los datos

| Versión | Carpeta |
|---------|---------|
| Release, la que se usa de verdad | `%LOCALAPPDATA%\WhiteLightPass\` |
| Debug, la de Visual Studio y `dotnet run` | `%LOCALAPPDATA%\WhiteLightPass Debug\` |

Cada versión tiene su propia ventana única, así que pueden estar abiertas a la vez. Para empezar de cero en desarrollo, cierra la aplicación y borra la carpeta de Debug.

## Comprobar

Desde la raíz del repositorio, también en la terminal de Visual Studio:

| Comando | Qué hace |
|---------|----------|
| `pwsh scripts/windows/verificar.ps1` | Build, formato, lint y todas las pruebas |
| `pwsh scripts/windows/recorrer.ps1` | Maneja la ventana real y comprueba los casos de US-001. No uses el teclado ni el ratón mientras corre. |

Terminan con código 0 solo si todo pasó. El registro completo, y las capturas de lo que falle, quedan en `scripts/registros/`, que Git ignora. El recorrido usa una carpeta de datos propia, que borra al final: no toca la bóveda real ni la de desarrollo.

Cierra la aplicación de Visual Studio antes de ejecutarlos: si está abierta, no se puede compilar encima.

Los comandos sueltos, como formatear o ejecutar un solo archivo de pruebas, están en los [estándares](../docs/architecture/coding-standards.md), sección 1.2. Lo que se comprueba a mano está en el [plan de US-001](../docs/domain/stories/US-001-crear-y-abrir-la-boveda/plan.md), sección 4.2.

## Estructura

```text
WhiteLightPassDesktop/
├── App/      Proyecto WinUI: vistas, navegación y conexión de los componentes
├── Core/     Lógica, sin WinUI: una carpeta por componente
└── Tests/    Pruebas de Core, y de las dependencias permitidas
```

Qué hace cada carpeta está en el [blueprint](../docs/architecture/architecture-blueprint.md), secciones 5 y 10. El formato de la bóveda, en [FORMAT.md](../shared-test-cases/vault-file/FORMAT.md).
