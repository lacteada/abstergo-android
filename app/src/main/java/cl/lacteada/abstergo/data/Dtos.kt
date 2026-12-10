package cl.lacteada.abstergo.data

import com.google.gson.annotations.SerializedName

/*
 * Los nombres y los campos siguen el contrato de la API, que está en inglés
 * (ver `documento_tecnico.md` §18.3). Una sola clase sirve para leer y para
 * escribir: el `id` y los campos de solo lectura van en nulo al crear, y Gson
 * no serializa los nulos.
 */

// ------------------------------------------------------------- Autenticación
data class LoginRequest(
    val email: String,
    val password: String,
    val otp: String? = null,
)

data class RefreshRequest(val refresh: String)

data class TokenResponse(val access: String, val refresh: String? = null)

data class Message(val detail: String)

data class RecoverRequest(val email: String)

data class VerifyRequest(val email: String, val code: String)

data class NewPasswordRequest(val email: String, val code: String, val password: String)

/** El alta pública: el correo es el identificador. */
data class RegisterRequest(
    val email: String,
    val password: String,
    @SerializedName("first_name") val firstName: String = "",
    @SerializedName("last_name") val lastName: String = "",
)

// ------------------------------------------------------------------ Comunes
data class Page<T>(val count: Int, val results: List<T>)

// ---------------------------------------------------------------- Usuarios
data class User(
    val id: Int? = null,
    @SerializedName("reference_code") val referenceCode: String? = null,
    val email: String? = null,
    @SerializedName("first_name") val firstName: String = "",
    @SerializedName("last_name") val lastName: String = "",
    val role: Int? = null,
    val position: Int? = null,
    val delegation: Int? = null,
    @SerializedName("is_active") val active: Boolean = true,
    val password: String? = null,
)

/**
 * Lo que devuelve `/auth/me/`: el usuario más sus módulos.
 *
 * Gson no deserializa una jerarquía de data classes, así que `Profile` repite
 * los campos de `User` a propósito.
 */
data class Profile(
    val id: Int,
    @SerializedName("reference_code") val referenceCode: String? = null,
    val email: String?,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    val role: Int?,
    val position: Int?,
    val delegation: Int?,
    @SerializedName("is_active") val active: Boolean,
    @SerializedName("role_code") val roleCode: String? = null,
    @SerializedName("position_code") val positionCode: String? = null,
    @SerializedName("read_modules") val readModules: List<String> = emptyList(),
    @SerializedName("write_modules") val writeModules: List<String> = emptyList(),
    @SerializedName("resident_department") val residentDepartment: Int? = null,
    @SerializedName("is_department_admin") val isDepartmentAdmin: Boolean = false,
)

// ------------------------------------------------------------------- IoT
data class Departamento(
    val id: Int,
    @SerializedName("reference_code") val referenceCode: String? = null,
    val number: String = "",
    val tower: String = "",
    val floor: String = "",
    val condominium: String = "",
    val administrator: String? = null,
    @SerializedName("residents_count") val residentsCount: Int = 0,
)

data class SensorIot(
    val id: Int? = null,
    @SerializedName("reference_code") val referenceCode: String? = null,
    @SerializedName("sensor_code") val sensorCode: String = "",
    val kind: String = "tarjeta",
    val status: String = "activo",
    val department: Int? = null,
    @SerializedName("department_label") val departmentLabel: String? = null,
    val user: Int? = null,
    @SerializedName("user_name") val userName: String? = null,
    @SerializedName("activated_at") val activatedAt: String? = null,
    @SerializedName("deactivated_at") val deactivatedAt: String? = null,
)

data class SensorRequest(
    @SerializedName("sensor_code") val sensorCode: String,
    val kind: String,
    val status: String,
    val department: Int,
    val user: Int? = null,
)

data class SensorEstadoRequest(val status: String)

data class EventoAcceso(
    val id: Int,
    val sensor: Int? = null,
    @SerializedName("sensor_code") val sensorCode: String? = null,
    val user: Int? = null,
    @SerializedName("user_name") val userName: String? = null,
    val department: Int? = null,
    @SerializedName("event_type") val eventType: String = "",
    val result: String = "",
    val source: String = "",
    @SerializedName("occurred_at") val occurredAt: String = "",
)

data class ResidenteIot(
    val id: Int,
    val user: Int,
    @SerializedName("user_email") val userEmail: String? = null,
    @SerializedName("user_name") val userName: String? = null,
    val department: Int,
    @SerializedName("is_admin") val isAdmin: Boolean = false,
    val active: Boolean = true,
)

data class ResidenteRequest(
    val email: String,
    val department: Int,
    @SerializedName("is_admin") val isAdmin: Boolean = false,
    val active: Boolean = true,
)

data class ResidentePatch(
    val active: Boolean? = null,
    @SerializedName("is_admin") val isAdmin: Boolean? = null,
)

data class Barrera(
    val department: Int,
    @SerializedName("is_open") val isOpen: Boolean = false,
    val command: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
)

data class BarreraAccion(val action: String)

data class UltimoUid(
    @SerializedName("sensor_code") val sensorCode: String = "",
    @SerializedName("occurred_at") val occurredAt: String? = null,
)
