# KeySwap — Android, sin root

KeySwap es una app Android nativa para detectar botones físicos de un mando Bluetooth y crear intercambios bidireccionales (A ⇄ B). El proyecto incluye GitHub Actions para compilar un APK.

## Importante: cómo funciona sin root

Android no permite que una app corriente inyecte eventos de mando en otros juegos. KeySwap utiliza:
- **Accesibilidad** con `canRequestFilterKeyEvents` para interceptar eventos de teclas.
- **Shizuku** iniciado mediante depuración inalámbrica (ADB) para ejecutar la simulación como shell, sin root.

Esto evita root, pero **no garantiza compatibilidad universal**: ciertos juegos descartan eventos inyectados, y algunos mandos/juegos usan rutas de entrada que Android no expone al servicio de accesibilidad. Debe probarse con el mando y el juego concretos.

## Requisitos en el teléfono
1. Android 8 o posterior.
2. Mando Bluetooth conectado.
3. Instalar Shizuku desde su documentación oficial: https://shizuku.rikka.app/
4. Activar Opciones de desarrollador → Depuración inalámbrica.
5. Iniciar Shizuku mediante el emparejamiento de depuración inalámbrica.
6. Instalar KeySwap, abrirlo y conceder el permiso de Shizuku.
7. En Ajustes → Accesibilidad, activar **KeySwap - reasignación de mando**.

No se solicita ni necesita root. Shizuku puede requerir volver a iniciarse después de reiniciar el teléfono.

## Uso
1. En KeySwap, pulsa **Detectar acción del control conectado por Bluetooth**.
2. Pulsa el botón físico que quieres reasignar.
3. Pulsa el botón físico de destino.
4. La app guarda un intercambio: el primero produce el segundo y el segundo produce el primero.

Ejemplo: botón X ⇄ botón B.

## Compilar APK con GitHub Actions
1. Crea un repositorio en GitHub.
2. Sube todos los archivos de este proyecto a la raíz del repositorio (incluida la carpeta `.github`).
3. Abre **Actions → Build KeySwap APK → Run workflow**.
4. Al terminar, abre la ejecución y descarga el artefacto **KeySwap-APK**.
5. Extrae el ZIP del artefacto y encontrarás `app-debug.apk`.

También se compila automáticamente al hacer push a `main`.

## Alcance actual
- Detección de eventos de botones compatibles con `AccessibilityService`.
- Guardado local de asignaciones.
- Intercambio bidireccional.
- Inyección de evento de destino a través de Shizuku.

La app implementa detección mediante AccessibilityService y ejecución de la simulación a través de un Shizuku UserService con identidad shell (UID 2000 cuando Shizuku se inicia por ADB). La compatibilidad real de filtrado/inyección debe validarse en el Edge 50 Ultra con el mando y juego concretos. Algunos juegos pueden ignorar los eventos simulados por `input keyevent`, que son eventos de tecla y no garantizan conservar el origen HID de un mando.
