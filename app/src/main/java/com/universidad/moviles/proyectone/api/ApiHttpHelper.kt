package com.universidad.moviles.proyectone.api

import android.content.Context
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject

object ApiHttpHelper {

    fun fetchRegistros(
        context: Context,
        onSuccess: (List<Registro>) -> Unit,
        onError: (String) -> Unit
    ) {
        val request = StringRequest(
            Request.Method.GET,
            ApiConfig.GET_URL,
            { response ->
                try {
                    val json = JSONObject(response)
                    val datos = json.getJSONArray("datos")
                    val registros = buildList {
                        for (i in 0 until datos.length()) {
                            val item = datos.getJSONObject(i)
                            add(
                                Registro(
                                    id = item.getInt("id"),
                                    titulo = item.getString("titulo"),
                                    contenido = item.getString("contenido")
                                )
                            )
                        }
                    }
                    onSuccess(registros)
                } catch (e: Exception) {
                    onError("Respuesta GET inválida: ${e.message}")
                }
            },
            { error -> onError(error.message ?: "No se pudo conectar con la API") }
        )
        Volley.newRequestQueue(context.applicationContext).add(request)
    }

    fun enviarRegistro(
        context: Context,
        titulo: String,
        contenido: String,
        onSuccess: (Registro) -> Unit,
        onError: (String) -> Unit
    ) {
        val jsonBody = JSONObject().apply {
            put("titulo", titulo)
            put("contenido", contenido)
        }

        val request = object : StringRequest(
            Request.Method.POST,
            ApiConfig.POST_URL,
            { response ->
                try {
                    val json = JSONObject(response)
                    val dato = json.getJSONObject("dato")
                    onSuccess(
                        Registro(
                            id = dato.getInt("id"),
                            titulo = dato.getString("titulo"),
                            contenido = dato.getString("contenido")
                        )
                    )
                } catch (e: Exception) {
                    onError("Respuesta POST inválida: ${e.message}")
                }
            },
            { error -> onError(error.message ?: "No se pudo enviar a la API") }
        ) {
            override fun getBody(): ByteArray {
                return jsonBody.toString().toByteArray(Charsets.UTF_8)
            }

            override fun getBodyContentType(): String {
                return "application/json; charset=utf-8"
            }
        }

        Volley.newRequestQueue(context.applicationContext).add(request)
    }
}
