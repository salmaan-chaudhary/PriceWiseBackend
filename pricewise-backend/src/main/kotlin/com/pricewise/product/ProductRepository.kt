package com.pricewise.product

import org.springframework.data.jpa.repository.JpaRepository

interface ProductRepository : JpaRepository<Product, Long> {
    fun findByNameContainingIgnoreCase(q: String): List<Product>
}
