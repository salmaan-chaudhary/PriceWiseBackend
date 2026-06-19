package com.pricewise.product

import org.jsoup.Jsoup
import org.springframework.stereotype.Service

@Service
class PriceOyeScraper : PlatformScraper {
    override fun scrape(query: String): List<Product> {
        val doc = Jsoup.connect("https://priceoye.pk/search?q=$query")
            .userAgent("Mozilla/5.0").timeout(15000).get()

        return doc.select("a.product-card").mapNotNull { card ->
            // .p-title contains a badge <img>; ownText() grabs only the visible name text
            val name = card.selectFirst(".p-title")?.ownText()?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null

            // price-box looks like: "Rs  171,499" -> keep digits only
            val price = card.selectFirst(".price-box")?.text()
                ?.replace(Regex("[^0-9]"), "")?.toDoubleOrNull() ?: 0.0

            Product(
                name = name,
                price = price,
                platform = "PriceOye",
                productUrl = card.absUrl("href"),
                imageUrl = card.selectFirst("amp-img")?.attr("src")
                    ?: card.selectFirst("img")?.absUrl("src")
            )
        }
    }
}