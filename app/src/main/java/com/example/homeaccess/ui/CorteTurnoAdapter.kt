package com.example.homeaccess.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.homeaccess.databinding.ItemCorteTurnoBinding
import com.example.homeaccess.model.CorteTurnoRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CorteTurnoAdapter(
    private val onVerDetalleClick: (CorteTurnoRecord) -> Unit
) : ListAdapter<CorteTurnoRecord, CorteTurnoAdapter.CorteViewHolder>(DiffCallback) {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CorteViewHolder {
        val binding = ItemCorteTurnoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CorteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CorteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CorteViewHolder(
        private val binding: ItemCorteTurnoBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(record: CorteTurnoRecord) {
            binding.tvCorteFolio.text = record.id
            binding.tvCorteFecha.text = dateFormat.format(Date(record.fechaCierre))
            binding.tvCorteOficial.text =
                "${record.guardiaNombre} (${record.guardiaUsuario}) • ${record.caseta}"
            binding.tvCorteResumenBreve.text =
                "Entradas: ${record.totalProximas} • Salidas: ${record.totalFinalizadas} • Denegados: ${record.totalDenegadas} • Incidencias: ${record.totalIncidencias}"

            binding.btnVerCorteDetalle.setOnClickListener {
                onVerDetalleClick(record)
            }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<CorteTurnoRecord>() {
            override fun areItemsTheSame(oldItem: CorteTurnoRecord, newItem: CorteTurnoRecord): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: CorteTurnoRecord, newItem: CorteTurnoRecord): Boolean {
                return oldItem == newItem
            }
        }
    }
}