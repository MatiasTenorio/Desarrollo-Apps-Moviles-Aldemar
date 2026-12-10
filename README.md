# AquaSample - ALDEMAR SpA

App Android para registrar, contar y revisar muestras de choritos en centros de cultivo. Funciona sin conexión y se sincroniza con un backend propio.

Proyecto del ramo DSY1105 - Desarrollo de Aplicaciones Móviles (DuocUC), Equipo 12. Los datos y fotos son ficticios.

## Integrantes

* Matias Tenorio Vivar
* Gabriel Altamirano Ojeda

Tablero de tareas (Trello):[Trello Aldemar](https://trello.com/invite/b/6b18a4d59ed46f19f5e513a5/ATTI91b0c1235f3c9f02efe43d5584bfce3b7BA6F214/aldemar)

## Estructura

```
AquaSample/       App Android (Kotlin, Jetpack Compose, Material 3, MVVM)
aquasample-api/   Backend (Spring Boot 4, Java 21, MySQL, Flyway, Swagger)
docs/             Evidencias de clase y guía de defensa
```

## Roles

| Rol | Rol en la aplicacion |
|---|---|
| Operador | Registra muestras (foto, conteo, observaciones) y las envía. Las corrige mientras no estén validadas. |
| Supervisor | Revisa las muestras de todos los operadores: las observa con un comentario, las corrige y las valida. |
| Analista | Consulta las muestras validadas de todos los operadores, las filtra por centro, tren, línea y operador, y exporta reportes PDF. No toma ni modifica muestras. |
| Administrador | Da de alta usuarios (en Insforge y en el backend), les asigna nombre y rol, los da de baja y puede eliminar muestras. Consulta el historial completo y exporta reportes. |

El rol se guarda en MySQL. Una cuenta nueva (creada por la propia persona desde "Crear cuenta" o en su primer login) entra como Operador. El primer Administrador se define con `ADMIN_CORREO` en el `.env` del backend; los demás roles se asignan desde la pantalla Usuarios.

## Funcionalidades

- **Cuenta:** iniciar sesión, crear cuenta (rol Operador) y recuperar la contraseña con un código de 6 dígitos enviado al correo.
- **Nueva muestra:** asistente de 3 pasos. Primero centro (con su concesión), tren, línea, longitud del tramo en cm, fecha del muestreo y foto (cámara o galería); luego el conteo tocando cada chorito sobre la foto, con tamaño opcional y **total corregido** a mano si hace falta; al final, observaciones y guardado. Cada error aparece bajo su campo.
- **Historial:** búsqueda, filtros y resumen. Exporta a PDF lo que se está viendo.
- **Detalle:** foto con zoom, concesión, choritos medidos, revisión del Supervisor (Observado exige comentario), edición y eliminación, según el rol.
- **Dashboard:** indicadores y gráficos de choritos por día, muestras por estado y promedio por línea.
- **Condiciones del mar:** oleaje y temperatura del mar cerca del centro elegido (Open-Meteo Marine). Se muestra como **estimación referencial** con el punto aproximado y la hora del dato: no es una medición del centro.
- **Reporte PDF:** muestras validadas con fecha, centro, tren, línea, total, tamaño promedio, revisión y observaciones.
- **Offline:** todo se guarda en el teléfono (Room). Sin red aparece un aviso con las muestras pendientes; WorkManager sube y baja muestras y fotos cuando vuelve la conexión.

## APIs

### Backend propio (`aquasample-api`, puerto 8080)

Swagger: `http://localhost:8080/swagger-ui.html`

Todas las rutas `/api/**`, salvo login, registro y recuperación de contraseña, exigen `Authorization: Bearer token`. Sin token responden 401; si el rol no puede hacer esa acción, 403. En Swagger: ejecutar `POST /api/auth/login`, copiar el `token` y pegarlo en **Authorize**.

Permisos: leer (GET) cualquier rol; crear, editar y subir fotos de muestras, Operador y Supervisor; cambiar el estado de revisión, Supervisor; eliminar muestras y gestionar usuarios, Administrador.

| Método | Ruta | Uso |
|---|---|---|
| GET | `/api/muestras` | Listar (filtros opcionales: centro, tren, línea, período) |
| GET | `/api/muestras/{id}` | Una muestra |
| POST | `/api/muestras` | Crear o actualizar por `uuid` (201 o 200). Lo usa la sincronización |
| PUT | `/api/muestras/{id}` | Actualizar por id |
| PATCH | `/api/muestras/{id}/estado` | Cambiar estado de revisión |
| DELETE | `/api/muestras/{id}` | Eliminar muestra, choritos y foto |
| PUT | `/api/muestras/{uuid}/foto` | Subir la foto (multipart, campo `foto`, máximo 10 MB) |
| GET | `/api/muestras/{uuid}/foto` | Descargar la foto |
| POST | `/api/auth/login` | Verifica correo y contraseña con Insforge; devuelve token, nombre y rol |
| POST | `/api/auth/logout` | Invalida el token |
| POST | `/api/auth/registro` | Crear cuenta (Insforge + MySQL, rol Operador). 201, 409 si ya existe |
| POST | `/api/auth/recuperar` | Envía el código de 6 dígitos al correo (misma respuesta exista o no la cuenta) |
| POST | `/api/auth/restablecer` | Cambia la contraseña con el código. 400 si el código no es válido |
| POST | `/api/usuarios` | Registrar el propio acceso (lo hace el login) |
| GET | `/api/usuarios` | Listar usuarios (antes se sincroniza con Insforge) |
| POST | `/api/usuarios/validar-correo` | Revisar que el dominio del correo exista y reciba correos |
| POST | `/api/usuarios/alta` | Alta desde la pantalla del Administrador |
| PATCH | `/api/usuarios/{id}` | Cambiar nombre y rol |
| PATCH | `/api/usuarios/{id}/rol` | Cambiar solo el rol |
| DELETE | `/api/usuarios/{id}` | Dar de baja (Insforge y MySQL) |

### Externas

- **Insforge:** guarda las cuentas y contraseñas. El backend verifica el login contra Insforge y entrega su propio token (30 días; en MySQL solo queda su hash). La app usa la anon key para crear cuentas desde la pantalla del Administrador. El backend usa la API key de administrador, solo desde su `.env`, para listar y eliminar cuentas.
- **Open-Meteo Marine:** `GET https://marine-api.open-meteo.com/v1/marine`, sin API key. Si falla la red o el servidor, la app muestra un mensaje y permite reintentar.

## Entidades

### Backend (MySQL)

| Tabla | Campos principales |
|---|---|
| `muestra` | id, uuid (único), centro, tren, linea, longitud_tramo_cm, fecha_hora, operador (correo), observaciones, estado, comentario_revision, foto_nombre, cantidad_manual (total corregido, opcional) |
| `chorito` | id, muestra_id, numero, pos_x, pos_y, tamano_cm |
| `foto_muestra` | uuid (de la muestra), contenido (imagen), tipo_contenido, tamano_bytes |
| `usuario` | id, correo (único), nombre, rol, ultimo_acceso |
| `sesion` | token_hash (SHA-256 del token), usuario_id, creado_en, expira_en |

`chorito` y `foto_muestra` se borran junto con su muestra. Las migraciones están en `aquasample-api/src/main/resources/db/migration` (V1 a V8).

### App (Room y modelos)

- **Muestra:** los mismos datos que en el backend (el total es `cantidadManual` si se corrigió; si no, la cantidad de marcas), más `fotoPath` (ruta local de la foto), `estadoSync` (Pendiente, Sincronizado o Error) y `remoteId` (id en el backend).
- **Chorito:** número, posición relativa en la foto (0 a 1) y tamaño en cm (opcional).
- **Usuario:** nombre, correo y rol de la sesión actual.

Cada muestra tiene un `uuid` generado en el teléfono. El backend crea o actualiza por `uuid`, así un reenvío nunca duplica. Las muestras guardan el correo del operador, no su nombre: el nombre se busca al mostrarlas, porque puede cambiar.

## Configuración

**Backend:** archivo `aquasample-api/.env` (no se sube a git). Se crea copiando `aquasample-api/.env.example`:

```
DB_USER=root
DB_PASSWORD
ADMIN_CORREO=mtvj2701@gmail.com
INSFORGE_URL=https://3wqj3ahj.us-east.insforge.app
INSFORGE_API_KEY=*************
INSFORGE_ANON_KEY=*************
```

**App:** archivo `AquaSample/local.properties` (no se sube a git):

```
insforge.baseUrl=https://3wqj3ahj.us-east.insforge.app
insforge.anonKey= *************
api.baseUrl=http://localhost:8080/
```

`api.baseUrl` queda grabado en la APK al compilar:
- Emulador: `http://10.0.2.2:8080/` (el valor por defecto).
- Teléfono por USB: `http://localhost:8080/`, y ejecutar `adb reverse tcp:8080 tcp:8080`.
- Teléfono por Wi-Fi: la IP del PC, en la misma red y con el puerto 8080 abierto en el firewall.

## Ejecutar

1. Encender MySQL (Laragon). Alternativa con Docker: en `aquasample-api`, ejecutar `docker compose up -d` (usa `compose.yaml` y `DB_ROOT_PASSWORD` del `.env`).
2. Backend: en `aquasample-api`, ejecutar `.\mvnw.cmd spring-boot:run`. Flyway crea la base `aquasample` y sus tablas.
3. App: abrir `AquaSample` en Android Studio y ejecutar.

## Flujo principal

1. El Operador inicia sesión (o crea su cuenta) y revisa las condiciones del mar.
2. Registra una muestra: línea y foto → conteo sobre la foto → observaciones → guardar. Queda en el teléfono como Pendiente y se sincroniza sola.
3. El Supervisor la revisa: la valida o la marca Observada con un comentario. El Operador corrige y vuelve a enviar.
4. El Analista filtra las validadas y exporta el reporte PDF.
5. El Administrador gestiona usuarios y roles.

## Pruebas

| Qué | Comando | Reporte |
|---|---|---|
| App, unitarias (JUnit + MockK) | `.\gradlew.bat testDebugUnitTest` | `app/build/reports/tests/` |
| App, cobertura (Kover, mínimo 90%) | `.\gradlew.bat koverHtmlReportDebug koverVerifyDebug` | `app/build/reports/kover/htmlDebug/index.html` |
| App, interfaz (Compose UI Test, con teléfono o emulador) | `.\gradlew.bat connectedDebugAndroidTest` | `app/build/reports/androidTests/` |
| Backend (JUnit + Mockito + MockMvc, JaCoCo mínimo 90%) | `.\mvnw.cmd verify` | `target/site/jacoco/index.html` |

Cobertura obtenida: app _(completar)_ %, backend _(completar)_ %.
## Seguridad

- **Credenciales:** `.env`, `local.properties`, `keystore.properties` y los `.jks` están en `.gitignore`.
- **Insforge:** la app solo lleva la anon key; la API key de administrador queda únicamente en el backend. Las contraseñas viven en Insforge, nunca en MySQL.
- **API:** cada petición exige un token de sesión y el backend revisa el rol, además de la app. La sesión queda guardada en el teléfono para trabajar sin red; cerrar sesión invalida el token.
