package com.example.concertx.model

data class Concert(
    val concertId: Int,
    val title: String,
    val artist: String,
    val venue: String,
    val city: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val date: String,
    val price: Int,
    val image: String = "",
    val description: String,
    val stock: Int
)
