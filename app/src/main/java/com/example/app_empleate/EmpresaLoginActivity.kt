package com.example.app_empleate

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth

class EmpresaLoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_empresa_login)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()

        val btnMenuEmpresaLogin = findViewById<ImageView?>(R.id.btnMenuEmpresaLogin)
        val etIdEmpresa = findViewById<EditText>(R.id.etIdEmpresa)
        val etPasswordEmpresa = findViewById<EditText>(R.id.etPasswordEmpresa)
        val btnIniciarSesionEmpresa = findViewById<MaterialButton>(R.id.btnIniciarSesionEmpresa)
        val tvRegistrarPerfilEmpresa = findViewById<TextView?>(R.id.tvRegistrarPerfilEmpresa)
        val btnGoogleEmpresa = findViewById<ImageButton?>(R.id.btnGoogleEmpresa)
        val btnFacebookEmpresa = findViewById<ImageButton?>(R.id.btnFacebookEmpresa)

        btnMenuEmpresaLogin?.setOnClickListener {
            MenuNavegacionHelper.mostrarMenu(this)
        }

        btnIniciarSesionEmpresa.setOnClickListener {
            val correo = etIdEmpresa.text.toString().trim()
            val pass = etPasswordEmpresa.text.toString().trim()

            if (correo.isEmpty()) {
                etIdEmpresa.error = "Ingresa tu correo o ID de empresa"
                etIdEmpresa.requestFocus()
                return@setOnClickListener
            }
            if (pass.isEmpty()) {
                etPasswordEmpresa.error = "Ingresa la contraseña"
                etPasswordEmpresa.requestFocus()
                return@setOnClickListener
            }

            btnIniciarSesionEmpresa.isEnabled = false

            // Autenticación de Empresa
            auth.signInWithEmailAndPassword(correo, pass)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(this, "¡Bienvenido Portal Empresa!", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, EmpresaHomeActivity::class.java))
                        finish()
                    } else {
                        btnIniciarSesionEmpresa.isEnabled = true
                        Toast.makeText(this, "Error de autenticación empresa: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
        }

        btnGoogleEmpresa?.setOnClickListener {
            Toast.makeText(this, "¡Bienvenido Portal Empresa!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, EmpresaHomeActivity::class.java))
            finish()
        }

        btnFacebookEmpresa?.setOnClickListener {
            Toast.makeText(this, "¡Bienvenido Portal Empresa!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, EmpresaHomeActivity::class.java))
            finish()
        }

        tvRegistrarPerfilEmpresa?.setOnClickListener {
            startActivity(Intent(this, EmpresaRegistroActivity::class.java))
        }
    }
}
