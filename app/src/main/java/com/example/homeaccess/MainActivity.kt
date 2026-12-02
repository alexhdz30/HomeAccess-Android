package com.example.homeaccess

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.homeaccess.databinding.ActivityMainBinding
import com.example.homeaccess.model.UserRole
import com.example.homeaccess.model.UserSession
import com.example.homeaccess.notifications.HomeAccessNotificationHelper
import com.example.homeaccess.ui.AdminFragment
import com.example.homeaccess.ui.GuardiaFragment
import com.example.homeaccess.ui.LoginFragment
import com.example.homeaccess.ui.ResidenteFragment
import com.example.homeaccess.viewmodel.EventoEmergenteUi
import com.example.homeaccess.viewmodel.HomeAccessViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: HomeAccessViewModel by viewModels()

    private var claveSesionActual: String? = null

    private val postNotificationsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        HomeAccessNotificationHelper.crearCanales(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        HomeAccessNotificationHelper.crearCanales(this)
        solicitarPermisoNotificacionesSiAplica()

        if (savedInstanceState != null) {
            claveSesionActual = savedInstanceState.getString(KEY_CLAVE_SESION)
        }

        binding.btnCerrarSesionToolbar.setOnClickListener {
            mostrarDialogoCerrarSesion()
        }

        observarSesionYEventos()
    }

    private fun solicitarPermisoNotificacionesSiAplica() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val yaConcedido = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!yaConcedido) {
                postNotificationsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_CLAVE_SESION, claveSesionActual)
    }

    private fun observarSesionYEventos() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.usuarioActual.collect { sesion: UserSession? ->
                        actualizarInterfazPorSesion(sesion)
                    }
                }
                launch {
                    viewModel.eventoEmergente.collect { evento: EventoEmergenteUi ->
                        mostrarMensajeEmergente(evento)
                    }
                }
            }
        }
    }

    private fun mostrarMensajeEmergente(evento: EventoEmergenteUi) {
        val snackbar = Snackbar.make(binding.root, evento.mensaje, Snackbar.LENGTH_LONG)
        if (evento.esAlertaCritica) {
            snackbar.setBackgroundTint(Color.parseColor("#991B1B"))
            snackbar.setTextColor(Color.WHITE)
            snackbar.setActionTextColor(Color.parseColor("#FECACA"))
        } else {
            snackbar.setBackgroundTint(Color.parseColor("#0F172A"))
            snackbar.setTextColor(Color.WHITE)
            snackbar.setActionTextColor(Color.parseColor("#93C5FD"))
        }
        val accion = evento.etiquetaAccion
        if (!accion.isNullOrBlank()) {
            snackbar.setAction(accion) { snackbar.dismiss() }
        }
        snackbar.show()
    }

    private fun actualizarInterfazPorSesion(sesion: UserSession?) {
        val nuevaClave = if (sesion == null) {
            "SIN_SESION"
        } else {
            "${sesion.rol.name}_${sesion.nombreCompleto}"
        }

        val fragmentoActual = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        val debeReemplazarFragmento = fragmentoActual == null || claveSesionActual != nuevaClave
        claveSesionActual = nuevaClave

        when (sesion?.rol) {
            null -> {
                binding.topAppBar.visibility = View.GONE
                if (debeReemplazarFragmento) {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, LoginFragment())
                        .commit()
                }
            }

            UserRole.RESIDENTE -> {
                binding.topAppBar.visibility = View.VISIBLE
                binding.topAppBar.title = "Portal Residente"
                val domicilioTxt = sesion.domicilioAsociado.orEmpty()
                binding.topAppBar.subtitle = if (domicilioTxt.isNotBlank()) {
                    "${sesion.nombreCompleto} • $domicilioTxt"
                } else {
                    sesion.nombreCompleto
                }
                binding.topAppBar.setBackgroundColor(
                    ContextCompat.getColor(this, R.color.ha_primary)
                )
                if (debeReemplazarFragmento) {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, ResidenteFragment())
                        .commit()
                }
            }

            UserRole.GUARDIA -> {
                binding.topAppBar.visibility = View.VISIBLE
                binding.topAppBar.title = "Caseta de Vigilancia"
                val casetaTxt = sesion.domicilioAsociado.orEmpty()
                binding.topAppBar.subtitle = if (casetaTxt.isNotBlank()) {
                    "${sesion.nombreCompleto} ($casetaTxt)"
                } else {
                    sesion.nombreCompleto
                }
                binding.topAppBar.setBackgroundColor(
                    ContextCompat.getColor(this, R.color.ha_guard_accent)
                )
                if (debeReemplazarFragmento) {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, GuardiaFragment())
                        .commit()
                }
            }

            UserRole.ADMIN -> {
                binding.topAppBar.visibility = View.VISIBLE
                binding.topAppBar.title = "Panel Administrador"
                binding.topAppBar.subtitle = "Gestión de Residentes y Guardias"
                binding.topAppBar.setBackgroundColor(
                    ContextCompat.getColor(this, R.color.ha_guard_accent)
                )
                if (debeReemplazarFragmento) {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, AdminFragment())
                        .commit()
                }
            }
        }
    }

    private fun mostrarDialogoCerrarSesion() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Cerrar Sesión")
            .setMessage("¿Deseas salir de tu sesión actual en HomeAccess?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salir") { _, _ ->
                viewModel.cerrarSesion()
            }
            .show()
    }

    companion object {
        private const val KEY_CLAVE_SESION = "key_clave_sesion_activa"
    }
}