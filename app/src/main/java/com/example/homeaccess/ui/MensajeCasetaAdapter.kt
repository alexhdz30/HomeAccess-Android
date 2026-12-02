package com.example.homeaccess.ui

import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.homeaccess.databinding.ItemMensajeCasetaBinding
import com.example.homeaccess.model.MensajeCaseta
import com.example.homeaccess.model.UserRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MensajeCasetaAdapter(
    private val esVistaResidente: Boolean = false,
    private val onMensajeClick: ((MensajeCaseta) -> Unit)? = null
) : ListAdapter<MensajeCaseta, MensajeCasetaAdapter.MensajeViewHolder>(DiffCallback) {

    private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    inner class MensajeViewHolder(val binding: ItemMensajeCasetaBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MensajeViewHolder {
        val binding = ItemMensajeCasetaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MensajeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MensajeViewHolder, position: Int) {
        val msg = getItem(position)
        val b = holder.binding
        val esGuardia = msg.remitenteRol == UserRole.GUARDIA

        val cardParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        val nombreOficial = msg.guardiaAtendio?.takeIf { it.isNotBlank() } ?: msg.remitenteNombre

        if (esVistaResidente) {
            if (esGuardia) {
                // Mensajes del Guardia a la DERECHA con tonalidad azul caseta
                b.rootMensajeContainer.gravity = Gravity.END
                cardParams.gravity = Gravity.END
                cardParams.setMargins(64, 0, 2, 0)

                b.cardBurbujaMensaje.setCardBackgroundColor(Color.parseColor("#DBEAFE"))
                b.cardBurbujaMensaje.strokeColor = Color.parseColor("#3B82F6")
                b.cardBurbujaMensaje.strokeWidth = 2

                b.tvMensajeRemitente.text = "Caseta • $nombreOficial"
                b.tvMensajeRemitente.setTextColor(Color.parseColor("#1E3A8A"))
                b.tvMensajeContenido.setTextColor(Color.parseColor("#0F172A"))
                b.tvMensajeHora.setTextColor(Color.parseColor("#1D4ED8"))
            } else {
                // Mensajes del Residente pegados a la IZQUIERDA con tonalidad neutra
                b.rootMensajeContainer.gravity = Gravity.START
                cardParams.gravity = Gravity.START
                cardParams.setMargins(2, 0, 64, 0)

                b.cardBurbujaMensaje.setCardBackgroundColor(Color.parseColor("#F1F5F9"))
                b.cardBurbujaMensaje.strokeColor = Color.parseColor("#CBD5E1")
                b.cardBurbujaMensaje.strokeWidth = 2

                b.tvMensajeRemitente.text = "Tú (${msg.remitenteNombre})"
                b.tvMensajeRemitente.setTextColor(Color.parseColor("#334155"))
                b.tvMensajeContenido.setTextColor(Color.parseColor("#0F172A"))
                b.tvMensajeHora.setTextColor(Color.parseColor("#64748B"))
            }
            b.tvMensajeHintResponder.visibility = View.GONE
        } else {
            // Vista de Guardia
            if (esGuardia) {
                b.rootMensajeContainer.gravity = Gravity.END
                cardParams.gravity = Gravity.END
                cardParams.setMargins(64, 0, 2, 0)

                b.cardBurbujaMensaje.setCardBackgroundColor(Color.parseColor("#DCFCE7"))
                b.cardBurbujaMensaje.strokeColor = Color.parseColor("#22C55E")
                b.cardBurbujaMensaje.strokeWidth = 2

                b.tvMensajeRemitente.text = "Caseta • $nombreOficial -> ${msg.hiloDepartamento}"
                b.tvMensajeRemitente.setTextColor(Color.parseColor("#166534"))
                b.tvMensajeHintResponder.visibility = View.GONE
            } else {
                b.rootMensajeContainer.gravity = Gravity.START
                cardParams.gravity = Gravity.START
                cardParams.setMargins(2, 0, 64, 0)

                val esEmergencia = msg.esEmergencia
                b.cardBurbujaMensaje.setCardBackgroundColor(
                    Color.parseColor(if (esEmergencia) "#FEE2E2" else "#FFFFFF")
                )
                b.cardBurbujaMensaje.strokeColor =
                    Color.parseColor(if (esEmergencia) "#EF4444" else "#CBD5E1")
                b.cardBurbujaMensaje.strokeWidth = 2

                b.tvMensajeRemitente.text = "${msg.remitenteNombre} (${msg.hiloDepartamento})"
                b.tvMensajeRemitente.setTextColor(
                    Color.parseColor(if (esEmergencia) "#B91C1C" else "#1E293B")
                )
                b.tvMensajeHintResponder.visibility = View.VISIBLE
            }
            b.tvMensajeContenido.setTextColor(Color.parseColor("#0F172A"))
            b.tvMensajeHora.setTextColor(Color.parseColor("#475569"))
        }

        b.cardBurbujaMensaje.layoutParams = cardParams
        b.tvMensajeContenido.text = msg.contenido
        b.tvMensajeHora.text = dateTimeFormat.format(Date(msg.timestamp))

        b.cardBurbujaMensaje.setOnClickListener {
            onMensajeClick?.invoke(msg)
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<MensajeCaseta>() {
            override fun areItemsTheSame(oldItem: MensajeCaseta, newItem: MensajeCaseta): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: MensajeCaseta, newItem: MensajeCaseta): Boolean =
                oldItem == newItem
        }
    }
}