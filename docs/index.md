# Índice del proyecto: WhiteLightPass

- **Fase:** Construir
- **Sigue:** `implementar-historia` con US-001

## Documentos

| # | Documento | Estado | Actualizado |
|---|-----------|--------|-------------|
| 1 | [Definición del sistema](domain/definition/system-definition-document.md) | aprobado | 2026-12-31 |
| 2 | [Especificación de requisitos](domain/definition/requirements-specification.md) | aprobado | 2026-12-31 |
| 3 | [Modelo de dominio y estado](architecture/domain-and-state-model.md) | aprobado | 2026-12-31 |
| 4 | [Contrato de interfaces](architecture/interfaces-contract.md) | aprobado | 2026-12-31 |
| 5 | [Blueprint de arquitectura](architecture/architecture-blueprint.md) | aprobado | 2026-12-31 |
| 6 | [Estándares de código](architecture/coding-standards.md) | aprobado | 2026-12-31 |
| 7 | [Mapa de historias](domain/stories/story-mapping-index.md) | aprobado | 2026-12-31 |

## Historias

- **Terminadas:** 0 de 37
- **En curso:** [US-001](domain/stories/US-001-crear-y-abrir-la-boveda/index.md), planeada
- **Bug abierto:** ninguno

## Para más adelante

| Nota | Para |
|------|------|
| US-005: probar en el teléfono la limpieza de lo copiado sin la aplicación a la vista (INT-22). | detallar-historia |
| US-015: probar KPCLib con el archivo real de KeePass2. | detallar-historia |
| US-017: antes de construir la sincronización, probar que las aplicaciones ven los mismos archivos de Google Drive y que un archivo recién subido aparece enseguida en la lista (ADR-002 y ADR-003). Si falla, se corrige el blueprint. | detallar-historia |
| Antes de US-014: el blueprint (7.2) pide actualizar la aplicación si la copia tiene un formato más nuevo que ella, pero el contrato no tiene un error para ese caso. Falta agregarlo al diccionario (4.2) y a las interacciones que leen una copia. | definir-interfaces |
| US-035: la versión 1 del formato admite hasta 512 pasadas de Argon2id (plan de US-001, sección 5). Falta decidir qué responde INT-09 si un equipo necesita más. | detallar-historia |
| El blueprint (7.1) da un solo lugar para los datos de cada plataforma. Falta agregar los de la versión de desarrollo: en Windows, `%LOCALAPPDATA%\WhiteLightPass Debug\`, con su propia ventana única; en Android, una aplicación aparte terminada en `.debug`. Falta también `scripts/` en la estructura (10). Decidido por el usuario el 2027-01-01 (plan de US-001, T21 y T22). | disenar-arquitectura |
| Los estándares (1.1) dicen `latest-recommended`; el usuario lo cambió a `10.0-recommended` para que otro SDK no rompa el build. En 1.2 faltan los comandos de `scripts/`. | definir-estandares |
| US-015: el permiso de Google en Android depende del identificador de la aplicación. Habrá que registrar también el de desarrollo, terminado en `.debug`. | detallar-historia |
