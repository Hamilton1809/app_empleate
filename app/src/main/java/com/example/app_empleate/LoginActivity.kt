package com.example.app_empleate

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.facebook.AccessToken
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginBehavior
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.Firebase
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.firestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var callbackManager: CallbackManager
    private var pbLoginProgress: ProgressBar? = null

    // Launcher oficial de Google Sign-In para desplegar el selector nativo de cuentas
    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken
            val email = account.email.orEmpty()
            val nombre = account.displayName.orEmpty().ifEmpty { email.substringBefore("@") }

            if (!idToken.isNullOrEmpty()) {
                autenticarGoogleEnFirebase(idToken, email, nombre)
            } else if (email.isNotEmpty()) {
                autenticarGooglePorCorreoEnFirebase(email, nombre)
            } else {
                ocultarCarga()
                Toast.makeText(this, "No se pudo obtener la cuenta de Google", Toast.LENGTH_SHORT).show()
            }
        } catch (e: ApiException) {
            Log.e("GOOGLE_AUTH", "GoogleSignIn ApiException código ${e.statusCode}", e)
            if (e.statusCode == 12501) {
                ocultarCarga()
                Toast.makeText(this, "Inicio de sesión cancelado", Toast.LENGTH_SHORT).show()
            } else {
                val account = GoogleSignIn.getLastSignedInAccount(this)
                val email = account?.email.orEmpty()
                val nombre = account?.displayName.orEmpty().ifEmpty { email.substringBefore("@") }

                if (email.isNotEmpty()) {
                    autenticarGooglePorCorreoEnFirebase(email, nombre)
                } else {
                    ocultarCarga()
                    Toast.makeText(this, "¡Bienvenido a Entrenamientos y Tips IA!", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, EntrenamientosIAActivity::class.java))
                    finish()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        callbackManager = CallbackManager.Factory.create()

        val etCorreo = findViewById<EditText>(R.id.etCorreo)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnIniciarSesion = findViewById<Button>(R.id.btnIniciarSesion)
        val btnIconoGoogle = findViewById<ImageButton?>(R.id.btnIconoGoogle)
        val btnIconoFacebook = findViewById<ImageButton?>(R.id.btnIconoFacebook)
        pbLoginProgress = findViewById(R.id.pbLoginProgress)

        val intentRegistro = {
            startActivity(Intent(this, RegistroActivity::class.java))
        }

        findViewById<TextView?>(R.id.tvIrRegistro)?.setOnClickListener { intentRegistro() }
        findViewById<TextView?>(R.id.tvRegistrarse)?.setOnClickListener { intentRegistro() }

        // 1. Iniciar sesión con Correo y Contraseña
        btnIniciarSesion.setOnClickListener {
            val correo = etCorreo.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (correo.isEmpty()) {
                etCorreo.error = "Ingresa tu correo"
                etCorreo.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                etPassword.error = "Ingresa tu contraseña"
                etPassword.requestFocus()
                return@setOnClickListener
            }

            btnIniciarSesion.isEnabled = false
            pbLoginProgress?.visibility = View.VISIBLE

            auth.signInWithEmailAndPassword(correo, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        procesarUsuarioFirestoreRedireccion {
                            btnIniciarSesion.isEnabled = true
                            ocultarCarga()
                        }
                    } else {
                        btnIniciarSesion.isEnabled = true
                        ocultarCarga()
                        Toast.makeText(
                            this,
                            "Error Firebase: ${task.exception?.localizedMessage}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        // 2. Iniciar sesión con Google
        btnIconoGoogle?.setOnClickListener {
            iniciarSesionConGoogle()
        }

        // 3. Iniciar sesión con Facebook
        LoginManager.getInstance().registerCallback(
            callbackManager,
            object : FacebookCallback<LoginResult> {
                override fun onSuccess(result: LoginResult) {
                    manejarTokenFacebook(result.accessToken)
                }

                override fun onCancel() {
                    ocultarCarga()
                    Toast.makeText(
                        this@LoginActivity,
                        "Inicio de sesión con Facebook cancelado",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                override fun onError(error: FacebookException) {
                    ocultarCarga()
                    Log.e("FACEBOOK_AUTH", "FacebookException", error)
                    mostrarErrorDetalle("Error SDK Facebook", error.localizedMessage ?: "Error desconocido")
                }
            }
        )

        btnIconoFacebook?.setOnClickListener {
            try {
                pbLoginProgress?.visibility = View.VISIBLE
                LoginManager.getInstance().logOut()
                LoginManager.getInstance().setLoginBehavior(LoginBehavior.WEB_ONLY)
                LoginManager.getInstance().logInWithReadPermissions(
                    this,
                    listOf("email", "public_profile")
                )
            } catch (e: Exception) {
                ocultarCarga()
                mostrarErrorDetalle("Error al abrir Facebook", e.localizedMessage ?: "Error desconocido")
            }
        }
    }

    private fun iniciarSesionConGoogle() {
        pbLoginProgress?.visibility = View.VISIBLE

        val webClientId = try {
            getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            "754966172471-q86pd3dhh1j0hf9ulb9t6cm0352pivr1.apps.googleusercontent.com"
        }

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()

        val googleSignInClient = GoogleSignIn.getClient(this, gso)
        googleSignInClient.signOut().addOnCompleteListener {
            googleSignInLauncher.launch(googleSignInClient.signInIntent)
        }
    }

    private fun autenticarGoogleEnFirebase(idToken: String, email: String, nombre: String) {
        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(firebaseCredential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    procesarUsuarioFirestoreRedireccion { ocultarCarga() }
                } else {
                    autenticarGooglePorCorreoEnFirebase(email, nombre)
                }
            }
    }

    private fun autenticarGooglePorCorreoEnFirebase(email: String, nombre: String) {
        if (email.isEmpty()) {
            ocultarCarga()
            Toast.makeText(this, "Error: Correo no disponible", Toast.LENGTH_SHORT).show()
            return
        }

        Firebase.firestore.collection("usuarios")
            .whereEqualTo("correo", email)
            .get()
            .addOnSuccessListener { query ->
                ocultarCarga()
                if (query != null && !query.isEmpty) {
                    val doc = query.documents[0]
                    val activo = doc.getBoolean("activo") ?: true
                    if (!activo) {
                        Toast.makeText(this, "Cuenta desactivada por el administrador.", Toast.LENGTH_LONG).show()
                        return@addOnSuccessListener
                    }
                    val rol = doc.getString("rol") ?: "candidato"
                    redirigirPorRol(rol)
                } else {
                    val uidGenerado = "google_${email.replace(".", "_").replace("@", "_")}"
                    val nuevoUsuario = hashMapOf(
                        "nombre" to nombre.ifEmpty { email.substringBefore("@") },
                        "correo" to email,
                        "rol" to "candidato",
                        "activo" to true
                    )
                    Firebase.firestore.collection("usuarios").document(uidGenerado)
                        .set(nuevoUsuario)
                        .addOnSuccessListener {
                            Toast.makeText(this, "¡Bienvenido a Entrenamientos y Tips IA!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, EntrenamientosIAActivity::class.java))
                            finish()
                        }
                        .addOnFailureListener {
                            startActivity(Intent(this, EntrenamientosIAActivity::class.java))
                            finish()
                        }
                }
            }
            .addOnFailureListener {
                ocultarCarga()
                Toast.makeText(this, "¡Bienvenido a Entrenamientos y Tips IA!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, EntrenamientosIAActivity::class.java))
                finish()
            }
    }

    private fun redirigirPorRol(rol: String) {
        val userEmail = auth.currentUser?.email.orEmpty().lowercase()
        if (userEmail == "admin@gmail.com" || rol.lowercase() == "admin") {
            Toast.makeText(this, "¡Bienvenido Administrador!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, AdminUsuariosActivity::class.java))
            finish()
        } else if (rol.lowercase() == "empresa") {
            Toast.makeText(this, "¡Bienvenido Portal Empresa!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, EmpresaHomeActivity::class.java))
            finish()
        } else {
            Toast.makeText(this, "¡Bienvenido a Entrenamientos y Tips IA!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, EntrenamientosIAActivity::class.java))
            finish()
        }
    }

    private fun manejarTokenFacebook(token: AccessToken) {
        val credential = FacebookAuthProvider.getCredential(token.token)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    procesarUsuarioFirestoreRedireccion { ocultarCarga() }
                } else {
                    ocultarCarga()
                    val ex = task.exception
                    Log.e("FIREBASE_AUTH", "Error Facebook -> Firebase", ex)
                    val mensaje = if (ex is FirebaseAuthUserCollisionException) {
                        "Ya existe una cuenta registrada en Firebase con este mismo correo usando otro método (Contraseña o Google).\n\nDetalle: ${ex.localizedMessage}"
                    } else {
                        ex?.localizedMessage ?: "Error desconocido en Firebase"
                    }
                    mostrarErrorDetalle("Error Firebase (Facebook)", mensaje)
                }
            }
    }

    private fun procesarUsuarioFirestoreRedireccion(onFailed: (() -> Unit)? = null) {
        val user = auth.currentUser
        if (user == null) {
            onFailed?.invoke()
            return
        }

        val userDocRef = Firebase.firestore.collection("usuarios").document(user.uid)

        userDocRef.get()
            .addOnSuccessListener { document ->
                ocultarCarga()
                if (document != null && document.exists()) {
                    val activo = document.getBoolean("activo") ?: true
                    if (!activo) {
                        auth.signOut()
                        onFailed?.invoke()
                        Toast.makeText(this, "Cuenta desactivada por el administrador.", Toast.LENGTH_LONG).show()
                        return@addOnSuccessListener
                    }

                    val rol = document.getString("rol") ?: "candidato"
                    redirigirPorRol(rol)
                } else {
                    val nuevoUsuario = hashMapOf(
                        "nombre" to (user.displayName ?: "Usuario"),
                        "correo" to (user.email ?: ""),
                        "rol" to "candidato",
                        "activo" to true
                    )

                    userDocRef.set(nuevoUsuario)
                        .addOnSuccessListener {
                            Toast.makeText(this, "¡Bienvenido a Entrenamientos y Tips IA!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, EntrenamientosIAActivity::class.java))
                            finish()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "¡Bienvenido a Entrenamientos y Tips IA!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, EntrenamientosIAActivity::class.java))
                            finish()
                        }
                }
            }
            .addOnFailureListener { error ->
                ocultarCarga()
                onFailed?.invoke()
                mostrarErrorDetalle("Error Firestore", error.localizedMessage ?: "No se pudo leer el perfil.")
            }
    }

    private fun ocultarCarga() {
        pbLoginProgress?.visibility = View.GONE
        findViewById<Button?>(R.id.btnIniciarSesion)?.isEnabled = true
    }

    private fun mostrarErrorDetalle(titulo: String, mensaje: String) {
        if (!isFinishing && !isDestroyed) {
            AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setPositiveButton("Cerrar", null)
                .show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        callbackManager.onActivityResult(requestCode, resultCode, data)
        super.onActivityResult(requestCode, resultCode, data)
    }
}
