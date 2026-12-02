package com.example.homeaccess.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.homeaccess.R
import com.example.homeaccess.databinding.FragmentGuardiaBinding
import com.example.homeaccess.model.AccessType
import com.example.homeaccess.model.CorteTurnoRecord
import com.example.homeaccess.model.MensajeCaseta
import com.example.homeaccess.model.PassStatus
import com.example.homeaccess.model.UserRole
import com.example.homeaccess.model.VisitaPass
import com.example.homeaccess.viewmodel.HomeAccessViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GuardiaFragment : Fragment() {

    private var _binding: FragmentGuardiaBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeAccessViewModel by activityViewModels()

    private lateinit var visitaGuardiaAdapter: VisitaGuardiaAdapter
    private lateinit var incidenciaAdapter: IncidenciaAdapter
    private lateinit var mensajesAdapter: MensajeCasetaAdapter
    private lateinit var corteTurnoAdapter: CorteTurnoAdapter

    enum class FiltroVisitasGuardia {
        PROXIMAS,
        EN_USO,
        SALIDAS,
        DENEGADAS,
        VENCIDAS,
        CERRADAS
    }

    private var filtroActual: FiltroVisitasGuardia = FiltroVisitasGuardia.PROXIMAS
    private var filtroChatDepto: String = "TODOS"
    private var queryBusqueda: String = ""
    private var fotoIncidenciaUri: Uri? = null
    private var pasePendienteDenegar: VisitaPass? = null

    private var tvCountProximasKpi: TextView? = null
    private var tvCountEnSitioKpi: TextView? = null
    private var tvCountSalidasKpi: TextView? = null
    private var tvCountDenegadasKpi: TextView? = null
    private var tvCountIncidenciasKpi: TextView? = null

    private var cardAcordeonBannerResultado: MaterialCardView? = null
    private var tvBannerTituloAccion: TextView? = null
    private var tvBannerDetalleAccion: TextView? = null
    private var panelAcordeonSinQr: LinearLayout? = null
    private var panelAcordeonDenegar: LinearLayout? = null

    private val tramosHorasOpciones = listOf(
        "1 hora" to 1L,
        "2 horas" to 2L,
        "4 horas" to 4L,
        "6 horas" to 6L,
        "12 horas" to 12L,
        "24 horas" to 24L
    )

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    private val qrScannerLauncher = registerForActivityResult(ScanContract()) { result ->
        val b = _binding ?: return@registerForActivityResult
        val contenido = result.contents
        if (!contenido.isNullOrBlank()) {
            b.etCodigoManual.setText(contenido.trim())
            validarCodigoIngresado(contenido.trim())
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            lanzarCamaraIncidencia()
        } else {
            mostrarOpcionesAlternativasEvidencia("Permiso de cámara denegado")
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val b = _binding ?: return@registerForActivityResult
        if (success && fotoIncidenciaUri != null) {
            mostrarPreviewFoto(fotoIncidenciaUri!!)
            mostrarBannerAcordeonColoreado(
                titulo = "EVIDENCIA FOTOGRÁFICA ADJUNTADA",
                detalle = "La captura quedó vinculada al formulario de incidencia.",
                fondoHex = "#DCFCE7",
                textoHex = "#14532D",
                bordeHex = "#16A34A"
            )
        } else {
            fotoIncidenciaUri = null
            b.ivPreviewEvidencia.visibility = View.GONE
            b.btnQuitarFotoEvidencia.visibility = View.GONE
        }
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            fotoIncidenciaUri = uri
            mostrarPreviewFoto(uri)
            mostrarBannerAcordeonColoreado(
                titulo = "IMAGEN DE GALERÍA ADJUNTADA",
                detalle = "Evidencia seleccionada correctamente para la bitácora.",
                fondoHex = "#DBEAFE",
                textoHex = "#1E3A8A",
                bordeHex = "#2563EB"
            )
        }
    }

    private fun mostrarPreviewFoto(uri: Uri) {
        val b = _binding ?: return
        b.ivPreviewEvidencia.visibility = View.VISIBLE
        b.ivPreviewEvidencia.setImageURI(uri)
        b.btnQuitarFotoEvidencia.visibility = View.VISIBLE
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGuardiaBinding.inflate(inflater, container, false)
        ocultarKpisDuplicadosDelXml()
        construirBarraCincoKpisYAcordeones()
        return binding.root
    }

    private fun ocultarKpisDuplicadosDelXml() {
        binding.cardKpiProximas.visibility = View.GONE
        binding.cardKpiEnUso.visibility = View.GONE
        binding.cardKpiSalidas.visibility = View.GONE
        binding.cardKpiIncidencias.visibility = View.GONE
        (binding.cardKpiProximas.parent as? ViewGroup)?.visibility = View.GONE
        (binding.cardKpiSalidas.parent as? ViewGroup)?.visibility = View.GONE
    }

    private fun construirBarraCincoKpisYAcordeones() {
        val ctx = requireContext()
        val scrollContent = binding.scrollGuardia.getChildAt(0) as? ViewGroup ?: return

        val contenedorSuperior = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(16, 12, 16, 8)
            }
        }

        val fila1 = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 3f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val fila2 = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 2f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 10
            }
        }

        val (kpiProximas, tvP) = crearRecuadroKpiColoreado(
            etiqueta = "Próximas",
            valorInicial = "0",
            fondoHex = "#DBEAFE",
            textoHex = "#1E3A8A",
            bordeHex = "#2563EB"
        ) {
            navegarAFilterMonitor(R.id.chipFiltroProximas, FiltroVisitasGuardia.PROXIMAS)
        }
        tvCountProximasKpi = tvP

        val (kpiEnSitio, tvE) = crearRecuadroKpiColoreado(
            etiqueta = "En sitio",
            valorInicial = "0",
            fondoHex = "#DCFCE7",
            textoHex = "#14532D",
            bordeHex = "#16A34A"
        ) {
            navegarAFilterMonitor(R.id.chipFiltroEnUso, FiltroVisitasGuardia.EN_USO)
        }
        tvCountEnSitioKpi = tvE

        val (kpiSalidas, tvS) = crearRecuadroKpiColoreado(
            etiqueta = "Salidas",
            valorInicial = "0",
            fondoHex = "#E0E7FF",
            textoHex = "#1E1B4B",
            bordeHex = "#4338CA"
        ) {
            navegarAFilterMonitor(R.id.chipFiltroSalidas, FiltroVisitasGuardia.SALIDAS)
        }
        tvCountSalidasKpi = tvS

        val (kpiDenegadas, tvDen) = crearRecuadroKpiColoreado(
            etiqueta = "Denegadas",
            valorInicial = "0",
            fondoHex = "#FEE2E2",
            textoHex = "#991B1B",
            bordeHex = "#DC2626"
        ) {
            navegarAFilterMonitor(R.id.chipFiltroDenegadas, FiltroVisitasGuardia.DENEGADAS)
        }
        tvCountDenegadasKpi = tvDen

        val (kpiIncidencias, tvI) = crearRecuadroKpiColoreado(
            etiqueta = "Incidencias",
            valorInicial = "0",
            fondoHex = "#FEF3C7",
            textoHex = "#78350F",
            bordeHex = "#D97706"
        ) {
            val b = _binding ?: return@crearRecuadroKpiColoreado
            b.bodyBitacoraGuardia.visibility = View.VISIBLE
            sincronizarChevron(b.bodyBitacoraGuardia, b.ivChevronBitacoraGuardia)
            b.scrollGuardia.post {
                val safeBinding = _binding ?: return@post
                val cardBitacora = safeBinding.headerBitacoraGuardia.parent?.parent as? View
                val destinoY = cardBitacora?.top ?: safeBinding.headerBitacoraGuardia.top
                safeBinding.scrollGuardia.smoothScrollTo(0, destinoY)
            }
        }
        tvCountIncidenciasKpi = tvI

        fila1.addView(kpiProximas)
        fila1.addView(kpiEnSitio)
        fila1.addView(kpiSalidas)

        fila2.addView(kpiDenegadas)
        fila2.addView(kpiIncidencias)

        contenedorSuperior.addView(fila1)
        contenedorSuperior.addView(fila2)

        val bannerCard = MaterialCardView(ctx).apply {
            visibility = View.GONE
            radius = 18f
            cardElevation = 4f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 12
            }
        }
        val bannerInner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 24)
        }
        val tvTitulo = TextView(ctx).apply {
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
        }
        val tvDetalle = TextView(ctx).apply {
            textSize = 13f
            setPadding(0, 6, 0, 0)
        }
        bannerInner.addView(tvTitulo)
        bannerInner.addView(tvDetalle)
        bannerCard.addView(bannerInner)
        bannerCard.setOnClickListener {
            bannerCard.visibility = if (bannerCard.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        cardAcordeonBannerResultado = bannerCard
        tvBannerTituloAccion = tvTitulo
        tvBannerDetalleAccion = tvDetalle

        panelAcordeonDenegar = crearPanelAcordeonDenegar()
        panelAcordeonSinQr = crearPanelAcordeonSinQr()

        contenedorSuperior.addView(bannerCard)
        contenedorSuperior.addView(panelAcordeonDenegar)
        contenedorSuperior.addView(panelAcordeonSinQr)

        scrollContent.addView(contenedorSuperior, 0)
    }

    private fun crearRecuadroKpiColoreado(
        etiqueta: String,
        valorInicial: String,
        fondoHex: String,
        textoHex: String,
        bordeHex: String,
        onClick: () -> Unit
    ): Pair<MaterialCardView, TextView> {
        val ctx = requireContext()
        val card = MaterialCardView(ctx).apply {
            radius = 16f
            cardElevation = 2f
            setCardBackgroundColor(Color.parseColor(fondoHex))
            strokeColor = Color.parseColor(bordeHex)
            strokeWidth = 3
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                setMargins(6, 0, 6, 0)
            }
            setOnClickListener { onClick() }
        }

        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(16, 18, 16, 18)
        }

        val tvValor = TextView(ctx).apply {
            text = valorInicial
            textSize = 19f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor(textoHex))
            gravity = Gravity.CENTER
        }

        val tvEtiqueta = TextView(ctx).apply {
            text = etiqueta
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor(textoHex))
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 0)
        }

        box.addView(tvValor)
        box.addView(tvEtiqueta)
        card.addView(box)
        return card to tvValor
    }

    private fun mostrarBannerAcordeonColoreado(
        titulo: String,
        detalle: String,
        fondoHex: String,
        textoHex: String,
        bordeHex: String
    ) {
        val card = cardAcordeonBannerResultado ?: return
        val tvT = tvBannerTituloAccion ?: return
        val tvD = tvBannerDetalleAccion ?: return

        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 18f
            setColor(Color.parseColor(fondoHex))
            setStroke(4, Color.parseColor(bordeHex))
        }
        card.setCardBackgroundColor(Color.parseColor(fondoHex))
        tvT.text = titulo
        tvT.setTextColor(Color.parseColor(textoHex))
        tvD.text = detalle
        tvD.setTextColor(Color.parseColor(textoHex))
        card.visibility = View.VISIBLE
    }

    private fun crearPanelAcordeonDenegar(): LinearLayout {
        val ctx = requireContext()
        val motivosComunes = listOf(
            "Placas no coinciden",
            "Identificación no válida",
            "Residente no autorizó el ingreso",
            "Pase vencido o duplicado"
        )

        val panel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f
                setColor(Color.parseColor("#FEF2F2"))
                setStroke(3, Color.parseColor("#DC2626"))
            }
            setPadding(32, 24, 32, 24)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 12
            }
        }

        val tvHeader = TextView(ctx).apply {
            text = "CONFIRMAR DENEGACIÓN DE ACCESO"
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#991B1B"))
            setPadding(0, 0, 0, 12)
        }

        val spMotivo = Spinner(ctx).apply {
            adapter = crearAdapterLegible(motivosComunes)
        }

        val etExtra = EditText(ctx).apply {
            hint = "Detalle adicional (opcional)"
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#64748B"))
            setBackgroundColor(Color.WHITE)
            setPadding(20, 16, 20, 16)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 12
            }
        }

        val filaBotones = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 2f
            setPadding(0, 16, 0, 0)
        }

        val btnCancelar = MaterialButton(ctx).apply {
            text = "Cancelar"
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
            setTextColor(Color.parseColor("#0F172A"))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = 8
            }
            setOnClickListener {
                pasePendienteDenegar = null
                panel.visibility = View.GONE
            }
        }

        val btnConfirmar = MaterialButton(ctx).apply {
            text = "Confirmar Denegación"
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#B91C1C"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 8
            }
            setOnClickListener {
                val pass = pasePendienteDenegar ?: return@setOnClickListener
                val base = spMotivo.selectedItem?.toString().orEmpty()
                val extra = etExtra.text.toString().trim()
                val motivoFinal = if (extra.isBlank()) base else "$base ($extra)"
                viewModel.denegarAcceso(pass.id, motivoFinal)
                etExtra.text?.clear()
                pasePendienteDenegar = null
                panel.visibility = View.GONE
                mostrarBannerAcordeonColoreado(
                    titulo = "ACCESO DENEGADO • ${pass.visitanteNombre}",
                    detalle = "Destino: ${pass.domicilioDestino} • Motivo: $motivoFinal",
                    fondoHex = "#FEE2E2",
                    textoHex = "#991B1B",
                    bordeHex = "#DC2626"
                )
            }
        }

        filaBotones.addView(btnCancelar)
        filaBotones.addView(btnConfirmar)

        panel.addView(tvHeader)
        panel.addView(spMotivo)
        panel.addView(etExtra)
        panel.addView(filaBotones)
        return panel
    }

    private fun crearPanelAcordeonSinQr(): LinearLayout {
        val ctx = requireContext()
        val panel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f
                setColor(Color.parseColor("#F0FDF4"))
                setStroke(3, Color.parseColor("#16A34A"))
            }
            setPadding(32, 24, 32, 24)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 12
            }
        }

        val tvHeader = TextView(ctx).apply {
            text = "REGISTRAR ACCESO SIN QR"
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#14532D"))
            setPadding(0, 0, 0, 12)
        }

        val lblDestino = TextView(ctx).apply {
            text = "Destino en el fraccionamiento:"
            setTextColor(Color.parseColor("#0F172A"))
            setTypeface(typeface, Typeface.BOLD)
            textSize = 12f
        }
        val spDestino = Spinner(ctx).apply {
            adapter = crearAdapterLegible(obtenerDomiciliosYAreasComunes())
        }

        val lblTipo = TextView(ctx).apply {
            text = "Tipo de acceso:"
            setTextColor(Color.parseColor("#0F172A"))
            setTypeface(typeface, Typeface.BOLD)
            textSize = 12f
            setPadding(0, 12, 0, 0)
        }
        val spTipo = Spinner(ctx).apply {
            adapter = crearAdapterLegible(AccessType.entries.map { it.etiqueta })
        }

        val lblTramo = TextView(ctx).apply {
            text = "Tramo horario / duración:"
            setTextColor(Color.parseColor("#0F172A"))
            setTypeface(typeface, Typeface.BOLD)
            textSize = 12f
            setPadding(0, 12, 0, 0)
        }
        val spTramo = Spinner(ctx).apply {
            adapter = crearAdapterLegible(tramosHorasOpciones.map { it.first })
            setSelection(1)
        }

        val perfilesRapidos = listOf(
            "Escribir nombre manual...",
            "Repartidor / Paquetería",
            "Servicio / Mantenimiento",
            "Visita familiar / cortesía",
            "Proveedor / Contratista"
        )
        val spPerfil = Spinner(ctx).apply {
            adapter = crearAdapterLegible(perfilesRapidos)
            setPadding(0, 12, 0, 0)
        }

        val etNombre = EditText(ctx).apply {
            hint = "Nombre completo del visitante"
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#64748B"))
            setBackgroundColor(Color.WHITE)
            setPadding(20, 16, 20, 16)
        }

        val placasRapidas = listOf(
            "Sin placas / Peatonal",
            "ABC-123-A",
            "XYZ-789-B",
            "MOTO-456-C"
        )
        val spPlacas = Spinner(ctx).apply {
            adapter = crearAdapterLegible(placasRapidas)
            setPadding(0, 12, 0, 0)
        }

        val etPlacas = EditText(ctx).apply {
            hint = "Placas (opcional)"
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#64748B"))
            setBackgroundColor(Color.WHITE)
            setPadding(20, 16, 20, 16)
        }

        val motivosRapidos = listOf(
            "Entrega de paquete",
            "Revisión / mantenimiento",
            "Visita autorizada",
            "Uso de área común"
        )
        val spMotivo = Spinner(ctx).apply {
            adapter = crearAdapterLegible(motivosRapidos)
            setPadding(0, 12, 0, 0)
        }

        val etVehiculo = EditText(ctx).apply {
            hint = "Vehículo / Motivo (opcional)"
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#64748B"))
            setBackgroundColor(Color.WHITE)
            setPadding(20, 16, 20, 16)
        }

        spPerfil.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos > 0 && etNombre.text.isBlank()) {
                    etNombre.setText(perfilesRapidos[pos])
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        spPlacas.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (etPlacas.text.isBlank()) {
                    etPlacas.setText(if (pos == 0) "" else placasRapidas[pos])
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        spMotivo.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (etVehiculo.text.isBlank()) {
                    etVehiculo.setText(motivosRapidos[pos])
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val filaBotones = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 2f
            setPadding(0, 16, 0, 0)
        }

        val btnCerrar = MaterialButton(ctx).apply {
            text = "Cerrar"
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
            setTextColor(Color.parseColor("#0F172A"))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = 8
            }
            setOnClickListener { panel.visibility = View.GONE }
        }

        val btnAutorizar = MaterialButton(ctx).apply {
            text = "Autorizar Ingreso"
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#15803D"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 8
            }
            setOnClickListener {
                val nombre = etNombre.text.toString().trim()
                val destino = spDestino.selectedItem?.toString().orEmpty()
                val tipo = AccessType.entries.getOrElse(spTipo.selectedItemPosition) {
                    AccessType.VEHICULAR
                }
                val tramo = tramosHorasOpciones.getOrElse(spTramo.selectedItemPosition) {
                    tramosHorasOpciones[1]
                }

                if (nombre.isEmpty() || destino.isEmpty()) {
                    mostrarBannerAcordeonColoreado(
                        titulo = "DATO OBLIGATORIO FALTANTE",
                        detalle = "Ingresa el nombre del visitante para registrar el ingreso.",
                        fondoHex = "#FEF3C7",
                        textoHex = "#78350F",
                        bordeHex = "#D97706"
                    )
                    return@setOnClickListener
                }

                val placasFinal = etPlacas.text.toString().trim()
                val detalleFinal = etVehiculo.text.toString().trim().ifBlank {
                    "${tipo.etiqueta} (${tramo.first})"
                }

                viewModel.crearAccesoExtraordinarioGuardia(
                    visitanteNombre = nombre,
                    placas = placasFinal,
                    vehiculoModeloColor = detalleFinal,
                    domicilioDestino = destino,
                    tipoAcceso = tipo
                )

                etNombre.text?.clear()
                etPlacas.text?.clear()
                etVehiculo.text?.clear()
                panel.visibility = View.GONE

                mostrarBannerAcordeonColoreado(
                    titulo = "VISITA EN SITIO • $nombre",
                    detalle = "Destino: $destino • Vigencia: ${tramo.first} • ${tipo.etiqueta}",
                    fondoHex = "#DCFCE7",
                    textoHex = "#14532D",
                    bordeHex = "#16A34A"
                )
            }
        }

        filaBotones.addView(btnCerrar)
        filaBotones.addView(btnAutorizar)

        panel.addView(tvHeader)
        panel.addView(lblDestino)
        panel.addView(spDestino)
        panel.addView(lblTipo)
        panel.addView(spTipo)
        panel.addView(lblTramo)
        panel.addView(spTramo)
        panel.addView(spPerfil)
        panel.addView(etNombre)
        panel.addView(spPlacas)
        panel.addView(etPlacas)
        panel.addView(spMotivo)
        panel.addView(etVehiculo)
        panel.addView(filaBotones)
        return panel
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.sincronizarTodoDesdeRepositorio()

        configurarRecyclerViews()
        configurarKpisClicables()
        configurarAcordeonesYChatFlotante()
        configurarFiltrosYBuscador()
        configurarOpcionesFormularios()
        configurarAccionesOperativas()
        observarViewModel()
    }

    private fun crearAdapterLegible(items: List<String>): ArrayAdapter<String> {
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
                }
                return v
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getDropDownView(position, convertView, parent)
                (v as? TextView)?.apply {
                    setTextColor(Color.parseColor("#0F172A"))
                    setBackgroundColor(Color.WHITE)
                }
                return v
            }
        }
    }

    private fun configurarRecyclerViews() {
        visitaGuardiaAdapter = VisitaGuardiaAdapter(
            onValidarPassClick = { pass ->
                when (pass.obtenerEstadoActual()) {
                    PassStatus.ACTIVO -> {
                        viewModel.registrarEntrada(pass.id)
                        mostrarBannerAcordeonColoreado(
                            titulo = "ENTRADA CONFIRMADA • EN SITIO",
                            detalle = "Visitante: ${pass.visitanteNombre} • Destino: ${pass.domicilioDestino}",
                            fondoHex = "#DCFCE7",
                            textoHex = "#14532D",
                            bordeHex = "#16A34A"
                        )
                    }
                    PassStatus.EN_SITIO -> {
                        viewModel.registrarSalida(pass.id)
                        mostrarBannerAcordeonColoreado(
                            titulo = "SALIDA REGISTRADA • PASE FINALIZADO",
                            detalle = "Visitante: ${pass.visitanteNombre} • Destino: ${pass.domicilioDestino}",
                            fondoHex = "#E0E7FF",
                            textoHex = "#1E1B4B",
                            bordeHex = "#4338CA"
                        )
                    }
                    else -> validarCodigoIngresado(pass.id)
                }
            },
            onDenegarPassClick = { pass ->
                mostrarDialogoDenegar(pass)
            },
            onLlamarResidenteClick = { pass ->
                llamarResidenteDePase(pass)
            },
            onReportarIncidenciaClick = { pass ->
                prepararFormularioIncidenciaDesdePase(pass)
            }
        )

        binding.rvVisitasGuardia.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = visitaGuardiaAdapter
        }

        incidenciaAdapter = IncidenciaAdapter()
        binding.rvIncidenciasGuardia.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = incidenciaAdapter
        }

        corteTurnoAdapter = CorteTurnoAdapter(
            onVerDetalleClick = { corte ->
                mostrarDialogoDetalleCorte(corte)
            }
        )
        binding.rvCortesTurnoGuardia.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = corteTurnoAdapter
        }

        mensajesAdapter = MensajeCasetaAdapter(
            esVistaResidente = false,
            onMensajeClick = { mensaje ->
                val b = _binding ?: return@MensajeCasetaAdapter
                b.actvDeptoRespuestaGuardia.setText(mensaje.hiloDepartamento, false)
                b.etMensajeGuardia.requestFocus()
            }
        )
        binding.rvMensajesGuardia.apply {
            layoutManager = LinearLayoutManager(requireContext()).apply {
                stackFromEnd = true
            }
            adapter = mensajesAdapter
        }
    }

    private fun configurarKpisClicables() {
        binding.cardKpiProximas.setOnClickListener {
            navegarAFilterMonitor(R.id.chipFiltroProximas, FiltroVisitasGuardia.PROXIMAS)
        }
        binding.cardKpiEnUso.setOnClickListener {
            navegarAFilterMonitor(R.id.chipFiltroEnUso, FiltroVisitasGuardia.EN_USO)
        }
        binding.cardKpiSalidas.setOnClickListener {
            navegarAFilterMonitor(R.id.chipFiltroSalidas, FiltroVisitasGuardia.SALIDAS)
        }
        binding.cardKpiIncidencias.setOnClickListener {
            val b = _binding ?: return@setOnClickListener
            b.bodyBitacoraGuardia.visibility = View.VISIBLE
            sincronizarChevron(b.bodyBitacoraGuardia, b.ivChevronBitacoraGuardia)
        }
    }

    private fun navegarAFilterMonitor(chipId: Int, filtro: FiltroVisitasGuardia) {
        val b = _binding ?: return
        filtroActual = filtro
        b.bodyMonitorGuardia.visibility = View.VISIBLE
        sincronizarChevron(b.bodyMonitorGuardia, b.ivChevronMonitorGuardia)
        b.chipGroupFiltroVisitas.check(chipId)
        actualizarMonitorVisitas(viewModel.pases.value)
        b.scrollGuardia.post {
            val safeBinding = _binding ?: return@post
            safeBinding.scrollGuardia.smoothScrollTo(0, safeBinding.cardMonitorVisitas.top)
        }
    }

    private fun configurarOpcionesFormularios() {
        actualizarOpcionesDepartamentosChat()

        val motivosFrecuentes = arrayOf(
            "Placas no coinciden con el pase",
            "Visitante sin identificación oficial",
            "Estancia excedida en el fraccionamiento",
            "Vehículo estacionado en área prohibida",
            "Ingreso peatonal no autorizado por residente",
            "Percance en pluma / caseta de acceso"
        )

        val observacionesRapidas = arrayOf(
            "Se solicitó identificación y se notificó al destino.",
            "Unidad detenida en carril de visita para verificación.",
            "Se adjuntó evidencia fotográfica en bitácora del turno.",
            "Notificación enviada y bajo seguimiento en caseta."
        )

        configurarDesplegableEnCampo(
            til = binding.tilIncTitulo,
            tituloDialogo = "Selecciona motivo de incidencia",
            opciones = motivosFrecuentes,
            onSeleccion = { elegido ->
                val b = _binding ?: return@configurarDesplegableEnCampo
                b.etIncTitulo.setText(elegido)
                b.etIncObservaciones.requestFocus()
            }
        )

        configurarDesplegableEnCampo(
            til = binding.tilIncObservaciones,
            tituloDialogo = "Observaciones rápidas",
            opciones = observacionesRapidas,
            onSeleccion = { elegido ->
                val b = _binding ?: return@configurarDesplegableEnCampo
                val actual = b.etIncObservaciones.text?.toString()?.trim().orEmpty()
                val combinado = if (actual.isBlank()) elegido else "$actual • $elegido"
                b.etIncObservaciones.setText(combinado)
            }
        )

        binding.tilIncPassId.endIconMode = TextInputLayout.END_ICON_CUSTOM
        binding.tilIncPassId.setEndIconDrawable(android.R.drawable.arrow_down_float)
        binding.tilIncPassId.setEndIconTintList(
            ColorStateList.valueOf(Color.parseColor("#1E3A8A"))
        )
        binding.tilIncPassId.setEndIconOnClickListener {
            val pasesRecientes = viewModel.pases.value.take(15)
            if (pasesRecientes.isEmpty()) {
                Toast.makeText(requireContext(), "No hay pases registrados", Toast.LENGTH_SHORT).show()
                return@setEndIconOnClickListener
            }
            val etiquetas = pasesRecientes.map {
                "${it.id} • ${it.visitanteNombre} (${it.domicilioDestino})"
            }.toTypedArray()

            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Vincular pase a la incidencia")
                .setItems(etiquetas) { _, which ->
                    _binding?.etIncPassId?.setText(pasesRecientes[which].id)
                }
                .show()
        }
    }

    private fun configurarDesplegableEnCampo(
        til: TextInputLayout,
        tituloDialogo: String,
        opciones: Array<String>,
        onSeleccion: (String) -> Unit
    ) {
        til.endIconMode = TextInputLayout.END_ICON_CUSTOM
        til.setEndIconDrawable(android.R.drawable.arrow_down_float)
        til.setEndIconTintList(
            ColorStateList.valueOf(Color.parseColor("#1E3A8A"))
        )
        til.setEndIconOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(tituloDialogo)
                .setItems(opciones) { _, which ->
                    onSeleccion(opciones[which])
                }
                .show()
        }
    }

    private fun obtenerDomiciliosYAreasComunes(): List<String> {
        return listOf(
            "Área Común • Casa Club",
            "Área Común • Alberca",
            "Área Común • Gimnasio",
            "Área Común • Estacionamiento Visitas",
            "Área Común • Áreas Verdes / Salón",
            "Administración / Caseta Central",
            "Zona de Mantenimiento / Servicios"
        )
    }

    private fun obtenerDomiciliosDisponibles(): List<String> {
        val deCuentas = viewModel.cuentasUsuarios.value
            .filter { it.rol == UserRole.RESIDENTE && it.domicilioOCaseta.isNotBlank() }
            .map { it.domicilioOCaseta.trim() }
        val base = listOf(
            "Edif. 7 - Depto. 302",
            "Edif. 4 - Depto. 105",
            "Edif. 2 - Depto. 201"
        )
        return (deCuentas + base).distinct()
    }

    private fun actualizarOpcionesDepartamentosChat() {
        val ctx = context ?: return
        val b = _binding ?: return
        val domicilios = obtenerDomiciliosDisponibles()
        if (domicilios.isEmpty()) return
        val adapterDom = ArrayAdapter(
            ctx,
            android.R.layout.simple_dropdown_item_1line,
            domicilios
        )
        b.actvDeptoRespuestaGuardia.setAdapter(adapterDom)
        if (b.actvDeptoRespuestaGuardia.text.isNullOrBlank()) {
            b.actvDeptoRespuestaGuardia.setText(domicilios.first(), false)
        }
    }

    private fun llamarResidenteDePase(pass: VisitaPass) {
        val cuenta = viewModel.cuentasUsuarios.value.find {
            it.domicilioOCaseta.equals(pass.domicilioDestino, ignoreCase = true)
        }
        val telefono = cuenta?.telefono?.filter { it.isDigit() || it == '+' }
        if (!telefono.isNullOrBlank()) {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telefono"))
            startActivity(intent)
        } else {
            mostrarBannerAcordeonColoreado(
                titulo = "CONTACTO DE DESTINO",
                detalle = "Destino: ${pass.domicilioDestino} (sin teléfono registrado).",
                fondoHex = "#FEF3C7",
                textoHex = "#78350F",
                bordeHex = "#D97706"
            )
        }
    }

    private fun prepararFormularioIncidenciaDesdePase(pass: VisitaPass) {
        val b = _binding ?: return
        b.bodyFormIncidencia.visibility = View.VISIBLE
        sincronizarChevron(b.bodyFormIncidencia, b.ivChevronFormIncidencia)
        b.etIncPassId.setText(pass.id)
        if (b.etIncTitulo.text.isNullOrBlank()) {
            b.etIncTitulo.setText("Incidencia en pase ${pass.id} (${pass.visitanteNombre})")
        }
        b.etIncObservaciones.requestFocus()
        b.scrollGuardia.post {
            val safeBinding = _binding ?: return@post
            safeBinding.scrollGuardia.smoothScrollTo(0, safeBinding.cardFormularioIncidencia.top)
        }
    }

    private fun configurarAcordeonesYChatFlotante() {
        sincronizarChevron(binding.bodyValidacionGuardia, binding.ivChevronValidacionGuardia)
        sincronizarChevron(binding.bodyMonitorGuardia, binding.ivChevronMonitorGuardia)
        sincronizarChevron(binding.bodyFormIncidencia, binding.ivChevronFormIncidencia)
        sincronizarChevron(binding.bodyBitacoraGuardia, binding.ivChevronBitacoraGuardia)
        sincronizarChevron(binding.bodyCortesGuardia, binding.ivChevronCortesGuardia)

        binding.headerValidacionGuardia.setOnClickListener {
            alternarVisibilidad(binding.bodyValidacionGuardia, binding.ivChevronValidacionGuardia)
        }

        binding.headerMonitorGuardia.setOnClickListener {
            alternarVisibilidad(binding.bodyMonitorGuardia, binding.ivChevronMonitorGuardia)
        }

        binding.headerFormIncidencia.setOnClickListener {
            alternarVisibilidad(binding.bodyFormIncidencia, binding.ivChevronFormIncidencia)
        }

        binding.headerBitacoraGuardia.setOnClickListener {
            alternarVisibilidad(binding.bodyBitacoraGuardia, binding.ivChevronBitacoraGuardia)
        }

        binding.headerCortesGuardia.setOnClickListener {
            alternarVisibilidad(binding.bodyCortesGuardia, binding.ivChevronCortesGuardia)
        }

        binding.fabChatBubbleGuardia.setOnClickListener {
            val abriendo = binding.cardChatOverlayGuardia.visibility != View.VISIBLE
            binding.cardChatOverlayGuardia.visibility = if (abriendo) View.VISIBLE else View.GONE
            if (abriendo) {
                viewModel.marcarMensajesLeidosPorGuardia()
                binding.tvBubbleBadgeGuardia.visibility = View.GONE
                if (mensajesAdapter.itemCount > 0) {
                    binding.rvMensajesGuardia.scrollToPosition(mensajesAdapter.itemCount - 1)
                }
            }
        }

        binding.btnCerrarChatBubbleGuardia.setOnClickListener {
            binding.cardChatOverlayGuardia.visibility = View.GONE
        }

        binding.chipGroupChatDeptos.setOnCheckedStateChangeListener { _, checkedIds ->
            val b = _binding ?: return@setOnCheckedStateChangeListener
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            filtroChatDepto = when (id) {
                R.id.chipChat7302 -> "Edif. 7 - Depto. 302"
                R.id.chipChat4105 -> "Edif. 4 - Depto. 105"
                R.id.chipChat2201 -> "Edif. 2 - Depto. 201"
                else -> "TODOS"
            }
            if (filtroChatDepto != "TODOS") {
                b.actvDeptoRespuestaGuardia.setText(filtroChatDepto, false)
            }
            actualizarListaChatGuardia(viewModel.mensajes.value)
        }
    }

    private fun alternarVisibilidad(view: View, chevron: ImageView) {
        view.visibility = if (view.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        sincronizarChevron(view, chevron)
    }

    private fun sincronizarChevron(body: View, chevron: ImageView) {
        chevron.rotation = if (body.visibility == View.VISIBLE) 180f else 0f
    }

    private fun configurarFiltrosYBuscador() {
        binding.chipGroupFiltroVisitas.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            filtroActual = when (id) {
                R.id.chipFiltroProximas -> FiltroVisitasGuardia.PROXIMAS
                R.id.chipFiltroEnUso -> FiltroVisitasGuardia.EN_USO
                R.id.chipFiltroSalidas -> FiltroVisitasGuardia.SALIDAS
                R.id.chipFiltroDenegadas -> FiltroVisitasGuardia.DENEGADAS
                R.id.chipFiltroVencidas -> FiltroVisitasGuardia.VENCIDAS
                R.id.chipFiltroCerradas -> FiltroVisitasGuardia.CERRADAS
                else -> FiltroVisitasGuardia.PROXIMAS
            }
            actualizarMonitorVisitas(viewModel.pases.value)
        }

        binding.etBuscarVisitaGuardia.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                queryBusqueda = s?.toString()?.trim().orEmpty()
                actualizarMonitorVisitas(viewModel.pases.value)
            }
        })
    }

    private fun configurarAccionesOperativas() {
        binding.btnEscanearQr.setOnClickListener {
            val options = ScanOptions().apply {
                setPrompt("Escanea el código QR del pase de visita")
                setBeepEnabled(true)
                setOrientationLocked(true)
            }
            qrScannerLauncher.launch(options)
        }

        binding.btnValidarManual.setOnClickListener {
            val codigo = binding.etCodigoManual.text?.toString()?.trim().orEmpty()
            if (codigo.isEmpty()) {
                binding.etCodigoManual.error = "Ingresa un código de pase"
                return@setOnClickListener
            }
            validarCodigoIngresado(codigo)
        }

        binding.btnAccesoSinQr.setOnClickListener {
            panelAcordeonDenegar?.visibility = View.GONE
            panelAcordeonSinQr?.let { panel ->
                panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
        }

        binding.btnCorteTurno.setOnClickListener {
            confirmarYGenerarCorteTurno()
        }

        binding.btnTomarFotoEvidencia.setOnClickListener {
            val tienePermiso = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (tienePermiso) {
                lanzarCamaraIncidencia()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        binding.btnQuitarFotoEvidencia.setOnClickListener {
            fotoIncidenciaUri = null
            binding.ivPreviewEvidencia.setImageDrawable(null)
            binding.ivPreviewEvidencia.visibility = View.GONE
            binding.btnQuitarFotoEvidencia.visibility = View.GONE
        }

        binding.btnGuardarIncidencia.setOnClickListener {
            val titulo = binding.etIncTitulo.text?.toString()?.trim().orEmpty()
            val observaciones = binding.etIncObservaciones.text?.toString()?.trim().orEmpty()
            val passRef = binding.etIncPassId.text?.toString()?.trim()

            if (titulo.isEmpty()) {
                binding.etIncTitulo.error = "Ingresa o selecciona el título de la incidencia"
                return@setOnClickListener
            }
            if (observaciones.isEmpty()) {
                binding.etIncObservaciones.error = "Describe los detalles de la incidencia"
                return@setOnClickListener
            }

            viewModel.reportarIncidencia(
                passIdRelacionado = passRef,
                titulo = titulo,
                observaciones = observaciones,
                fotoUri = fotoIncidenciaUri?.toString()
            )

            binding.etIncTitulo.text?.clear()
            binding.etIncObservaciones.text?.clear()
            binding.etIncPassId.text?.clear()
            fotoIncidenciaUri = null
            binding.ivPreviewEvidencia.visibility = View.GONE
            binding.btnQuitarFotoEvidencia.visibility = View.GONE
            binding.bodyBitacoraGuardia.visibility = View.VISIBLE
            sincronizarChevron(binding.bodyBitacoraGuardia, binding.ivChevronBitacoraGuardia)

            mostrarBannerAcordeonColoreado(
                titulo = "INCIDENCIA REGISTRADA EN BITÁCORA",
                detalle = titulo,
                fondoHex = "#FEF3C7",
                textoHex = "#78350F",
                bordeHex = "#D97706"
            )
        }

        binding.btnEnviarMensajeGuardia.setOnClickListener {
            val texto = binding.etMensajeGuardia.text?.toString()?.trim().orEmpty()
            val domicilio = binding.actvDeptoRespuestaGuardia.text?.toString()?.trim().orEmpty()
            if (texto.isEmpty()) return@setOnClickListener

            val guardiaNombre = viewModel.usuarioActual.value?.nombreCompleto ?: "Guardia en turno"
            viewModel.enviarMensajeCaseta(
                hiloDepartamento = if (domicilio.isBlank()) "Edif. 7 - Depto. 302" else domicilio,
                remitenteRol = UserRole.GUARDIA,
                remitenteNombre = guardiaNombre,
                contenido = texto,
                esEmergencia = false
            )
            binding.etMensajeGuardia.text?.clear()
        }
    }

    private fun validarCodigoIngresado(codigo: String) {
        val pase = viewModel.buscarPaseParaValidacion(codigo)
        if (pase == null) {
            mostrarBannerAcordeonColoreado(
                titulo = "CÓDIGO NO ENCONTRADO • $codigo",
                detalle = "No existe un pase activo o registrado con ese identificador.",
                fondoHex = "#FEE2E2",
                textoHex = "#991B1B",
                bordeHex = "#DC2626"
            )
            return
        }

        when (pase.obtenerEstadoActual()) {
            PassStatus.ACTIVO -> {
                viewModel.registrarEntrada(pase.id)
                mostrarBannerAcordeonColoreado(
                    titulo = "ENTRADA AUTORIZADA • EN SITIO",
                    detalle = "Visitante: ${pase.visitanteNombre} • Destino: ${pase.domicilioDestino}",
                    fondoHex = "#DCFCE7",
                    textoHex = "#14532D",
                    bordeHex = "#16A34A"
                )
            }
            PassStatus.EN_SITIO -> {
                viewModel.registrarSalida(pase.id)
                mostrarBannerAcordeonColoreado(
                    titulo = "SALIDA CONFIRMADA",
                    detalle = "Visitante: ${pase.visitanteNombre} • Destino: ${pase.domicilioDestino}",
                    fondoHex = "#E0E7FF",
                    textoHex = "#1E1B4B",
                    bordeHex = "#4338CA"
                )
            }
            PassStatus.DENEGADO -> {
                mostrarBannerAcordeonColoreado(
                    titulo = "PASE DENEGADO",
                    detalle = "Visitante: ${pase.visitanteNombre} • Destino: ${pase.domicilioDestino}",
                    fondoHex = "#FEE2E2",
                    textoHex = "#991B1B",
                    bordeHex = "#DC2626"
                )
            }
            PassStatus.VENCIDO -> {
                mostrarBannerAcordeonColoreado(
                    titulo = "PASE VENCIDO",
                    detalle = "Venció el ${dateFormat.format(Date(pase.fechaExpiracion))} • ${pase.visitanteNombre}",
                    fondoHex = "#FEF3C7",
                    textoHex = "#78350F",
                    bordeHex = "#D97706"
                )
            }
            else -> {
                mostrarBannerAcordeonColoreado(
                    titulo = "ESTADO DE PASE: ${pase.obtenerEstadoActual().etiqueta}",
                    detalle = "Visitante: ${pase.visitanteNombre} • ${pase.domicilioDestino}",
                    fondoHex = "#DBEAFE",
                    textoHex = "#1E3A8A",
                    bordeHex = "#2563EB"
                )
            }
        }
    }

    private fun mostrarDialogoDenegar(pass: VisitaPass) {
        val b = _binding ?: return
        pasePendienteDenegar = pass
        panelAcordeonSinQr?.visibility = View.GONE
        panelAcordeonDenegar?.visibility = View.VISIBLE
        b.scrollGuardia.smoothScrollTo(0, 0)
    }

    private fun confirmarYGenerarCorteTurno() {
        val guardiaNombre = viewModel.usuarioActual.value?.nombreCompleto ?: "Guardia en turno"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Generar Corte de Turno")
            .setMessage(
                "Se generará el reporte individual de los accesos, salidas, denegaciones e incidencias atendidos por $guardiaNombre en este turno. ¿Deseas continuar?"
            )
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Generar Corte") { _, _ ->
                val b = _binding ?: return@setPositiveButton
                val corte = viewModel.generarCorteTurnoIndividual()
                b.bodyCortesGuardia.visibility = View.VISIBLE
                sincronizarChevron(b.bodyCortesGuardia, b.ivChevronCortesGuardia)
                b.scrollGuardia.post {
                    val safeBinding = _binding ?: return@post
                    val cardCortes = safeBinding.headerCortesGuardia.parent?.parent as? View
                    val destinoY = cardCortes?.top ?: safeBinding.headerCortesGuardia.top
                    safeBinding.scrollGuardia.smoothScrollTo(0, destinoY)
                }
                mostrarBannerAcordeonColoreado(
                    titulo = "CORTE DE TURNO GENERADO • ${corte.id}",
                    detalle = "Oficial: $guardiaNombre • Guardado en Registros de Cortes de Turno.",
                    fondoHex = "#DBEAFE",
                    textoHex = "#1E3A8A",
                    bordeHex = "#2563EB"
                )
            }
            .show()
    }

    private fun mostrarDialogoDetalleCorte(corte: CorteTurnoRecord) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Reporte ${corte.id} • ${corte.guardiaNombre}")
            .setMessage(corte.resumenDetallado)
            .setPositiveButton("Compartir") { _, _ ->
                compartirTextoReporte(corte)
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }

    private fun compartirTextoReporte(corte: CorteTurnoRecord) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Reporte Corte de Turno ${corte.id}")
            putExtra(Intent.EXTRA_TEXT, corte.resumenDetallado)
        }
        startActivity(Intent.createChooser(intent, "Compartir reporte de corte"))
    }

    private fun lanzarCamaraIncidencia() {
        try {
            val ctx = requireContext()
            val incidentsDir = File(ctx.cacheDir, "incidents").apply {
                if (!exists()) mkdirs()
            }
            val photoFile = File.createTempFile(
                "INC_${System.currentTimeMillis()}_",
                ".jpg",
                incidentsDir
            )
            val uri = FileProvider.getUriForFile(
                ctx,
                "${ctx.packageName}.fileprovider",
                photoFile
            )
            fotoIncidenciaUri = uri
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            mostrarOpcionesAlternativasEvidencia(
                e.localizedMessage ?: "Error al preparar archivo de cámara"
            )
        }
    }

    private fun mostrarOpcionesAlternativasEvidencia(detalleError: String) {
        val ctx = requireContext()
        MaterialAlertDialogBuilder(ctx)
            .setTitle("Evidencia fotográfica ($detalleError)")
            .setItems(
                arrayOf(
                    "Seleccionar imagen de galería",
                    "Generar evidencia de prueba (emulador)"
                )
            ) { _, which ->
                if (which == 0) {
                    pickImageLauncher.launch("image/*")
                } else {
                    val uriPrueba = crearImagenEvidenciaPrueba()
                    if (uriPrueba != null) {
                        fotoIncidenciaUri = uriPrueba
                        mostrarPreviewFoto(uriPrueba)
                        mostrarBannerAcordeonColoreado(
                            titulo = "EVIDENCIA DE PRUEBA ADJUNTADA",
                            detalle = "Se generó una imagen de respaldo para la incidencia.",
                            fondoHex = "#DCFCE7",
                            textoHex = "#14532D",
                            bordeHex = "#16A34A"
                        )
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun crearImagenEvidenciaPrueba(): Uri? {
        return try {
            val ctx = requireContext()
            val dir = File(ctx.cacheDir, "incidents").apply { if (!exists()) mkdirs() }
            val file = File(dir, "EVID_${System.currentTimeMillis()}.png")
            val bmp = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.parseColor("#1E293B"))
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 26f
            }
            canvas.drawText("HOMEACCESS • EVIDENCIA CASETA", 36f, 90f, paint)
            paint.textSize = 20f
            paint.color = Color.parseColor("#93C5FD")
            canvas.drawText("Fecha: ${dateFormat.format(Date())}", 36f, 145f, paint)
            canvas.drawText("Captura de respaldo para prueba de incidencia", 36f, 190f, paint)
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            FileProvider.getUriForFile(
                ctx,
                "${ctx.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun observarViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    viewModel.cuentasUsuarios.collect {
                        actualizarOpcionesDepartamentosChat()
                    }
                }

                launch {
                    viewModel.pases.collect { listaPases ->
                        actualizarMonitorVisitas(listaPases)
                    }
                }

                launch {
                    viewModel.incidencias.collect { todasLasIncidencias ->
                        val b = _binding ?: return@collect
                        val ordenadas = todasLasIncidencias.sortedByDescending { it.timestamp }
                        incidenciaAdapter.submitList(ordenadas)
                        b.tvTituloBitacoraHeader.text =
                            "Bitácora de Incidencias (${ordenadas.size})"
                        tvCountIncidenciasKpi?.text = ordenadas.size.toString()
                        b.tvSinIncidencias.visibility =
                            if (ordenadas.isEmpty()) View.VISIBLE else View.GONE
                    }
                }

                launch {
                    viewModel.cortesTurno.collect { listaCortes ->
                        val b = _binding ?: return@collect
                        val ordenados = listaCortes.sortedByDescending { it.fechaCierre }
                        corteTurnoAdapter.submitList(ordenados)
                        b.tvTituloCortesHeader.text =
                            "Registros de Cortes de Turno (${ordenados.size})"
                        b.tvSinCortesTurno.visibility =
                            if (ordenados.isEmpty()) View.VISIBLE else View.GONE
                    }
                }

                launch {
                    viewModel.mensajes.collect { listaMensajes ->
                        actualizarListaChatGuardia(listaMensajes)
                    }
                }
            }
        }
    }

    private fun actualizarListaChatGuardia(listaMensajes: List<MensajeCaseta>) {
        val b = _binding ?: return
        val ordenados = listaMensajes.sortedBy { it.timestamp }
        b.chipChatTodos.text = "Todos (${ordenados.size})"

        val filtrados = if (filtroChatDepto == "TODOS") {
            ordenados
        } else {
            ordenados.filter { it.hiloDepartamento.equals(filtroChatDepto, ignoreCase = true) }
        }

        mensajesAdapter.submitList(filtrados) {
            val safeBinding = _binding ?: return@submitList
            if (filtrados.isNotEmpty() && safeBinding.cardChatOverlayGuardia.visibility == View.VISIBLE) {
                safeBinding.rvMensajesGuardia.scrollToPosition(filtrados.size - 1)
                viewModel.marcarMensajesLeidosPorGuardia()
            }
        }

        b.tvSinMensajesGuardia.visibility =
            if (filtrados.isEmpty()) View.VISIBLE else View.GONE

        if (b.cardChatOverlayGuardia.visibility == View.VISIBLE) {
            b.tvBubbleBadgeGuardia.visibility = View.GONE
        } else {
            val sinLeer = ordenados.count { !it.leidoPorGuardia && it.remitenteRol == UserRole.RESIDENTE }
            if (sinLeer > 0) {
                b.tvBubbleBadgeGuardia.visibility = View.VISIBLE
                b.tvBubbleBadgeGuardia.text = sinLeer.toString()
            } else {
                b.tvBubbleBadgeGuardia.visibility = View.GONE
            }
        }
    }

    private fun actualizarMonitorVisitas(pases: List<VisitaPass>) {
        val b = _binding ?: return
        val proximas = pases.filter { it.obtenerEstadoActual() == PassStatus.ACTIVO }
        val enSitio = pases.filter { it.obtenerEstadoActual() == PassStatus.EN_SITIO }
        val salidas = pases.filter { it.obtenerEstadoActual() == PassStatus.FINALIZADO }
        val vencidas = pases.filter { it.obtenerEstadoActual() == PassStatus.VENCIDO }
        val denegadas = pases.filter { it.obtenerEstadoActual() == PassStatus.DENEGADO }
        val canceladas = pases.filter { it.obtenerEstadoActual() == PassStatus.CANCELADO }

        tvCountProximasKpi?.text = proximas.size.toString()
        tvCountEnSitioKpi?.text = enSitio.size.toString()
        tvCountSalidasKpi?.text = salidas.size.toString()
        tvCountDenegadasKpi?.text = denegadas.size.toString()

        b.tvTituloMonitorHeader.text = "Monitor de Visitas y Salidas (${pases.size})"
        b.chipFiltroProximas.text = "Próximas (${proximas.size})"
        b.chipFiltroEnUso.text = "En sitio (${enSitio.size})"
        b.chipFiltroSalidas.text = "Salidas (${salidas.size})"
        b.chipFiltroVencidas.text = "Vencidas (${vencidas.size})"
        b.chipFiltroDenegadas.text = "Denegadas (${denegadas.size})"
        b.chipFiltroCerradas.text = "Canceladas (${canceladas.size})"

        val filtradosPorEstado = when (filtroActual) {
            FiltroVisitasGuardia.PROXIMAS -> proximas
            FiltroVisitasGuardia.EN_USO -> enSitio
            FiltroVisitasGuardia.SALIDAS -> salidas
            FiltroVisitasGuardia.DENEGADAS -> denegadas
            FiltroVisitasGuardia.VENCIDAS -> vencidas
            FiltroVisitasGuardia.CERRADAS -> canceladas
        }

        val filtradosFinal = if (queryBusqueda.isBlank()) {
            filtradosPorEstado
        } else {
            filtradosPorEstado.filter {
                it.visitanteNombre.contains(queryBusqueda, ignoreCase = true) ||
                        it.placas.contains(queryBusqueda, ignoreCase = true) ||
                        it.domicilioDestino.contains(queryBusqueda, ignoreCase = true) ||
                        it.id.contains(queryBusqueda, ignoreCase = true)
            }
        }

        visitaGuardiaAdapter.submitList(filtradosFinal)
        b.tvSinVisitasFiltro.visibility =
            if (filtradosFinal.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}