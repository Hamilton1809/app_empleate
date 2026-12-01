package com.example.app_empleate

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore

class AdminUsuariosActivity : AppCompatActivity() {

    private val db = Firebase.firestore
    private var listenerRegistration: ListenerRegistration? = null
    private val usuariosListaCompleta = mutableListOf<UsuarioAdminModel>()
    private val usuariosListaFiltrada = mutableListOf<UsuarioAdminModel>()
    private lateinit var adapter: AdminUsuariosAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_usuarios)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val btnCerrarSesionAdmin = findViewById<ImageView>(R.id.btnCerrarSesionAdmin)
        val btnMenuAdminUsuarios = findViewById<ImageView?>(R.id.btnMenuAdminUsuarios)
        val etBuscarUsuarioAdmin = findViewById<EditText>(R.id.etBuscarUsuarioAdmin)
        val tvResumenUsuariosAdmin = findViewById<TextView>(R.id.tvResumenUsuariosAdmin)
        val rvUsuariosAdmin = findViewById<RecyclerView>(R.id.rvUsuariosAdmin)

        rvUsuariosAdmin.layoutManager = LinearLayoutManager(this)
        adapter = AdminUsuariosAdapter(usuariosListaFiltrada)
        rvUsuariosAdmin.adapter = adapter

        // Botón Cerrar Sesión
        btnCerrarSesionAdmin.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            Toast.makeText(this, "Sesión de administrador cerrada", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        btnMenuAdminUsuarios?.setOnClickListener {
            MenuNavegacionHelper.mostrarMenu(this)
        }

        fun aplicarFiltroYActualizarResumen(query: String = "") {
            val q = query.lowercase().trim()
            usuariosListaFiltrada.clear()

            val filtrados = if (q.isEmpty()) {
                usuariosListaCompleta
            } else {
                usuariosListaCompleta.filter {
                    it.nombre.lowercase().contains(q) || it.correo.lowercase().contains(q)
                }
            }
            usuariosListaFiltrada.addAll(filtrados)
            adapter.notifyDataSetChanged()

            val total = usuariosListaCompleta.size
            val activos = usuariosListaCompleta.count { it.activo }
            val inactivos = total - activos
            tvResumenUsuariosAdmin.text = "Total: $total usuarios | Activos: $activos | Inactivos: $inactivos"
        }

        // Búsqueda en tiempo real
        etBuscarUsuarioAdmin.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                aplicarFiltroYActualizarResumen(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Escuchar en tiempo real la colección "usuarios" de Firestore
        listenerRegistration = db.collection("usuarios")
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Toast.makeText(this, "Error al cargar usuarios: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    usuariosListaCompleta.clear()
                    for (doc in snapshots.documents) {
                        val uid = doc.id
                        val nombre = doc.getString("nombre") ?: ""
                        val correo = doc.getString("correo") ?: doc.getString("email") ?: ""
                        val rol = doc.getString("rol") ?: "candidato"
                        val activo = doc.getBoolean("activo") ?: true

                        usuariosListaCompleta.add(
                            UsuarioAdminModel(
                                uid = uid,
                                nombre = nombre,
                                correo = correo,
                                rol = rol,
                                activo = activo
                            )
                        )
                    }
                    aplicarFiltroYActualizarResumen(etBuscarUsuarioAdmin.text.toString())
                }
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        listenerRegistration?.remove()
    }
}
