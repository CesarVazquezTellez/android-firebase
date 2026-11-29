# Android Firebase

App de Android hecha con Kotlin y Jetpack Compose para practicar los servicios de Firebase. Está basada en la serie de videos del curso y en el repositorio del profesor, pero actualizada a versiones recientes de las librerías, porque el proyecto original usa versiones de hace unos 3 años y ya no compila tal cual.

Las primeras partes (Analytics, autenticación anónima y con correo) vienen del repo del profesor. A partir de ahí agregué el resto de los servicios en la rama `completo`, un commit por servicio.

## Servicios que usa

| Servicio | Para qué se usa en la app |
|---|---|
| Analytics | Registra las pantallas que se visitan y los botones que se presionan |
| Authentication | Inicio de sesión anónimo, con correo y contraseña, y con Google. También registro y recuperación de contraseña |
| Realtime Database | Pantalla de contactos: agregar, ver y eliminar |
| Cloud Firestore | Pantalla de notas: agregar, ver y eliminar |
| Cloud Storage | Pantalla de fotos: tomar una foto con la cámara y subirla |
| Crashlytics | Reporte de errores. En el login hay una opción para forzar un error de prueba |
| Remote Config | Mensaje de bienvenida y visibilidad de un botón, configurables desde la consola |
| Cloud Messaging | Recibir notificaciones enviadas desde Firebase |

Storage está programado pero no lo activé en mi proyecto de Firebase, porque en proyectos nuevos pide cambiar al plan Blaze (de pago). Por eso la pantalla de fotos marca error al subir la imagen. Todo lo demás funciona.

## Cambios respecto al proyecto original

- Firebase BoM 35.1.0 (el original usaba 32.2.0). Ya no se usan los módulos `-ktx`, porque Firebase los quitó y ahora las extensiones de Kotlin vienen en los módulos normales.
- El inicio de sesión con Google usa Credential Manager. El video usa `GoogleSignIn`, que Google ya marcó como obsoleto.
- Android Gradle Plugin 9.5, Kotlin 2.4, Compose BoM 2026.02.
- `compileSdk` y `targetSdk` 37, `minSdk` 24 (el original usaba SDK 33).

## Estructura

```
app/src/main/java/com/franlop/android_firebase/
  model/          Contact y Note
  ui/navigation/  Rutas de la app
  ui/screens/     Login, registro, inicio, contactos, notas y fotos
  utils/          Un manager por servicio (Auth, Analytics, Realtime, Firestore, Storage)
  MyFirebaseService.kt   Servicio de Cloud Messaging
```

El paquete del código se quedó como `com.franlop.android_firebase` para no romper la historia del repo del profesor, pero el `applicationId` es `com.cesarvazquez.android_firebase`, que es el que está registrado en mi proyecto de Firebase.

## Cómo correrlo

1. Clonar el repo y abrirlo en Android Studio (versión reciente, que soporte AGP 9.5).
2. Crear un proyecto en la consola de Firebase y registrar una app Android con el paquete `com.cesarvazquez.android_firebase`.
3. Descargar el `google-services.json` y ponerlo en la carpeta `app/`. No está en el repo porque está en el `.gitignore`.
4. Para el inicio de sesión con Google hay que agregar la huella SHA-1 de la computadora en la configuración de la app en Firebase. Se obtiene con:
   ```
   ./gradlew signingReport
   ```
   Después de agregarla hay que volver a descargar el `google-services.json`.
5. En la consola de Firebase:
   - Authentication: habilitar Anónimo, Correo/contraseña y Google.
   - Crear la Realtime Database y la base de Firestore.
   - Remote Config (opcional): crear `welcome_message` (cadena) e `is_button_visible` (booleano). Si no se crean, la app usa los valores que trae por defecto.
6. Correr la app en un emulador o teléfono.

### Reglas de las bases de datos

Las dos bases solo permiten leer y escribir a usuarios que hayan iniciado sesión.

Realtime Database:

```json
{
  "rules": {
    "contacts": {
      ".read": "auth != null",
      ".write": "auth != null"
    }
  }
}
```

Firestore:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /notes/{noteId} {
      allow read, write: if request.auth != null;
    }
  }
}
```

## Créditos

- Curso original de Firebase para Android de DevExpert: https://github.com/devexpert-io/android-firebase-serie
- Repositorio del profesor: https://github.com/franlop24/firebase_android
