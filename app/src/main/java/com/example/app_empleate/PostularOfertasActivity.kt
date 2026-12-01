package com.example.app_empleate

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class PostularOfertasActivity : AppCompatActivity() {

    private val repository = VacantesRepository()
    private var listenerRegistration: ListenerRegistration? = null
    private val tarjetasFirestore = mutableListOf<MaterialCardView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_postular_ofertas)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val btnMenuOfertas = findViewById<ImageView>(R.id.btnMenuOfertas)
        val pbCargandoOfertas = findViewById<ProgressBar?>(R.id.pbCargandoOfertas)
        val layoutSinResultados = findViewById<LinearLayout>(R.id.layoutSinResultados)
        val btnVerTodasOfertas = findViewById<MaterialButton>(R.id.btnVerTodasOfertas)
        val containerVacantesDinamicas = findViewById<LinearLayout?>(R.id.containerVacantesDinamicas)

        val cardOferta1 = findViewById<MaterialCardView>(R.id.cardOferta1)
        val cardOferta2 = findViewById<MaterialCardView>(R.id.cardOferta2)
        val cardOferta3 = findViewById<MaterialCardView>(R.id.cardOferta3)

        val btnPostular1 = findViewById<MaterialButton>(R.id.btnPostular1)
        val btnPostular2 = findViewById<MaterialButton>(R.id.btnPostular2)
        val btnPostular3 = findViewById<MaterialButton>(R.id.btnPostular3)

        val filtroCargo = intent.getStringExtra("FILTRO_CARGO")?.lowercase().orEmpty()
        val filtroCiudad = intent.getStringExtra("FILTRO_CIUDAD")?.lowercase().orEmpty()

        fun actualizarEstadoSinResultados() {
            val hayEstaticasVisibles = cardOferta1.visibility == View.VISIBLE ||
                    cardOferta2.visibility == View.VISIBLE ||
                    cardOferta3.visibility == View.VISIBLE
            val hayDinamicasVisibles = tarjetasFirestore.any { it.visibility == View.VISIBLE }

            layoutSinResultados.visibility =
                if (!hayEstaticasVisibles && !hayDinamicasVisibles) View.VISIBLE else View.GONE
        }

        // Filtrado de tarjetas estáticas
        if (filtroCargo.isNotEmpty() || filtroCiudad.isNotEmpty()) {
            val coincide1 = (filtroCargo.isEmpty() || "auxiliar administrativo".contains(filtroCargo)) &&
                    (filtroCiudad.isEmpty() || "popayán popayan cauca".contains(filtroCiudad))
            val coincide2 = (filtroCargo.isEmpty() || "desarrollador junior".contains(filtroCargo)) &&
                    (filtroCiudad.isEmpty() || "cali valle".contains(filtroCiudad))
            val coincide3 = (filtroCargo.isEmpty() || "atención atencion al cliente".contains(filtroCargo)) &&
                    (filtroCiudad.isEmpty() || "bogotá bogota".contains(filtroCiudad))

            cardOferta1.visibility = if (coincide1) View.VISIBLE else View.GONE
            cardOferta2.visibility = if (coincide2) View.VISIBLE else View.GONE
            cardOferta3.visibility = if (coincide3) View.VISIBLE else View.GONE
            actualizarEstadoSinResultados()
        }

        pbCargandoOfertas?.visibility = View.VISIBLE

        // Escucha en tiempo real de Firestore para vacantes
        listenerRegistration = repository.escucharVacantes(
            onResult = { listaVacantes ->
                pbCargandoOfertas?.visibility = View.GONE
                containerVacantesDinamicas?.removeAllViews()
                tarjetasFirestore.clear()

                Toast.makeText(this, "Se cargaron ${listaVacantes.size} vacantes desde Firebase", Toast.LENGTH_SHORT).show()

                listaVacantes.forEach { vacante ->
                    val coincideCargo = filtroCargo.isEmpty() ||
                            vacante.cargo.lowercase().contains(filtroCargo) ||
                            vacante.categoria.lowercase().contains(filtroCargo)
                    val coincideCiudad = filtroCiudad.isEmpty() ||
                            vacante.descripcion.lowercase().contains(filtroCiudad) ||
                            vacante.empresa.lowercase().contains(filtroCiudad)

                    val tarjeta = crearTarjetaVacante(vacante)
                    tarjeta.visibility = if (coincideCargo && coincideCiudad) View.VISIBLE else View.GONE

                    containerVacantesDinamicas?.addView(tarjeta)
                    tarjetasFirestore.add(tarjeta)
                }

                actualizarEstadoSinResultados()
            },
            onError = { error ->
                pbCargandoOfertas?.visibility = View.GONE
                Toast.makeText(
                    this,
                    "Error al leer vacantes de Firestore: ${error.localizedMessage ?: error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        )

        btnVerTodasOfertas.setOnClickListener {
            layoutSinResultados.visibility = View.GONE
            cardOferta1.visibility = View.VISIBLE
            cardOferta2.visibility = View.VISIBLE
            cardOferta3.visibility = View.VISIBLE
            tarjetasFirestore.forEach { it.visibility = View.VISIBLE }
        }

        btnMenuOfertas?.setOnClickListener {
            MenuNavegacionHelper.mostrarMenu(this)
        }

        btnPostular1.setOnClickListener {
            confirmarPostulacion("Auxiliar Administrativo", "Soluciones S.A.", btnPostular1)
        }

        btnPostular2.setOnClickListener {
            confirmarPostulacion("Desarrollador Junior", "TecnoSoft", btnPostular2)
        }

        btnPostular3.setOnClickListener {
            confirmarPostulacion("Atención al Cliente", "GlobalService", btnPostular3)
        }
    }

    private fun crearTarjetaVacante(vacante: Vacante): MaterialCardView {
        val card = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(16)
            }
            radius = dp(18).toFloat()
            cardElevation = dp(3).toFloat()
            setCardBackgroundColor(Color.parseColor("#E6F0FF"))
            setStrokeColor(Color.parseColor("#BFDBFE"))
            strokeWidth = dp(1)
        }

        val contenido = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        val headerCargo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }

        val iconCargo = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply {
                marginEnd = dp(8)
            }
            setImageResource(android.R.drawable.ic_menu_myplaces)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#1E3A8A"))
        }

        val tvCargo = TextView(this).apply {
            text = vacante.cargo.ifEmpty { "VACANTE DE EMPLEO" }.uppercase()
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        }

        headerCargo.addView(iconCargo)
        headerCargo.addView(tvCargo)

        val tvEmpresa = TextView(this).apply {
            val emp = vacante.empresa.ifEmpty { "Empresa Confidencial" }
            val cat = vacante.categoria.ifEmpty { "General" }
            text = "Empresa: $emp ($cat)"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E293B"))
            setPadding(dp(32), 0, 0, dp(2))
        }

        val formatoMoneda = NumberFormat.getCurrencyInstance(Locale("es", "CO")).apply {
            maximumFractionDigits = 0
        }
        val tvSalario = TextView(this).apply {
            val salarioTxt = if (vacante.salario > 0) {
                "${formatoMoneda.format(vacante.salario)} COP"
            } else {
                "A convenir"
            }
            text = "Salario: $salarioTxt"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.parseColor("#047857"))
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(32), 0, 0, dp(6))
        }

        val tvDescripcion = TextView(this).apply {
            text = vacante.descripcion.ifEmpty { "Sin descripción disponible." }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.parseColor("#334155"))
            setPadding(dp(32), 0, 0, dp(14))
        }

        val btnPostular = MaterialButton(this).apply {
            text = "Postularme"
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2196F3"))
            cornerRadius = dp(22)
            layoutParams = LinearLayout.LayoutParams(dp(180), dp(44)).apply {
                gravity = android.view.Gravity.CENTER_HORIZONTAL
            }
            setOnClickListener {
                confirmarPostulacion(
                    vacante.cargo.ifEmpty { "esta vacante" },
                    vacante.empresa.ifEmpty { "la empresa" },
                    this
                )
            }
        }

        contenido.addView(headerCargo)
        contenido.addView(tvEmpresa)
        contenido.addView(tvSalario)
        contenido.addView(tvDescripcion)
        contenido.addView(btnPostular)
        card.addView(contenido)

        return card
    }

    private fun dp(valor: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            valor.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun confirmarPostulacion(cargo: String, empresa: String, boton: MaterialButton) {
        AlertDialog.Builder(this)
            .setTitle("Confirmar postulación")
            .setMessage("¿Deseas enviar tu hoja de vida al cargo de $cargo en $empresa?")
            .setPositiveButton("Sí, postularme") { _, _ ->
                boton.text = "¡Postulado!"
                boton.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1E3A8A"))
                boton.isEnabled = false
                AdminRegistroGlobalRepository.registrarPostulacion(
                    correo = "usuario@gmail.com",
                    cargo = cargo,
                    empresa = empresa
                )
                Toast.makeText(this, "Postulación enviada a $empresa", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        listenerRegistration?.remove()
    }
}
