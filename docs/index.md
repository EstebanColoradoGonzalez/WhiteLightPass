# Índice del proyecto: WhiteLightPass

- **Fase:** Mapear
- **Sigue:** `mapear-historias` (documento #7)

## Documentos

| # | Documento | Estado | Actualizado |
|---|-----------|--------|-------------|
| 1 | [Definición del sistema](domain/definition/system-definition-document.md) | aprobado | 2026-12-31 |
| 2 | [Especificación de requisitos](domain/definition/requirements-specification.md) | aprobado | 2026-12-31 |
| 3 | [Modelo de dominio y estado](architecture/domain-and-state-model.md) | aprobado | 2026-12-31 |
| 4 | [Contrato de interfaces](architecture/interfaces-contract.md) | aprobado | 2026-12-31 |
| 5 | [Blueprint de arquitectura](architecture/architecture-blueprint.md) | aprobado | 2026-12-31 |
| 6 | [Estándares de código](architecture/coding-standards.md) | aprobado | 2026-12-31 |
| 7 | Mapa de historias | sin iniciar | |

## Historias

- **Terminadas:** aún no hay mapa de historias
- **En curso:** ninguna
- **Bug abierto:** ninguno

## Para más adelante

| Nota | Para |
|------|------|
| Orden de entregas, sin fechas, en `docs_legacy/resumen-para-elipse.md`, sección "Entregas, sin fechas". El tráfico de cobertura que aparece ahí quedó descartado, y la importación desde KeePass2 es nueva. | mapear-historias |
| Quien no recuerda la frase maestra anterior en un dispositivo necesita quitar la bóveda de él (INT-42). Esa función es `posterior` (RF-74) y pedir la frase nueva es `esencial` (RF-55): decidir el orden para no dejar ese caso sin salida. | mapear-historias |
| Probar con dos aplicaciones mínimas, antes de construir la sincronización, que las aplicaciones ven los mismos archivos de Google Drive y que un archivo recién subido aparece enseguida en la lista (ADR-002 y ADR-003). | mapear-historias |
| Probar en el teléfono la limpieza de lo copiado sin la aplicación a la vista (INT-22), en la historia que copia un dato en Android, y KPCLib con el archivo real de KeePass2, en la de importación. | mapear-historias |
| Comprobar que las tres aplicaciones compilan con las versiones del blueprint (sección 3), antes de construir funciones. Los proyectos actuales usan versiones anteriores. | mapear-historias |
| La primera historia de cada aplicación crea los archivos de configuración y deja funcionando los comandos de los estándares (sección 1). En Android, comprobar que ktlint-gradle 15.0.1 funciona con Kotlin 2.5.0. En Windows, `App` se configura sin empaquetar (`WindowsPackageType` en `None`): así se probó `dotnet run`. | mapear-historias |
| La primera historia del formato de la copia debe dejar escrito el orden exacto de los bytes: tamaño y orden de cada dato de la marca, la cabecera, el contenido, el relleno y la suma. Usa los nombres de EST-41 y crea el caso compartido que los comprueba. | mapear-historias |
