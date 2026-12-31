# WhiteLightPass: resumen de la idea

Punto de partida para documentar el proyecto de cero. El detalle está en los
originales de esta carpeta: son consulta, no texto para copiar.

## Problema y usuario
Las contraseñas terminan repetidas, dispersas o en manos de un tercero. El autor
usa KeePass2 y quiere reemplazarlo por un gestor propio que se sincronice solo
entre sus dispositivos. Es de uso personal: un usuario, una bóveda, varios dispositivos.

## Qué hace
- Crea y abre una bóveda cifrada con una frase maestra y, opcionalmente, un archivo-llave.
- Guarda credenciales en grupos: título, usuario, contraseña, URL y notas. Permite buscarlas.
- Genera contraseñas y avisa si una es débil.
- Copia al portapapeles y lo limpia solo. Más adelante, autocompleta desde el sistema operativo.
- Funciona sin conexión y sincroniza por el Google Drive del usuario.
- Une los cambios hechos en varios dispositivos sin perder datos.
- Se bloquea a mano o por inactividad.
- Permite cambiar la frase maestra y reforzar la protección con el tiempo.

## Qué no es
- Ni empresarial ni compartido. Sin servidores propios.
- Sin códigos 2FA, inicio de sesión único ni archivos adjuntos.
- Sin compatibilidad garantizada con KeePass (KDBX).
- Sin sincronización directa entre dispositivos ni por USB.
- Sin extensiones de navegador ni iOS por ahora.

## Reglas que no se negocian
1. No se confía en la nube ni en la red: solo ven un archivo cifrado.
2. Los secretos descifrados nunca se escriben en disco.
3. El tamaño del archivo no revela cuánto contiene.
4. Ningún conflicto se resuelve descartando cambios en silencio.
5. Si algo del archivo fue alterado, no se abre.
6. Las contraseñas generadas usan el azar seguro del sistema operativo.
7. Sin la frase maestra o el archivo-llave, si se usa, no hay recuperación.

## Cómo se sabe que funciona
- El 100 % de las credenciales activas del autor está aquí y KeePass2 ya no se abre.
- Al menos el 99,9 % de las sincronizaciones concurrentes se resuelve sin intervención.
- Se usa cada semana en el PC personal, el PC de trabajo y Android.
- Cero acciones manuales por semana para sincronizar.

## Entregas, sin fechas
1. Escritorio (Windows), con el ciclo completo y sincronización.
2. Android, más autocompletado y tráfico de cobertura.
3. Web, para emergencias o equipos ajenos, y auditoría de seguridad.

## Decisiones técnicas ya tomadas
Son para los documentos técnicos, no para la definición del sistema.
- Escritorio: .NET y WinUI 3. Móvil: Kotlin, Android 8 o superior. Web: Angular y TypeScript.
- Cifrado: Argon2id, XChaCha20-Poly1305, HKDF-SHA256 y HMAC-SHA256.
- Mismo formato de archivo en las tres plataformas, con versión y espacio para evolucionar.
- Unión de cambios con un registro de eventos (CRDT).
- Interfaz en español; código en inglés.

## Preguntas abiertas
El usuario las resuelve en el documento que corresponda. No asumir la respuesta.
1. El tráfico de cobertura debe ser constante, pero se detiene al bloquear la bóveda,
   y el bloqueo llega a los pocos minutos. ¿Cuándo debe funcionar?
2. La meta es migrar el 100 % de las credenciales, pero no hay importación desde
   KeePass2. ¿Se migran a mano o hace falta una utilidad?
3. La web no puede impedir que la memoria pase a disco, y eso choca con la regla 2.
   ¿Se acepta como excepción documentada?
4. La web quedó sin bloqueo por inactividad, aunque se usaría en equipos ajenos.
   ¿Se mantiene así?

## Qué consultar
| Al trabajar en | Original |
|---|---|
| Definición del sistema | `domain/definition/product_vision_document.md` y `system_definition_document.md` |
| Requisitos | `domain/definition/requirements_document.md` |
| Dominio, estados, arquitectura e interfaces | `system_definition_document.md` y `requirements_document.md` |
| Pantallas | `architecture/ui/navigation_map.md` |
| Historias | `domain/stories/`, solo para comparar al final |

Los demás archivos de `architecture/` son plantillas sin llenar: ignorarlos.
