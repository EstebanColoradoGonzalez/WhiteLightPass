# WhiteLightPass

<!-- Qué es, en una o dos frases. Sale de la definición del sistema (#1). -->
Un gestor de contraseñas personal que guarda las credenciales de un solo usuario en una bóveda cifrada y la mantiene igual en todos sus dispositivos, sin que nadie más pueda leerla.

## Dónde está cada cosa

| Qué | Dónde |
|-----|-------|
| Estado del proyecto y qué sigue | `docs/index.md` |
| Qué es el sistema y qué debe hacer | `docs/domain/definition/` |
| Historias y bugs | `docs/domain/stories/` y `docs/domain/bugs/` |
| Diseño técnico, estándares y comandos del código | `docs/architecture/` |

## Cómo se trabaja

El proyecto usa el método Elipse. El usuario empieza con `elipse-po`, `elipse-architect` o `elipse-developer`. El agente no los ve en su lista de skills, porque solo los inicia el usuario: para saber si están instalados, comprobar que existe `.elipse/`. Si no existe, hay que ejecutar el instalador de Elipse.

En cambios pequeños, sin un flujo:

- Leer `docs/architecture/coding-standards.md` antes de tocar código y ejecutar las pruebas al terminar.
- No cambiar documentos aprobados. Si el cambio los contradice, decirlo e indicar el flujo que corresponde.
- Si es una funcionalidad nueva o un error por investigar, proponer el flujo en vez de resolverlo directamente.

## Skills del proyecto

<!-- Los creados para este proyecto, en `.claude/skills/` o `.github/skills/`. Su nombre no empieza por `elipse-`.
     Ej.: | generar-factura | Al crear o cambiar una factura | -->

| Skill | Cuándo usarlo |
|-------|---------------|
| comprobar-aplicaciones | Al terminar una tarea o antes de cerrar una historia, para comprobar Windows, Android y la web, y al agregar casos a los scripts |

## Reglas propias

<!-- Lo que no cabe en los documentos y el agente debe saber siempre. -->

Sin reglas adicionales.
