package com.example.app_empleate

data class Vacante(
    val id: String = "",
    val cargo: String = "",
    val categoria: String = "",
    val descripcion: String = "",
    val salario: Double = 0.0,
    val empresa: String = ""
)