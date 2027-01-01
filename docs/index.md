# Índice del proyecto: WhiteLightPass

- **Fase:** Construir
- **Sigue:** `planear-historia` con US-001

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
- **En curso:** [US-001](domain/stories/US-001-crear-y-abrir-la-boveda/index.md), detallada
- **Bug abierto:** ninguno

## Para más adelante

| Nota | Para |
|------|------|
| US-005: probar en el teléfono la limpieza de lo copiado sin la aplicación a la vista (INT-22). | detallar-historia |
| US-015: probar KPCLib con el archivo real de KeePass2. | detallar-historia |
| US-017: antes de construir la sincronización, probar que las aplicaciones ven los mismos archivos de Google Drive y que un archivo recién subido aparece enseguida en la lista (ADR-002 y ADR-003). Si falla, se corrige el blueprint. | detallar-historia |
| Antes de US-014: el blueprint (7.2) pide actualizar la aplicación si la copia tiene un formato más nuevo que ella, pero el contrato no tiene un error para ese caso. Falta agregarlo al diccionario (4.2) y a las interacciones que leen una copia. | definir-interfaces |
| US-001, al retomar el plan: sus dudas 1 y 2 están resueltas. En una prueba mínima en el PC, con las versiones del blueprint, `lazysodium-java` y `lazysodium-android` 5.2.0 convivieron: Argon2id y XChaCha20-Poly1305 funcionaron, y el APK no incluyó `lazysodium-java`. T8 debe pedir JNA como indica el blueprint (3). Su nota sobre `Result` en la web (sección 5) cambia: el blueprint 5.3 ya lo permite en `shared/`. | planear-historia |
