# Índice del proyecto: WhiteLightPass

- **Fase:** Construir
- **Sigue:** `planear-historia` con US-001, para agregar al plan lo que piden sus notas de "Para más adelante". Después, `implementar-historia` con US-001: las tareas nuevas, T19, T20 y T24, y revisar y cerrar

## Documentos

| # | Documento | Estado | Actualizado |
|---|-----------|--------|-------------|
| 1 | [Definición del sistema](domain/definition/system-definition-document.md) | aprobado | 2026-12-31 |
| 2 | [Especificación de requisitos](domain/definition/requirements-specification.md) | aprobado | 2026-12-31 |
| 3 | [Modelo de dominio y estado](architecture/domain-and-state-model.md) | aprobado | 2026-12-31 |
| 4 | [Contrato de interfaces](architecture/interfaces-contract.md) | aprobado | 2026-12-31 |
| 5 | [Blueprint de arquitectura](architecture/architecture-blueprint.md) | aprobado | 2027-01-02 |
| 6 | [Estándares de código](architecture/coding-standards.md) | aprobado | 2027-01-02 |
| 7 | [Mapa de historias](domain/stories/story-mapping-index.md) | aprobado | 2026-12-31 |

## Historias

- **Terminadas:** 0 de 37
- **En curso:** [US-001](domain/stories/US-001-crear-y-abrir-la-boveda/index.md), detallada: su plan se ajusta y lo construido se conserva
- **Bug abierto:** ninguno

## Pruebas pendientes

Los pasos están en la sección 4.2 del plan de cada historia.

| Historia | Caso | Dónde se prueba | Pasos |
|----------|------|-----------------|-------|
| US-001 | Todos los de `recorrer.ps1` | En Windows, en el otro PC | [plan](domain/stories/US-001-crear-y-abrir-la-boveda/plan.md) |
| US-001 | QA-07, sin conexión | En Windows | [plan](domain/stories/US-001-crear-y-abrir-la-boveda/plan.md) |
| US-001 | QA-12, sin espacio | En Windows, con una memoria USB vacía | [plan](domain/stories/US-001-crear-y-abrir-la-boveda/plan.md) |
| US-001 | QA-05, quitarla de recientes | En el teléfono | [plan](domain/stories/US-001-crear-y-abrir-la-boveda/plan.md) |
| US-001 | QA-06, pantalla apagada | En el teléfono | [plan](domain/stories/US-001-crear-y-abrir-la-boveda/plan.md) |
| US-001 | QA-07, sin conexión | En el teléfono | [plan](domain/stories/US-001-crear-y-abrir-la-boveda/plan.md) |
| US-001 | QA-01 y QA-07 | En la versión anterior de Edge y de Firefox | [plan](domain/stories/US-001-crear-y-abrir-la-boveda/plan.md) |

## Para más adelante

| Nota | Para |
|------|------|
| US-005: probar en el teléfono la limpieza de lo copiado sin la aplicación a la vista (INT-22). | detallar-historia |
| US-015: probar KPCLib con el archivo real de KeePass2. | detallar-historia |
| US-017: antes de construir la sincronización, probar que las aplicaciones ven los mismos archivos de Google Drive y que un archivo recién subido aparece enseguida en la lista (ADR-002 y ADR-003). Si falla, se corrige el blueprint. | detallar-historia |
| Antes de US-014: el blueprint (7.2) pide actualizar la aplicación si la copia tiene un formato más nuevo que ella, pero el contrato no tiene un error para ese caso. Falta agregarlo al diccionario (4.2) y a las interacciones que leen una copia. | definir-interfaces |
| US-035: la versión 1 del formato admite hasta 512 pasadas de Argon2id (plan de US-001, sección 5). Falta decidir qué responde INT-09 si un equipo necesita más. | detallar-historia |
| US-015: el permiso de Google en Android depende del identificador de la aplicación. Habrá que registrar también el de desarrollo, terminado en `.debug`. | detallar-historia |
| US-001, tarea nueva, parámetros: crear `-Casos` y `-Rapido` en los tres `recorrer.ps1`, y `-DejarEncendido` en el de Android, como dicen los estándares (1.2). Sin parámetros, el recorrido sigue completo. Falta medir que el rápido quepa en 1 minuto por aplicación, en Android con el emulador ya encendido. | planear-historia |
| US-001, misma tarea, títulos: los 18 títulos de `WhiteLightPassWeb/e2e/` que empiezan por `QA-NN` deben empezar por `US-001 QA-NN` (EST-35). `scripts/web/recorrer.ps1` reconoce los casos solo por `QA-NN`: su tabla `$Cases` y su búsqueda también deben llevar la historia. Los comentarios de las pruebas de `src/` no cambian. | planear-historia |
| US-001, misma tarea, casos de la web: revisar si QA-02, QA-08 y QA-10 necesitan un navegador real. Si basta con las pruebas sin él, salen del recorrido, porque a este solo va lo que no se puede probar sin la aplicación real (estándares 1.2). | planear-historia |
| US-001, misma tarea, skill: corregir `comprobar-aplicaciones` con `elipse-crear-skill`. Pide "Verificar todo" al terminar cada tarea, y los estándares (1.2) lo piden al terminar un grupo. También le faltan los parámetros y los tiempos máximos, y dice que los casos de la web se reconocen solo por su número. | planear-historia |
| US-001, copia alterada: Windows (`MarkAsTampered`, en `Core/Access/Access.cs`) y Android (`markAsTampered`, en `access/Access.kt`) muestran la copia alterada antes de guardar ese estado. Deben guardarlo antes de mostrarla, como ya hace la web (`access.ts`): si la aplicación se cierra en ese instante, vuelve a pedir la frase. Es un error, así que primero va la prueba que lo reproduce (EST-33). | planear-historia |
