package com.example.pulsoappmovil.data.remote

object ApiConfig {
    // Servidor en producción desplegado en Render (Única URL base)
    var BASE_URL: String = "https://backendpulso.onrender.com/api/"

    val USE_BACKEND: Boolean
        get() = true
}
