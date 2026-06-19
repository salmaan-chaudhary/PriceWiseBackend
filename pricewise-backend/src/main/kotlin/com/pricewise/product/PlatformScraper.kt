package com.pricewise.product

interface PlatformScraper {
    fun scrape(query: String): List<Product>
}
