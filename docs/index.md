# Índice del proyecto: WhiteLightPass

- **Fase:** Diseñar
- **Sigue:** `definir-estandares` (documento #6)

## Documentos

| # | Documento | Estado | Actualizado |
|---|-----------|--------|-------------|
| 1 | [Definición del sistema](domain/definition/system-definition-document.md) | aprobado | 2026-12-31 |
| 2 | [Especificación de requisitos](domain/definition/requirements-specification.md) | aprobado | 2026-12-31 |
| 3 | [Modelo de dominio y estado](architecture/domain-and-state-model.md) | aprobado | 2026-12-31 |
| 4 | [Contrato de interfaces](architecture/interfaces-contract.md) | aprobado | 2026-12-31 |
| 5 | [Blueprint de arquitectura](architecture/architecture-blueprint.md) | aprobado | 2026-12-31 |
| 6 | Estándares de código | sin iniciar | |
| 7 | Mapa de historias | sin iniciar | |

## Historias

- **Terminadas:** aún no hay mapa de historias
- **En curso:** ninguna
- **Bug abierto:** ninguno

## Para más adelante

| Nota | Para |
|------|------|
| El código se escribe en inglés. | definir-estandares |
| Orden de entregas, sin fechas, en `docs_legacy/resumen-para-elipse.md`, sección "Entregas, sin fechas". El tráfico de cobertura que aparece ahí quedó descartado, y la importación desde KeePass2 es nueva. | mapear-historias |
| Quien no recuerda la frase maestra anterior en un dispositivo necesita quitar la bóveda de él (INT-42). Esa función es `posterior` (RF-74) y pedir la frase nueva es `esencial` (RF-55): decidir el orden para no dejar ese caso sin salida. | mapear-historias |
| Probar con dos aplicaciones mínimas, antes de construir la sincronización, que las aplicaciones ven los mismos archivos de Google Drive y que un archivo recién subido aparece enseguida en la lista (ADR-002 y ADR-003). | mapear-historias |
| Probar en el teléfono la limpieza de lo copiado sin la aplicación a la vista (INT-22), en la historia que copia un dato en Android, y KPCLib con el archivo real de KeePass2, en la de importación. | mapear-historias |
| Los casos de `shared-test-cases/` son obligatorios para las tres aplicaciones (ADR-001, blueprint 9 y 10). | definir-estandares |
| Reglas de dependencia que el compilador no vigila: el orden entre las features de la web (blueprint 5.3), las carpetas de Android (ADR-011) y que COM-10 no use disco ni red en Windows (ADR-013). | definir-estandares |
| Comprobar que las tres aplicaciones compilan con las versiones del blueprint (sección 3), antes de construir funciones. Los proyectos actuales usan versiones anteriores. | mapear-historias |
