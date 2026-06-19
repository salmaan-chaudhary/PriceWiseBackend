package com.pricewise.product

import org.jsoup.Jsoup
import org.springframework.stereotype.Service

@Service
class OlxScraper : PlatformScraper {
    override fun scrape(query: String): List<Product> {
        val url = "https://www.olx.com.pk/items/q-${query.trim().replace(" ", "-")}"
        val doc = Jsoup.connect(url)
            .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .timeout(15000).get()

        return doc.select("article").mapNotNull { card ->
            val name = card.selectFirst("h2")?.text()?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null

            // A card can have several "Rs" figures (full price, monthly installment, etc.).
            // The actual price is the LARGEST of them. Collect all, pick max.
            val candidates = card.select("span")
                .map { it.text().trim() }
                .filter { it.startsWith("Rs", ignoreCase = true) && it.any { c -> c.isDigit() } }
                .mapNotNull { it.replace(Regex("[^0-9]"), "").toLongOrNull() }

            val price = candidates.maxOrNull() ?: return@mapNotNull null

            // Reject implausible phone prices (junk / partial parses). Adjust if needed.
            if (price < 1000) return@mapNotNull null

            val href = card.selectFirst("a[href^=/item]")?.attr("href").orEmpty()

            Product(
                name = name,
                price = price.toDouble(),
                platform = "OLX",
                productUrl = if (href.startsWith("http")) href else "https://www.olx.com.pk$href",
                imageUrl = card.selectFirst("img")?.absUrl("src")
            )
        }
    }
}