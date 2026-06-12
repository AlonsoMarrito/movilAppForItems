package com.universidad.moviles.proyectone.api

object ApiConfig {
    // Emulador → PC local: 10.0.2.2 es localhost del host
    private const val BASE_URL = "http://10.0.2.2:3000"

    const val GET_URL = "$BASE_URL/api/datos"
    const val POST_URL = "$BASE_URL/api/datos"
}
