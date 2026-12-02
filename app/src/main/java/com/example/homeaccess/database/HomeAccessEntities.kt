package com.example.homeaccess.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.homeaccess.model.AccessType
import com.example.homeaccess.model.CorteTurnoRecord
import com.example.homeaccess.model.CuentaUsuario
import com.example.homeaccess.model.FrequentVisitor
import com.example.homeaccess.model.Incidencia
import com.example.homeaccess.model.MensajeCaseta
import com.example.homeaccess.model.PassStatus
import com.example.homeaccess.model.UserRole
import com.example.homeaccess.model.VisitaPass

@Entity(tableName = "cuentas_usuarios")
data class CuentaUsuarioEntity(
    @PrimaryKey val usuario: String,
    val password: String,
    val rol: UserRole,
    val nombreCompleto: String,
    val domicilioOCaseta: String,
    val telefono: String
) {
    fun toDomain() = CuentaUsuario(
        usuario = usuario,
        password = password,
        rol = rol,
        nombreCompleto = nombreCompleto,
        domicilioOCaseta = domicilioOCaseta,
        telefono = telefono
    )

    companion object {
        fun fromDomain(m: CuentaUsuario) = CuentaUsuarioEntity(
            usuario = m.usuario,
            password = m.password,
            rol = m.rol,
            nombreCompleto = m.nombreCompleto,
            domicilioOCaseta = m.domicilioOCaseta,
            telefono = m.telefono
        )
    }
}

@Entity(tableName = "visitas_passes")
data class VisitaPassEntity(
    @PrimaryKey val id: String,
    val visitanteNombre: String,
    val placas: String,
    val vehiculoModeloColor: String,
    val domicilioDestino: String,
    val fechaCreacion: Long,
    val fechaExpiracion: Long,
    val tipoAcceso: AccessType,
    val esAccesoSinQr: Boolean,
    val estado: PassStatus,
    val horaEntrada: Long?,
    val horaSalida: Long?,
    val motivoDenegacion: String?,
    val guardiaEntradaUsuario: String?,
    val guardiaSalidaUsuario: String?,
    val guardiaDenegoUsuario: String?
) {
    fun toDomain() = VisitaPass(
        id = id,
        visitanteNombre = visitanteNombre,
        placas = placas,
        vehiculoModeloColor = vehiculoModeloColor,
        domicilioDestino = domicilioDestino,
        fechaCreacion = fechaCreacion,
        fechaExpiracion = fechaExpiracion,
        tipoAcceso = tipoAcceso,
        esAccesoSinQr = esAccesoSinQr,
        estado = estado,
        horaEntrada = horaEntrada,
        horaSalida = horaSalida,
        motivoDenegacion = motivoDenegacion,
        guardiaEntradaUsuario = guardiaEntradaUsuario,
        guardiaSalidaUsuario = guardiaSalidaUsuario,
        guardiaDenegoUsuario = guardiaDenegoUsuario
    )

    companion object {
        fun fromDomain(m: VisitaPass) = VisitaPassEntity(
            id = m.id,
            visitanteNombre = m.visitanteNombre,
            placas = m.placas,
            vehiculoModeloColor = m.vehiculoModeloColor,
            domicilioDestino = m.domicilioDestino,
            fechaCreacion = m.fechaCreacion,
            fechaExpiracion = m.fechaExpiracion,
            tipoAcceso = m.tipoAcceso,
            esAccesoSinQr = m.esAccesoSinQr,
            estado = m.estado,
            horaEntrada = m.horaEntrada,
            horaSalida = m.horaSalida,
            motivoDenegacion = m.motivoDenegacion,
            guardiaEntradaUsuario = m.guardiaEntradaUsuario,
            guardiaSalidaUsuario = m.guardiaSalidaUsuario,
            guardiaDenegoUsuario = m.guardiaDenegoUsuario
        )
    }
}

@Entity(tableName = "visitantes_frecuentes")
data class FrequentVisitorEntity(
    @PrimaryKey val id: String,
    val domicilioPropietario: String,
    val visitanteNombre: String,
    val tipoAcceso: AccessType,
    val placas: String,
    val vehiculoModeloColor: String
) {
    fun toDomain() = FrequentVisitor(
        id = id,
        domicilioPropietario = domicilioPropietario,
        visitanteNombre = visitanteNombre,
        tipoAcceso = tipoAcceso,
        placas = placas,
        vehiculoModeloColor = vehiculoModeloColor
    )

    companion object {
        fun fromDomain(m: FrequentVisitor) = FrequentVisitorEntity(
            id = m.id,
            domicilioPropietario = m.domicilioPropietario,
            visitanteNombre = m.visitanteNombre,
            tipoAcceso = m.tipoAcceso,
            placas = m.placas,
            vehiculoModeloColor = m.vehiculoModeloColor
        )
    }
}

@Entity(tableName = "mensajes_caseta")
data class MensajeCasetaEntity(
    @PrimaryKey val id: String,
    val hiloDepartamento: String,
    val remitenteRol: UserRole,
    val remitenteNombre: String,
    val guardiaAtendio: String?,
    val contenido: String,
    val timestamp: Long,
    val esEmergencia: Boolean,
    val leidoPorResidente: Boolean,
    val leidoPorGuardia: Boolean
) {
    fun toDomain() = MensajeCaseta(
        id = id,
        hiloDepartamento = hiloDepartamento,
        remitenteRol = remitenteRol,
        remitenteNombre = remitenteNombre,
        guardiaAtendio = guardiaAtendio,
        contenido = contenido,
        timestamp = timestamp,
        esEmergencia = esEmergencia,
        leidoPorResidente = leidoPorResidente,
        leidoPorGuardia = leidoPorGuardia
    )

    companion object {
        fun fromDomain(m: MensajeCaseta) = MensajeCasetaEntity(
            id = m.id,
            hiloDepartamento = m.hiloDepartamento,
            remitenteRol = m.remitenteRol,
            remitenteNombre = m.remitenteNombre,
            guardiaAtendio = m.guardiaAtendio,
            contenido = m.contenido,
            timestamp = m.timestamp,
            esEmergencia = m.esEmergencia,
            leidoPorResidente = m.leidoPorResidente,
            leidoPorGuardia = m.leidoPorGuardia
        )
    }
}

@Entity(tableName = "incidencias_turno")
data class IncidenciaEntity(
    @PrimaryKey val id: String,
    val passIdRelacionado: String?,
    val titulo: String,
    val observaciones: String,
    val fotoUri: String?,
    val timestamp: Long,
    val guardiaReporta: String,
    val guardiaUsuario: String
) {
    fun toDomain() = Incidencia(
        id = id,
        passIdRelacionado = passIdRelacionado,
        titulo = titulo,
        observaciones = observaciones,
        fotoUri = fotoUri,
        timestamp = timestamp,
        guardiaReporta = guardiaReporta,
        guardiaUsuario = guardiaUsuario
    )

    companion object {
        fun fromDomain(m: Incidencia) = IncidenciaEntity(
            id = m.id,
            passIdRelacionado = m.passIdRelacionado,
            titulo = m.titulo,
            observaciones = m.observaciones,
            fotoUri = m.fotoUri,
            timestamp = m.timestamp,
            guardiaReporta = m.guardiaReporta,
            guardiaUsuario = m.guardiaUsuario
        )
    }
}

@Entity(tableName = "cortes_turno")
data class CorteTurnoEntity(
    @PrimaryKey val id: String,
    val guardiaUsuario: String,
    val guardiaNombre: String,
    val caseta: String,
    val fechaCierre: Long,
    val totalProximas: Int,
    val totalEnSitio: Int,
    val totalFinalizadas: Int,
    val totalDenegadas: Int,
    val totalIncidencias: Int,
    val resumenDetallado: String
) {
    fun toDomain() = CorteTurnoRecord(
        id = id,
        guardiaUsuario = guardiaUsuario,
        guardiaNombre = guardiaNombre,
        caseta = caseta,
        fechaCierre = fechaCierre,
        totalProximas = totalProximas,
        totalEnSitio = totalEnSitio,
        totalFinalizadas = totalFinalizadas,
        totalDenegadas = totalDenegadas,
        totalIncidencias = totalIncidencias,
        resumenDetallado = resumenDetallado
    )

    companion object {
        fun fromDomain(m: CorteTurnoRecord) = CorteTurnoEntity(
            id = m.id,
            guardiaUsuario = m.guardiaUsuario,
            guardiaNombre = m.guardiaNombre,
            caseta = m.caseta,
            fechaCierre = m.fechaCierre,
            totalProximas = m.totalProximas,
            totalEnSitio = m.totalEnSitio,
            totalFinalizadas = m.totalFinalizadas,
            totalDenegadas = m.totalDenegadas,
            totalIncidencias = m.totalIncidencias,
            resumenDetallado = m.resumenDetallado
        )
    }
}