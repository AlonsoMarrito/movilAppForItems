package com.universidad.moviles.proyectone.wear.api

import android.content.Context
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject

object ApiHttpHelper {

    fun executeGet(
        context: Context,
        url: String = ApiConfig.GET_URL,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val request = StringRequest(
            Request.Method.GET,
            url,
            { response -> onSuccess(response) },
            { error -> onError(error.message ?: "Error en GET") }
        )
        Volley.newRequestQueue(context.applicationContext).add(request)
    }

    fun executePost(
        context: Context,
        url: String = ApiConfig.POST_URL,
        titulo: String,
        contenido: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val jsonBody = JSONObject().apply {
            put("title", titulo)
            put("body", contenido)
            put("userId", 1)
        }

        val request = object : StringRequest(
            Request.Method.POST,
            url,
            { response -> onSuccess(response) },
            { error -> onError(error.message ?: "Error en POST") }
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
