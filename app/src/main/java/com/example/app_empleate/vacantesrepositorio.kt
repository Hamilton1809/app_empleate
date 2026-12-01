package com.example.app_empleate

import com.google.firebase.Firebase
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore

class VacantesRepository {

    private val db = Firebase.firestore
    private val vacantesRef = db.collection("vacantes")

    fun crearVacante(
        cargo: String,
        categoria: String,
        descripcion: String,
        salario: Double,
        empresa: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val nuevaVacanteMap = hashMapOf(
            "cargo" to cargo,
            "categoria" to categoria,
            "descripcion" to descripcion,
            "salario" to salario,
            "empresa" to empresa
        )

        vacantesRef.add(nuevaVacanteMap)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onError(exception) }
    }

    fun escucharVacantes(
        onResult: (List<Vacante>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return vacantesRef.addSnapshotListener { snapshots, error ->
            if (error != null) {
                onError(error)
                return@addSnapshotListener
            }

            if (snapshots != null) {
                val lista = snapshots.documents.map { doc ->
                    val salarioRaw = doc.get("salario")
                    val salarioNumerico = when (salarioRaw) {
                        is Number -> salarioRaw.toDouble()
                        is String -> salarioRaw
                            .replace("$", "")
                            .replace(".", "")
                            .replace(",", "")
                            .trim()
                            .toDoubleOrNull() ?: 0.0
                        else -> 0.0
                    }

                    Vacante(
                        id = doc.id,
                        cargo = doc.getString("cargo")
                            ?: doc.getString("titulo")
                            ?: "",
                        categoria = doc.getString("categoria") ?: "",
                        descripcion = doc.getString("descripcion") ?: "",
                        salario = salarioNumerico,
                        empresa = doc.getString("empresa") ?: ""
                    )
                }
                onResult(lista)
            }
        }
    }
}
