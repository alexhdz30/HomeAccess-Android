package com.example.homeaccess.ui

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.homeaccess.R
import com.example.homeaccess.databinding.FragmentLoginBinding
import com.example.homeaccess.model.UserRole
import com.example.homeaccess.viewmodel.HomeAccessViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeAccessViewModel by activityViewModels()

    private var rolSeleccionado: UserRole = UserRole.RESIDENTE

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        aplicarEstiloRol(UserRole.RESIDENTE)

        binding.toggleRolLogin.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            binding.tvErrorLogin.visibility = View.GONE
            if (checkedId == R.id.btnRolResidente) {
                aplicarEstiloRol(UserRole.RESIDENTE)
            } else {
                aplicarEstiloRol(UserRole.GUARDIA)
            }
        }

        binding.btnIngresar.setOnClickListener {
            binding.tilUsuarioLogin.error = null
            binding.tilPasswordLogin.error = null
            binding.tvErrorLogin.visibility = View.GONE

            val usuario = binding.etUsuarioLogin.text?.toString()?.trim().orEmpty()
            val password = binding.etPasswordLogin.text?.toString()?.trim().orEmpty()

            var valido = true
            if (usuario.isBlank()) {
                binding.tilUsuarioLogin.error = getString(R.string.error_campo_obligatorio)
                valido = false
            }
            if (password.isBlank()) {
                binding.tilPasswordLogin.error = getString(R.string.error_campo_obligatorio)
                valido = false
            }
            if (!valido) return@setOnClickListener

            val autenticado = viewModel.iniciarSesion(
                usuario = usuario,
                password = password,
                rolEsperado = rolSeleccionado
            )
            if (!autenticado) {
                binding.tvErrorLogin.visibility = View.VISIBLE
            }
        }

        binding.btnAbrirAdmin.setOnClickListener {
            mostrarDialogoAccesoAdmin()
        }
    }

    private fun aplicarEstiloRol(rol: UserRole) {
        val ctx = requireContext()
        rolSeleccionado = rol
        if (rol == UserRole.RESIDENTE) {
            binding.tvIndicadorRolActivo.text = "Perfil seleccionado: Residente"
            binding.tvIndicadorRolActivo.setTextColor(ContextCompat.getColor(ctx, R.color.ha_primary))
            binding.tilUsuarioLogin.hint = getString(R.string.hint_usuario_residente)
            binding.tilUsuarioLogin.setStartIconDrawable(R.drawable.ic_building)
            binding.btnIngresar.setBackgroundColor(ContextCompat.getColor(ctx, R.color.ha_primary))
        } else {
            binding.tvIndicadorRolActivo.text = "Perfil seleccionado: Guardia de Caseta"
            binding.tvIndicadorRolActivo.setTextColor(ContextCompat.getColor(ctx, R.color.ha_guard_accent))
            binding.tilUsuarioLogin.hint = getString(R.string.hint_usuario_guardia)
            binding.tilUsuarioLogin.setStartIconDrawable(R.drawable.ic_guard)
            binding.btnIngresar.setBackgroundColor(ContextCompat.getColor(ctx, R.color.ha_guard_accent))
        }
    }

    private fun mostrarDialogoAccesoAdmin() {
        val context = requireContext()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ContextCompat.getColor(context, R.color.ha_surface))
            setPadding(56, 32, 56, 16)
        }

        val inputPin = EditText(context).apply {
            hint = "Contraseña de administrador (admin123)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(ContextCompat.getColor(context, R.color.ha_text_primary))
            setHintTextColor(ContextCompat.getColor(context, R.color.ha_text_secondary))
        }
        container.addView(inputPin)

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle("Acceso Administrador")
            .setMessage("Ingresa la clave maestra para gestionar residentes y guardias:")
            .setView(container)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Entrar") { _, _ ->
                val pin = inputPin.text?.toString().orEmpty()
                if (!viewModel.iniciarSesionAdmin(usuario = "admin", password = pin)) {
                    Toast.makeText(
                        context,
                        "Clave de administrador incorrecta",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .create()

        dialog.window?.setBackgroundDrawable(
            ColorDrawable(ContextCompat.getColor(context, R.color.ha_surface))
        )
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}