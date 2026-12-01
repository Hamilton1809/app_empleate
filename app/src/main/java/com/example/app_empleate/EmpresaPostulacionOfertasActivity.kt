package com.example.app_empleate

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore

class EmpresaPostulacionOfertasActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_empresa_postulacion_ofertas)

        val btnMenuEmpresaPostulacion = findViewById<ImageView?>(R.id.btnMenuEmpresaPostulacion)
        val etCargo = findViewById<EditText>(R.id.etBuscarPostulaciones)
        val spCategorias = findViewById<Spinner>(R.id.spCategorias)
        val etEmpresa = findViewById<EditText?>(R.id.etNombreEmpresa)
        val etSalario = findViewById<EditText?>(R.id.etSalarioEmpresa)
        val etRequisitos = findViewById<EditText>(R.id.etRequisitos)
        val btnPublicarOferta = findViewById<MaterialButton>(R.id.btnPublicarOferta)

        val categorias = arrayOf("Administración", "Desarrollo de Software", "Atención al Cliente", "Ventas", "Marketing")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categorias)
        spCategorias.adapter = adapter

        btnMenuEmpresaPostulacion?.setOnClickListener {
            MenuNavegacionHelper.mostrarMenu(this)
        }

        btnPublicarOferta.setOnClickListener {
            // 1. Toast inicial para confirmar que el clic funciona
            Toast.makeText(this, "Intentando publicar...", Toast.LENGTH_SHORT).show()

            val cargo = etCargo.text.toString().trim()
            val categoria = spCategorias.selectedItem?.toString() ?: "Administración"
            val empresa = etEmpresa?.text?.toString()?.trim().orEmpty().ifEmpty { "Empresa Confidencial" }
            val descripcion = etRequisitos.text.toString().trim().ifEmpty { "Requisitos y funciones según perfil." }
            val salarioStr = etSalario?.text?.toString()?.trim().orEmpty()
            val salario = salarioStr.toDoubleOrNull() ?: 2500000.0

            if (cargo.isEmpty()) {
                etCargo.error = "El cargo de la vacante es obligatorio *"
                etCargo.requestFocus()
                return@setOnClickListener
            }

            btnPublicarOferta.isEnabled = false

            // 2. Guardar los campos directamente en la colección "vacantes" de Firebase.firestore
            val datosVacante = hashMapOf(
                "cargo" to cargo,
                "categoria" to categoria,
                "empresa" to empresa,
                "salario" to salario,
                "descripcion" to descripcion
            )

            Firebase.firestore.collection("vacantes")
                .add(datosVacante)
                .addOnSuccessListener {
                    btnPublicarOferta.isEnabled = true
                    Toast.makeText(this, "¡Oferta '$cargo' publicada con éxito en Firestore!", Toast.LENGTH_LONG).show()
                    val intent = Intent(this, EmpresaHomeActivity::class.java)
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener { error ->
                    btnPublicarOferta.isEnabled = true
                    Toast.makeText(this, "Error al publicar: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
                }
        }
    }
}
