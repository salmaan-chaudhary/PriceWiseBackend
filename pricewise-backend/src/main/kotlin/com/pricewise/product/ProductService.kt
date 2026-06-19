package com.pricewise.product

import org.springframework.stereotype.Service

@Service
class ProductService(
    private val scrapers: List<PlatformScraper>,
    private val repo: ProductRepository
) {
    // Words that indicate an accessory, not the phone itself.
    private val accessoryWords = listOf(
        "case", "cover", "charger", "cable", "protector", "glass", "screen",
        "adapter", "flip", "pouch", "skin", "lens", "holder", "stand", "cord",
        "earphone", "headphone", "airpod", "strap", "wallet", "sleeve", "guard"
    )

    fun search(query: String): List<Product> {
        val results = scrapers.flatMap {
            runCatching { it.scrape(query) }.getOrElse { emptyList() }
        }

        val terms = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }

        val filtered = results.filter { product ->
            val n = product.name.lowercase()
            // must contain every search word AND not be an accessory
            terms.all { n.contains(it) } && accessoryWords.none { n.contains(it) }
        }

        if (filtered.isNotEmpty()) repo.saveAll(filtered)
        return filtered.sortedBy { it.price }
    }
}