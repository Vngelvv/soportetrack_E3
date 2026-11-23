# 1. SoporteTrack — Gestión móvil y seguimiento de solicitudes

Aplicación Android (Kotlin + Jetpack Compose + Material 3) para el caso *"Gestión móvil y seguimiento de solicitudes de clientes"* de **DSY1105 – Desarrollo de Aplicaciones Móviles** (Duoc UC, sede Puente Alto).

> Todos los datos son **ficticios**. La app no lee conversaciones, no usa cuentas reales de WhatsApp ni credenciales productivas.

## 2. Integrantes

| Integrante | Rol en el equipo |
|---|---|
| Valentina Acuña | Datos, arquitectura, módulo administrador, avisos |
| Angela Vásquez | Formularios, módulo cliente y técnico, WhatsApp |

## 3. Funcionalidades

- Inicio de sesión con cuentas ficticias y control de acceso por perfil (Cliente, Administrador, Técnico).
- **Cliente:** crea solicitudes (título, descripción, categoría, servicio, sitio web, evidencia ficticia), guarda borrador, obtiene código único `SOL-XXXX`, comparte un mensaje estructurado por WhatsApp, consulta estado, última actualización e historial, responde solicitudes de información, confirma la resolución o pide reapertura.
- **Administrador:** ve todas las solicitudes, toma en revisión, clasifica, define prioridad, asigna o reasigna técnicos, solicita información, comenta (visible o interno), cierra o cancela, filtra por estado, prioridad, cliente, responsable y atrasadas, y consulta el resumen general.
- **Técnico:** ve solo sus solicitudes asignadas, inicia el trabajo, registra avances, adjunta evidencia, solicita información y registra la solución.
- Historial con fecha, usuario y perfil de cada cambio; avisos simulados por usuario; persistencia local con Room.

### Arquitectura MVVM

```
app/src/main/java/cl/duoc/soportetrack/
├── model/        data class de estado, catálogos, Room (Entity, DAO, Database) y TODAS las validaciones y reglas
├── repository/   SolicitudRepository: único acceso a los datos (DAO de Room)
├── viewmodel/    LoginViewModel, NuevaSolicitudViewModel, SolicitudesViewModel (StateFlow + eventos)
├── view/         Pantallas Compose, navegación (NavHost) y tema
└── MainActivity.kt
```

Los ViewModel reciben el `SolicitudRepository` por constructor, así en las pruebas se reemplaza por un mock de MockK.

## 4. Endpoints utilizados

No aplica en esta versión: la app funciona con persistencia local (Room).

## 5. Pasos para ejecutar

1. Abrir la carpeta `soportetrack-master` (la que contiene `settings.gradle.kts`) en Android Studio.
2. En *Settings → Build Tools → Gradle* dejar **Gradle JVM 21** y sincronizar Gradle.
3. Ejecutar la configuración `app` en un emulador o dispositivo con Android 7.0 (API 24) o superior.

Cuentas de prueba (contraseña `demo123`): `cliente1@demo.test`, `cliente2@demo.test`, `admin@demo.test`, `tecnico1@demo.test`, `tecnico2@demo.test`.

### Pruebas unitarias

Kotest + JUnit 5 + MockK, en `app/src/test/java/cl/duoc/soportetrack/`:

| Archivo | Qué prueba |
|---|---|
| `LoginViewModelTest` | Validación del login, autenticación correcta e incorrecta, cierre de sesión |
| `NuevaSolicitudViewModelTest` | Validación del formulario, evidencias, borrador, envío al repositorio y mensaje WhatsApp |
| `SolicitudesViewModelTest` | Visibilidad por perfil, filtros, resumen, avisos, historial interno y acciones permitidas o rechazadas |
| `SolicitudRepositoryTest` | Registro de solicitudes, guardado de cambios, datos de prueba y consultas al DAO |
| `ModelTest` | Reglas de negocio, transiciones de estado y flujo completo hasta el cierre |

Ejecutar todas: `./gradlew test` (Windows: `gradlew test`).
Cobertura: clic derecho en la carpeta `test` → **Run 'Tests in…' with Coverage**.

## 6. APK firmado y llave (.jks)

![APK firmado y llave](docs/apk-firmado.png)

- APK: `app/release/app-release.apk`
- Llave: `soportetrack.jks` (alias `soportetrack`)