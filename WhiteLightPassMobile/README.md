# WhiteLightPass: aplicación de Android

Aplicación para Android de [WhiteLightPass](../README.md), un gestor de contraseñas personal que guarda las credenciales en una bóveda cifrada. Está hecha con Kotlin y Jetpack Compose. Todo el cifrado ocurre en el teléfono: no hay servidor propio.

**Estado:** se puede crear la bóveda, cerrarla y abrirla con la frase maestra (US-001, en curso). El avance del proyecto está en [docs/index.md](../docs/index.md).

## Qué necesitas

- Android Studio, con la plataforma `android-37.0` y las build-tools `36.0.0` instaladas desde SDK Manager.
- JDK 21. En Android Studio se elige en "Gradle JDK" de este proyecto. En una terminal: `$env:JAVA_HOME = '<carpeta del JDK 21>'`, que solo vale en esa ventana. Los scripts lo buscan solos.
- Un teléfono o un emulador con Android 8 o posterior.
- PowerShell 7.4 o posterior, para los scripts.
- Para recorrer la aplicación, un emulador llamado `WhiteLightPass_API_26`, con la imagen API 26 x86_64.

## Ejecutar

**Con Android Studio:** abre la carpeta `WhiteLightPassMobile`, elige el dispositivo y pulsa Run.

**Con un comando,** desde la raíz del repositorio, con un solo dispositivo conectado:

```powershell
WhiteLightPassMobile/gradlew -p WhiteLightPassMobile installDebug
```

## Dónde guarda los datos

En la carpeta privada de cada aplicación, que Android no incluye en copias de seguridad ni pasa a otro teléfono.

| Versión | Identificador |
|---------|---------------|
| Release, la que se usa de verdad | `com.estebancoloradogonzalez.whitelightpassmobile` |
| Debug, la de Android Studio y `installDebug` | El mismo, terminado en `.debug` |

Para Android son dos aplicaciones, así que pueden estar instaladas a la vez. Para empezar de cero en desarrollo, borra los datos de la de Debug.

## Comprobar

Desde la raíz del repositorio:

| Comando | Qué hace |
|---------|----------|
| `pwsh scripts/android/verificar.ps1` | ktlint, Android Lint, las pruebas en el PC y los dos APK. No necesita dispositivo. |
| `pwsh scripts/android/recorrer.ps1` | Enciende sin ventana el emulador, ejecuta sus pruebas y comprueba los casos de US-001 en la aplicación real |

Terminan con código 0 solo si todo pasó. El registro completo queda en `scripts/registros/`, que Git ignora. El recorrido nunca usa un teléfono ni otro emulador, aunque estén conectados, y apaga el suyo sin guardar cambios. Necesita 5 GB libres en el disco de Windows y en el del emulador, y 4 GB de memoria.

Los comandos sueltos, como formatear o ejecutar un solo archivo de pruebas, están en los [estándares](../docs/architecture/coding-standards.md), sección 1.2. Lo que se comprueba a mano está en el [plan de US-001](../docs/domain/stories/US-001-crear-y-abrir-la-boveda/plan.md), sección 4.2.

## Estructura

```text
WhiteLightPassMobile/app/src/
├── main/          La aplicación: una carpeta por componente
├── test/          Pruebas que corren en el PC, y de las dependencias permitidas
└── androidTest/   Pruebas que corren en un emulador o teléfono
```

Qué hace cada carpeta está en el [blueprint](../docs/architecture/architecture-blueprint.md), secciones 5 y 10. El formato de la bóveda, en [FORMAT.md](../shared-test-cases/vault-file/FORMAT.md).
