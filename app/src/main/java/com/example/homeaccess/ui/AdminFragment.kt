package com.example.homeaccess.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.homeaccess.R
import com.example.homeaccess.databinding.FragmentAdminBinding
import com.example.homeaccess.model.CuentaUsuario
import com.example.homeaccess.model.UserRole
import com.example.homeaccess.viewmodel.HomeAccessViewModel
import kotlinx.coroutines.launch

class AdminFragment : Fragment() {

    private var _binding: FragmentAdminBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeAccessViewModel by activityViewModels()

    private lateinit var adapter: AdminCuentaAdapter
    private var rolGestionado: UserRole = UserRole.RESIDENTE
    private var modoEdicion: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = AdminCuentaAdapter { cuenta ->
            cargarCuentaEnFormulario(cuenta)
        }
        binding.rvAdminCuentas.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@AdminFragment.adapter
        }

        binding.toggleTipoCuentaAdmin.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            rolGestionado = if (checkedId == R.id.btnAdminTabResidentes) {
                UserRole.RESIDENTE
            } else {
                UserRole.GUARDIA
            }
            resetearFormulario()
            actualizarListaVisible()
        }

        binding.btnAdminCancelarEdicion.setOnClickListener {
            resetearFormulario()
        }

        binding.btnAdminGuardarCuenta.setOnClickListener {
            guardarRegistro()
        }

        actualizarTextosSegunRol()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.cuentasUsuarios.collect {
                    actualizarListaVisible()
                }
            }
        }
    }

    private fun actualizarTextosSegunRol() {
        if (rolGestionado == UserRole.RESIDENTE) {
            binding.tvAdminFormTitulo.text = if (modoEdicion) {
                "Actualizar Datos de Residente"
            } else {
                "Registrar Nuevo Residente"
            }
            binding.tilAdminUsuario.hint = "Usuario / Edificio-Depto (ej. 3-401)"
            binding.tilAdminNombre.hint = "Nombre completo del titular"
            binding.tilAdminUbicacion.hint = "Domicilio completo (ej. Edif. 3 - Depto. 401)"
            binding.tvAdminListaTitulo.text = "Residentes Registrados"
        } else {
            binding.tvAdminFormTitulo.text = if (modoEdicion) {
                "Actualizar Datos de Guardia"
            } else {
                "Registrar Nuevo Guardia"
            }
            binding.tilAdminUsuario.hint = "Usuario de guardia (ej. guardia03)"
            binding.tilAdminNombre.hint = "Nombre del oficial (ej. Oficial J. Pérez)"
            binding.tilAdminUbicacion.hint = "Caseta asignada (ej. Acceso Sur)"
            binding.tvAdminListaTitulo.text = "Guardias Registrados"
        }

        binding.btnAdminGuardarCuenta.text = if (modoEdicion) {
            "Actualizar Registro"
        } else {
            "Guardar Registro"
        }
        binding.btnAdminCancelarEdicion.visibility = if (modoEdicion) View.VISIBLE else View.GONE
        binding.etAdminUsuario.isEnabled = !modoEdicion
    }

    private fun cargarCuentaEnFormulario(cuenta: CuentaUsuario) {
        modoEdicion = true
        binding.etAdminUsuario.setText(cuenta.usuario)
        binding.etAdminNombre.setText(cuenta.nombreCompleto)
        binding.etAdminUbicacion.setText(cuenta.domicilioOCaseta)
        binding.etAdminTelefono.setText(cuenta.telefono)
        binding.etAdminPassword.setText(cuenta.password)
        actualizarTextosSegunRol()
        binding.scrollAdmin.smoothScrollTo(0, 0)
    }

    private fun resetearFormulario() {
        modoEdicion = false
        binding.tilAdminUsuario.error = null
        binding.tilAdminNombre.error = null
        binding.tilAdminUbicacion.error = null
        binding.tilAdminPassword.error = null

        binding.etAdminUsuario.text?.clear()
        binding.etAdminNombre.text?.clear()
        binding.etAdminUbicacion.text?.clear()
        binding.etAdminTelefono.text?.clear()
        binding.etAdminPassword.text?.clear()
        actualizarTextosSegunRol()
    }

    private fun guardarRegistro() {
        binding.tilAdminUsuario.error = null
        binding.tilAdminNombre.error = null
        binding.tilAdminUbicacion.error = null
        binding.tilAdminPassword.error = null

        val usuario = binding.etAdminUsuario.text?.toString()?.trim().orEmpty()
        val nombre = binding.etAdminNombre.text?.toString()?.trim().orEmpty()
        val ubicacion = binding.etAdminUbicacion.text?.toString()?.trim().orEmpty()
        val telefono = binding.etAdminTelefono.text?.toString()?.trim().orEmpty()
        val password = binding.etAdminPassword.text?.toString()?.trim().orEmpty()

        var valido = true
        if (usuario.isBlank()) {
            binding.tilAdminUsuario.error = getString(R.string.error_campo_obligatorio)
            valido = false
        }
        if (nombre.isBlank()) {
            binding.tilAdminNombre.error = getString(R.string.error_campo_obligatorio)
            valido = false
        }
        if (ubicacion.isBlank()) {
            binding.tilAdminUbicacion.error = getString(R.string.error_campo_obligatorio)
            valido = false
        }
        if (password.isBlank()) {
            binding.tilAdminPassword.error = getString(R.string.error_campo_obligatorio)
            valido = false
        }
        if (!valido) return

        val cuenta = CuentaUsuario(
            usuario = usuario,
            password = password,
            rol = rolGestionado,
            nombreCompleto = nombre,
            domicilioOCaseta = ubicacion,
            telefono = telefono
        )

        val resultado = viewModel.guardarCuentaUsuario(cuenta, modoEdicion)
        resultado.onSuccess { msg ->
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
            resetearFormulario()
        }.onFailure { err ->
            binding.tilAdminUsuario.error = err.message
        }
    }

    private fun actualizarListaVisible() {
        val filtradas = viewModel.cuentasUsuarios.value.filter { it.rol == rolGestionado }
        adapter.submitList(filtradas)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}