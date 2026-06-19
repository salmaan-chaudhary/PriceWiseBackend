package com.pricewise.product

import jakarta.persistence.*
import java.time.Instant

@Entity
class Product(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    val name: String = "",
    val price: Double = 0.0,
    val platform: String = "",
    @Column(length = 1000) val productUrl: String = "",
    @Column(length = 1000) val imageUrl: String? = null,
    val updatedAt: Instant = Instant.now()
)
