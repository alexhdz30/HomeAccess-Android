package com.example.homeaccess.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface HomeAccessDao {

    // Cuentas
    @Query("SELECT * FROM cuentas_usuarios")
    fun obtenerCuentas(): List<CuentaUsuarioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertarCuentas(lista: List<CuentaUsuarioEntity>)

    @Query("DELETE FROM cuentas_usuarios")
    fun limpiarCuentas()

    // Visitas / Pases QR
    @Query("SELECT * FROM visitas_passes")
    fun obtenerVisitas(): List<VisitaPassEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertarVisitas(lista: List<VisitaPassEntity>)

    @Query("DELETE FROM visitas_passes")
    fun limpiarVisitas()

    // Visitantes Frecuentes
    @Query("SELECT * FROM visitantes_frecuentes")
    fun obtenerFrecuentes(): List<FrequentVisitorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertarFrecuentes(lista: List<FrequentVisitorEntity>)

    @Query("DELETE FROM visitantes_frecuentes")
    fun limpiarFrecuentes()

    // Mensajes Caseta
    @Query("SELECT * FROM mensajes_caseta")
    fun obtenerMensajes(): List<MensajeCasetaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertarMensajes(lista: List<MensajeCasetaEntity>)

    @Query("DELETE FROM mensajes_caseta")
    fun limpiarMensajes()

    // Incidencias
    @Query("SELECT * FROM incidencias_turno")
    fun obtenerIncidencias(): List<IncidenciaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertarIncidencias(lista: List<IncidenciaEntity>)

    @Query("DELETE FROM incidencias_turno")
    fun limpiarIncidencias()

    // Cortes de Turno
    @Query("SELECT * FROM cortes_turno")
    fun obtenerCortesTurno(): List<CorteTurnoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertarCortesTurno(lista: List<CorteTurnoEntity>)

    @Query("DELETE FROM cortes_turno")
    fun limpiarCortesTurno()
}