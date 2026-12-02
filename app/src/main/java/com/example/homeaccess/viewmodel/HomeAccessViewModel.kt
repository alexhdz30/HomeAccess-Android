package com.example.homeaccess.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.homeaccess.model.AccessType
import com.example.homeaccess.model.CorteTurnoRecord
import com.example.homeaccess.model.CuentaUsuario
import com.example.homeaccess.model.FrequentVisitor
import com.example.homeaccess.model.Incidencia
import com.example.homeaccess.model.MensajeCaseta
import com.example.homeaccess.model.PassStatus
import com.example.homeaccess.model.UserRole
import com.example.homeaccess.model.UserSession
import com.example.homeaccess.model.VisitaPass
import com.example.homeaccess.notifications.HomeAccessNotificationHelper
import com.example.homeaccess.repository.AccessRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class EventoEmergenteUi(
    val mensaje: String,
    val etiquetaAccion: String? = null,
    val esAlertaCritica: Boolean = false
)

class HomeAccessViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AccessRepository(application.applicationContext)

    private val _usuarioActual = MutableStateFlow<UserSession?>(null)
    val usuarioActual: StateFlow<UserSession?> = _usuarioActual.asStateFlow()

    private val _cuentasUsuarios = MutableStateFlow<List<CuentaUsuario>>(emptyList())
    val cuentasUsuarios: StateFlow<List<CuentaUsuario>> = _cuentasUsuarios.asStateFlow()

    private val _pases = MutableStateFlow<List<VisitaPass>>(emptyList())
    val pases: StateFlow<List<VisitaPass>> = _pases.asStateFlow()

    private val _frecuentes = MutableStateFlow<List<FrequentVisitor>>(emptyList())
    val frecuentes: StateFlow<List<FrequentVisitor>> = _frecuentes.asStateFlow()

    private val _incidencias = MutableStateFlow<List<Incidencia>>(emptyList())
    val incidencias: StateFlow<List<Incidencia>> = _incidencias.asStateFlow()

    private val _mensajes = MutableStateFlow<List<MensajeCaseta>>(emptyList())
    val mensajes: StateFlow<List<MensajeCaseta>> = _mensajes.asStateFlow()

    private val _cortesTurno = MutableStateFlow<List<CorteTurnoRecord>>(emptyList())
    val cortesTurno: StateFlow<List<CorteTurnoRecord>> = _cortesTurno.asStateFlow()

    private val _paseSeleccionadoQr = MutableStateFlow<VisitaPass?>(null)
    val paseSeleccionadoQr: StateFlow<VisitaPass?> = _paseSeleccionadoQr.asStateFlow()

    private val _paseValidadoGuardia = MutableStateFlow<VisitaPass?>(null)
    val paseValidadoGuardia: StateFlow<VisitaPass?> = _paseValidadoGuardia.asStateFlow()

    private val _eventoEmergente = MutableSharedFlow<EventoEmergenteUi>(extraBufferCapacity = 8)
    val eventoEmergente: SharedFlow<EventoEmergenteUi> = _eventoEmergente.asSharedFlow()

    init {
        HomeAccessNotificationHelper.crearCanales(getApplication())
        sincronizarTodoDesdeRepositorio()
    }

    private fun emitirEventoYNotificacion(
        mensajeEmergente: String,
        tituloNotificacion: String,
        cuerpoNotificacion: String,
        canalId: String = HomeAccessNotificationHelper.CHANNEL_ACCESOS,
        esCritica: Boolean = false,
        etiquetaAccion: String? = "OK"
    ) {
        _eventoEmergente.tryEmit(
            EventoEmergenteUi(
                mensaje = mensajeEmergente,
                etiquetaAccion = etiquetaAccion,
                esAlertaCritica = esCritica
            )
        )
        HomeAccessNotificationHelper.mostrarNotificacion(
            context = getApplication(),
            canalId = canalId,
            titulo = tituloNotificacion,
            mensaje = cuerpoNotificacion,
            esCritica = esCritica
        )
    }

    fun sincronizarTodoDesdeRepositorio() {
        _cuentasUsuarios.value = repository.cargarCuentas()
        _pases.value = repository.cargarVisitas().sortedByDescending { it.fechaCreacion }
        _frecuentes.value = repository.cargarFrecuentes()
        _incidencias.value = repository.cargarIncidencias().sortedByDescending { it.timestamp }
        _mensajes.value = repository.cargarMensajes().sortedBy { it.timestamp }
        _cortesTurno.value = repository.cargarCortesTurno().sortedByDescending { it.fechaCierre }
    }

    fun iniciarSesion(sesion: UserSession) {
        _usuarioActual.value = sesion
        sincronizarTodoDesdeRepositorio()
        _eventoEmergente.tryEmit(
            EventoEmergenteUi(
                mensaje = "Sesión activa: ${sesion.nombreCompleto}",
                etiquetaAccion = null,
                esAlertaCritica = false
            )
        )
    }

    fun iniciarSesion(
        usuario: String,
        password: String,
        rolEsperado: UserRole? = null,
        onError: ((String) -> Unit)? = null
    ): Boolean {
        val u = usuario.trim()
        val p = password.trim()
        val cuenta = repository.cargarCuentas().find {
            it.usuario.equals(u, ignoreCase = true) && it.password == p &&
                    (rolEsperado == null || it.rol == rolEsperado)
        }
        return if (cuenta != null) {
            iniciarSesion(
                UserSession(
                    rol = cuenta.rol,
                    usuario = cuenta.usuario,
                    nombreCompleto = cuenta.nombreCompleto,
                    domicilioAsociado = cuenta.domicilioOCaseta,
                    telefono = cuenta.telefono
                )
            )
            true
        } else {
            onError?.invoke("Credenciales inválidas")
            false
        }
    }

    fun iniciarSesionAdmin(
        usuario: String,
        password: String,
        onError: ((String) -> Unit)? = null
    ): Boolean {
        val u = usuario.trim()
        val p = password.trim()
        val esAdminValido = (u.equals("admin", ignoreCase = true) && p == "admin123") ||
                repository.cargarCuentas().any {
                    it.usuario.equals(u, ignoreCase = true) &&
                            it.password == p &&
                            it.rol == UserRole.ADMIN
                }
        return if (esAdminValido) {
            iniciarSesion(
                UserSession(
                    rol = UserRole.ADMIN,
                    usuario = if (u.isBlank()) "admin" else u,
                    nombreCompleto = "Administrador del Sistema",
                    domicilioAsociado = "Administración",
                    telefono = null
                )
            )
            true
        } else {
            onError?.invoke("Credenciales de administrador inválidas")
            false
        }
    }

    fun cerrarSesion() {
        _usuarioActual.value = null
        _paseSeleccionadoQr.value = null
        _paseValidadoGuardia.value = null
    }

    // ==================== GESTIÓN DE CUENTAS (ADMIN) ====================

    fun guardarCuentaUsuario(
        cuenta: CuentaUsuario,
        esEdicion: Boolean
    ): Result<String> {
        val actuales = repository.cargarCuentas()
        val limpiada = cuenta.copy(
            usuario = cuenta.usuario.trim(),
            password = cuenta.password.trim(),
            nombreCompleto = cuenta.nombreCompleto.trim(),
            domicilioOCaseta = cuenta.domicilioOCaseta.trim(),
            telefono = cuenta.telefono.trim()
        )

        if (esEdicion) {
            val actualizadas = actuales.map {
                if (it.usuario.equals(limpiada.usuario, ignoreCase = true)) limpiada else it
            }
            repository.guardarCuentas(actualizadas)
            _cuentasUsuarios.value = actualizadas
            emitirEventoYNotificacion(
                mensajeEmergente = "Cuenta actualizada: ${limpiada.nombreCompleto}",
                tituloNotificacion = "Cuenta Actualizada",
                cuerpoNotificacion = "${limpiada.nombreCompleto} (${limpiada.rol.name})",
                canalId = HomeAccessNotificationHelper.CHANNEL_ADMIN
            )
            return Result.success("Registro actualizado correctamente")
        }

        if (actuales.any { it.usuario.equals(limpiada.usuario, ignoreCase = true) }) {
            return Result.failure(Exception("Ya existe una cuenta con ese usuario"))
        }

        val actualizadas = actuales + limpiada
        repository.guardarCuentas(actualizadas)
        _cuentasUsuarios.value = actualizadas
        emitirEventoYNotificacion(
            mensajeEmergente = "Cuenta registrada: ${limpiada.nombreCompleto}",
            tituloNotificacion = "Nueva Cuenta en HomeAccess",
            cuerpoNotificacion = "Usuario ${limpiada.usuario} (${limpiada.rol.name})",
            canalId = HomeAccessNotificationHelper.CHANNEL_ADMIN
        )
        return Result.success("Cuenta registrada correctamente")
    }

    fun eliminarCuentaUsuario(usuario: String) {
        val actualizadas = repository.cargarCuentas().filterNot {
            it.usuario.equals(usuario, ignoreCase = true)
        }
        repository.guardarCuentas(actualizadas)
        _cuentasUsuarios.value = actualizadas
        _eventoEmergente.tryEmit(
            EventoEmergenteUi(mensaje = "Cuenta eliminada: $usuario")
        )
    }

    // ==================== GESTIÓN DE PASES Y VISITAS VENCIDAS ====================

    fun crearPaseVisita(
        visitanteNombre: String,
        placas: String,
        vehiculoModeloColor: String,
        domicilioDestino: String,
        tipoAcceso: AccessType = AccessType.VEHICULAR,
        horasVigencia: Int = 4
    ): VisitaPass {
        val ahora = System.currentTimeMillis()
        val vigenciaMs = horasVigencia.coerceAtLeast(1) * 3600_000L
        val nuevoPase = VisitaPass(
            id = "HA-${UUID.randomUUID().toString().substring(0, 6).uppercase(Locale.getDefault())}",
            visitanteNombre = visitanteNombre.trim(),
            placas = placas.trim().ifBlank { "Sin placas" },
            vehiculoModeloColor = vehiculoModeloColor.trim().ifBlank { tipoAcceso.etiqueta },
            domicilioDestino = domicilioDestino.trim(),
            fechaCreacion = ahora,
            fechaExpiracion = ahora + vigenciaMs,
            tipoAcceso = tipoAcceso,
            esAccesoSinQr = false,
            estado = PassStatus.ACTIVO
        )

        val actualizados = listOf(nuevoPase) + repository.cargarVisitas()
        repository.guardarVisitas(actualizados)
        _pases.value = actualizados.sortedByDescending { it.fechaCreacion }
        _paseSeleccionadoQr.value = nuevoPase

        emitirEventoYNotificacion(
            mensajeEmergente = "Pase QR ${nuevoPase.id} generado para ${nuevoPase.visitanteNombre}",
            tituloNotificacion = "Pase de Visita Generado (${nuevoPase.id})",
            cuerpoNotificacion = "${nuevoPase.visitanteNombre} • Destino: ${nuevoPase.domicilioDestino}",
            canalId = HomeAccessNotificationHelper.CHANNEL_ACCESOS
        )
        return nuevoPase
    }

    fun crearAccesoExtraordinarioGuardia(
        visitanteNombre: String,
        placas: String,
        vehiculoModeloColor: String,
        domicilioDestino: String,
        tipoAcceso: AccessType = AccessType.VEHICULAR
    ): VisitaPass {
        val ahora = System.currentTimeMillis()
        val sesion = _usuarioActual.value
        val guardiaUsuario = sesion?.usuario ?: "guardia01"

        val nuevoPase = VisitaPass(
            id = "EXT-${UUID.randomUUID().toString().substring(0, 5).uppercase(Locale.getDefault())}",
            visitanteNombre = visitanteNombre.trim(),
            placas = placas.trim().ifBlank { "Sin placas" },
            vehiculoModeloColor = vehiculoModeloColor.trim().ifBlank { tipoAcceso.etiqueta },
            domicilioDestino = domicilioDestino.trim(),
            fechaCreacion = ahora,
            fechaExpiracion = ahora + 4 * 3600_000L,
            tipoAcceso = tipoAcceso,
            esAccesoSinQr = true,
            estado = PassStatus.EN_SITIO,
            horaEntrada = ahora,
            guardiaEntradaUsuario = guardiaUsuario
        )

        val actualizados = listOf(nuevoPase) + repository.cargarVisitas()
        repository.guardarVisitas(actualizados)
        _pases.value = actualizados.sortedByDescending { it.fechaCreacion }

        emitirEventoYNotificacion(
            mensajeEmergente = "Acceso sin QR registrado: ${nuevoPase.visitanteNombre}",
            tituloNotificacion = "Ingreso Sin QR (${nuevoPase.id})",
            cuerpoNotificacion = "${nuevoPase.visitanteNombre} ingresó a ${nuevoPase.domicilioDestino}",
            canalId = HomeAccessNotificationHelper.CHANNEL_ACCESOS
        )
        return nuevoPase
    }

    fun seleccionarPaseParaQr(pass: VisitaPass?) {
        _paseSeleccionadoQr.value = pass
    }

    fun cancelarPase(passId: String) {
        val paseObjetivo = repository.cargarVisitas().find { it.id == passId }
        val actualizados = repository.cargarVisitas().map {
            if (it.id == passId) it.copy(estado = PassStatus.CANCELADO) else it
        }
        repository.guardarVisitas(actualizados)
        _pases.value = actualizados.sortedByDescending { it.fechaCreacion }
        if (_paseSeleccionadoQr.value?.id == passId) {
            _paseSeleccionadoQr.value = null
        }

        emitirEventoYNotificacion(
            mensajeEmergente = "Pase $passId cancelado",
            tituloNotificacion = "Pase Cancelado ($passId)",
            cuerpoNotificacion = paseObjetivo?.let { "${it.visitanteNombre} • ${it.domicilioDestino}" }
                ?: "Autorización cancelada",
            canalId = HomeAccessNotificationHelper.CHANNEL_ACCESOS
        )
    }

    fun buscarPaseParaValidacion(codigo: String): VisitaPass? {
        val limpio = codigo.trim()
        val encontrado = repository.cargarVisitas().find {
            it.id.equals(limpio, ignoreCase = true)
        }
        _paseValidadoGuardia.value = encontrado
        return encontrado
    }

    fun registrarEntrada(passId: String) {
        val ahora = System.currentTimeMillis()
        val guardiaUsuario = _usuarioActual.value?.usuario ?: "guardia01"
        val actualizados = repository.cargarVisitas().map {
            if (it.id.equals(passId, ignoreCase = true)) {
                it.copy(
                    estado = PassStatus.EN_SITIO,
                    horaEntrada = ahora,
                    guardiaEntradaUsuario = guardiaUsuario
                )
            } else {
                it
            }
        }
        repository.guardarVisitas(actualizados)
        _pases.value = actualizados.sortedByDescending { it.fechaCreacion }
        val actualizado = actualizados.find { it.id.equals(passId, ignoreCase = true) }
        _paseValidadoGuardia.value = actualizado

        if (actualizado != null) {
            emitirEventoYNotificacion(
                mensajeEmergente = "Entrada registrada: ${actualizado.visitanteNombre}",
                tituloNotificacion = "Visita en Sitio (${actualizado.id})",
                cuerpoNotificacion = "${actualizado.visitanteNombre} ingresó a ${actualizado.domicilioDestino}",
                canalId = HomeAccessNotificationHelper.CHANNEL_ACCESOS
            )
        }
    }

    fun registrarSalida(passId: String) {
        val ahora = System.currentTimeMillis()
        val guardiaUsuario = _usuarioActual.value?.usuario ?: "guardia01"
        val actualizados = repository.cargarVisitas().map {
            if (it.id.equals(passId, ignoreCase = true)) {
                it.copy(
                    estado = PassStatus.FINALIZADO,
                    horaSalida = ahora,
                    guardiaSalidaUsuario = guardiaUsuario
                )
            } else {
                it
            }
        }
        repository.guardarVisitas(actualizados)
        _pases.value = actualizados.sortedByDescending { it.fechaCreacion }
        val actualizado = actualizados.find { it.id.equals(passId, ignoreCase = true) }
        _paseValidadoGuardia.value = actualizado

        if (actualizado != null) {
            emitirEventoYNotificacion(
                mensajeEmergente = "Salida confirmada: ${actualizado.visitanteNombre}",
                tituloNotificacion = "Salida de Visita (${actualizado.id})",
                cuerpoNotificacion = "${actualizado.visitanteNombre} salió de ${actualizado.domicilioDestino}",
                canalId = HomeAccessNotificationHelper.CHANNEL_ACCESOS
            )
        }
    }

    fun denegarAcceso(passId: String, motivo: String = "Denegado en caseta") {
        val guardiaUsuario = _usuarioActual.value?.usuario ?: "guardia01"
        val actualizados = repository.cargarVisitas().map {
            if (it.id.equals(passId, ignoreCase = true)) {
                it.copy(
                    estado = PassStatus.DENEGADO,
                    motivoDenegacion = motivo,
                    guardiaDenegoUsuario = guardiaUsuario
                )
            } else {
                it
            }
        }
        repository.guardarVisitas(actualizados)
        _pases.value = actualizados.sortedByDescending { it.fechaCreacion }
        val actualizado = actualizados.find { it.id.equals(passId, ignoreCase = true) }
        _paseValidadoGuardia.value = actualizado

        emitirEventoYNotificacion(
            mensajeEmergente = "Acceso denegado en pase $passId: $motivo",
            tituloNotificacion = "Acceso Denegado ($passId)",
            cuerpoNotificacion = actualizado?.let { "${it.visitanteNombre} • $motivo" } ?: motivo,
            canalId = HomeAccessNotificationHelper.CHANNEL_EMERGENCIAS,
            esCritica = true
        )
    }

    // ==================== INCIDENCIAS COMPARTIDAS ENTRE TODOS LOS GUARDIAS ====================

    fun reportarIncidencia(
        passIdRelacionado: String?,
        titulo: String,
        observaciones: String,
        fotoUri: String?
    ) {
        val sesion = _usuarioActual.value
        val guardiaNombre = sesion?.nombreCompleto?.takeIf { it.isNotBlank() } ?: "Oficial en turno"
        val guardiaUsuario = sesion?.usuario?.takeIf { it.isNotBlank() } ?: "guardia"

        val nuevaIncidencia = Incidencia(
            id = "INC-${System.currentTimeMillis().toString().takeLast(5)}",
            passIdRelacionado = passIdRelacionado?.trim()?.takeIf { it.isNotEmpty() },
            titulo = titulo.trim(),
            observaciones = observaciones.trim(),
            fotoUri = fotoUri?.trim()?.takeIf { it.isNotEmpty() },
            timestamp = System.currentTimeMillis(),
            guardiaReporta = guardiaNombre,
            guardiaUsuario = guardiaUsuario
        )

        val listaCompartida = listOf(nuevaIncidencia) + repository.cargarIncidencias()
        repository.guardarIncidencias(listaCompartida)
        _incidencias.value = listaCompartida.sortedByDescending { it.timestamp }

        emitirEventoYNotificacion(
            mensajeEmergente = "Incidencia ${nuevaIncidencia.id} registrada en bitácora",
            tituloNotificacion = "Nueva Incidencia (${nuevaIncidencia.id})",
            cuerpoNotificacion = "${nuevaIncidencia.titulo} • $guardiaNombre",
            canalId = HomeAccessNotificationHelper.CHANNEL_ADMIN
        )
    }

    // ==================== CHAT CASETA <-> RESIDENTE Y LECTURA ====================

    fun enviarMensajeCaseta(
        hiloDepartamento: String,
        remitenteRol: UserRole,
        remitenteNombre: String,
        contenido: String,
        esEmergencia: Boolean = false
    ) {
        val sesion = _usuarioActual.value
        val guardiaAtendio = if (remitenteRol == UserRole.GUARDIA) {
            val nombre = sesion?.nombreCompleto?.takeIf { it.isNotBlank() } ?: remitenteNombre
            val user = sesion?.usuario?.takeIf { it.isNotBlank() }
            if (user != null) "$nombre ($user)" else nombre
        } else {
            null
        }

        val nuevoMensaje = MensajeCaseta(
            id = "MSG-${System.currentTimeMillis()}",
            hiloDepartamento = hiloDepartamento.trim(),
            remitenteRol = remitenteRol,
            remitenteNombre = remitenteNombre.trim(),
            guardiaAtendio = guardiaAtendio,
            contenido = contenido.trim(),
            timestamp = System.currentTimeMillis(),
            esEmergencia = esEmergencia,
            leidoPorResidente = remitenteRol == UserRole.RESIDENTE,
            leidoPorGuardia = remitenteRol == UserRole.GUARDIA
        )

        val listaActualizada = repository.cargarMensajes() + nuevoMensaje
        repository.guardarMensajes(listaActualizada)
        _mensajes.value = listaActualizada.sortedBy { it.timestamp }

        if (esEmergencia) {
            emitirEventoYNotificacion(
                mensajeEmergente = "EMERGENCIA enviada (${nuevoMensaje.hiloDepartamento})",
                tituloNotificacion = "EMERGENCIA • ${nuevoMensaje.hiloDepartamento}",
                cuerpoNotificacion = "${nuevoMensaje.remitenteNombre}: ${nuevoMensaje.contenido}",
                canalId = HomeAccessNotificationHelper.CHANNEL_EMERGENCIAS,
                esCritica = true
            )
        } else {
            emitirEventoYNotificacion(
                mensajeEmergente = "Mensaje enviado a ${nuevoMensaje.hiloDepartamento}",
                tituloNotificacion = "Chat Caseta • ${nuevoMensaje.hiloDepartamento}",
                cuerpoNotificacion = "${nuevoMensaje.remitenteNombre}: ${nuevoMensaje.contenido}",
                canalId = HomeAccessNotificationHelper.CHANNEL_ACCESOS,
                esCritica = false,
                etiquetaAccion = null
            )
        }
    }

    fun marcarMensajesLeidosPorGuardia(hiloDepartamento: String? = null) {
        val actuales = repository.cargarMensajes()
        var huboCambios = false
        val actualizados = actuales.map { msg ->
            val coincideHilo = hiloDepartamento.isNullOrBlank() ||
                    msg.hiloDepartamento.equals(hiloDepartamento, ignoreCase = true)
            if (!msg.leidoPorGuardia && coincideHilo) {
                huboCambios = true
                msg.copy(leidoPorGuardia = true)
            } else {
                msg
            }
        }
        if (huboCambios) {
            repository.guardarMensajes(actualizados)
            _mensajes.value = actualizados.sortedBy { it.timestamp }
        }
    }

    fun marcarMensajesLeidosPorResidente(hiloDepartamento: String) {
        val actuales = repository.cargarMensajes()
        var huboCambios = false
        val actualizados = actuales.map { msg ->
            if (!msg.leidoPorResidente &&
                msg.hiloDepartamento.equals(hiloDepartamento, ignoreCase = true)
            ) {
                huboCambios = true
                msg.copy(leidoPorResidente = true)
            } else {
                msg
            }
        }
        if (huboCambios) {
            repository.guardarMensajes(actualizados)
            _mensajes.value = actualizados.sortedBy { it.timestamp }
        }
    }

    // ==================== CORTE DE TURNO EXCLUSIVO POR GUARDIA ====================

    fun generarCorteTurnoIndividual(): CorteTurnoRecord {
        val sesion = _usuarioActual.value
        val guardiaUsuario = sesion?.usuario ?: "guardia01"
        val guardiaNombre = sesion?.nombreCompleto ?: "Oficial en turno"
        val caseta = sesion?.domicilioAsociado?.takeIf { !it.isNullOrBlank() } ?: "Caseta Principal"

        val ahora = System.currentTimeMillis()
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

        val todasLasVisitas = repository.cargarVisitas()

        val entradasDelGuardia = todasLasVisitas.filter {
            it.guardiaEntradaUsuario.equals(guardiaUsuario, ignoreCase = true)
        }
        val salidasDelGuardia = todasLasVisitas.filter {
            it.guardiaSalidaUsuario.equals(guardiaUsuario, ignoreCase = true)
        }
        val denegadasDelGuardia = todasLasVisitas.filter {
            it.guardiaDenegoUsuario.equals(guardiaUsuario, ignoreCase = true)
        }
        val sinQrDelGuardia = entradasDelGuardia.filter { it.esAccesoSinQr }

        val pendientesEnCaseta = todasLasVisitas.filter {
            it.obtenerEstadoActual(ahora) == PassStatus.ACTIVO
        }
        val enSitioActualmente = todasLasVisitas.filter {
            it.obtenerEstadoActual(ahora) == PassStatus.EN_SITIO
        }
        val vencidasSinIngreso = todasLasVisitas.filter {
            it.obtenerEstadoActual(ahora) == PassStatus.VENCIDO
        }

        val incidenciasDelGuardia = repository.cargarIncidencias().filter {
            it.guardiaUsuario.equals(guardiaUsuario, ignoreCase = true)
        }

        val resumenTexto = buildString {
            appendLine("OFICIAL RESPONSABLE: $guardiaNombre ($guardiaUsuario)")
            appendLine("CASETA: $caseta")
            appendLine("FECHA DE CORTE: ${sdf.format(Date(ahora))}")
            appendLine("========================================")
            appendLine("ACTIVIDAD REALIZADA POR ESTE OFICIAL:")
            appendLine("• Entradas autorizadas: ${entradasDelGuardia.size} (Sin QR: ${sinQrDelGuardia.size})")
            appendLine("• Salidas confirmadas: ${salidasDelGuardia.size}")
            appendLine("• Accesos denegados: ${denegadasDelGuardia.size}")
            appendLine("• Incidencias reportadas: ${incidenciasDelGuardia.size}")
            appendLine("----------------------------------------")
            appendLine("ESTADO GENERAL AL ENTREGAR TURNO:")
            appendLine("• Próximas vigentes: ${pendientesEnCaseta.size}")
            appendLine("• Vehículos/visitas aún en sitio: ${enSitioActualmente.size}")
            appendLine("• Visitas vencidas sin ingreso: ${vencidasSinIngreso.size}")

            if (entradasDelGuardia.isNotEmpty()) {
                appendLine("\nDETALLE DE ENTRADAS ATENDIDAS:")
                entradasDelGuardia.forEach { p ->
                    val horaEnt = p.horaEntrada?.let { sdf.format(Date(it)) } ?: "-"
                    val tipoTag = if (p.esAccesoSinQr) "SIN QR" else "QR"
                    appendLine("  - [${p.id}] ${p.visitanteNombre} (${p.placas}) -> ${p.domicilioDestino} | $tipoTag | $horaEnt")
                }
            }

            if (salidasDelGuardia.isNotEmpty()) {
                appendLine("\nDETALLE DE SALIDAS CONFIRMADAS:")
                salidasDelGuardia.forEach { p ->
                    val horaSal = p.horaSalida?.let { sdf.format(Date(it)) } ?: "-"
                    appendLine("  - [${p.id}] ${p.visitanteNombre} (${p.placas}) -> ${p.domicilioDestino} | Salida: $horaSal")
                }
            }

            if (denegadasDelGuardia.isNotEmpty()) {
                appendLine("\nDETALLE DE ACCESOS DENEGADOS:")
                denegadasDelGuardia.forEach { p ->
                    appendLine("  - [${p.id}] ${p.visitanteNombre} (${p.placas}) | Motivo: ${p.motivoDenegacion ?: "Sin motivo"}")
                }
            }

            if (incidenciasDelGuardia.isNotEmpty()) {
                appendLine("\nINCIDENCIAS REPORTADAS POR $guardiaNombre:")
                incidenciasDelGuardia.forEach { inc ->
                    val horaInc = sdf.format(Date(inc.timestamp))
                    appendLine("  - [${inc.id}] ${inc.titulo} ($horaInc): ${inc.observaciones}")
                }
            }
        }.trim()

        val nuevoCorte = CorteTurnoRecord(
            id = "CORTE-${guardiaUsuario.uppercase(Locale.getDefault())}-${ahora.toString().takeLast(4)}",
            guardiaUsuario = guardiaUsuario,
            guardiaNombre = guardiaNombre,
            caseta = caseta,
            fechaCierre = ahora,
            totalProximas = entradasDelGuardia.size,
            totalEnSitio = enSitioActualmente.size,
            totalFinalizadas = salidasDelGuardia.size,
            totalDenegadas = denegadasDelGuardia.size,
            totalIncidencias = incidenciasDelGuardia.size,
            resumenDetallado = resumenTexto
        )

        val cortesActualizados = listOf(nuevoCorte) + repository.cargarCortesTurno()
        repository.guardarCortesTurno(cortesActualizados)
        _cortesTurno.value = cortesActualizados.sortedByDescending { it.fechaCierre }

        emitirEventoYNotificacion(
            mensajeEmergente = "Corte de turno ${nuevoCorte.id} generado",
            tituloNotificacion = "Corte de Turno (${nuevoCorte.id})",
            cuerpoNotificacion = "$guardiaNombre • Entradas: ${entradasDelGuardia.size}, Salidas: ${salidasDelGuardia.size}",
            canalId = HomeAccessNotificationHelper.CHANNEL_ADMIN
        )

        return nuevoCorte
    }
}