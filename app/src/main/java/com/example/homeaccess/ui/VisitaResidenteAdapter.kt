package com.example.homeaccess.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.homeaccess.R
import com.example.homeaccess.databinding.ItemVisitaResidenteBinding
import com.example.homeaccess.model.PassStatus
import com.example.homeaccess.model.VisitaPass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VisitaResidenteAdapter(
    private val onVerQrClick: (VisitaPass) -> Unit,
    private val onCancelarClick: (VisitaPass) -> Unit,
    private val onRepetirClick: (VisitaPass) -> Unit
) : ListAdapter<VisitaPass, VisitaResidenteAdapter.VisitaViewHolder>(DiffCallback) {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VisitaViewHolder {
        val binding = ItemVisitaResidenteBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VisitaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VisitaViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VisitaViewHolder(
        private val binding: ItemVisitaResidenteBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(pass: VisitaPass) {
            val estadoReal = pass.obtenerEstadoActual()
            val context = binding.root.context

            binding.tvItemVisitante.text = pass.visitanteNombre
            binding.tvItemPassId.text = "ID: ${pass.id}"
            binding.tvItemTipoAcceso.text = pass.tipoAcceso.etiqueta
            binding.tvItemVehiculo.text = if (pass.tipoAcceso.requiereVehiculo) {
                "${pass.vehiculoModeloColor} • Placas: ${pass.placas}"
            } else {
                pass.vehiculoModeloColor
            }
            binding.tvItemDomicilio.text = "Destino: ${pass.domicilioDestino}"

            when (estadoReal) {
                PassStatus.ACTIVO -> {
                    aplicarBadge(R.color.ha_success_bg, R.color.ha_success, "Activo")
                    binding.tvItemVigencia.text =
                        "Válido hasta: ${dateFormat.format(Date(pass.fechaExpiracion))}"
                    binding.btnItemVerQr.visibility = View.VISIBLE
                    binding.btnItemCancelar.visibility = View.VISIBLE
                    binding.btnItemRepetir.visibility = View.GONE
                }
                PassStatus.EN_SITIO -> {
                    aplicarBadge(R.color.ha_info_bg, R.color.ha_info, "En sitio")
                    val ent = pass.horaEntrada?.let { dateFormat.format(Date(it)) } ?: "-"
                    binding.tvItemVigencia.text =
                        "Ingresó: $ent • Vence: ${dateFormat.format(Date(pass.fechaExpiracion))}"
                    binding.btnItemVerQr.visibility = View.VISIBLE
                    binding.btnItemCancelar.visibility = View.GONE
                    binding.btnItemRepetir.visibility = View.GONE
                }
                PassStatus.FINALIZADO -> {
                    aplicarBadge(R.color.ha_neutral_bg, R.color.ha_neutral, "Salida confirmada")
                    val ent = pass.horaEntrada?.let { dateFormat.format(Date(it)) } ?: "-"
                    val sal = pass.horaSalida?.let { dateFormat.format(Date(it)) } ?: "-"
                    binding.tvItemVigencia.text = "Entró: $ent • Salió: $sal"
                    binding.btnItemVerQr.visibility = View.GONE
                    binding.btnItemCancelar.visibility = View.GONE
                    binding.btnItemRepetir.visibility = View.VISIBLE
                }
                PassStatus.DENEGADO -> {
                    aplicarBadge(R.color.ha_error_bg, R.color.ha_error, "Denegado")
                    binding.tvItemVigencia.text =
                        "Rechazado en caseta: ${pass.motivoDenegacion ?: "Sin detalle"}"
                    binding.btnItemVerQr.visibility = View.GONE
                    binding.btnItemCancelar.visibility = View.GONE
                    binding.btnItemRepetir.visibility = View.VISIBLE
                }
                PassStatus.CANCELADO -> {
                    aplicarBadge(R.color.ha_error_bg, R.color.ha_error, "Cancelado")
                    binding.tvItemVigencia.text = "Cancelado por el residente"
                    binding.btnItemVerQr.visibility = View.GONE
                    binding.btnItemCancelar.visibility = View.GONE
                    binding.btnItemRepetir.visibility = View.VISIBLE
                }
                PassStatus.VENCIDO -> {
                    aplicarBadge(R.color.ha_warning_bg, R.color.ha_warning, "Vencido")
                    binding.tvItemVigencia.text =
                        "Expiró: ${dateFormat.format(Date(pass.fechaExpiracion))}"
                    binding.btnItemVerQr.visibility = View.GONE
                    binding.btnItemCancelar.visibility = View.GONE
                    binding.btnItemRepetir.visibility = View.VISIBLE
                }
            }

            binding.btnItemVerQr.setOnClickListener { onVerQrClick(pass) }
            binding.btnItemCancelar.setOnClickListener { onCancelarClick(pass) }
            binding.btnItemRepetir.setOnClickListener { onRepetirClick(pass) }
        }

        private fun aplicarBadge(bgColorRes: Int, textColorRes: Int, texto: String) {
            val context = binding.root.context
            binding.tvItemEstado.text = texto
            binding.tvItemEstado.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, bgColorRes))
            binding.tvItemEstado.setTextColor(ContextCompat.getColor(context, textColorRes))
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<VisitaPass>() {
            override fun areItemsTheSame(oldItem: VisitaPass, newItem: VisitaPass): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: VisitaPass, newItem: VisitaPass): Boolean {
                return oldItem == newItem
            }
        }
    }
}