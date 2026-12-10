# abstergo-android

Cliente Android del **Sistema Municipal de Atención Ciudadana**. Consume la API
de [`abstergo`](https://github.com/lacteada/abstergo), que corre en Django.

## Qué hace

- Iniciar sesión con el correo y el token JWT.
- Registrarse y recuperar la contraseña por código de correo.
- Ver el **estado de la barrera** y los últimos accesos, con apertura y cierre remoto.
- Gestionar los **residentes** del departamento: alta por correo, activar/desactivar, promover a administrador y eliminar (solo el administrador del departamento).
- Gestionar los **sensores RFID** del departamento: alta por UID/MAC (o lectura directa con **Leer tarjeta**), tipo (tarjeta o llavero), dueño y estado (activo, inactivo, perdido, bloqueado).
- Consultar el **historial de accesos** del departamento, con refresco automático.
- **Abrir y cerrar la barrera** de forma remota y ver su estado actual.
- Mostrar los datos del desarrollador.

## Control de acceso IoT

El menú principal quedó dedicado al control de acceso del condominio. Consume
los endpoints `/api/v1/iot/` de `abstergo`:

- `departments/`, `residents/`, `sensors/` y `access-events/`.
- `barrier/{department}/` para el estado y las acciones `open`/`close`.
- `/auth/me/` informa `resident_department` e `is_department_admin`.

El departamento activo vive en `dominio/IotSesion.kt` y lo resuelve el menú.
Los operadores solo consultan; el administrador del departamento crea, edita y
cambia estados de sensores.

## Hardware IoT (barrera física)

El control de acceso también opera con hardware real: NodeMCU ESP8266 (WiFi +
lector RC522) + Arduino UNO (servo, LCD y LEDs). La app **no cambia**: sigue
usando los endpoints `/iot/barrier/` y `/iot/access-events/`, y el NodeMCU
consume `/api/v1/iot/device/barrier/` y `/api/v1/iot/device/scan/`.

- Firmware, cableado y puesta en marcha: `~/Arduino/abstergo_iot/README.md`.
- El departamento y los UID de las tarjetas se administran desde la app.
- El botón **Leer tarjeta** del alta de sensor sondea `last-scan/` y rellena el UID leído por el NodeMCU, sin teclear.

## Cómo se compila

```bash
./gradlew :app:assembleDebug
```

Requiere el SDK de Android y `local.properties` con `sdk.dir`.

## Cómo habla con el backend

- El contrato está en inglés y la interfaz en español; el glosario completo está
  en `documento_tecnico.md` §18.3 del repo del backend.
- La URL base sale de `buildConfigField` en `app/build.gradle.kts`.
- En desarrollo el servidor usa un certificado autofirmado: la app lo confía
  **solo en la variante debug**, y nunca en release.

## Kanban y cierre de compromisos (pendiente de implementar)

El backend ya expone el flujo de compromisos con evidencia; la app lo consumirá
cuando se implemente el menú de funcionario:

- `POST /api/v1/tasks/{id}/close/` con `file` (multipart) o `link`: adjunta la
  evidencia y deja el compromiso en `por_verify`. Es el paso obligatorio para
  completar una tarea.
- `POST /api/v1/tasks/{id}/review/` con `decision` (`aprobada`, `correccion`,
  `rechazada`) y `observation`: solo el verificador; aprobar pasa el compromiso a
  `realizada` y rechazar lo devuelve a `en_proceso`.
- `GET /api/v1/tasks/` lista los compromisos acotados a la delegación.
- `evidence` acepta `task` (compromiso) además de `record`.
- La captura con cámara y los adjuntos exigen `FileProvider` y el permiso
  `CAMERA` en el manifiesto cuando se implemente esta pantalla.

## Estructura

- `data/`: contrato con la API (`Dtos`, `ApiService`, `Sesion`, `Api`); `IotRepositorio` y `Resultado` son la única puerta para los datos IoT.
- `ui/`: piezas compartidas por las pantallas (`EstadoUi`, `AutoRefresco`).
- `dominio/`: reglas y catálogos (`Iot`, `IotSesion`, `Patrones`, `Clave`, `Texto`).
- Las pantallas heredan de `ActividadBase`. El hub es `Inicio` (barrera + últimos accesos); le siguen `Sensores`, `SensorForm`, `Residentes`, `Historial` y `Cuenta`.
