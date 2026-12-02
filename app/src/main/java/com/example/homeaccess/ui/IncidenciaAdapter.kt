package com.example.homeaccess.ui

import android.graphics.BitmapFactory
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.homeaccess.databinding.ItemIncidenciaGuardiaBinding
import com.example.homeaccess.model.Incidencia
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class IncidenciaAdapter : ListAdapter<Incidencia, IncidenciaAdapter.IncidenciaViewHolder>(DiffCallback) {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IncidenciaViewHolder {
        val binding = ItemIncidenciaGuardiaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return IncidenciaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: IncidenciaViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class IncidenciaViewHolder(
        private val binding: ItemIncidenciaGuardiaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(incidencia: Incidencia) {
            binding.tvItemIncTitulo.text = incidencia.titulo
            binding.tvItemIncId.text = incidencia.id

            val autorTexto = if (incidencia.guardiaUsuario.isNotBlank()) {
                "Reportó: ${incidencia.guardiaReporta} (${incidencia.guardiaUsuario})"
            } else {
                "Reportó: ${incidencia.guardiaReporta}"
            }
            binding.tvItemIncGuardia.text = autorTexto
            binding.tvItemIncFecha.text = dateFormat.format(Date(incidencia.timestamp))

            binding.tvItemIncPassRef.text = if (!incidencia.passIdRelacionado.isNullOrBlank()) {
                "Pase vinculado: ${incidencia.passIdRelacionado}"
            } else {
                "Pase vinculado: Sin pase asociado"
            }

            binding.tvItemIncObservaciones.text = incidencia.observaciones

            val fotoStr = incidencia.fotoUri?.trim()
            if (!fotoStr.isNullOrEmpty()) {
                val cargada = cargarImagenEnView(fotoStr)
                binding.ivItemIncFoto.visibility = if (cargada) View.VISIBLE else View.GONE
            } else {
                binding.ivItemIncFoto.setImageDrawable(null)
                binding.ivItemIncFoto.visibility = View.GONE
            }
        }

        private fun cargarImagenEnView(rutaOuri: String): Boolean {
            return try {
                val uri = Uri.parse(rutaOuri)
                when (uri.scheme?.lowercase(Locale.getDefault())) {
                    "content" -> {
                        binding.ivItemIncFoto.setImageURI(uri)
                        binding.ivItemIncFoto.drawable != null
                    }
                    "file" -> {
                        val path = uri.path
                        if (!path.isNullOrBlank() && File(path).exists()) {
                            val bmp = BitmapFactory.decodeFile(path)
                            if (bmp != null) {
                                binding.ivItemIncFoto.setImageBitmap(bmp)
                                true
                            } else {
                                false
                            }
                        } else {
                            false
                        }
                    }
                    else -> {
                        val file = File(rutaOuri)
                        if (file.exists()) {
                            val bmp = BitmapFactory.decodeFile(file.absolutePath)
                            if (bmp != null) {
                                binding.ivItemIncFoto.setImageBitmap(bmp)
                                true
                            } else {
                                false
                            }
                        } else {
                            binding.ivItemIncFoto.setImageURI(uri)
                            binding.ivItemIncFoto.drawable != null
                        }
                    }
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<Incidencia>() {
            override fun areItemsTheSame(oldItem: Incidencia, newItem: Incidencia): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: Incidencia, newItem: Incidencia): Boolean {
                return oldItem == newItem
            }
        }
    }
}