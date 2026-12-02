package com.example.homeaccess.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.homeaccess.databinding.FragmentResidenteBinding
import com.example.homeaccess.model.AccessType
import com.example.homeaccess.model.PassStatus
import com.example.homeaccess.model.UserRole
import com.example.homeaccess.model.VisitaPass
import com.example.homeaccess.utils.QrUtils
import com.example.homeaccess.viewmodel.HomeAccessViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ResidenteFragment : Fragment() {

    private var _binding: FragmentResidenteBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeAccessViewModel by activityViewModels()

    private lateinit var visitaAdapter: VisitaResidenteAdapter
    private lateinit var visitasVencidasAdapter: VisitaResidenteAdapter
    private lateinit var mensajesAdapter: MensajeCasetaAdapter

    private var paseEnQrActual: VisitaPass? = null
    private var qrBitmapActual: Bitmap? = null

    private val tramosHoras = listOf(
        "1 hora" to 1,
        "2 horas" to 2,
        "4 horas" to 4,
        "6 horas" to 6,
        "12 horas" to 12,
        "24 horas" to 24
    )

    private var cardFormularioAcordeon: MaterialCardView? = null
    private var spTramoHoras: Spinner? = null
    private var spDestino: Spinner? = null
    private var spPerfilRapido: Spinner? = null
    private var etDetalleMotivo: EditText? = null
    private var btnBorrarFormulario: MaterialButton? = null

    private var cardBannerAcordeon: MaterialCardView? = null
    private var tvBannerTitulo: TextView? = null
    private var tvBannerDetalle: TextView? = null

    private var btnEmergenciaConfirmando = false

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResidenteBinding.inflate(inflater, container, false)
        binding.panelCincoKpisResidente.visibility = View.GONE
        binding.cbMensajeEmergencia.visibility = View.GONE
        construirBotonEmergenciaSuperior()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarSpinnerTipoAcceso()
        reestructurarFormularioPresentable()
        configurarRecyclerViews()
        configurarAcordeonesYChatFlotante()
        configurarAccionesFormulario()
        observarViewModel()
    }

    private fun construirBotonEmergenciaSuperior() {
        val ctx = requireContext()
        val contenedor = binding.contenedorPrincipalResidente

        val barraEmergencia = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12
            }
        }

        val btnEmergencia = MaterialButton(ctx).apply {
            text = "Emergencia Caseta"
            setIconResource(android.R.drawable.ic_dialog_alert)
            iconTint = ColorStateList.valueOf(Color.WHITE)
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#B91C1C"))
            cornerRadius = 24
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                if (!btnEmergenciaConfirmando) {
                    btnEmergenciaConfirmando = true
                    text = "Confirmar Emergencia a Caseta"
                    backgroundTintList = ColorStateList.valueOf(Color.parseColor("#991B1B"))
                    mostrarBannerAcordeon(
                        titulo = "CONFIRMAR AVISO DE EMERGENCIA",
                        detalle = "Toca nuevamente 'Confirmar Emergencia a Caseta' para notificar de inmediato.",
                        fondoHex = "#FEF2F2",
                        textoHex = "#991B1B",
                        bordeHex = "#DC2626"
                    )
                } else {
                    btnEmergenciaConfirmando = false
                    text = "Emergencia Caseta"
                    backgroundTintList = ColorStateList.valueOf(Color.parseColor("#B91C1C"))

                    val usuario = viewModel.usuarioActual.value
                    val hilo = usuario?.domicilioAsociado?.takeIf { it.isNotBlank() } ?: "Edif. 7 - Depto. 302"
                    val nombre = usuario?.nombreCompleto?.takeIf { it.isNotBlank() } ?: "Residente"

                    viewModel.enviarMensajeCaseta(
                        hiloDepartamento = hilo,
                        remitenteRol = UserRole.RESIDENTE,
                        remitenteNombre = nombre,
                        contenido = "EMERGENCIA REPORTADA DESDE RESIDENTE ($hilo)",
                        esEmergencia = true
                    )

                    mostrarBannerAcordeon(
                        titulo = "EMERGENCIA ENVIADA A CASETA",
                        detalle = "Se notificó al guardia en turno para el domicilio $hilo.",
                        fondoHex = "#FEE2E2",
                        textoHex = "#991B1B",
                        bordeHex = "#DC2626"
                    )
                }
            }
        }

        barraEmergencia.addView(btnEmergencia)
        contenedor.addView(barraEmergencia, 1)
    }

    private fun crearAdapterEstilizado(items: List<String>): ArrayAdapter<String> {
        return object : ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            items
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent)
                (v as? TextView)?.apply {
                    setTextColor(Color.parseColor("#0F172A"))
                    setBackgroundColor(Color.WHITE)
                    textSize = 14f
                }
                return v
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getDropDownView(position, convertView, parent)
                (v as? TextView)?.apply {
                    setTextColor(Color.parseColor("#0F172A"))
                    setBackgroundColor(Color.WHITE)
                    textSize = 14f
                }
                return v
            }
        }
    }

    private fun aplicarEstiloCampo(spinner: Spinner) {
        spinner.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f
            setColor(Color.WHITE)
            setStroke(2, Color.parseColor("#CBD5E1"))
        }
        spinner.setPadding(18, 10, 18, 10)
    }

    private fun configurarSpinnerTipoAcceso() {
        val opciones = AccessType.entries.map { it.etiqueta }
        binding.spTipoAcceso.adapter = crearAdapterEstilizado(opciones)
        aplicarEstiloCampo(binding.spTipoAcceso)
        binding.etHorasVigencia.parent?.let { parent ->
            if (parent is View) parent.visibility = View.GONE
        }
    }

    private fun reestructurarFormularioPresentable() {
        val ctx = requireContext()
        val formContainer = binding.contenidoFormularioVisita as? ViewGroup ?: return
        val cardPadre = binding.headerFormularioVisita.parent?.parent as? MaterialCardView
        cardFormularioAcordeon = cardPadre

        actualizarEstadoVisualAcordeon(completado = false)

        val banner = MaterialCardView(ctx).apply {
            visibility = View.GONE
            radius = 12f
            cardElevation = 0f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12
            }
        }
        val bannerBox = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 16, 22, 16)
        }
        val tvTit = TextView(ctx).apply {
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
        }
        val tvDet = TextView(ctx).apply {
            textSize = 12f
            setPadding(0, 4, 0, 0)
        }
        bannerBox.addView(tvTit)
        bannerBox.addView(tvDet)
        banner.addView(bannerBox)
        banner.setOnClickListener { banner.visibility = View.GONE }

        cardBannerAcordeon = banner
        tvBannerTitulo = tvTit
        tvBannerDetalle = tvDet
        formContainer.addView(banner, 0)

        val bloqueUnificado = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14f
                setColor(Color.parseColor("#F8FAFC"))
                setStroke(2, Color.parseColor("#E2E8F0"))
            }
            setPadding(20, 16, 20, 16)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12
            }
        }

        val lblPerfil = TextView(ctx).apply {
            text = "Perfil rápido de visitante"
            setTextColor(Color.parseColor("#334155"))
            setTypeface(typeface, Typeface.BOLD)
            textSize = 12f
        }
        val perfiles = listOf(
            "Nombre personalizado",
            "Familiar / Amigo",
            "Repartidor / Paquetería",
            "Servicio / Mantenimiento",
            "Visita a área común"
        )
        val spinnerPerfil = Spinner(ctx).apply {
            adapter = crearAdapterEstilizado(perfiles)
            aplicarEstiloCampo(this)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                116
            ).apply { topMargin = 4 }
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    if (pos > 0 && binding.etNombreVisitante.text.isNullOrBlank()) {
                        binding.etNombreVisitante.setText(perfiles[pos])
                    }
                    evaluarIluminacionAcordeon()
                }
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
        spPerfilRapido = spinnerPerfil

        val lblMotivo = TextView(ctx).apply {
            text = "Vehículo o motivo de visita (opcional)"
            setTextColor(Color.parseColor("#334155"))
            setTypeface(typeface, Typeface.BOLD)
            textSize = 12f
            setPadding(0, 10, 0, 0)
        }
        val etMotivo = EditText(ctx).apply {
            hint = "Ej. Sedán gris / Entrega / Visita"
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#94A3B8"))
            textSize = 14f
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 12f
                setColor(Color.WHITE)
                setStroke(2, Color.parseColor("#CBD5E1"))
            }
            setPadding(20, 16, 20, 16)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 4 }
        }
        etDetalleMotivo = etMotivo

        val lblDestino = TextView(ctx).apply {
            text = "Destino o área común"
            setTextColor(Color.parseColor("#334155"))
            setTypeface(typeface, Typeface.BOLD)
            textSize = 12f
            setPadding(0, 10, 0, 0)
        }
        val domicilioBase = viewModel.usuarioActual.value?.domicilioAsociado
            ?.takeIf { it.isNotBlank() } ?: "Edif. 7 - Depto. 302"

        val destinos = listOf(
            domicilioBase,
            "Área Común • Casa Club",
            "Área Común • Alberca",
            "Área Común • Gimnasio",
            "Área Común • Estacionamiento Visitas",
            "Área Común • Áreas Verdes / Salón"
        ).distinct()
        val spinnerDestino = Spinner(ctx).apply {
            adapter = crearAdapterEstilizado(destinos)
            aplicarEstiloCampo(this)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                116
            ).apply { topMargin = 4 }
        }
        spDestino = spinnerDestino

        val lblTramo = TextView(ctx).apply {
            text = "Vigencia por tramo horario (1 a 24 horas)"
            setTextColor(Color.parseColor("#334155"))
            setTypeface(typeface, Typeface.BOLD)
            textSize = 12f
            setPadding(0, 10, 0, 0)
        }
        val spinnerTramo = Spinner(ctx).apply {
            adapter = crearAdapterEstilizado(tramosHoras.map { it.first })
            aplicarEstiloCampo(this)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                116
            ).apply { topMargin = 4 }
            setSelection(2)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    val horas = tramosHoras.getOrElse(pos) { tramosHoras[2] }.second
                    binding.etHorasVigencia.setText(horas.toString())
                }
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
        spTramoHoras = spinnerTramo

        bloqueUnificado.addView(lblPerfil)
        bloqueUnificado.addView(spinnerPerfil)
        bloqueUnificado.addView(lblMotivo)
        bloqueUnificado.addView(etMotivo)
        bloqueUnificado.addView(lblDestino)
        bloqueUnificado.addView(spinnerDestino)
        bloqueUnificado.addView(lblTramo)
        bloqueUnificado.addView(spinnerTramo)

        val idxBotonGenerar = formContainer.indexOfChild(binding.btnGenerarPase).coerceAtLeast(1)
        formContainer.removeView(binding.btnGenerarPase)

        formContainer.addView(bloqueUnificado, idxBotonGenerar)

        val filaAcciones = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 2f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 4 }
        }

        val btnBorrar = MaterialButton(ctx).apply {
            text = "Borrar formulario"
            setTextColor(Color.parseColor("#0F172A"))
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
            cornerRadius = 20
            layoutParams = LinearLayout.LayoutParams(
                0,
                120,
                0.85f
            ).apply { marginEnd = 8 }
            setOnClickListener {
                limpiarFormularioCompleto()
            }
        }
        btnBorrarFormulario = btnBorrar

        binding.btnGenerarPase.layoutParams = LinearLayout.LayoutParams(
            0,
            120,
            1.15f
        ).apply { marginStart = 8 }

        filaAcciones.addView(btnBorrar)
        filaAcciones.addView(binding.btnGenerarPase)
        formContainer.addView(filaAcciones, idxBotonGenerar + 1)

        binding.etNombreVisitante.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                evaluarIluminacionAcordeon()
            }
        })
    }

    private fun evaluarIluminacionAcordeon() {
        val tieneNombre = !binding.etNombreVisitante.text?.toString()?.trim().isNullOrBlank()
        actualizarEstadoVisualAcordeon(completado = tieneNombre)
    }

    private fun actualizarEstadoVisualAcordeon(completado: Boolean) {
        val card = cardFormularioAcordeon ?: return
        if (completado) {
            card.setCardBackgroundColor(Color.parseColor("#F0FDF4"))
            card.strokeColor = Color.parseColor("#16A34A")
            card.strokeWidth = 4
            binding.headerFormularioVisita.setBackgroundColor(Color.parseColor("#DCFCE7"))
        } else {
            card.setCardBackgroundColor(Color.WHITE)
            card.strokeColor = Color.parseColor("#CBD5E1")
            card.strokeWidth = 2
            binding.headerFormularioVisita.setBackgroundColor(Color.parseColor("#F1F5F9"))
        }
    }

    private fun limpiarFormularioCompleto() {
        binding.etNombreVisitante.setText("")
        binding.etNombreVisitante.error = null
        binding.etPlacas.setText("")
        etDetalleMotivo?.setText("")
        spPerfilRapido?.setSelection(0)
        spDestino?.setSelection(0)
        spTramoHoras?.setSelection(2)
        binding.spTipoAcceso.setSelection(0)
        actualizarEstadoVisualAcordeon(completado = false)
        mostrarBannerAcordeon(
            titulo = "FORMULARIO LIMPIO",
            detalle = "Se restablecieron todos los campos de autorización.",
            fondoHex = "#EFF6FF",
            textoHex = "#1E3A8A",
            bordeHex = "#2563EB"
        )
    }

    private fun mostrarBannerAcordeon(
        titulo: String,
        detalle: String,
        fondoHex: String,
        textoHex: String,
        bordeHex: String
    ) {
        val card = cardBannerAcordeon ?: return
        val tvT = tvBannerTitulo ?: return
        val tvD = tvBannerDetalle ?: return

        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f
            setColor(Color.parseColor(fondoHex))
            setStroke(3, Color.parseColor(bordeHex))
        }
        card.setCardBackgroundColor(Color.parseColor(fondoHex))
        tvT.text = titulo
        tvT.setTextColor(Color.parseColor(textoHex))
        tvD.text = detalle
        tvD.setTextColor(Color.parseColor(textoHex))
        card.visibility = View.VISIBLE
    }

    private fun configurarRecyclerViews() {
        visitaAdapter = VisitaResidenteAdapter(
            onVerQrClick = { pass ->
                viewModel.seleccionarPaseParaQr(pass)
                mostrarBannerAcordeon(
                    titulo = "PASE QR • ${pass.visitanteNombre}",
                    detalle = "Folio: ${pass.id} • Destino: ${pass.domicilioDestino}",
                    fondoHex = "#DBEAFE",
                    textoHex = "#1E3A8A",
                    bordeHex = "#2563EB"
                )
            },
            onCancelarClick = { pass ->
                viewModel.cancelarPase(pass.id)
                mostrarBannerAcordeon(
                    titulo = "PASE CANCELADO • ${pass.id}",
                    detalle = "Se canceló la visita de ${pass.visitanteNombre}.",
                    fondoHex = "#FEE2E2",
                    textoHex = "#991B1B",
                    bordeHex = "#DC2626"
                )
            },
            onRepetirClick = { pass ->
                rellenarFormularioDesdePase(pass)
            }
        )

        binding.rvVisitasResidente.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = visitaAdapter
        }

        visitasVencidasAdapter = VisitaResidenteAdapter(
            onVerQrClick = { pass ->
                viewModel.seleccionarPaseParaQr(pass)
            },
            onCancelarClick = { },
            onRepetirClick = { pass ->
                rellenarFormularioDesdePase(pass)
            }
        )

        binding.rvVisitasVencidasResidente.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = visitasVencidasAdapter
        }

        mensajesAdapter = MensajeCasetaAdapter(esVistaResidente = true)

        binding.rvMensajesResidente.apply {
            layoutManager = LinearLayoutManager(requireContext()).apply {
                stackFromEnd = true
            }
            adapter = mensajesAdapter
        }
    }

    private fun configurarAcordeonesYChatFlotante() {
        binding.headerFormularioVisita.setOnClickListener {
            alternarVisibilidad(binding.contenidoFormularioVisita)
        }

        binding.headerMisVisitas.setOnClickListener {
            alternarVisibilidad(binding.contenidoMisVisitas)
        }

        binding.headerVisitasVencidas.setOnClickListener {
            alternarVisibilidad(binding.contenidoVisitasVencidas)
        }

        binding.fabChatCasetaResidente.setOnClickListener {
            val abriendo = binding.cardChatFlotanteResidente.visibility != View.VISIBLE
            binding.cardChatFlotanteResidente.visibility = if (abriendo) View.VISIBLE else View.GONE
            if (abriendo) {
                val hilo = viewModel.usuarioActual.value?.domicilioAsociado
                if (!hilo.isNullOrBlank()) {
                    viewModel.marcarMensajesLeidosPorResidente(hilo)
                }
                binding.tvBadgeChatResidente.visibility = View.GONE
                if (mensajesAdapter.itemCount > 0) {
                    binding.rvMensajesResidente.scrollToPosition(mensajesAdapter.itemCount - 1)
                }
            }
        }

        binding.btnCerrarChatResidente.setOnClickListener {
            binding.cardChatFlotanteResidente.visibility = View.GONE
        }
    }

    private fun alternarVisibilidad(view: View) {
        view.visibility = if (view.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun existeRegistroDuplicado(
        visitanteNombre: String,
        placasNormalizadas: String,
        destino: String
    ): VisitaPass? {
        val nombreNorm = visitanteNombre.trim().lowercase(Locale.getDefault())
        val destinoNorm = destino.trim().lowercase(Locale.getDefault())
        val placasNorm = placasNormalizadas.trim().uppercase(Locale.getDefault())

        return viewModel.pases.value.firstOrNull { existente ->
            val estado = existente.obtenerEstadoActual()
            val estadoBloqueable = estado == PassStatus.ACTIVO || estado == PassStatus.EN_SITIO
            val mismoNombre = existente.visitanteNombre.trim().lowercase(Locale.getDefault()) == nombreNorm
            val mismoDestino = existente.domicilioDestino.trim().lowercase(Locale.getDefault()) == destinoNorm
            val mismasPlacas = if (placasNorm == "SIN PLACAS" || placasNorm.isBlank()) {
                true
            } else {
                existente.placas.trim().uppercase(Locale.getDefault()) == placasNorm
            }
            estadoBloqueable && mismoNombre && mismoDestino && mismasPlacas
        }
    }

    private fun configurarAccionesFormulario() {
        binding.btnGenerarPase.setOnClickListener {
            val visitante = binding.etNombreVisitante.text?.toString()?.trim().orEmpty()
            val placasRaw = binding.etPlacas.text?.toString()?.trim().orEmpty()
            val placasFinal = if (placasRaw.isBlank()) {
                "Sin placas"
            } else {
                placasRaw.uppercase(Locale.getDefault())
            }

            if (visitante.isEmpty()) {
                binding.etNombreVisitante.error = "Ingresa el nombre del visitante"
                mostrarBannerAcordeon(
                    titulo = "NOMBRE REQUERIDO",
                    detalle = "Ingresa el nombre del visitante o selecciona un perfil rápido.",
                    fondoHex = "#FEF3C7",
                    textoHex = "#78350F",
                    bordeHex = "#D97706"
                )
                return@setOnClickListener
            }

            val tipoAcceso = AccessType.entries.getOrElse(binding.spTipoAcceso.selectedItemPosition) {
                AccessType.VEHICULAR
            }

            val usuario = viewModel.usuarioActual.value
            val domicilioBase = usuario?.domicilioAsociado?.takeIf { it.isNotBlank() } ?: "Edif. 7 - Depto. 302"
            val destinoSeleccionado = spDestino?.selectedItem?.toString()?.takeIf { it.isNotBlank() }
                ?: domicilioBase

            val duplicado = existeRegistroDuplicado(visitante, placasFinal, destinoSeleccionado)
            if (duplicado != null) {
                mostrarBannerAcordeon(
                    titulo = "REGISTRO DUPLICADO DETECTADO (${duplicado.id})",
                    detalle = "Ya existe un pase vigente/en sitio para ${duplicado.visitanteNombre} (${duplicado.placas}) hacia $destinoSeleccionado.",
                    fondoHex = "#FEE2E2",
                    textoHex = "#991B1B",
                    bordeHex = "#DC2626"
                )
                return@setOnClickListener
            }

            val horasVigencia = spTramoHoras?.selectedItemPosition?.let { pos ->
                tramosHoras.getOrElse(pos) { tramosHoras[2] }.second
            } ?: (binding.etHorasVigencia.text?.toString()?.trim()?.toIntOrNull() ?: 4)

            val motivoExtra = etDetalleMotivo?.text?.toString()?.trim().orEmpty()
            val descripcionVehiculo = if (motivoExtra.isBlank()) {
                "${tipoAcceso.etiqueta} • $horasVigencia hr(s)"
            } else {
                "$motivoExtra • $horasVigencia hr(s)"
            }

            viewModel.crearPaseVisita(
                visitanteNombre = visitante,
                placas = placasFinal,
                vehiculoModeloColor = descripcionVehiculo,
                domicilioDestino = destinoSeleccionado,
                tipoAcceso = tipoAcceso,
                horasVigencia = horasVigencia
            )

            binding.etNombreVisitante.setText("")
            binding.etPlacas.setText("")
            etDetalleMotivo?.setText("")
            spPerfilRapido?.setSelection(0)
            actualizarEstadoVisualAcordeon(completado = false)

            mostrarBannerAcordeon(
                titulo = "PASE GENERADO • $visitante",
                detalle = "Destino: $destinoSeleccionado • Vigencia: $horasVigencia hr(s) • Placas: $placasFinal",
                fondoHex = "#DCFCE7",
                textoHex = "#14532D",
                bordeHex = "#16A34A"
            )
        }

        binding.btnCerrarQr.setOnClickListener {
            viewModel.seleccionarPaseParaQr(null)
        }

        binding.btnCompartirQr.setOnClickListener {
            compartirPaseQr()
        }

        binding.btnEnviarMensajeCaseta.setOnClickListener {
            val texto = binding.etMensajeCaseta.text?.toString()?.trim().orEmpty()
            if (texto.isEmpty()) return@setOnClickListener

            val usuario = viewModel.usuarioActual.value
            val hilo = usuario?.domicilioAsociado?.takeIf { it.isNotBlank() } ?: "Edif. 7 - Depto. 302"
            val nombre = usuario?.nombreCompleto?.takeIf { it.isNotBlank() } ?: "Residente"

            viewModel.enviarMensajeCaseta(
                hiloDepartamento = hilo,
                remitenteRol = UserRole.RESIDENTE,
                remitenteNombre = nombre,
                contenido = texto,
                esEmergencia = false
            )

            binding.etMensajeCaseta.setText("")
        }
    }

    private fun rellenarFormularioDesdePase(pass: VisitaPass) {
        binding.contenidoFormularioVisita.visibility = View.VISIBLE
        binding.etNombreVisitante.setText(pass.visitanteNombre)
        binding.etPlacas.setText(if (pass.placas == "Sin placas") "" else pass.placas)
        etDetalleMotivo?.setText(pass.vehiculoModeloColor)
        val idx = AccessType.entries.indexOf(pass.tipoAcceso).takeIf { it >= 0 } ?: 0
        binding.spTipoAcceso.setSelection(idx)
        actualizarEstadoVisualAcordeon(completado = true)

        mostrarBannerAcordeon(
            titulo = "DATOS CARGADOS • ${pass.visitanteNombre}",
            detalle = "Puedes editar o usar 'Borrar formulario' si deseas limpiar la selección.",
            fondoHex = "#DCFCE7",
            textoHex = "#14532D",
            bordeHex = "#16A34A"
        )
    }

    private fun compartirPaseQr() {
        val pase = paseEnQrActual ?: return
        val bitmap = qrBitmapActual ?: return
        val uri = QrUtils.guardarQrEnCacheYObtenerUri(requireContext(), bitmap, pase.id) ?: return

        val texto = """
            Pase de Visita HomeAccess
            ID: ${pase.id}
            Visitante: ${pase.visitanteNombre}
            Destino: ${pase.domicilioDestino}
            Vigencia: ${dateFormat.format(Date(pase.fechaExpiracion))}
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, texto)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Compartir pase QR"))
    }

    private fun observarViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    viewModel.usuarioActual.collect { usuario ->
                        if (usuario != null) {
                            binding.tvBienvenidaResidente.text = "Hola, ${usuario.nombreCompleto}"
                            binding.tvDomicilioResidente.text =
                                "Domicilio: ${usuario.domicilioAsociado ?: "Sin domicilio asignado"}"
                        }
                    }
                }

                launch {
                    viewModel.pases.collect { todosLosPases ->
                        val domicilioActual = viewModel.usuarioActual.value?.domicilioAsociado
                        val misPases = if (!domicilioActual.isNullOrBlank()) {
                            todosLosPases.filter {
                                it.domicilioDestino.equals(domicilioActual, ignoreCase = true) ||
                                        it.domicilioDestino.startsWith("Área Común", ignoreCase = true)
                            }
                        } else {
                            todosLosPases
                        }.sortedByDescending { it.fechaCreacion }

                        val vencidas = misPases.filter {
                            it.obtenerEstadoActual() == PassStatus.VENCIDO
                        }
                        val vigentesYResto = misPases.filter {
                            it.obtenerEstadoActual() != PassStatus.VENCIDO
                        }

                        visitaAdapter.submitList(vigentesYResto)
                        visitasVencidasAdapter.submitList(vencidas)

                        binding.tvSinVisitasResidente.visibility =
                            if (vigentesYResto.isEmpty()) View.VISIBLE else View.GONE

                        binding.tvBadgeVisitasVencidas.text = "${vencidas.size}"
                        binding.tvSinVisitasVencidas.visibility =
                            if (vencidas.isEmpty()) View.VISIBLE else View.GONE
                        binding.rvVisitasVencidasResidente.visibility =
                            if (vencidas.isEmpty()) View.GONE else View.VISIBLE
                    }
                }

                launch {
                    viewModel.paseSeleccionadoQr.collect { pass ->
                        paseEnQrActual = pass
                        if (pass == null) {
                            binding.cardQrGenerado.visibility = View.GONE
                        } else {
                            binding.cardQrGenerado.visibility = View.VISIBLE
                            binding.tvPassIdQr.text = pass.id
                            binding.tvResumenPaseQr.text =
                                "${pass.visitanteNombre} • ${pass.placas}\nVence: ${dateFormat.format(Date(pass.fechaExpiracion))}"
                            qrBitmapActual = QrUtils.generarQrBitmap(pass.id)
                            binding.ivCodigoQr.setImageBitmap(qrBitmapActual)
                        }
                    }
                }

                launch {
                    viewModel.mensajes.collect { listaMensajes ->
                        val domicilioActual = viewModel.usuarioActual.value?.domicilioAsociado
                        val mensajesDelDomicilio = if (!domicilioActual.isNullOrBlank()) {
                            listaMensajes.filter {
                                it.hiloDepartamento.equals(domicilioActual, ignoreCase = true)
                            }
                        } else {
                            listaMensajes
                        }.sortedBy { it.timestamp }

                        mensajesAdapter.submitList(mensajesDelDomicilio) {
                            if (mensajesDelDomicilio.isNotEmpty() &&
                                binding.cardChatFlotanteResidente.visibility == View.VISIBLE
                            ) {
                                binding.rvMensajesResidente.scrollToPosition(mensajesDelDomicilio.size - 1)
                                if (!domicilioActual.isNullOrBlank()) {
                                    viewModel.marcarMensajesLeidosPorResidente(domicilioActual)
                                }
                            }
                        }

                        if (binding.cardChatFlotanteResidente.visibility == View.VISIBLE) {
                            binding.tvBadgeChatResidente.visibility = View.GONE
                        } else {
                            val sinLeer = mensajesDelDomicilio.count {
                                !it.leidoPorResidente && it.remitenteRol == UserRole.GUARDIA
                            }
                            if (sinLeer > 0) {
                                binding.tvBadgeChatResidente.visibility = View.VISIBLE
                                binding.tvBadgeChatResidente.text = sinLeer.toString()
                            } else {
                                binding.tvBadgeChatResidente.visibility = View.GONE
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}