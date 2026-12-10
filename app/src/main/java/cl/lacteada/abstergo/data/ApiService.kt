package cl.lacteada.abstergo.data

import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** El contrato de `/api/v1/`. Las rutas y los campos están en inglés. */
interface ApiService {

    // --------------------------------------------------------- Autenticación
    @POST("api/v1/auth/login/")
    suspend fun login(@Body body: LoginRequest): TokenResponse

    @POST("api/v1/auth/refresh/")
    suspend fun refresh(@Body body: RefreshRequest): TokenResponse

    /** Igual que `refresh`, pero sincrónica: la usa el `Authenticator` de OkHttp. */
    @POST("api/v1/auth/refresh/")
    fun refreshSync(@Body body: RefreshRequest): Call<TokenResponse>

    @POST("api/v1/auth/logout/")
    suspend fun logout(@Body body: RefreshRequest)

    @GET("api/v1/auth/me/")
    suspend fun me(): Profile

    @POST("api/v1/auth/recover/")
    suspend fun recover(@Body body: RecoverRequest): Message

    @POST("api/v1/auth/register/")
    suspend fun register(@Body body: RegisterRequest): User

    @POST("api/v1/auth/verify/")
    suspend fun verify(@Body body: VerifyRequest): Message

    @POST("api/v1/auth/new-password/")
    suspend fun newPassword(@Body body: NewPasswordRequest): Message

    // ------------------------------------------------------------------ IoT
    @GET("api/v1/iot/departments/")
    suspend fun departments(): Page<Departamento>

    @GET("api/v1/iot/residents/")
    suspend fun residents(@Query("department") department: Int? = null): Page<ResidenteIot>

    @POST("api/v1/iot/residents/")
    suspend fun createResidente(@Body body: ResidenteRequest): ResidenteIot

    @PATCH("api/v1/iot/residents/{id}/")
    suspend fun updateResidente(@Path("id") id: Int, @Body body: ResidentePatch): ResidenteIot

    @DELETE("api/v1/iot/residents/{id}/")
    suspend fun deleteResidente(@Path("id") id: Int): Response<Unit>

    @GET("api/v1/iot/sensors/")
    suspend fun sensors(@Query("department") department: Int? = null): Page<SensorIot>

    @GET("api/v1/iot/sensors/{id}/")
    suspend fun sensor(@Path("id") id: Int): SensorIot

    @POST("api/v1/iot/sensors/")
    suspend fun createSensor(@Body body: SensorRequest): SensorIot

    @PATCH("api/v1/iot/sensors/{id}/")
    suspend fun updateSensor(@Path("id") id: Int, @Body body: SensorRequest): SensorIot

    @PATCH("api/v1/iot/sensors/{id}/")
    suspend fun updateSensorStatus(@Path("id") id: Int, @Body body: SensorEstadoRequest): SensorIot

    @DELETE("api/v1/iot/sensors/{id}/")
    suspend fun deleteSensor(@Path("id") id: Int): Response<Unit>

    @GET("api/v1/iot/access-events/")
    suspend fun accessEvents(@Query("department") department: Int? = null): Page<EventoAcceso>

    @GET("api/v1/iot/barrier/{id}/")
    suspend fun barrier(@Path("id") department: Int): Barrera

    @POST("api/v1/iot/barrier/{id}/")
    suspend fun barrierAction(
        @Path("id") department: Int,
        @Body body: BarreraAccion,
    ): Barrera

    @GET("api/v1/iot/last-scan/")
    suspend fun lastScan(@Query("department") department: Int): UltimoUid
}
