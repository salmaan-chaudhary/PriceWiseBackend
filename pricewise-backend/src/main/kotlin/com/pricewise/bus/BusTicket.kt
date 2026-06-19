package com.pricewise.bus

import jakarta.persistence.*

@Entity
class BusTicket(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    val operator: String = "",        // service_name e.g. "Road Master Bus"
    val busType: String = "",         // bustype e.g. "Premium Cruise"
    val fromCity: String = "",
    val toCity: String = "",
    val departure: String = "",       // "16:15"
    val arrival: String = "",         // "19:30"
    val duration: String = "",        // "03h 15m"
    val price: Double = 0.0,          // discounted fare (for sorting)
    val originalFare: Double = 0.0,
    val availableSeats: Int = 0,
    val rating: Double = 0.0,
    @Column(length = 1000) val thumb: String = ""
)
