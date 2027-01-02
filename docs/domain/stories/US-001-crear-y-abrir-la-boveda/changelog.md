# Registro de cambios: US-001

| Fecha | Flujo | Cambio |
|-------|-------|--------|
| 2026-12-31 | detallar-historia | Historia creada y aprobada, con 10 criterios y 20 casos de prueba. |
| 2026-12-31 | planear-historia | Plan aprobado, con 20 tareas. Fija el formato de la copia, con un máximo de 512 pasadas de Argon2id, y los textos que ve el usuario. |
| 2027-01-01 | implementar-historia | El usuario autoriza tres tareas: T21, scripts de Windows y datos de desarrollo separados, ya hecha; T22 y T23, lo mismo para Android y la web. Las comprobaciones a mano (4.2) quedan solo en lo que un script no puede comprobar. |
| 2027-01-01 | definir-estandares | Vuelve a `detallada`. Los estándares (1.2) fijan que el usuario prueba al terminar todas las historias, salvo lo que pueda cambiar el diseño, como QA-11. Hay que ajustar T13, T18 y 4.2 del plan. Lo construido, T1 a T7 y T21, no cambia. |
| 2027-01-01 | planear-historia | Plan aprobado de nuevo. Antes de cerrar la historia, a mano solo QA-11 en el teléfono y en el otro PC, en la tarea nueva T24, después de T20. Las demás comprobaciones a mano, también las de Windows, quedan para el final de todas las historias. T13 y T18 terminan con sus scripts en verde, y las pruebas de T13 pasan del teléfono al emulador. Lo construido no cambia. |
| 2027-01-02 | implementar-historia | Construida y comprobada la web: T14 a T18 y T23. Se agregan `scripts/comprobar.ps1` y el skill `comprobar-aplicaciones`. Faltan T19, T20 y T24. |
| 2027-01-02 | disenar-arquitectura | El blueprint (3) ya fija el BOM de Compose 2026.09.00, la versión que usa el código. La desviación "Compose" del cierre del plan queda resuelta: `implementar-historia` quita esa línea al cerrar la historia. Sigue en `planeada`; ni el código ni las tareas cambian. |
| 2027-01-02 | definir-estandares | Vuelve a `detallada`. Los estándares (1.2) fijan las formas de recorrer, cuándo se usa cada script y su tiempo máximo, y EST-35 pide la historia en los títulos de `e2e/`. Además, el usuario pide que Windows y Android guarden el estado de copia alterada antes de mostrarlo. Hay que agregar lo que falta al plan; el detalle está en las notas del índice. Lo construido sigue valiendo. |
