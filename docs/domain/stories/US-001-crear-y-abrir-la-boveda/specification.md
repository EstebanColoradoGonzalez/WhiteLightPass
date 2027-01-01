# Notas técnicas: US-001

> Indicaciones que el plan de esta historia debe tener en cuenta. Vienen de las notas que dejaron los documentos de arquitectura y de lo que pidió el usuario al detallarla.

- **Primero, las versiones:** comprobar que las tres aplicaciones compilan con las versiones del blueprint (sección 3) antes de construir funciones. Los proyectos actuales usan versiones anteriores.
- **Configuración y comandos:** crear en las tres aplicaciones los archivos de configuración y dejar funcionando los comandos de los estándares (sección 1).
  - En Android, comprobar que ktlint-gradle 15.0.1 funciona con Kotlin 2.5.0.
  - En Windows, `App` se configura sin empaquetar (`WindowsPackageType` en `None`): así se probó `dotnet run`.
- **Formato de la copia:** escribir el orden exacto de los bytes en `shared-test-cases/vault-file/FORMAT.md`, junto a sus casos: tamaño y orden de cada dato de la marca, la cabecera, el contenido, el relleno y la suma.
  - Incluye desde ya todos los datos de EST-41, también los del archivo-llave y los archivos previos, aunque en esta historia vayan vacíos.
  - Crear el caso compartido de EST-41, que comprueba los nombres y valores.
- **GitHub Actions:** ejecutar con cada envío el lint, las pruebas y el build de las tres aplicaciones, con los comandos de los estándares (1.2). No publica nada: la publicación y los encabezados de la web van en historias aparte.
