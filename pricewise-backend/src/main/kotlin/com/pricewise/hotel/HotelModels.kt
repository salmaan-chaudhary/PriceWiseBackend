package com.pricewise.hotel

data class Hotel(
    val hotelName: String,
    val rating: Double,
    val pricePkr: String,
    val imageUrl: String
)

data class HotelResponse(
    val city: String,
    val totalFound: Int,
    val hotels: List<Hotel>
)