package com.pricewise.internet

import org.springframework.data.jpa.repository.JpaRepository

interface InternetRepository : JpaRepository<InternetPackage, Long> {
    fun findByType(type: String): List<InternetPackage>
}
