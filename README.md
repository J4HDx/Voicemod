# VoiceMod Call AI - Proyecto Android

Esta es una aplicación de Android que permite a los usuarios grabar su voz, aplicar diferentes efectos de modulación y reproducir el resultado. El proyecto está desarrollado en Kotlin y utiliza la librería `TarsosDSP` para el procesamiento de audio.

## Características

-   **Grabación de Audio**: Graba la voz del usuario usando el micrófono del dispositivo.
-   **Selección de Efectos**: Incluye varios efectos de voz predefinidos (Anuel AA, Femenina, Robótica, etc.).
-   **Procesamiento Asíncrono**: El procesamiento de audio se realiza en segundo plano para no bloquear la interfaz.
-   **Barra de Progreso**: Muestra el progreso del procesamiento de audio.
-   **Reproducción**: Permite escuchar el audio con el efecto aplicado.

## Cómo Compilar y Ejecutar en Android Studio

Sigue estos pasos para poner en marcha el proyecto:

1.  **Clonar/Descargar el Proyecto**:
    *   Asegúrate de tener todos los archivos de este proyecto en tu máquina local.

2.  **Abrir en Android Studio**:
    *   Abre Android Studio (se recomienda la versión 8.0 "Giraffe" o superior).
    *   Selecciona `File > Open...` y navega hasta la carpeta raíz del proyecto.
    *   Android Studio detectará automáticamente que es un proyecto Gradle y comenzará a sincronizarlo.

3.  **Sincronización de Gradle**:
    *   Espera a que Gradle descargue todas las dependencias necesarias (como `TarsosDSP`, `androidx.core`, etc.). Este proceso puede tardar unos minutos, dependiendo de tu conexión a internet.
    *   Si encuentras algún problema, prueba con `File > Sync Project with Gradle Files`.

4.  **Ejecutar la Aplicación**:
    *   Conecta un dispositivo Android físico a través de USB (con la depuración USB habilitada) o inicia un Emulador de Android (AVD).
    *   Selecciona tu dispositivo en el menú desplegable de la barra de herramientas.
    *   Haz clic en el botón de **Run 'app'** (el icono de play verde ▶️).

5.  **Permisos**:
    *   La primera vez que inicies la aplicación, te pedirá permisos para acceder al **micrófono** y al **almacenamiento**. Debes aceptarlos para que la app funcione correctamente.

¡Y listo! Ahora puedes empezar a grabar tu voz, seleccionar un efecto y escuchar el resultado.

## Estructura del Proyecto

-   `app/src/main/java/com/voicemod/callai/`: Contiene todo el código fuente de Kotlin.
    -   `MainActivity.kt`: La pantalla principal que controla la UI y la lógica de grabación/reproducción.
    -   `SplashActivity.kt`: La pantalla de bienvenida.
    -   `AudioProcessor.kt`: Clase encargada de aplicar los efectos de audio con TarsosDSP.
    -   `VoiceModel.kt`: Modelo de datos para definir cada efecto de voz.
-   `app/src/main/res/`: Contiene todos los recursos.
    -   `layout/`: Archivos XML de la interfaz de usuario.
    -   `drawable/`: Iconos y fondos personalizados.
    -   `values/`: Colores, cadenas de texto, estilos y temas.
-   `app/build.gradle`: Archivo de configuración de Gradle donde se declaran las dependencias.
-   `app/src/main/AndroidManifest.xml`: Manifiesto de la aplicación donde se declaran permisos y componentes.
