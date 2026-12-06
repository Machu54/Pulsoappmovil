package com.example.pulsoappmovil.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

data class LoginRequestDto(
    val email: String,
    val correo: String = email,
    val password: String
)

data class RegisterRequestDto(
    val nombre: String,
    val name: String = nombre,
    val email: String,
    val correo: String = email,
    val password: String,
    val telefono: String?,
    val rol: String = "paciente"
)

data class UsuarioDto(
    val id: String?,
    val nombre: String?,
    val name: String?,
    val email: String?,
    val correo: String?,
    val avatar: String?,
    val rol: String?,
    val role: String?
)

data class LoginResponseDto(
    val mensaje: String?,
    val message: String?,
    val token_acceso: String?,
    val token: String?,
    val tipo_token: String?,
    val usuario: UsuarioDto?,
    val user: UsuarioDto?
)

data class RegisterResponseDto(
    val mensaje: String?,
    val message: String?,
    val token_acceso: String?,
    val token: String?,
    val usuario: UsuarioDto?,
    val user: UsuarioDto?
)

data class LaravelResponse<T>(
    val status: Any?,
    val message: String?,
    val data: T?
)

data class UserProfileDto(
    val id: String?,
    val name: String?,
    val email: String?,
    val role: String?,
    val age: Int?,
    val bloodType: String?,
    val conditions: String?
)

data class MedicalHistoryDto(
    val id: String?,
    val fecha: String?,
    val titulo: String?,
    val diagnostico: String?,
    val notas: String?
)

data class BackendUserDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("_id") val mongoId: String? = null,
    @SerializedName("user_email") val userEmail: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("correo") val correo: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("rol") val rol: String? = null,
    @SerializedName("role") val role: String? = null
)

data class BackendMedicationDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("_id") val mongoId: String? = null,
    @SerializedName("user_email") val userEmail: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("dosis") val dosis: String? = null,
    @SerializedName("unidad") val unidad: String? = null,
    @SerializedName("instrucciones") val instrucciones: String? = null,
    @SerializedName("frecuencia") val frecuencia: String? = null,
    @SerializedName("dias") val dias: List<String>? = emptyList(),
    @SerializedName("horas") val horas: Any? = null,
    @SerializedName("horas_tomadas_hoy") val horasTomadasHoy: List<String>? = emptyList(),
    @SerializedName("tomado_hoy") val tomadoHoy: Boolean? = false,
    @SerializedName("fecha_inicio") val fechaInicio: String? = null,
    @SerializedName("fecha_fin") val fechaFin: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("tomas_historial") val tomasHistorial: Map<String, List<String>>? = null
)

data class EventDto(
    val id: String?,
    val titulo: String?,
    val descripcion: String?,
    val tipo: String?,
    val estado: String?,
    val fecha: String?
)

data class NotificationBackendDto(
    val id: String?,
    val titulo: String?,
    val mensaje: String?,
    val tipo: String?,
    val leida: Any?,
    val fecha: String?
)

data class BackendContactDto(
    val id: String?,
    val nombre: String?,
    val relacion: String?,
    val telefono: String?
)

data class MeasurementDto(
    val id: String?,
    val tipo_medicion: String?,
    val valor: Any?,
    val unidad: String?,
    val notas: String?,
    val fecha_hora: String?
)

data class BackendPacienteDto(
    @SerializedName("id") val id: String?,
    @SerializedName("nombre") val nombre: String?,
    @SerializedName("edad") val edad: Any?,
    @SerializedName("sexo") val sexo: String?,
    @SerializedName("domicilio") val domicilio: String?,
    @SerializedName("tipo_sangre") val tipo_sangre: String?,
    @SerializedName("alergias") val alergias: String?,
    @SerializedName("padecimientos") val padecimientos: String?,
    @SerializedName("contacto_emergencia_nombre") val contacto_emergencia_nombre: String?,
    @SerializedName("contacto_emergencia_parentesco") val contacto_emergencia_parentesco: String?,
    @SerializedName("contacto_emergencia_telefono") val contacto_emergencia_telefono: String?
)

data class BackendNotificacionDto(
    @SerializedName("id") val id: String?,
    @SerializedName("recordatorio_key") val recordatorio_key: String?,
    @SerializedName("modulo") val modulo: String?,
    @SerializedName("titulo") val titulo: String,
    @SerializedName("mensaje") val mensaje: String?,
    @SerializedName("ubicacion") val ubicacion: String?,
    @SerializedName("tipo") val tipo: String?,
    @SerializedName("leida") val leida: Boolean = false,
    @SerializedName("fecha") val fecha: String?
)

interface PulsoApiService {

    @POST("iniciar-sesion")
    @Headers("Accept: application/json", "Content-Type: application/json")
    suspend fun iniciarSesion(@Body request: LoginRequestDto): Response<LoginResponseDto>

    @POST("usuarios")
    @Headers("Accept: application/json", "Content-Type: application/json")
    suspend fun registrarUsuario(@Body request: RegisterRequestDto): Response<RegisterResponseDto>

    @GET("usuario")
    suspend fun getUsuarioActual(): Response<LaravelResponse<UserProfileDto>>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @GET("usuario")
    suspend fun getUsuarioActual(@Query("user_email") email: String?): Response<BackendUserDto>

    @POST("cerrar-sesion")
    suspend fun cerrarSesion(): Response<Void>

    @GET("usuarios")
    suspend fun getUsuarios(): Response<LaravelResponse<UserProfileDto>>

    @GET("historial-medico")
    suspend fun getHistorialMedico(): Response<LaravelResponse<List<MedicalHistoryDto>>>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @GET("medicamentos")
    suspend fun getMedicamentos(@Header("x-user-email") email: String? = null): Response<LaravelResponse<List<BackendMedicationDto>>>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @GET("pacientes")
    suspend fun getPacientes(@Header("x-user-email") email: String? = null): Response<List<BackendPacienteDto>>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @PUT("pacientes/contacto-principal")
    suspend fun actualizarContactoPrincipal(
        @Header("x-user-email") email: String,
        @Body body: Map<String, String>
    ): Response<ResponseBody>

    @POST("medicamentos")
    suspend fun createMedicamento(@Body medication: BackendMedicationDto): Response<LaravelResponse<BackendMedicationDto>>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @POST("medicamentos/{id}/tomar")
    suspend fun marcarTomaMedicamento(
        @Path("id") id: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>

    @PUT("medicamentos/{id}")
    suspend fun updateMedicamento(@Path("id") id: String, @Body medication: BackendMedicationDto): Response<LaravelResponse<BackendMedicationDto>>

    @DELETE("medicamentos/{id}")
    suspend fun deleteMedicamento(@Path("id") id: String): Response<Void>

    @GET("eventos")
    suspend fun getEventos(): Response<LaravelResponse<List<EventDto>>>

    @POST("eventos")
    suspend fun createEvento(@Body evento: EventDto): Response<LaravelResponse<EventDto>>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @GET("notificaciones")
    suspend fun getNotificaciones(@Header("x-user-email") email: String? = null): Response<List<BackendNotificacionDto>>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @POST("notificaciones")
    suspend fun crearNotificacion(@Body body: BackendNotificacionDto, @Header("x-user-email") email: String? = null): Response<BackendNotificacionDto>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @PUT("notificaciones/{id}/leer")
    suspend fun marcarNotificacionLeida(@Path("id") id: String): Response<Unit>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @PUT("notificaciones/leer-todas")
    suspend fun marcarTodasNotificacionesLeidas(): Response<Unit>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @DELETE("notificaciones/{id}")
    suspend fun eliminarNotificacion(@Path("id") id: String): Response<Unit>

    @GET("contactos")
    suspend fun getContactos(): Response<LaravelResponse<List<BackendContactDto>>>

    @POST("contactos")
    suspend fun createContacto(@Body contacto: BackendContactDto): Response<LaravelResponse<BackendContactDto>>

    @PUT("contactos/{id}")
    suspend fun updateContacto(@Path("id") id: String, @Body contacto: BackendContactDto): Response<LaravelResponse<BackendContactDto>>

    @DELETE("contactos/{id}")
    suspend fun deleteContacto(@Path("id") id: String): Response<Void>

    @GET("mediciones")
    suspend fun getMediciones(): Response<LaravelResponse<List<MeasurementDto>>>

    @POST("mediciones")
    suspend fun createMedicion(@Body medicion: MeasurementDto): Response<LaravelResponse<MeasurementDto>>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @POST("smartwatch/telemetria")
    suspend fun enviarTelemetriaSmartwatch(
        @Header("x-user-email") userEmail: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @POST("smartwatch/emergencia")
    suspend fun enviarEmergenciaSmartwatch(
        @Header("x-user-email") userEmail: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>

    @Headers("Cache-Control: no-cache", "Pragma: no-cache")
    @POST("smartwatch/conexion")
    suspend fun reportarConexionDispositivoCore(
        @Header("x-user-email") userEmail: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>

    suspend fun reportarConexionDispositivo(
        userEmail: String,
        conectado: Boolean,
        dispositivo: String
    ): Response<ResponseBody> {
        return reportarConexionDispositivoCore(
            userEmail,
            mapOf("conectado" to conectado, "dispositivo" to dispositivo)
        )
    }
}
