# Índice del proyecto: WhiteLightPass

- **Fase:** Construir
- **Sigue:** `implementar-historia` con US-001: T19, T20 y T24. Después, revisar y cerrar

## Documentos

| # | Documento | Estado | Actualizado |
|---|-----------|--------|-------------|
| 1 | [Definición del sistema](domain/definition/system-definition-document.md) | aprobado | 2026-12-31 |
| 2 | [Especificación de requisitos](domain/definition/requirements-specification.md) | aprobado | 2026-12-31 |
| 3 | [Modelo de dominio y estado](architecture/domain-and-state-model.md) | aprobado | 2026-12-31 |
| 4 | [Contrato de interfaces](architecture/interfaces-contract.md) | aprobado | 2026-12-31 |
| 5 | [Blueprint de arquitectura](architecture/architecture-blueprint.md) | aprobado | 2027-01-01 |
| 6 | [Estándares de código](architecture/coding-standards.md) | aprobado | 2027-01-01 |
| 7 | [Mapa de historias](domain/stories/story-mapping-index.md) | aprobado | 2026-12-31 |

## Historias

- **Terminadas:** 0 de 37
- **En curso:** [US-001](domain/stories/US-001-crear-y-abrir-la-boveda/index.md), planeada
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
| El blueprint (3) fija el BOM de Compose 2026.12.00 y compilar contra Android 37.0, pero esa versión exige 37.1. El 2027-01-01 el usuario eligió usar 2026.09.00, que es la que está en el código. Falta corregir la tabla. | disenar-arquitectura |
| Los estándares (1) todavía dicen que Android y la web son la plantilla inicial, y a su tabla de comandos le falta `pwsh scripts/comprobar.ps1`, que ejecuta los scripts de las tres aplicaciones. | definir-estandares |
