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

            btnIniciarSesionAdmin.isEnabled = false

            // Autenticación estricta con Firebase Auth
            auth.signInWithEmailAndPassword(correo, pass)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        verificarAdminYRedirigir {
                            btnIniciarSesionAdmin.isEnabled = true
                        }
                    } else {
                        btnIniciarSesionAdmin.isEnabled = true
                        Toast.makeText(this, "Error de autenticación admin: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
        }

        btnGoogleAdmin?.setOnClickListener {
            Toast.makeText(this, "Iniciando sesión con Google Admin...", Toast.LENGTH_SHORT).show()
            verificarAdminYRedirigir {}
        }

        btnFacebookAdmin?.setOnClickListener {
            Toast.makeText(this, "Iniciando sesión con Facebook Admin...", Toast.LENGTH_SHORT).show()
            verificarAdminYRedirigir {}
        }
    }

    private fun verificarAdminYRedirigir(onFailed: () -> Unit) {
        val uid = auth.currentUser?.uid ?: run {
            onFailed()
            Toast.makeText(this, "Error: No se pudo obtener la sesión", Toast.LENGTH_SHORT).show()
            return
        }

        Firebase.firestore.collection("usuarios").document(uid).get()
            .addOnSuccessListener { document ->
                if (document == null || !document.exists()) {
                    auth.signOut()
                    onFailed()
                    Toast.makeText(this, "Usuario sin permisos asignados en la base de datos.", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }

                val activo = document.getBoolean("activo") ?: true
                if (!activo) {
                    auth.signOut()
                    onFailed()
                    Toast.makeText(this, "Cuenta desactivada por el administrador.", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }

                val rol = document.getString("rol") ?: ""
                if (rol.lowercase() == "admin") {
                    Toast.makeText(this, "¡Bienvenido Administrador!", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, AdminUsuariosActivity::class.java))
                    finish()
                } else {
                    auth.signOut()
                    onFailed()
                    Toast.makeText(this, "Acceso denegado: esta cuenta no tiene permisos de administrador.", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener { error ->
                auth.signOut()
                onFailed()
                Toast.makeText(this, "Error al verificar rol: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
            }
    }
}
