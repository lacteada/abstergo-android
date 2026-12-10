package cl.lacteada.abstergo.data

import retrofit2.HttpException

/** Una sola puerta a la API IoT: las pantallas no conocen Retrofit. */
object IotRepositorio {

    data class EstadoBarrera(
        val barrera: Barrera,
        val eventos: List<EventoAcceso>,
    )

    suspend fun perfil(): Resultado<Profile> =
        ejecutar { Api.service.me() }

    suspend fun departamentos(): Resultado<List<Departamento>> =
        ejecutar { Api.service.departments().results }

    suspend fun residentes(departamento: Int): Resultado<List<ResidenteIot>> =
        ejecutar { Api.service.residents(departamento).results }

    suspend fun crearResidente(cuerpo: ResidenteRequest): Resultado<ResidenteIot> =
        ejecutar { Api.service.createResidente(cuerpo) }

    suspend fun actualizarResidente(id: Int, cambio: ResidentePatch): Resultado<ResidenteIot> =
        ejecutar { Api.service.updateResidente(id, cambio) }

    suspend fun eliminarResidente(id: Int): Resultado<Unit> =
        ejecutar {
            val respuesta = Api.service.deleteResidente(id)
            if (!respuesta.isSuccessful) throw HttpException(respuesta)
        }

    suspend fun sensores(departamento: Int): Resultado<List<SensorIot>> =
        ejecutar { Api.service.sensors(departamento).results }

    suspend fun sensor(id: Int): Resultado<SensorIot> =
        ejecutar { Api.service.sensor(id) }

    suspend fun crearSensor(cuerpo: SensorRequest): Resultado<SensorIot> =
        ejecutar { Api.service.createSensor(cuerpo) }

    suspend fun actualizarSensor(id: Int, cuerpo: SensorRequest): Resultado<SensorIot> =
        ejecutar { Api.service.updateSensor(id, cuerpo) }

    suspend fun cambiarEstadoSensor(id: Int, estado: String): Resultado<SensorIot> =
        ejecutar { Api.service.updateSensorStatus(id, SensorEstadoRequest(estado)) }

    suspend fun eliminarSensor(id: Int): Resultado<Unit> =
        ejecutar {
            val respuesta = Api.service.deleteSensor(id)
            if (!respuesta.isSuccessful) throw HttpException(respuesta)
        }

    suspend fun eventos(departamento: Int): Resultado<List<EventoAcceso>> =
        ejecutar { Api.service.accessEvents(departamento).results }

    suspend fun estadoBarrera(departamento: Int): Resultado<EstadoBarrera> = ejecutar {
        EstadoBarrera(
            barrera = Api.service.barrier(departamento),
            eventos = Api.service.accessEvents(departamento).results,
        )
    }

    suspend fun accionarBarrera(departamento: Int, abrir: Boolean): Resultado<Barrera> =
        ejecutar {
            Api.service.barrierAction(
                departamento,
                BarreraAccion(if (abrir) "open" else "close"),
            )
        }

    suspend fun ultimoUid(departamento: Int): Resultado<UltimoUid> =
        ejecutar { Api.service.lastScan(departamento) }

    private suspend fun <T> ejecutar(bloque: suspend () -> T): Resultado<T> = try {
        Resultado.Exito(bloque())
    } catch (e: HttpException) {
        Resultado.Fallo(mensajeDelServidor(e))
    } catch (e: Exception) {
        Resultado.Fallo("No se pudo contactar al servidor.")
    }
}
