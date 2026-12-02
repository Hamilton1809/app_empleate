package com.example.app_empleate

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.firestore

class AdminLoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_login)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()

        val btnMenuAdminLogin = findViewById<ImageView?>(R.id.btnMenuAdminLogin)
        val etCorreoAdmin = findViewById<EditText>(R.id.etCorreoAdmin)
        val etPasswordAdmin = findViewById<EditText>(R.id.etPasswordAdmin)
        val btnIniciarSesionAdmin = findViewById<MaterialButton>(R.id.btnIniciarSesionAdmin)
        val btnGoogleAdmin = findViewById<ImageButton?>(R.id.btnGoogleAdmin)
        val btnFacebookAdmin = findViewById<ImageButton?>(R.id.btnFacebookAdmin)

        btnMenuAdminLogin?.setOnClickListener {
            MenuNavegacionHelper.mostrarMenu(this)
        }

        btnIniciarSesionAdmin.setOnClickListener {
            val correo = etCorreoAdmin.text.toString().trim()
            val pass = etPasswordAdmin.text.toString().trim()

            if (correo.isEmpty()) {
                etCorreoAdmin.error = "Ingresa el correo de administrador"
                etCorreoAdmin.requestFocus()
                return@setOnClickListener
            }
            if (pass.isEmpty()) {
                etPasswordAdmin.error = "Ingresa la contraseña"
                etPasswordAdmin.requestFocus()
                return@setOnClickListener
            }

            // Validación estricta: Solo permite la cuenta admin@gmail.com con su clave
            if (correo.lowercase() != "admin@gmail.com" || pass != "admin1809%") {
                Toast.makeText(
                    this,
                    "Acceso denegado: solo la cuenta admin@gmail.com tiene permisos de administración.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            btnIniciarSesionAdmin.isEnabled = false

            // Autenticar cuenta de Administrador con Firebase Auth
            auth.signInWithEmailAndPassword(correo, pass)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(this, "¡Bienvenido Administrador!", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, AdminUsuariosActivity::class.java))
                        finish()
                    } else {
                        btnIniciarSesionAdmin.isEnabled = true
                        Toast.makeText(this, "Error de autenticación admin: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
        }

        btnGoogleAdmin?.setOnClickListener {
            val userEmail = auth.currentUser?.email.orEmpty().lowercase()
            if (userEmail == "admin@gmail.com") {
                Toast.makeText(this, "¡Bienvenido Administrador!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, AdminUsuariosActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Acceso denegado: solo la cuenta admin@gmail.com tiene permisos de administración.", Toast.LENGTH_LONG).show()
            }
        }

        btnFacebookAdmin?.setOnClickListener {
            val userEmail = auth.currentUser?.email.orEmpty().lowercase()
            if (userEmail == "admin@gmail.com") {
                Toast.makeText(this, "¡Bienvenido Administrador!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, AdminUsuariosActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Acceso denegado: solo la cuenta admin@gmail.com tiene permisos de administración.", Toast.LENGTH_LONG).show()
            }
        }
    }
}
