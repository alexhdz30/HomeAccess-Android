package com.example.homeaccess.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.homeaccess.R
import com.example.homeaccess.databinding.ItemCuentaAdminBinding
import com.example.homeaccess.model.CuentaUsuario
import com.example.homeaccess.model.UserRole

class AdminCuentaAdapter(
    private val onEditarClick: (CuentaUsuario) -> Unit
) : ListAdapter<CuentaUsuario, AdminCuentaAdapter.CuentaViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CuentaViewHolder {
        val binding = ItemCuentaAdminBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CuentaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CuentaViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CuentaViewHolder(
        private val binding: ItemCuentaAdminBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(cuenta: CuentaUsuario) {
            val context = binding.root.context
            binding.tvAdminItemUsuario.text = cuenta.usuario
            binding.tvAdminItemNombre.text = cuenta.nombreCompleto
            val telTxt = if (cuenta.telefono.isNotBlank()) " • Tel: ${cuenta.telefono}" else ""
            binding.tvAdminItemUbicacion.text = "${cuenta.domicilioOCaseta}$telTxt"

            val badgeColor = if (cuenta.rol == UserRole.RESIDENTE) {
                R.color.ha_primary
            } else {
                R.color.ha_guard_accent
            }
            binding.tvAdminItemUsuario.setBackgroundColor(
                ContextCompat.getColor(context, badgeColor)
            )

            binding.btnAdminEditarCuenta.setOnClickListener {
                onEditarClick(cuenta)
            }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<CuentaUsuario>() {
            override fun areItemsTheSame(oldItem: CuentaUsuario, newItem: CuentaUsuario): Boolean {
                return oldItem.usuario == newItem.usuario
            }

            override fun areContentsTheSame(oldItem: CuentaUsuario, newItem: CuentaUsuario): Boolean {
                return oldItem == newItem
            }
        }
    }
}