---
estado: aprobado
actualizado: 2026-12-31
aprobado: 2026-12-31
pasos-completados: []
---

# Mapa de historias: WhiteLightPass

> Divide los [requisitos](../definition/requirements-specification.md) en historias y define en qué orden se construyen. El detalle de cada una vive en su carpeta.

## 1. Épicas

| ID | Épica | Qué permite hacer |
|----|-------|-------------------|
| EPIC-01 | Tener una bóveda propia | Instalar el sistema o entrar a él desde el navegador web, crear la bóveda, abrirla y bloquearla. |
| EPIC-02 | Guardar y usar credenciales | Crear, buscar, organizar y copiar credenciales, generar contraseñas y recuperar lo borrado o cambiado. |
| EPIC-03 | Dejar KeePass2 | Traer a la bóveda las credenciales y los grupos de KeePass2, y ver qué faltó. |
| EPIC-04 | Tener la misma bóveda en todos los dispositivos | Conectar la nube personal, sumar dispositivos y unir los cambios sin intervenir. |
| EPIC-05 | Mantener la bóveda protegida y a salvo | Cambiar lo que abre la bóveda, resolver una copia alterada o que falta, eliminar para siempre y quitar la bóveda de un dispositivo. |

## 2. Historias

Cada historia se construye en las tres aplicaciones, Windows, Android y navegador web, y termina cuando funciona en todas. Excepciones: US-015, US-016 y US-037 no incluyen el navegador web, porque el contrato de interfaces no permite importar ni autocompletar en él. US-010 es solo de Windows y Android, y US-011 es solo del navegador web, porque cada plataforma recibe el sistema de una manera distinta (ADR-004 y ADR-006).

### EPIC-01: Tener una bóveda propia

| ID | Historia | Requisitos | Depende de | Estado |
|----|----------|------------|------------|--------|
| [US-001](US-001-crear-y-abrir-la-boveda/index.md) | Crear la bóveda y abrirla con la frase maestra | RF-01, RF-03, RF-04, RF-05, RF-13, RNF-03 | Ninguna | detallada |
| US-003 | Bloquear la bóveda a mano y por inactividad | RF-07, RF-08, RNF-05 | US-001 | pendiente |
| US-010 | Instalar el sistema en Windows y Android, y actualizarlo sin perder la bóveda | RNF-14, RNF-15 | US-001 | pendiente |
| US-011 | Usar el sistema desde su dirección web | RNF-08, RNF-16 | US-001 | pendiente |
| US-012 | Recibir un aviso si la frase maestra es débil | RF-35, RNF-04 | US-001 | pendiente |
| US-013 | Crear y abrir la bóveda con un archivo-llave | RF-02, RF-04 | US-001 | pendiente |
| US-014 | Saber al abrir que la copia está alterada | RF-06, RNF-09 | US-001 | pendiente |

### EPIC-02: Guardar y usar credenciales

| ID | Historia | Requisitos | Depende de | Estado |
|----|----------|------------|------------|--------|
| US-002 | Guardar una credencial y consultarla | RF-15, RF-16, RF-26, RF-44 | US-001 | pendiente |
| US-004 | Modificar una credencial y ver sus valores anteriores | RF-17, RF-26, RF-27 | US-002 | pendiente |
| US-005 | Copiar un dato y que se limpie solo | RF-23, RF-24, RF-77, RF-78, RF-79, RNF-06 | US-004 | pendiente |
| US-006 | Buscar una credencial | RF-19, RNF-12 | US-002 | pendiente |
| US-007 | Borrar una credencial y recuperarla | RF-18, RF-28 | US-002 | pendiente |
| US-008 | Organizar las credenciales en grupos | RF-20, RF-21, RF-22, RF-63 | US-004 | pendiente |
| US-009 | Generar una contraseña segura | RF-33, RF-34 | US-004 | pendiente |
| US-036 | Recibir un aviso si una contraseña es débil | RF-36, RNF-04 | US-004, US-012 | pendiente |
| US-037 | Autocompletar en otra aplicación | RF-25 | US-006 | pendiente |

### EPIC-03: Dejar KeePass2

| ID | Historia | Requisitos | Depende de | Estado |
|----|----------|------------|------------|--------|
| US-015 | Importar las credenciales y los grupos de KeePass2 | RF-37, RF-38, RNF-11 | US-008 | pendiente |
| US-016 | Importar aunque algo falle y ver qué faltó | RF-39, RF-40 | US-015 | pendiente |

### EPIC-04: Tener la misma bóveda en todos los dispositivos

| ID | Historia | Requisitos | Depende de | Estado |
|----|----------|------------|------------|--------|
| US-017 | Conectar la nube personal y guardar en ella la bóveda | RF-41, RF-45 | US-002 | pendiente |
| US-018 | Obtener la bóveda en otro dispositivo | RF-43, RF-64 | US-017 | pendiente |
| US-019 | Ver en cada dispositivo los cambios de los demás | RF-45, RF-46, RF-49, RF-53, RNF-13 | US-004, US-007, US-008, US-018 | pendiente |
| US-020 | Ver los cambios pendientes y que se envíen al volver la conexión | RF-47, RF-48 | US-019 | pendiente |
| US-021 | Conservar todo cuando dos dispositivos cambian lo mismo | RF-50, RF-51 | US-019 | pendiente |
| US-022 | Pasar una segunda bóveda a la de la nube personal | RF-65, RF-66 | US-019 | pendiente |

### EPIC-05: Mantener la bóveda protegida y a salvo

| ID | Historia | Requisitos | Depende de | Estado |
|----|----------|------------|------------|--------|
| US-023 | Cambiar la frase maestra | RF-09, RF-10, RF-11 | US-012 | pendiente |
| US-024 | Entregar la frase maestra nueva en los demás dispositivos | RF-55, RF-62 | US-020, US-023 | pendiente |
| US-025 | Reemplazar la copia alterada de un dispositivo | RF-67, RF-69 | US-014, US-018 | pendiente |
| US-026 | Reemplazar la copia alterada de la nube personal | RF-54, RF-68, RF-69, RF-73 | US-024 | pendiente |
| US-027 | Reponer la copia que falta en la nube personal | RF-71, RF-72, RF-73 | US-024 | pendiente |
| US-028 | Quitar la bóveda de un dispositivo | RF-74, RF-75, RF-76, RNF-18 | US-020 | pendiente |
| US-029 | Desconectar la nube personal de un dispositivo | RF-42 | US-020 | pendiente |
| US-030 | Ver los pasos ante un dispositivo perdido | RF-14 | US-023 | pendiente |
| US-031 | Empezar de nuevo cuando no queda ninguna copia sana | RF-70 | US-025, US-026 | pendiente |
| US-032 | Eliminar una credencial para siempre | RF-29, RF-31, RF-32, RF-52 | US-021 | pendiente |
| US-033 | Eliminar valores anteriores para siempre | RF-30, RF-31, RF-32 | US-032 | pendiente |
| US-034 | Agregar, cambiar o quitar el archivo-llave | RF-56, RF-57, RF-58, RF-59, RF-60, RF-61 | US-013, US-024 | pendiente |
| US-035 | Reforzar la protección de la bóveda | RF-12, RNF-03 | US-024 | pendiente |

## 3. Orden de construcción

### Grupo 1: Una bóveda que guarda

**Al terminarlo se puede:** crear la bóveda en cualquiera de las tres aplicaciones, guardar credenciales, bloquearla y volver a abrirla. Cada dispositivo tiene todavía la suya.

1. US-001: Crear la bóveda y abrirla con la frase maestra
2. US-002: Guardar una credencial y consultarla
3. US-003: Bloquear la bóveda a mano y por inactividad

### Grupo 2: Uso diario

**Al terminarlo se puede:** usar la bóveda en el día a día: buscar, copiar, modificar, borrar, recuperar, organizar en grupos y generar contraseñas.

1. US-004: Modificar una credencial y ver sus valores anteriores
2. US-005: Copiar un dato y que se limpie solo
3. US-006: Buscar una credencial
4. US-007: Borrar una credencial y recuperarla
5. US-008: Organizar las credenciales en grupos
6. US-009: Generar una contraseña segura

### Grupo 3: Instalado en cada dispositivo

**Al terminarlo se puede:** instalar el sistema en los PC y el teléfono, actualizarlo sin perder la bóveda y entrar a la web desde su dirección. Va antes de crear la bóveda definitiva.

1. US-010: Instalar el sistema en Windows y Android, y actualizarlo sin perder la bóveda
2. US-011: Usar el sistema desde su dirección web

### Grupo 4: Salir de KeePass2

**Al terminarlo se puede:** crear la bóveda definitiva, con su protección completa, y traer a ella todas las credenciales de KeePass2.

1. US-012: Recibir un aviso si la frase maestra es débil
2. US-013: Crear y abrir la bóveda con un archivo-llave
3. US-014: Saber al abrir que la copia está alterada
4. US-015: Importar las credenciales y los grupos de KeePass2
5. US-016: Importar aunque algo falle y ver qué faltó

### Grupo 5: Una sola bóveda en todos los dispositivos

**Al terminarlo se puede:** usar la misma bóveda en los PC, el teléfono y el navegador web, sin copiar ni unir nada a mano.

1. US-017: Conectar la nube personal y guardar en ella la bóveda
2. US-018: Obtener la bóveda en otro dispositivo
3. US-019: Ver en cada dispositivo los cambios de los demás
4. US-020: Ver los cambios pendientes y que se envíen al volver la conexión
5. US-021: Conservar todo cuando dos dispositivos cambian lo mismo
6. US-022: Pasar una segunda bóveda a la de la nube personal

### Grupo 6: Cambiar la frase maestra y reparar copias

**Al terminarlo se puede:** cambiar la frase maestra en todos los dispositivos y recuperarse de una copia alterada o que falta. Con este grupo quedan completos los requisitos esenciales.

1. US-023: Cambiar la frase maestra
2. US-024: Entregar la frase maestra nueva en los demás dispositivos
3. US-025: Reemplazar la copia alterada de un dispositivo
4. US-026: Reemplazar la copia alterada de la nube personal
5. US-027: Reponer la copia que falta en la nube personal

### Grupo 7: Retirar o perder un dispositivo

US-028 es la primera historia posterior: quien no recuerda la frase maestra anterior en un dispositivo necesita quitar la bóveda de él después de US-024.

**Al terminarlo se puede:** quitar la bóveda de un dispositivo, desconectarlo, saber qué hacer si se pierde y empezar de nuevo si no queda ninguna copia sana.

1. US-028: Quitar la bóveda de un dispositivo
2. US-029: Desconectar la nube personal de un dispositivo
3. US-030: Ver los pasos ante un dispositivo perdido
4. US-031: Empezar de nuevo cuando no queda ninguna copia sana

### Grupo 8: Eliminar para siempre

**Al terminarlo se puede:** quitar una credencial o sus valores anteriores de todos los dispositivos, también del historial de cambios.

1. US-032: Eliminar una credencial para siempre
2. US-033: Eliminar valores anteriores para siempre

### Grupo 9: Reforzar y autocompletar

**Al terminarlo se puede:** cambiar el archivo-llave, reforzar la protección, saber qué contraseñas son débiles y entrar a otra aplicación sin copiar.

1. US-034: Agregar, cambiar o quitar el archivo-llave
2. US-035: Reforzar la protección de la bóveda
3. US-036: Recibir un aviso si una contraseña es débil
4. US-037: Autocompletar en otra aplicación

## 4. Restricciones transversales

| Requisito | Qué exige a cada historia |
|-----------|---------------------------|
| RNF-01 | Todo dato nuevo de credenciales, grupos o historial se guarda y se envía solo dentro del contenido cifrado. |
| RNF-02 | Ningún archivo que escriba la historia contiene un secreto descifrado, tampoco los temporales. |
| RNF-07 | Todo guardado deja la copia en el tamaño exacto de su escalón. |
| RNF-08 | Ninguna historia se comunica con un servicio distinto de la nube personal. |
| RNF-10 | Un cambio solo se da por guardado cuando sobrevive a un cierre de golpe. |
| RNF-14 | Toda historia, salvo US-011, funciona en Windows 11. |
| RNF-15 | Toda historia, salvo US-011, funciona en Android 8 o superior. |
| RNF-16 | Toda historia, salvo US-010, US-015, US-016 y US-037, funciona en las dos últimas versiones principales de Chrome, Edge y Firefox. |
| RNF-17 | Lo que guarda una aplicación lo abren las otras dos con el mismo contenido, y se comprueba antes de terminar la historia. Un cambio en el formato agrega su caso compartido. |

## Dudas abiertas

Sin dudas abiertas
