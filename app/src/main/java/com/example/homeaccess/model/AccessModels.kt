package com.example.homeaccess.model

import java.util.concurrent.TimeUnit

enum class UserRole {
    RESIDENTE,
    GUARDIA,
    ADMIN
}

enum class AccessType(val etiqueta: String, val requiereVehiculo: Boolean) {
    VEHICULAR("Automóvil", true),
    MOTOCICLETA("Motocicleta", true),
    PEATONAL("Peatonal", false),
    DELIVERY("Delivery / Paquetería", false)
}

enum class PassStatus(val etiqueta: String) {
    ACTIVO("Activo"),
    EN_SITIO("En sitio"),
    FINALIZADO("Salida confirmada"),
    VENCIDO("Vencido"),
    CANCELADO("Cancelado"),
    DENEGADO("Denegado")
}

data class UserSession(
    val rol: UserRole,
    val usuario: String,
    val nombreCompleto: String,
    val domicilioAsociado: String?,
    val telefono: String? = null
)

data class CuentaUsuario(
    val usuario: String,
    val password: String,
    val rol: UserRole,
    val nombreCompleto: String,
    val domicilioOCaseta: String,
    val telefono: String
)

data class VisitaPass(
    val id: String,
    val visitanteNombre: String,
    val placas: String,
    val vehiculoModeloColor: String,
    val domicilioDestino: String,
    val fechaCreacion: Long,
    val fechaExpiracion: Long,
    val tipoAcceso: AccessType = AccessType.VEHICULAR,
    val esAccesoSinQr: Boolean = false,
    val estado: PassStatus = PassStatus.ACTIVO,
    val horaEntrada: Long? = null,
    val horaSalida: Long? = null,
    val motivoDenegacion: String? = null,
    val guardiaEntradaUsuario: String? = null,
    val guardiaSalidaUsuario: String? = null,
    val guardiaDenegoUsuario: String? = null
) {
    fun obtenerEstadoActual(ahora: Long = System.currentTimeMillis()): PassStatus {
        return if (estado == PassStatus.ACTIVO && ahora > fechaExpiracion) {
            PassStatus.VENCIDO
        } else {
            estado
        }
    }

    fun tieneEstanciaExcedida(ahora: Long = System.currentTimeMillis()): Boolean {
        return estado == PassStatus.EN_SITIO && ahora > fechaExpiracion
    }
}

data class FrequentVisitor(
    val id: String,
    val domicilioPropietario: String,
    val visitanteNombre: String,
    val tipoAcceso: AccessType,
    val placas: String,
    val vehiculoModeloColor: String
)

data class MensajeCaseta(
    val id: String,
    val hiloDepartamento: String,
    val remitenteRol: UserRole,
    val remitenteNombre: String,
    val guardiaAtendio: String? = null,
    val contenido: String,
    val timestamp: Long,
    val esEmergencia: Boolean = false,
    val leidoPorResidente: Boolean = true,
    val leidoPorGuardia: Boolean = true
)

data class Incidencia(
    val id: String,
    val passIdRelacionado: String?,
    val titulo: String,
    val observaciones: String,
    val fotoUri: String?,
    val timestamp: Long,
    val guardiaReporta: String = "Caseta Principal",
    val guardiaUsuario: String = ""
)

data class CorteTurnoRecord(
    val id: String,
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
)

sealed class ScanValidationResult {
    data class AccesoPermitidoEntrada(val pass: VisitaPass) : ScanValidationResult()
    data class AccesoPermitidoSalida(val pass: VisitaPass) : ScanValidationResult()
    data class AccesoDenegado(val motivo: String, val pass: VisitaPass? = null) : ScanValidationResult()
}

object DemoSeedData {
    fun cuentasIniciales(): List<CuentaUsuario> = listOf(
        CuentaUsuario(
            usuario = "7-302",
            password = "1234",
            rol = UserRole.RESIDENTE,
            nombreCompleto = "Alexander Hernández",
            domicilioOCaseta = "Edif. 7 - Depto. 302",
            telefono = "5512345678"
        ),
        CuentaUsuario(
            usuario = "4-105",
            password = "1234",
            rol = UserRole.RESIDENTE,
            nombreCompleto = "Carlos Mendoza",
            domicilioOCaseta = "Edif. 4 - Depto. 105",
            telefono = "5587654321"
        ),
        CuentaUsuario(
            usuario = "2-201",
            password = "1234",
            rol = UserRole.RESIDENTE,
            nombreCompleto = "Laura Sánchez",
            domicilioOCaseta = "Edif. 2 - Depto. 201",
            telefono = "5544332211"
        ),
        CuentaUsuario(
            usuario = "guardia01",
            password = "caseta123",
            rol = UserRole.GUARDIA,
            nombreCompleto = "Oficial R. Ramírez",
            domicilioOCaseta = "Caseta Principal",
            telefono = "5500112233"
        ),
        CuentaUsuario(
            usuario = "guardia02",
            password = "caseta123",
            rol = UserRole.GUARDIA,
            nombreCompleto = "Oficial M. Torres",
            domicilioOCaseta = "Acceso Norte",
            telefono = "5500112244"
        )
    )

    fun visitasIniciales(): List<VisitaPass> {
        val ahora = System.currentTimeMillis()
        return listOf(
            VisitaPass(
                id = "HA-DEMO01",
                visitanteNombre = "Carlos Mendoza",
                placas = "NJM-482-A",
                vehiculoModeloColor = "Nissan Versa Blanco",
                domicilioDestino = "Edif. 7 - Depto. 302",
                fechaCreacion = ahora - TimeUnit.MINUTES.toMillis(30),
                fechaExpiracion = ahora + TimeUnit.HOURS.toMillis(6),
                tipoAcceso = AccessType.VEHICULAR,
                estado = PassStatus.ACTIVO
            ),
            VisitaPass(
                id = "HA-EXP002",
                visitanteNombre = "Sofía Ramírez",
                placas = "PXY-910-B",
                vehiculoModeloColor = "Mazda 3 Gris",
                domicilioDestino = "Edif. 7 - Depto. 302",
                fechaCreacion = ahora - TimeUnit.HOURS.toMillis(10),
                fechaExpiracion = ahora - TimeUnit.HOURS.toMillis(2),
                tipoAcceso = AccessType.VEHICULAR,
                estado = PassStatus.ACTIVO
            )
        )
    }

    fun frecuentesIniciales(): List<FrequentVisitor> = listOf(
        FrequentVisitor(
            id = "FAV-01",
            domicilioPropietario = "Edif. 7 - Depto. 302",
            visitanteNombre = "Itzayana Ortega",
            tipoAcceso = AccessType.VEHICULAR,
            placas = "ITZ-702-A",
            vehiculoModeloColor = "Volkswagen Polo Rojo"
        ),
        FrequentVisitor(
            id = "FAV-02",
            domicilioPropietario = "Edif. 7 - Depto. 302",
            visitanteNombre = "Ángel Morales",
            tipoAcceso = AccessType.MOTOCICLETA,
            placas = "MTO-250-B",
            vehiculoModeloColor = "Vento Workman 250 Negra"
        )
    )

    fun mensajesIniciales(): List<MensajeCaseta> {
        val ahora = System.currentTimeMillis()
        return listOf(
            MensajeCaseta(
                id = "MSG-01",
                hiloDepartamento = "Edif. 7 - Depto. 302",
                remitenteRol = UserRole.RESIDENTE,
                remitenteNombre = "Alexander Hernández (7-302)",
                contenido = "Buenas tardes, mi visita llegará en 15 minutos en un Nissan Versa Blanco.",
                timestamp = ahora - TimeUnit.MINUTES.toMillis(20),
                leidoPorResidente = true,
                leidoPorGuardia = true
            ),
            MensajeCaseta(
                id = "MSG-02",
                hiloDepartamento = "Edif. 7 - Depto. 302",
                remitenteRol = UserRole.GUARDIA,
                remitenteNombre = "Caseta Principal",
                guardiaAtendio = "Oficial R. Ramírez (guardia01)",
                contenido = "Enterado, ya tenemos el pase HA-DEMO01 en sistema para darle acceso rápido.",
                timestamp = ahora - TimeUnit.MINUTES.toMillis(18),
                leidoPorResidente = false,
                leidoPorGuardia = true
            )
        )
    }
}