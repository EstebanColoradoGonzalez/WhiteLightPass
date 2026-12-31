# Índice del proyecto: WhiteLightPass

- **Fase:** Diseñar
- **Sigue:** `disenar-arquitectura` (documento #5)

## Documentos

| # | Documento | Estado | Actualizado |
|---|-----------|--------|-------------|
| 1 | [Definición del sistema](domain/definition/system-definition-document.md) | aprobado | 2026-12-31 |
| 2 | [Especificación de requisitos](domain/definition/requirements-specification.md) | aprobado | 2026-12-31 |
| 3 | [Modelo de dominio y estado](architecture/domain-and-state-model.md) | aprobado | 2026-12-31 |
| 4 | [Contrato de interfaces](architecture/interfaces-contract.md) | aprobado | 2026-12-31 |
| 5 | Blueprint de arquitectura | sin iniciar | |
| 6 | Estándares de código | sin iniciar | |
| 7 | Mapa de historias | sin iniciar | |

## Historias

- **Terminadas:** aún no hay mapa de historias
- **En curso:** ninguna
- **Bug abierto:** ninguno

## Para más adelante

| Nota | Para |
|------|------|
| Cómo se protege en cada dispositivo el permiso de acceso a la nube personal (`accesoNube`, modelo de dominio 2.5). | disenar-arquitectura |
| Preferencia por guardar los cambios como un registro de eventos que se une sin conflictos (CRDT). | disenar-arquitectura |
| Tecnologías de cada plataforma, cifrado, formato del archivo y unión de cambios ya preferidos, en `docs_legacy/resumen-para-elipse.md`, sección "Decisiones técnicas ya tomadas". Las contraseñas se generan con el azar seguro del sistema operativo (REG-06). | disenar-arquitectura |
| El código se escribe en inglés. | definir-estandares |
| Orden de entregas, sin fechas, en `docs_legacy/resumen-para-elipse.md`, sección "Entregas, sin fechas". El tráfico de cobertura que aparece ahí quedó descartado, y la importación desde KeePass2 es nueva. | mapear-historias |
| Comprobar en cada plataforma, sobre todo en el navegador web, si se puede limpiar lo copiado cuando el sistema no está a la vista, y si el equipo guarda un historial de lo copiado (INT-22). | disenar-arquitectura |
| Qué se puede saber de la copia de la nube personal sin la frase maestra: si está sana, si es la misma bóveda y qué protección tiene (INT-31, INT-35 e INT-42). | disenar-arquitectura |
| Cómo asegurar que un cambio que toca el dispositivo y la nube personal quede hecho en ambos o en ninguno (INT-03, INT-33, INT-38 e INT-39). | disenar-arquitectura |
| Quien no recuerda la frase maestra anterior en un dispositivo necesita quitar la bóveda de él (INT-42). Esa función es `posterior` (RF-74) y pedir la frase nueva es `esencial` (RF-55): decidir el orden para no dejar ese caso sin salida. | mapear-historias |
