# Índice del proyecto: WhiteLightPass

- **Fase:** Construir
- **Sigue:** `detallar-historia` con US-001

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

- **Terminadas:** 0 de 35
- **En curso:** ninguna
- **Bug abierto:** ninguno

## Para más adelante

| Nota | Para |
|------|------|
| US-001: comprobar que las tres aplicaciones compilan con las versiones del blueprint (sección 3), antes de construir funciones. Los proyectos actuales usan versiones anteriores. | detallar-historia |
| US-001: crear en las tres aplicaciones los archivos de configuración y dejar funcionando los comandos de los estándares (sección 1). En Android, comprobar que ktlint-gradle 15.0.1 funciona con Kotlin 2.5.0. En Windows, `App` se configura sin empaquetar (`WindowsPackageType` en `None`): así se probó `dotnet run`. | detallar-historia |
| US-001: dejar escrito el orden exacto de los bytes de la copia: tamaño y orden de cada dato de la marca, la cabecera, el contenido, el relleno y la suma. Usa los nombres de EST-41 y crea el caso compartido que los comprueba. | detallar-historia |
| US-010: probar en el teléfono la limpieza de lo copiado sin la aplicación a la vista (INT-22). | detallar-historia |
| US-015: probar KPCLib con el archivo real de KeePass2. | detallar-historia |
| US-017: antes de construir la sincronización, probar que las aplicaciones ven los mismos archivos de Google Drive y que un archivo recién subido aparece enseguida en la lista (ADR-002 y ADR-003). Si falla, se corrige el blueprint. | detallar-historia |
