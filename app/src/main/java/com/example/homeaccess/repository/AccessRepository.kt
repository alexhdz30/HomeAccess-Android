package com.example.homeaccess.repository

import android.content.Context
import com.example.homeaccess.database.AppDatabase
import com.example.homeaccess.database.CorteTurnoEntity
import com.example.homeaccess.database.CuentaUsuarioEntity
import com.example.homeaccess.database.FrequentVisitorEntity
import com.example.homeaccess.database.IncidenciaEntity
import com.example.homeaccess.database.MensajeCasetaEntity
import com.example.homeaccess.database.VisitaPassEntity
import com.example.homeaccess.model.AccessType
import com.example.homeaccess.model.CorteTurnoRecord
import com.example.homeaccess.model.CuentaUsuario
import com.example.homeaccess.model.DemoSeedData
import com.example.homeaccess.model.FrequentVisitor
import com.example.homeaccess.model.Incidencia
import com.example.homeaccess.model.MensajeCaseta
import com.example.homeaccess.model.PassStatus
import com.example.homeaccess.model.UserRole
import com.example.homeaccess.model.VisitaPass
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class AccessRepository(context: Context) {

    private val dao = AppDatabase.getInstance(context).homeAccessDao()
    private val firestore: FirebaseFirestore? = runCatching {
        FirebaseFirestore.getInstance()
    }.getOrNull()

    init {
        inicializarSemillaSiVacio()
        escucharCambiosNube()
    }

    private fun inicializarSemillaSiVacio() {
        if (dao.obtenerCuentas().isEmpty()) {
            guardarCuentas(DemoSeedData.cuentasIniciales())
        }
        if (dao.obtenerVisitas().isEmpty()) {
            guardarVisitas(DemoSeedData.visitasIniciales())
        }
        if (dao.obtenerFrecuentes().isEmpty()) {
            guardarFrecuentes(DemoSeedData.frecuentesIniciales())
        }
        if (dao.obtenerMensajes().isEmpty()) {
            guardarMensajes(DemoSeedData.mensajesIniciales())
        }
    }

    // ==================== CUENTAS ====================

    fun cargarCuentas(): List<CuentaUsuario> =
        dao.obtenerCuentas().map { it.toDomain() }

    fun guardarCuentas(lista: List<CuentaUsuario>) {
        val actuales = dao.obtenerCuentas().map { it.usuario }.toSet()
        val nuevosIds = lista.map { it.usuario }.toSet()
        dao.limpiarCuentas()
        dao.insertarCuentas(lista.map { CuentaUsuarioEntity.fromDomain(it) })

        val db = firestore ?: return
        (actuales - nuevosIds).forEach { eliminado ->
            db.collection(COL_CUENTAS).document(eliminado).delete()
        }
        lista.forEach { c ->
            val data = mapOf(
                "usuario" to c.usuario,
                "password" to c.password,
                "rol" to c.rol.name,
                "nombreCompleto" to c.nombreCompleto,
                "domicilioOCaseta" to c.domicilioOCaseta,
                "telefono" to c.telefono
            )
            db.collection(COL_CUENTAS).document(c.usuario).set(data, SetOptions.merge())
        }
    }

    // ==================== VISITAS / PASES ====================

    fun cargarVisitas(): List<VisitaPass> =
        dao.obtenerVisitas().map { it.toDomain() }

    fun guardarVisitas(lista: List<VisitaPass>) {
        dao.limpiarVisitas()
        dao.insertarVisitas(lista.map { VisitaPassEntity.fromDomain(it) })

        val db = firestore ?: return
        lista.forEach { v ->
            val data = mapOf(
                "id" to v.id,
                "visitanteNombre" to v.visitanteNombre,
                "placas" to v.placas,
                "vehiculoModeloColor" to v.vehiculoModeloColor,
                "domicilioDestino" to v.domicilioDestino,
                "fechaCreacion" to v.fechaCreacion,
                "fechaExpiracion" to v.fechaExpiracion,
                "tipoAcceso" to v.tipoAcceso.name,
                "esAccesoSinQr" to v.esAccesoSinQr,
                "estado" to v.estado.name,
                "horaEntrada" to v.horaEntrada,
                "horaSalida" to v.horaSalida,
                "motivoDenegacion" to v.motivoDenegacion,
                "guardiaEntradaUsuario" to v.guardiaEntradaUsuario,
                "guardiaSalidaUsuario" to v.guardiaSalidaUsuario,
                "guardiaDenegoUsuario" to v.guardiaDenegoUsuario
            )
            db.collection(COL_VISITAS).document(v.id).set(data, SetOptions.merge())
        }
    }

    // ==================== VISITANTES FRECUENTES ====================

    fun cargarFrecuentes(): List<FrequentVisitor> =
        dao.obtenerFrecuentes().map { it.toDomain() }

    fun guardarFrecuentes(lista: List<FrequentVisitor>) {
        val actuales = dao.obtenerFrecuentes().map { it.id }.toSet()
        val nuevosIds = lista.map { it.id }.toSet()
        dao.limpiarFrecuentes()
        dao.insertarFrecuentes(lista.map { FrequentVisitorEntity.fromDomain(it) })

        val db = firestore ?: return
        (actuales - nuevosIds).forEach { eliminado ->
            db.collection(COL_FRECUENTES).document(eliminado).delete()
        }
        lista.forEach { f ->
            val data = mapOf(
                "id" to f.id,
                "domicilioPropietario" to f.domicilioPropietario,
                "visitanteNombre" to f.visitanteNombre,
                "tipoAcceso" to f.tipoAcceso.name,
                "placas" to f.placas,
                "vehiculoModeloColor" to f.vehiculoModeloColor
            )
            db.collection(COL_FRECUENTES).document(f.id).set(data, SetOptions.merge())
        }
    }

    // ==================== MENSAJES CASETA ====================

    fun cargarMensajes(): List<MensajeCaseta> =
        dao.obtenerMensajes().map { it.toDomain() }

    fun guardarMensajes(lista: List<MensajeCaseta>) {
        dao.limpiarMensajes()
        dao.insertarMensajes(lista.map { MensajeCasetaEntity.fromDomain(it) })

        val db = firestore ?: return
        lista.forEach { m ->
            val data = mapOf(
                "id" to m.id,
                "hiloDepartamento" to m.hiloDepartamento,
                "remitenteRol" to m.remitenteRol.name,
                "remitenteNombre" to m.remitenteNombre,
                "guardiaAtendio" to m.guardiaAtendio,
                "contenido" to m.contenido,
                "timestamp" to m.timestamp,
                "esEmergencia" to m.esEmergencia,
                "leidoPorResidente" to m.leidoPorResidente,
                "leidoPorGuardia" to m.leidoPorGuardia
            )
            db.collection(COL_MENSAJES).document(m.id).set(data, SetOptions.merge())
        }
    }

    // ==================== INCIDENCIAS ====================

    fun cargarIncidencias(): List<Incidencia> =
        dao.obtenerIncidencias().map { it.toDomain() }

    fun guardarIncidencias(lista: List<Incidencia>) {
        dao.limpiarIncidencias()
        dao.insertarIncidencias(lista.map { IncidenciaEntity.fromDomain(it) })

        val db = firestore ?: return
        lista.forEach { inc ->
            val data = mapOf(
                "id" to inc.id,
                "passIdRelacionado" to inc.passIdRelacionado,
                "titulo" to inc.titulo,
                "observaciones" to inc.observaciones,
                "fotoUri" to inc.fotoUri,
                "timestamp" to inc.timestamp,
                "guardiaReporta" to inc.guardiaReporta,
                "guardiaUsuario" to inc.guardiaUsuario
            )
            db.collection(COL_INCIDENCIAS).document(inc.id).set(data, SetOptions.merge())
        }
    }

    // ==================== CORTES DE TURNO ====================

    fun cargarCortesTurno(): List<CorteTurnoRecord> =
        dao.obtenerCortesTurno().map { it.toDomain() }

    fun guardarCortesTurno(lista: List<CorteTurnoRecord>) {
        dao.limpiarCortesTurno()
        dao.insertarCortesTurno(lista.map { CorteTurnoEntity.fromDomain(it) })

        val db = firestore ?: return
        lista.forEach { r ->
            val data = mapOf(
                "id" to r.id,
                "guardiaUsuario" to r.guardiaUsuario,
                "guardiaNombre" to r.guardiaNombre,
                "caseta" to r.caseta,
                "fechaCierre" to r.fechaCierre,
                "totalProximas" to r.totalProximas,
                "totalEnSitio" to r.totalEnSitio,
                "totalFinalizadas" to r.totalFinalizadas,
                "totalDenegadas" to r.totalDenegadas,
                "totalIncidencias" to r.totalIncidencias,
                "resumenDetallado" to r.resumenDetallado
            )
            db.collection(COL_CORTES).document(r.id).set(data, SetOptions.merge())
        }
    }

    // ==================== SINCRONIZACIÓN EN TIEMPO REAL FIRESTORE -> ROOM ====================

    private fun escucharCambiosNube() {
        val db = firestore ?: return

        db.collection(COL_CUENTAS).addSnapshotListener { snap, _ ->
            if (snap == null || snap.isEmpty) return@addSnapshotListener
            val remotas = snap.documents.mapNotNull { d ->
                val usuario = d.getString("usuario") ?: return@mapNotNull null
                CuentaUsuarioEntity(
                    usuario = usuario,
                    password = d.getString("password") ?: "",
                    rol = runCatching {
                        UserRole.valueOf(d.getString("rol") ?: UserRole.RESIDENTE.name)
                    }.getOrDefault(UserRole.RESIDENTE),
                    nombreCompleto = d.getString("nombreCompleto") ?: "",
                    domicilioOCaseta = d.getString("domicilioOCaseta") ?: "",
                    telefono = d.getString("telefono") ?: ""
                )
            }
            if (remotas.isNotEmpty()) dao.insertarCuentas(remotas)
        }

        db.collection(COL_VISITAS).addSnapshotListener { snap, _ ->
            if (snap == null || snap.isEmpty) return@addSnapshotListener
            val remotas = snap.documents.mapNotNull { d ->
                val id = d.getString("id") ?: return@mapNotNull null
                VisitaPassEntity(
                    id = id,
                    visitanteNombre = d.getString("visitanteNombre") ?: "",
                    placas = d.getString("placas") ?: "Sin placas",
                    vehiculoModeloColor = d.getString("vehiculoModeloColor") ?: "",
                    domicilioDestino = d.getString("domicilioDestino") ?: "",
                    fechaCreacion = d.getLong("fechaCreacion") ?: 0L,
                    fechaExpiracion = d.getLong("fechaExpiracion") ?: 0L,
                    tipoAcceso = runCatching {
                        AccessType.valueOf(d.getString("tipoAcceso") ?: AccessType.VEHICULAR.name)
                    }.getOrDefault(AccessType.VEHICULAR),
                    esAccesoSinQr = d.getBoolean("esAccesoSinQr") ?: false,
                    estado = runCatching {
                        PassStatus.valueOf(d.getString("estado") ?: PassStatus.ACTIVO.name)
                    }.getOrDefault(PassStatus.ACTIVO),
                    horaEntrada = d.getLong("horaEntrada"),
                    horaSalida = d.getLong("horaSalida"),
                    motivoDenegacion = d.getString("motivoDenegacion"),
                    guardiaEntradaUsuario = d.getString("guardiaEntradaUsuario"),
                    guardiaSalidaUsuario = d.getString("guardiaSalidaUsuario"),
                    guardiaDenegoUsuario = d.getString("guardiaDenegoUsuario")
                )
            }
            if (remotas.isNotEmpty()) dao.insertarVisitas(remotas)
        }

        db.collection(COL_FRECUENTES).addSnapshotListener { snap, _ ->
            if (snap == null || snap.isEmpty) return@addSnapshotListener
            val remotas = snap.documents.mapNotNull { d ->
                val id = d.getString("id") ?: return@mapNotNull null
                FrequentVisitorEntity(
                    id = id,
                    domicilioPropietario = d.getString("domicilioPropietario") ?: "",
                    visitanteNombre = d.getString("visitanteNombre") ?: "",
                    tipoAcceso = runCatching {
                        AccessType.valueOf(d.getString("tipoAcceso") ?: AccessType.VEHICULAR.name)
                    }.getOrDefault(AccessType.VEHICULAR),
                    placas = d.getString("placas") ?: "",
                    vehiculoModeloColor = d.getString("vehiculoModeloColor") ?: ""
                )
            }
            if (remotas.isNotEmpty()) dao.insertarFrecuentes(remotas)
        }

        db.collection(COL_MENSAJES).addSnapshotListener { snap, _ ->
            if (snap == null || snap.isEmpty) return@addSnapshotListener
            val remotas = snap.documents.mapNotNull { d ->
                val id = d.getString("id") ?: return@mapNotNull null
                MensajeCasetaEntity(
                    id = id,
                    hiloDepartamento = d.getString("hiloDepartamento") ?: "",
                    remitenteRol = runCatching {
                        UserRole.valueOf(d.getString("remitenteRol") ?: UserRole.RESIDENTE.name)
                    }.getOrDefault(UserRole.RESIDENTE),
                    remitenteNombre = d.getString("remitenteNombre") ?: "",
                    guardiaAtendio = d.getString("guardiaAtendio"),
                    contenido = d.getString("contenido") ?: "",
                    timestamp = d.getLong("timestamp") ?: 0L,
                    esEmergencia = d.getBoolean("esEmergencia") ?: false,
                    leidoPorResidente = d.getBoolean("leidoPorResidente") ?: true,
                    leidoPorGuardia = d.getBoolean("leidoPorGuardia") ?: true
                )
            }
            if (remotas.isNotEmpty()) dao.insertarMensajes(remotas)
        }

        db.collection(COL_INCIDENCIAS).addSnapshotListener { snap, _ ->
            if (snap == null || snap.isEmpty) return@addSnapshotListener
            val remotas = snap.documents.mapNotNull { d ->
                val id = d.getString("id") ?: return@mapNotNull null
                IncidenciaEntity(
                    id = id,
                    passIdRelacionado = d.getString("passIdRelacionado"),
                    titulo = d.getString("titulo") ?: "",
                    observaciones = d.getString("observaciones") ?: "",
                    fotoUri = d.getString("fotoUri"),
                    timestamp = d.getLong("timestamp") ?: 0L,
                    guardiaReporta = d.getString("guardiaReporta") ?: "Caseta Principal",
                    guardiaUsuario = d.getString("guardiaUsuario") ?: ""
                )
            }
            if (remotas.isNotEmpty()) dao.insertarIncidencias(remotas)
        }

        db.collection(COL_CORTES).addSnapshotListener { snap, _ ->
            if (snap == null || snap.isEmpty) return@addSnapshotListener
            val remotas = snap.documents.mapNotNull { d ->
                val id = d.getString("id") ?: return@mapNotNull null
                CorteTurnoEntity(
                    id = id,
                    guardiaUsuario = d.getString("guardiaUsuario") ?: "",
                    guardiaNombre = d.getString("guardiaNombre") ?: "",
                    caseta = d.getString("caseta") ?: "",
                    fechaCierre = d.getLong("fechaCierre") ?: 0L,
                    totalProximas = (d.getLong("totalProximas") ?: 0L).toInt(),
                    totalEnSitio = (d.getLong("totalEnSitio") ?: 0L).toInt(),
                    totalFinalizadas = (d.getLong("totalFinalizadas") ?: 0L).toInt(),
                    totalDenegadas = (d.getLong("totalDenegadas") ?: 0L).toInt(),
                    totalIncidencias = (d.getLong("totalIncidencias") ?: 0L).toInt(),
                    resumenDetallado = d.getString("resumenDetallado") ?: ""
                )
            }
            if (remotas.isNotEmpty()) dao.insertarCortesTurno(remotas)
        }
    }

    companion object {
        private const val COL_CUENTAS = "cuentas"
        private const val COL_VISITAS = "visitas"
        private const val COL_FRECUENTES = "frecuentes"
        private const val COL_MENSAJES = "mensajes"
        private const val COL_INCIDENCIAS = "incidencias"
        private const val COL_CORTES = "cortes_turno"
    }
}