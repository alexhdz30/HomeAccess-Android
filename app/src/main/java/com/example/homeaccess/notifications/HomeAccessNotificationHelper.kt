package com.example.homeaccess.notifications

import android.Manifest
import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.homeaccess.MainActivity

object HomeAccessNotificationHelper {

    const val CHANNEL_EMERGENCIAS = "ha_channel_emergencias"
    const val CHANNEL_ACCESOS = "ha_channel_accesos"
    const val CHANNEL_ADMIN = "ha_channel_admin"

    fun crearCanales(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val canalEmergencias = NotificationChannel(
            CHANNEL_EMERGENCIAS,
            "Emergencias y Alertas Críticas",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas de emergencia en caseta y avisos prioritarios"
            enableVibration(true)
        }

        val canalAccesos = NotificationChannel(
            CHANNEL_ACCESOS,
            "Accesos, Visitas y Chat",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Entradas, salidas, pases denegados y mensajes de caseta"
            enableVibration(true)
        }

        val canalAdmin = NotificationChannel(
            CHANNEL_ADMIN,
            "Bitácora y Cortes de Turno",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Incidencias reportadas y cierres de turno"
        }

        manager.createNotificationChannel(canalEmergencias)
        manager.createNotificationChannel(canalAccesos)
        manager.createNotificationChannel(canalAdmin)
    }

    fun mostrarNotificacion(
        context: Context,
        canalId: String,
        titulo: String,
        mensaje: String,
        esCritica: Boolean = false
    ) {
        crearCanales(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permiso = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permiso != PackageManager.PERMISSION_GRANTED) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prioridad = if (esCritica) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }

        val icono = if (esCritica) {
            R.drawable.ic_dialog_alert
        } else {
            com.example.homeaccess.R.mipmap.ic_launcher
        }

        val builder = NotificationCompat.Builder(context, canalId)
            .setSmallIcon(icono)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setPriority(prioridad)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (esCritica) {
            builder.setDefaults(NotificationCompat.DEFAULT_ALL)
        }

        val notifId = (System.currentTimeMillis() % 100000).toInt()
        NotificationManagerCompat.from(context).notify(notifId, builder.build())
    }
}