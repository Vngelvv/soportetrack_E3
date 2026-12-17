# SoporteTrack — Gestión móvil y seguimiento de solicitudes

Aplicación Android (Kotlin + Jetpack Compose + Material 3, arquitectura MVVM) conectada a **3 microservicios propios en Spring Boot** y a **1 API externa pública**, para el caso *"Gestión móvil y seguimiento de solicitudes de clientes"* de **DSY1105 – Desarrollo de Aplicaciones Móviles** (Duoc UC).

> Todos los datos son **ficticios**. La app no lee conversaciones, no usa cuentas reales de WhatsApp ni credenciales productivas.

## 1. Integrantes

| Integrante | Rol en el equipo |
|---|---|
| Valentina Acuña | Datos, arquitectura, módulo coordinador/administrador, avisos, microservicios |
| Angela Vásquez | Formularios, módulo cliente y técnico, recursos nativos, WhatsApp |

Evidencia de trabajo colaborativo: historial de commits del repositorio (`git shortlog -sn`) y tablero de Trello: _(agregar enlace)_.

## 2. Funcionalidades

**Cuenta (ms-usuarios):** inicio de sesión, registro de usuarios, recuperación de contraseña en 2 pasos (código simulado) y modificación de perfil.

**4 perfiles con privilegios diferenciados** (clases con herencia y polimorfismo en `model/Roles.kt`):

| Perfil | Qué puede hacer |
|---|---|
| Cliente | Crea solicitudes (con foto de cámara o galería), comparte por WhatsApp, responde solicitudes de información, confirma la resolución o pide reapertura. Ve solo sus solicitudes. |
| Técnico | Ve solo las solicitudes asignadas, inicia el trabajo, registra avances, adjunta fotos y registra la solución. |
| Coordinador | Ve todas: toma en revisión, clasifica, prioriza, asigna técnicos, solicita información, comenta (visible o interno), cierra o cancela y consulta el resumen. |
| Administrador | Todo lo del coordinador (hereda de `RolCoordinador`) + **gestión de usuarios (CRUD)** y eliminación de solicitudes cerradas o canceladas. |

**Otras funciones:** código único `SOL-XXXX` asignado por el microservicio, código QR por solicitud (se puede escanear para abrirla), historial con fecha/usuario/perfil, avisos simulados, filtros (estado, prioridad, cliente, responsable, atrasadas), catálogo de servicios desde microservicio y próximos feriados de Chile desde una API pública.

**Recursos nativos:** cámara (foto de evidencia, con permiso `CAMERA` en tiempo de ejecución), galería (selector de fotos del sistema) y cámara como lector QR (ZXing).

**Animaciones:** transiciones entre pantallas (`NavHost` con slide + fade), errores por campo con `AnimatedVisibility`, botones con indicador de carga (`AnimatedContent`), color del estado con `animateColorAsState`, logo con `animateFloatAsState` (rebote), lista con `animateItem` / `animateContentSize`.

## 3. Arquitectura

```
soportetrack/
├── app/                                  App Android (MVVM)
│   └── src/main/java/cl/duoc/soportetrack/
│       ├── model/        UiState, validaciones, reglas de negocio, Roles (POO), DTO, Room (Entity, DAO, Database)
│       ├── remote/       RetrofitInstance, interfaces ApiService, llamarApi (manejo de excepciones)
│       ├── repository/   SolicitudRepository (Room + API), UsuarioRepository, CatalogoRepository, FeriadoRepository
│       ├── viewmodel/    Login, Registro, RecuperarClave, Perfil, Usuarios, NuevaSolicitud, Solicitudes, Feriados (StateFlow)
│       ├── view/         Pantallas Compose, componentes, recursos nativos, navegación y tema
│       └── MainActivity.kt
└── backend/                              Microservicios Spring Boot (Java 21)
    ├── ms-usuarios     :8081   model · repository · service · controller · exception · config
    ├── ms-solicitudes  :8082
    └── ms-catalogo     :8083
```

- **View** solo dibuja y envía eventos. **ViewModel** guarda el estado (`StateFlow`) y llama al repositorio. **Model** contiene las validaciones y reglas (sin Android), por eso se prueban con pruebas unitarias. **Repository** decide de dónde vienen los datos.
- **Almacenamiento externo (microservicios):** usuarios, solicitudes y catálogo. Es la información oficial, compartida entre todos los dispositivos.
- **Almacenamiento local (Room):** copia de las solicitudes para trabajar sin conexión, más el historial, las evidencias (fotos guardadas en `filesDir/evidencias`) y los avisos del teléfono.
- **Manejo de excepciones:** `remote/LlamadaApi.kt` usa `try-catch` específicos (`IOException` → sin conexión, `HttpException` → mensaje del servidor) y devuelve `Result`. Las excepciones propias (`SoporteTrackException`, `SinConexionException`, `ErrorServidorException`) se muestran en la interfaz.

## 4. Endpoints

### Propios (microservicios Spring Boot)

| Microservicio | Método | Ruta | Uso en la app |
|---|---|---|---|
| ms-usuarios (8081) | POST | `/api/usuarios/login` | Inicio de sesión |
| | GET | `/api/usuarios` · `/api/usuarios?perfil=Técnico` | Gestión de usuarios · técnicos para asignar |
| | GET | `/api/usuarios/{id}` | — |
| | POST | `/api/usuarios` | Registro / crear usuario (administrador) |
| | PUT | `/api/usuarios/{id}` | Modificar perfil / editar usuario |
| | DELETE | `/api/usuarios/{id}` | Eliminar usuario (administrador) |
| | POST | `/api/usuarios/recuperar` | Recuperación paso 1 (genera código) |
| | POST | `/api/usuarios/restablecer` | Recuperación paso 2 (nueva contraseña) |
| ms-solicitudes (8082) | GET | `/api/solicitudes` | Sincronizar lista |
| | GET | `/api/solicitudes/{id}` · `/api/solicitudes/codigo/{codigo}` | Consulta |
| | POST | `/api/solicitudes` | Nueva solicitud (asigna id y código) |
| | PUT | `/api/solicitudes/{id}` | Cambios de estado, prioridad, responsable, solución… |
| | DELETE | `/api/solicitudes/{id}` | Eliminar (solo cerradas o canceladas) |
| ms-catalogo (8083) | GET / POST / PUT / DELETE | `/api/servicios` · `/api/servicios/{id}` | Catálogo de servicios en "Nueva solicitud" |

Los errores responden JSON `{"mensaje": "..."}` con código 400, 401, 404 o 409.

### Externo

| API | Método | Ruta | Uso |
|---|---|---|---|
| [Nager.Date](https://date.nager.at) (pública, sin clave) | GET | `https://date.nager.at/api/v3/NextPublicHolidays/CL` | Próximos feriados de Chile: tarjeta en la pantalla de inicio y pantalla "Feriados" (días sin atención técnica) |

## 5. Cómo ejecutar

### 5.1 Microservicios (primero)

Requisitos: JDK 21. Cada microservicio es un proyecto Maven independiente.

1. Abrir `backend/ms-usuarios`, `backend/ms-solicitudes` y `backend/ms-catalogo` en IntelliJ IDEA (o VS Code con Spring Boot Extension Pack).
2. Ejecutar la clase `Ms…Application` de cada uno (o `mvn spring-boot:run` dentro de cada carpeta).
3. Probar en el navegador: `http://localhost:8081/api/usuarios`, `http://localhost:8082/api/solicitudes`, `http://localhost:8083/api/servicios`.

La base de datos es **H2 en archivo** (`./data/`), no requiere instalar nada y conserva los datos. Consola: `http://localhost:808X/h2-console` (JDBC URL `jdbc:h2:file:./data/<nombre>_db`, usuario `sa`). Para usar MySQL (Laragon/XAMPP) basta con cambiar el bloque comentado en `application.properties`. Al iniciar por primera vez se cargan usuarios, solicitudes y servicios de prueba.

### 5.2 App Android

1. Abrir la carpeta raíz (la que contiene `settings.gradle.kts`) en Android Studio; *Settings → Build Tools → Gradle* → **Gradle JVM 21**; sincronizar.
2. Ejecutar `app` en un emulador (API 24 o superior). El emulador llega al PC con la IP `10.0.2.2`.
3. **Celular físico:** cambiar `IP_SERVIDOR` en `remote/RetrofitInstance.kt` por la IP del PC (misma red Wi-Fi).

Cuentas de prueba (contraseña `demo123`): `cliente1@demo.test`, `cliente2@demo.test`, `tecnico1@demo.test`, `tecnico2@demo.test`, `coordinador@demo.test`, `admin@demo.test`.
Si los microservicios están apagados, el login usa estas mismas cuentas como respaldo local y la lista muestra la copia guardada en Room.

**Probar el lector QR en el emulador:** abrir el detalle de una solicitud en otro dispositivo o en pantalla del PC y apuntar la cámara, o en *Extended controls → Camera → Virtual scene* cargar una imagen del QR.

## 6. Pruebas unitarias

Kotest + JUnit 5 + MockK (se simulan DAO, API Retrofit y repositorios: no se usa red ni base de datos reales).

```
app/src/test/java/cl/duoc/soportetrack/
├── model/        ModelTest (reglas, roles/polimorfismo, QR, DTO), CuentaModelTest (validaciones de cuenta)
├── viewmodel/    LoginViewModelTest, NuevaSolicitudViewModelTest, SolicitudesViewModelTest, CuentaViewModelsTest
└── repository/   SolicitudRepositoryTest (Room + API, errores HTTP y sin conexión), UsuarioRepositoryTest
app/src/androidTest/java/cl/duoc/soportetrack/
└── FormulariosUiTest  Pruebas de interfaz con Compose (errores por campo en login y registro)
backend/ms-solicitudes/src/test/…  SolicitudServiceTest (JUnit 5 + Mockito)
```

- Todas las pruebas de lógica: `./gradlew test` (Windows: `gradlew test`), o clic derecho en la carpeta `test` → **Run 'Tests in…'**.
- Cobertura: clic derecho en `test` → **Run 'Tests in…' with Coverage** (paquetes `model`, `viewmodel` y `repository`).
- Pruebas de interfaz (con emulador encendido): clic derecho en `androidTest` → **Run**.

## 7. APK firmado

- Llave: `soportetrack.jks` (raíz del proyecto, alias `soportetrack`).
- Configuración: bloque `signingConfigs` en `app/build.gradle.kts` (el `buildType release` usa esa firma).
- Generar: *Build → Generate Signed App Bundle / APK → APK* → elegir `soportetrack.jks` → variante `release`.
- Resultado: `app/release/app-release.apk`.
