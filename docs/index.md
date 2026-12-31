# Índice del proyecto: WhiteLightPass

- **Fase:** Definir
- **Sigue:** `especificar-requisitos` (documento #2)

## Documentos

| # | Documento | Estado | Actualizado |
|---|-----------|--------|-------------|
| 1 | [Definición del sistema](domain/definition/system-definition-document.md) | aprobado | 2026-12-31 |
| 2 | Especificación de requisitos | sin iniciar | |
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
| El usuario quiere que funcione en Android 8 o superior. Falta acordar si el archivo-llave se puede agregar, cambiar o quitar después de crear la bóveda, y qué pasa si dos dispositivos cambian la frase maestra sin conexión. | especificar-requisitos |
| Preferencia por guardar los cambios como un registro de eventos que se une sin conflictos (CRDT). | modelar-dominio |
| Los textos que ve el usuario van en español. | definir-interfaces |
| Tecnologías de cada plataforma, cifrado, formato del archivo y unión de cambios ya preferidos, en `docs_legacy/resumen-para-elipse.md`, sección "Decisiones técnicas ya tomadas". Las contraseñas se generan con el azar seguro del sistema operativo (REG-06). | disenar-arquitectura |
| El código se escribe en inglés. | definir-estandares |
| Orden de entregas, sin fechas, en `docs_legacy/resumen-para-elipse.md`, sección "Entregas, sin fechas". El tráfico de cobertura que aparece ahí quedó descartado, y la importación desde KeePass2 es nueva. | mapear-historias |
