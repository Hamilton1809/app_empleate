package com.example.app_empleate

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.firestore

class AdminUsuariosAdapter(
    private var usuariosList: List<UsuarioAdminModel>
) : RecyclerView.Adapter<AdminUsuariosAdapter.UsuarioViewHolder>() {

    class UsuarioViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cardUsuarioAdmin: MaterialCardView = itemView.findViewById(R.id.cardUsuarioAdmin)
        val tvNombreUsuario: TextView = itemView.findViewById(R.id.tvNombreUsuario)
        val tvCorreoRol: TextView = itemView.findViewById(R.id.tvCorreoRol)
        val tvBadgeRol: TextView = itemView.findViewById(R.id.tvBadgeRol)
        val swActivo: SwitchMaterial = itemView.findViewById(R.id.swActivo)
        val btnCambiarRol: MaterialButton = itemView.findViewById(R.id.btnCambiarRol)
        val tvEstadoInactivoBadge: TextView = itemView.findViewById(R.id.tvEstadoInactivoBadge)
    }

    fun actualizarLista(nuevaLista: List<UsuarioAdminModel>) {
        this.usuariosList = nuevaLista
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UsuarioViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_usuario_admin, parent, false)
        return UsuarioViewHolder(view)
    }

    override fun onBindViewHolder(holder: UsuarioViewHolder, position: Int) {
        val usuario = usuariosList[position]
        val context = holder.itemView.context
        val currentAdminUid = FirebaseAuth.getInstance().currentUser?.uid

        val nombreMostrar = usuario.nombre.ifEmpty { usuario.correo.substringBefore("@") }
        holder.tvNombreUsuario.text = nombreMostrar
        holder.tvCorreoRol.text = usuario.correo

        // Configuración de Badge de Rol con color único
        val rolTxt = usuario.rol.lowercase()
        holder.tvBadgeRol.text = rolTxt.uppercase()

        val colorBadge = when (rolTxt) {
            "admin" -> Color.parseColor("#7C3AED") // Morado oscuro
            "empresa" -> Color.parseColor("#1E3A8A") // Azul marino
            else -> Color.parseColor("#2563EB") // Azul estándar
        }

        val badgeDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f
            setColor(colorBadge)
        }
        holder.tvBadgeRol.background = badgeDrawable

        // Diferenciación visual si está inactivo
        if (!usuario.activo) {
            holder.cardUsuarioAdmin.alpha = 0.65f
            holder.tvEstadoInactivoBadge.visibility = View.VISIBLE
        } else {
            holder.cardUsuarioAdmin.alpha = 1.0f
            holder.tvEstadoInactivoBadge.visibility = View.GONE
        }

        // Listener del Switch de estado Activo/Inactivo
        holder.swActivo.setOnCheckedChangeListener(null)
        holder.swActivo.isChecked = usuario.activo

        holder.swActivo.setOnCheckedChangeListener { _, isChecked ->
            // Protección: Evitar que el administrador se desactive a sí mismo
            if (usuario.uid == currentAdminUid) {
                holder.swActivo.isChecked = true
                Toast.makeText(context, "No puedes desactivar o quitar el rol a tu propia cuenta de administrador.", Toast.LENGTH_LONG).show()
                return@setOnCheckedChangeListener
            }

            if (usuario.uid.isNotEmpty()) {
                Firebase.firestore.collection("usuarios")
                    .document(usuario.uid)
                    .update("activo", isChecked)
                    .addOnSuccessListener {
                        Toast.makeText(context, "Estado de ${usuario.correo} actualizado", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { error ->
                        holder.swActivo.isChecked = !isChecked
                        Toast.makeText(context, "Error al actualizar: ${error.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
            } else {
                Toast.makeText(context, "Usuario sin ID válido en Firestore", Toast.LENGTH_SHORT).show()
            }
        }

        // Listener para cambiar el Rol
        holder.btnCambiarRol.setOnClickListener {
            // Protección: Evitar que el administrador se quite su propio rol de admin
            if (usuario.uid == currentAdminUid) {
                Toast.makeText(context, "No puedes desactivar o quitar el rol a tu propia cuenta de administrador.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            val roles = arrayOf("candidato", "empresa", "admin")
            AlertDialog.Builder(context)
                .setTitle("Cambiar Rol para ${usuario.correo}")
                .setItems(roles) { _, which ->
                    val nuevoRol = roles[which]
                    if (usuario.uid.isNotEmpty()) {
                        Firebase.firestore.collection("usuarios")
                            .document(usuario.uid)
                            .update("rol", nuevoRol)
                            .addOnSuccessListener {
                                Toast.makeText(context, "Rol de ${usuario.correo} cambiado a '$nuevoRol'", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener { error ->
                                Toast.makeText(context, "Error al cambiar rol: ${error.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    override fun getItemCount(): Int = usuariosList.size
}
