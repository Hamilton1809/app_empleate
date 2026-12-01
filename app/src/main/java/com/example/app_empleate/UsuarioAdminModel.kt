package com.example.app_empleate

data class UsuarioAdminModel(
    val uid: String = "",
    val nombre: String = "",
    val correo: String = "",
    val rol: String = "candidato",
    val activo: Boolean = true
)
