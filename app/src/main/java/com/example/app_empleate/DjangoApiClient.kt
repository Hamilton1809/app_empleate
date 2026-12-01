package com.example.app_empleate

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object DjangoApiClient {

    // Dirección base del servidor Django
    // Usar "http://10.0.2.2:8000/api/" para el emulador de Android Studio
    var BASE_URL = "http://10.0.2.2:8000/api/"

    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())

    fun obtenerVacantes(onSuccess: (List<Vacante>) -> Unit, onError: (String) -> Unit) {
        executor.execute {
            try {
                val url = URL("${BASE_URL}vacantes/")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.setRequestProperty("Accept", "application/json")

                val responseCode = conn.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()

                    val jsonArray = JSONArray(response.toString())
                    val listaVacantes = mutableListOf<Vacante>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        listaVacantes.add(
                            Vacante(
                                id = obj.optString("id", i.toString()),
                                cargo = obj.optString("cargo", ""),
                                categoria = obj.optString("categoria", ""),
                                descripcion = obj.optString("descripcion", ""),
                                salario = obj.optDouble("salario", 0.0),
                                empresa = obj.optString("empresa", "")
                            )
                        )
                    }
                    handler.post { onSuccess(listaVacantes) }
                } else {
                    handler.post { onError("Respuesta Django HTTP $responseCode") }
                }
            } catch (e: Exception) {
                handler.post { onError("Error conectando con Django: ${e.message}") }
            }
        }
    }

    fun crearVacante(
        vacante: Vacante,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        executor.execute {
            try {
                val url = URL("${BASE_URL}vacantes/")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.doOutput = true

                val jsonObject = JSONObject().apply {
                    put("cargo", vacante.cargo)
                    put("categoria", vacante.categoria)
                    put("descripcion", vacante.descripcion)
                    put("salario", vacante.salario)
                    put("empresa", vacante.empresa)
                }

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(jsonObject.toString())
                writer.flush()
                writer.close()

                val responseCode = conn.responseCode
                if (responseCode == HttpURLConnection.HTTP_CREATED || responseCode == HttpURLConnection.HTTP_OK) {
                    handler.post { onSuccess() }
                } else {
                    handler.post { onError("Error guardando en Django: HTTP $responseCode") }
                }
            } catch (e: Exception) {
                handler.post { onError("Error de conexión Django: ${e.message}") }
            }
        }
    }
}
