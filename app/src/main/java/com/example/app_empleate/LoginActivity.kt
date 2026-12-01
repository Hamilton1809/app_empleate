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
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var credentialManager: CredentialManager
    private lateinit var callbackManager: CallbackManager
    private var pbLoginProgress: ProgressBar? = null

    // Respaldo clásico de Google Sign-In para emuladores y dispositivos donde CredentialManager falle
    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken
            if (idToken != null) {
                autenticarGoogleEnFirebase(idToken)
            } else {
                ocultarCarga()
                mostrarErrorDetalle("Error Google", "Google no devolvió el token de identificación (idToken nulo).")
            }
        } catch (e: ApiException) {
            ocultarCarga()
            Log.e("GOOGLE_AUTH", "ApiException código ${e.statusCode}", e)
            mostrarErrorDetalle(
                "Error Google (Código ${e.statusCode})",
                "Detalle: ${e.localizedMessage}\n\nSi el código es 10, verifica que el SHA-1 esté guardado en Firebase y el google-services.json actualizado."
            )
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
        credentialManager = CredentialManager.create(this)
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
        val webClientId = "754966172471-q86pd3dhh1j0hf9ulb9t6cm0352pivr1.apps.googleusercontent.com"

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        lifecycleScope.launch {
            try {
                val result: GetCredentialResponse = credentialManager.getCredential(
                    request = request,
                    context = this@LoginActivity
                )
                manejarCredencialGoogle(result)
            } catch (e: GetCredentialException) {
                Log.w("GOOGLE_AUTH", "CredentialManager falló (${e.type}), usando respaldo GoogleSignIn", e)
                iniciarGoogleClasico(webClientId)
            }
        }
    }

    private fun iniciarGoogleClasico(webClientId: String) {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()

        val googleSignInClient = GoogleSignIn.getClient(this, gso)
        googleSignInClient.signOut().addOnCompleteListener {
            googleSignInLauncher.launch(googleSignInClient.signInIntent)
        }
    }

    private fun manejarCredencialGoogle(result: GetCredentialResponse) {
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            autenticarGoogleEnFirebase(googleIdTokenCredential.idToken)
        } else {
            ocultarCarga()
            mostrarErrorDetalle("Error Google", "Tipo de credencial no compatible.")
        }
    }

    private fun autenticarGoogleEnFirebase(idToken: String) {
        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(firebaseCredential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    procesarUsuarioFirestoreRedireccion { ocultarCarga() }
                } else {
                    ocultarCarga()
                    Log.e("FIREBASE_AUTH", "Error Google -> Firebase", task.exception)
                    mostrarErrorDetalle(
                        "Error Firebase (Google)",
                        task.exception?.localizedMessage ?: "Error al autenticar con Firebase"
                    )
                }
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
                    when (rol.lowercase()) {
                        "admin" -> {
                            Toast.makeText(this, "¡Bienvenido Administrador!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, AdminUsuariosActivity::class.java))
                            finish()
                        }
                        "empresa" -> {
                            Toast.makeText(this, "¡Bienvenido Portal Empresa!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, EmpresaHomeActivity::class.java))
                            finish()
                        }
                        else -> {
                            Toast.makeText(this, "¡Bienvenido a EMPLEATE!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, BuscarEmpleoActivity::class.java))
                            finish()
                        }
                    }
                } else {
                    val nuevoUsuario = hashMapOf(
                        "nombre" to (user.displayName ?: "Usuario"),
                        "correo" to (user.email ?: ""),
                        "rol" to "candidato",
                        "activo" to true
                    )

                    userDocRef.set(nuevoUsuario)
                        .addOnSuccessListener {
                            Toast.makeText(this, "¡Bienvenido a EMPLEATE!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, BuscarEmpleoActivity::class.java))
                            finish()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "¡Bienvenido a EMPLEATE!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, BuscarEmpleoActivity::class.java))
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