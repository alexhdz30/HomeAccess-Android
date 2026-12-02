package com.example.homeaccess.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.homeaccess.R
import com.example.homeaccess.databinding.ItemVisitaGuardiaBinding
import com.example.homeaccess.model.PassStatus
import com.example.homeaccess.model.VisitaPass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VisitaGuardiaAdapter(
    private val onValidarPassClick: (VisitaPass) -> Unit,
    private val onDenegarPassClick: (VisitaPass) -> Unit,
    private val onLlamarResidenteClick: (VisitaPass) -> Unit,
    private val onReportarIncidenciaClick: (VisitaPass) -> Unit
) : ListAdapter<VisitaPass, VisitaGuardiaAdapter.GuardiaVisitaViewHolder>(DiffCallback) {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    // Guarda el ID del pase y qué acción está esperando confirmación ("DENEGAR" o "ACCION")
    private var pasePendienteConfirmacionId: String? = null
    private var accionPendienteConfirmacion: String? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GuardiaVisitaViewHolder {
        val binding = ItemVisitaGuardiaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GuardiaVisitaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GuardiaVisitaViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    private fun limpiarConfirmacion() {
        pasePendienteConfirmacionId = null
        accionPendienteConfirmacion = null
        notifyDataSetChanged()
    }

    inner class GuardiaVisitaViewHolder(
        private val binding: ItemVisitaGuardiaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(pass: VisitaPass) {
            val estadoReal = pass.obtenerEstadoActual()
            val context = binding.root.context
            val density = context.resources.displayMetrics.density

            val esEstePasePendiente = pasePendienteConfirmacionId == pass.id
            val confirmandoDenegar = esEstePasePendiente && accionPendienteConfirmacion == "DENEGAR"
            val confirmandoAccion = esEstePasePendiente && accionPendienteConfirmacion == "ACCION"

            binding.cardVisitaGuardiaItem.setCardBackgroundColor(
                ContextCompat.getColor(context, R.color.ha_surface_tinted)
            )
            binding.cardVisitaGuardiaItem.strokeColor =
                ContextCompat.getColor(context, R.color.ha_outline_light)
            binding.cardVisitaGuardiaItem.strokeWidth = (1 * density).toInt()

            val etiquetaSinQr = if (pass.esAccesoSinQr) " • Sin QR" else ""
            binding.tvGuardiaItemPlacas.text = pass.placas
            binding.tvGuardiaItemPassId.text = "${pass.id} • ${pass.tipoAcceso.etiqueta}$etiquetaSinQr"
            binding.tvGuardiaItemVisitante.text = pass.visitanteNombre
            binding.tvGuardiaItemVehiculoDestino.text =
                "${pass.vehiculoModeloColor}  •  Destino: ${pass.domicilioDestino}"

            // Resetear estilo base del botón Denegar
            val colorRojo = ContextCompat.getColor(context, R.color.ha_error)
            binding.btnGuardiaItemDenegar.text = "Denegar"
            binding.btnGuardiaItemDenegar.backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
            binding.btnGuardiaItemDenegar.setTextColor(colorRojo)
            binding.btnGuardiaItemDenegar.strokeColor = ColorStateList.valueOf(colorRojo)

            when (estadoReal) {
                PassStatus.ACTIVO -> {
                    aplicarBadge(R.color.ha_success_bg, R.color.ha_success, "Próxima")
                    binding.tvGuardiaItemHorario.setTextColor(
                        ContextCompat.getColor(context, R.color.ha_success)
                    )
                    binding.tvGuardiaItemHorario.text =
                        "Vigencia hasta: ${dateFormat.format(Date(pass.fechaExpiracion))}"

                    binding.btnGuardiaItemLlamar.visibility = View.VISIBLE
                    binding.btnGuardiaItemLlamar.setOnClickListener {
                        limpiarConfirmacion()
                        onLlamarResidenteClick(pass)
                    }

                    binding.btnGuardiaItemDenegar.visibility = View.VISIBLE
                    if (confirmandoDenegar) {
                        binding.btnGuardiaItemDenegar.text = "¿Denegar?"
                        binding.btnGuardiaItemDenegar.backgroundTintList =
                            ColorStateList.valueOf(Color.parseColor("#B91C1C"))
                        binding.btnGuardiaItemDenegar.setTextColor(Color.WHITE)
                        binding.btnGuardiaItemDenegar.strokeColor =
                            ColorStateList.valueOf(Color.parseColor("#991B1B"))
                    }
                    binding.btnGuardiaItemDenegar.setOnClickListener {
                        if (confirmandoDenegar) {
                            pasePendienteConfirmacionId = null
                            accionPendienteConfirmacion = null
                            onDenegarPassClick(pass)
                        } else {
                            pasePendienteConfirmacionId = pass.id
                            accionPendienteConfirmacion = "DENEGAR"
                            notifyDataSetChanged()
                        }
                    }

                    val colorVerde = ContextCompat.getColor(context, R.color.ha_success)
                    if (confirmandoAccion) {
                        binding.btnGuardiaItemAccion.text = "¿Dar entrada?"
                        binding.btnGuardiaItemAccion.backgroundTintList =
                            ColorStateList.valueOf(Color.parseColor("#15803D"))
                        binding.btnGuardiaItemAccion.setTextColor(Color.WHITE)
                        binding.btnGuardiaItemAccion.strokeColor =
                            ColorStateList.valueOf(Color.parseColor("#14532D"))
                    } else {
                        binding.btnGuardiaItemAccion.text = "Entrada"
                        binding.btnGuardiaItemAccion.backgroundTintList =
                            ColorStateList.valueOf(Color.TRANSPARENT)
                        binding.btnGuardiaItemAccion.setTextColor(colorVerde)
                        binding.btnGuardiaItemAccion.strokeColor = ColorStateList.valueOf(colorVerde)
                    }
                    binding.btnGuardiaItemAccion.setOnClickListener {
                        if (confirmandoAccion) {
                            pasePendienteConfirmacionId = null
                            accionPendienteConfirmacion = null
                            onValidarPassClick(pass)
                        } else {
                            pasePendienteConfirmacionId = pass.id
                            accionPendienteConfirmacion = "ACCION"
                            notifyDataSetChanged()
                        }
                    }
                }

                PassStatus.EN_SITIO -> {
                    val excedida = pass.tieneEstanciaExcedida()
                    val entradaTxt = pass.horaEntrada?.let { dateFormat.format(Date(it)) } ?: "-"

                    if (excedida) {
                        aplicarBadge(R.color.ha_warning_bg, R.color.ha_warning, "Vigencia excedida")
                        binding.cardVisitaGuardiaItem.setCardBackgroundColor(
                            ContextCompat.getColor(context, R.color.ha_warning_bg)
                        )
                        binding.cardVisitaGuardiaItem.strokeColor =
                            ContextCompat.getColor(context, R.color.ha_warning)
                        binding.cardVisitaGuardiaItem.strokeWidth = (2 * density).toInt()

                        binding.tvGuardiaItemHorario.setTextColor(
                            ContextCompat.getColor(context, R.color.ha_warning)
                        )
                        binding.tvGuardiaItemHorario.text =
                            "ALERTA: Tiempo vencido (${dateFormat.format(Date(pass.fechaExpiracion))}) • Entró: $entradaTxt"
                    } else {
                        aplicarBadge(R.color.ha_info_bg, R.color.ha_info, "En uso")
                        binding.tvGuardiaItemHorario.setTextColor(
                            ContextCompat.getColor(context, R.color.ha_info)
                        )
                        binding.tvGuardiaItemHorario.text =
                            "Ingresó: $entradaTxt  •  Vence: ${dateFormat.format(Date(pass.fechaExpiracion))}"
                    }

                    binding.btnGuardiaItemLlamar.visibility = View.VISIBLE
                    binding.btnGuardiaItemLlamar.setOnClickListener {
                        limpiarConfirmacion()
                        onLlamarResidenteClick(pass)
                    }

                    binding.btnGuardiaItemDenegar.visibility = View.GONE

                    val colorInfo = ContextCompat.getColor(context, R.color.ha_info)
                    if (confirmandoAccion) {
                        binding.btnGuardiaItemAccion.text = "¿Salida?"
                        binding.btnGuardiaItemAccion.backgroundTintList =
                            ColorStateList.valueOf(Color.parseColor("#1D4ED8"))
                        binding.btnGuardiaItemAccion.setTextColor(Color.WHITE)
                        binding.btnGuardiaItemAccion.strokeColor =
                            ColorStateList.valueOf(Color.parseColor("#1E3A8A"))
                    } else {
                        binding.btnGuardiaItemAccion.text = "Salida"
                        binding.btnGuardiaItemAccion.backgroundTintList =
                            ColorStateList.valueOf(Color.TRANSPARENT)
                        binding.btnGuardiaItemAccion.setTextColor(colorInfo)
                        binding.btnGuardiaItemAccion.strokeColor = ColorStateList.valueOf(colorInfo)
                    }
                    binding.btnGuardiaItemAccion.setOnClickListener {
                        if (confirmandoAccion) {
                            pasePendienteConfirmacionId = null
                            accionPendienteConfirmacion = null
                            onValidarPassClick(pass)
                        } else {
                            pasePendienteConfirmacionId = pass.id
                            accionPendienteConfirmacion = "ACCION"
                            notifyDataSetChanged()
                        }
                    }
                }

                PassStatus.FINALIZADO -> {
                    aplicarBadge(R.color.ha_neutral_bg, R.color.ha_neutral, "Salida confirmada")
                    val entradaTxt = pass.horaEntrada?.let { dateFormat.format(Date(it)) } ?: "-"
                    val salidaTxt = pass.horaSalida?.let { dateFormat.format(Date(it)) } ?: "-"
                    binding.tvGuardiaItemHorario.setTextColor(
                        ContextCompat.getColor(context, R.color.ha_text_secondary)
                    )
                    binding.tvGuardiaItemHorario.text = "Entró: $entradaTxt  •  Salió: $salidaTxt"

                    binding.btnGuardiaItemLlamar.visibility = View.GONE
                    binding.btnGuardiaItemDenegar.visibility = View.GONE
                    configurarBotonReportar(pass)
                }

                PassStatus.DENEGADO -> {
                    aplicarBadge(R.color.ha_error_bg, R.color.ha_error, "Denegada")
                    binding.tvGuardiaItemHorario.setTextColor(
                        ContextCompat.getColor(context, R.color.ha_error)
                    )
                    binding.tvGuardiaItemHorario.text =
                        "Motivo: ${pass.motivoDenegacion ?: "Rechazado en caseta"}"

                    binding.btnGuardiaItemLlamar.visibility = View.GONE
                    binding.btnGuardiaItemDenegar.visibility = View.GONE
                    configurarBotonReportar(pass)
                }

                PassStatus.CANCELADO -> {
                    aplicarBadge(R.color.ha_error_bg, R.color.ha_error, "Cancelada")
                    binding.tvGuardiaItemHorario.setTextColor(
                        ContextCompat.getColor(context, R.color.ha_error)
                    )
                    binding.tvGuardiaItemHorario.text =
                        "Autorización cancelada por el residente"

                    binding.btnGuardiaItemLlamar.visibility = View.GONE
                    binding.btnGuardiaItemDenegar.visibility = View.GONE
                    configurarBotonReportar(pass)
                }

                PassStatus.VENCIDO -> {
                    aplicarBadge(R.color.ha_warning_bg, R.color.ha_warning, "Vencida")
                    binding.tvGuardiaItemHorario.setTextColor(
                        ContextCompat.getColor(context, R.color.ha_warning)
                    )
                    binding.tvGuardiaItemHorario.text =
                        "Vigencia expirada: ${dateFormat.format(Date(pass.fechaExpiracion))}"

                    binding.btnGuardiaItemLlamar.visibility = View.GONE
                    binding.btnGuardiaItemDenegar.visibility = View.GONE
                    configurarBotonReportar(pass)
                }
            }
        }

        private fun aplicarBadge(bgColorRes: Int, textColorRes: Int, texto: String) {
            val context = binding.root.context
            binding.tvGuardiaItemEstado.text = texto
            binding.tvGuardiaItemEstado.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, bgColorRes))
            binding.tvGuardiaItemEstado.setTextColor(ContextCompat.getColor(context, textColorRes))
        }

        private fun configurarBotonReportar(pass: VisitaPass) {
            val context = binding.root.context
            binding.btnGuardiaItemAccion.text = "Incidencia"
            binding.btnGuardiaItemAccion.backgroundTintList =
                ColorStateList.valueOf(Color.TRANSPARENT)
            binding.btnGuardiaItemAccion.setTextColor(
                ContextCompat.getColor(context, R.color.ha_error)
            )
            binding.btnGuardiaItemAccion.strokeColor =
                ColorStateList.valueOf(ContextCompat.getColor(context, R.color.ha_error))
            binding.btnGuardiaItemAccion.setOnClickListener {
                limpiarConfirmacion()
                onReportarIncidenciaClick(pass)
            }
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