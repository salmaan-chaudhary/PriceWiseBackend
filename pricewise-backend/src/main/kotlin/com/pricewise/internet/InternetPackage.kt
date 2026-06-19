package com.pricewise.internet

import jakarta.persistence.*

@Entity
class InternetPackage(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    val provider: String = "",      // Jazz, Zong, Nayatel, PTCL...
    val type: String = "",          // "MOBILE" or "BROADBAND"
    val packageName: String = "",
    val price: Double = 0.0,
    val speedOrData: String = ""    // "20 Mbps" or "10 GB"
)
