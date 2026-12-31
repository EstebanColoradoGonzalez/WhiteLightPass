# Índice del proyecto: WhiteLightPass

- **Fase:** Diseñar
- **Sigue:** `modelar-dominio` (documento #3)

## Documentos

| # | Documento | Estado | Actualizado |
|---|-----------|--------|-------------|
| 1 | [Definición del sistema](domain/definition/system-definition-document.md) | aprobado | 2026-12-31 |
| 2 | [Especificación de requisitos](domain/definition/requirements-specification.md) | aprobado | 2026-12-31 |
| 3 | Modelo de dominio y estado | sin iniciar | |
| 4 | Contrato de interfaces | sin iniciar | |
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
| Preferencia por guardar los cambios como un registro de eventos que se une sin conflictos (CRDT). | modelar-dominio |
| Definir qué pasa si un dispositivo borra un grupo mientras otro, sin conexión, le cambia el nombre o le agrega credenciales. Se apoya en RF-49 y RF-63. | modelar-dominio |
| Definir qué pasa con dos grupos del mismo nombre cuando una segunda bóveda pasa a la existente (RF-65). | modelar-dominio |
| Los textos que ve el usuario van en español. | definir-interfaces |
| Tecnologías de cada plataforma, cifrado, formato del archivo y unión de cambios ya preferidos, en `docs_legacy/resumen-para-elipse.md`, sección "Decisiones técnicas ya tomadas". Las contraseñas se generan con el azar seguro del sistema operativo (REG-06). | disenar-arquitectura |
| El código se escribe en inglés. | definir-estandares |
| Orden de entregas, sin fechas, en `docs_legacy/resumen-para-elipse.md`, sección "Entregas, sin fechas". El tráfico de cobertura que aparece ahí quedó descartado, y la importación desde KeePass2 es nueva. | mapear-historias |
