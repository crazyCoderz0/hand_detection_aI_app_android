package com.crazycoderz.detectionapp.location

data class CaptureLocation(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String = "Address unavailable",
    val city: String = "",
    val state: String = "",
    val country: String = "",
    val postalCode: String = ""
)
