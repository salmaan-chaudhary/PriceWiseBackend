package com.pricewise.internet

import org.jsoup.Jsoup
import org.springframework.stereotype.Service

@Service
class ZongScraper : ProviderScraper {
    override fun scrape(): List<InternetPackage> {
        val doc = Jsoup.connect("https://www.zong.com.pk/prepaid")
            .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .timeout(15000).get()

        return doc.select("article.single_bundle").mapNotNull { card ->
            val name = card.selectFirst(".card-header h2 a")?.text()?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null

            val validity = card.selectFirst(".card-header h2 small")?.text()?.trim().orEmpty()

            // price text like "PKR. 750.00  Consumer Price" -> first number
            val priceText = card.selectFirst(".card-footer h6")?.text().orEmpty()
            val price = Regex("[0-9][0-9,]*").find(priceText)?.value
                ?.replace(",", "")?.toDoubleOrNull() ?: 0.0

            // build a readable spec summary from the bullet list: "3000 All Net Mins, 3000 SMS"
            val specs = card.select(".bundle_specs_test li .specs_col")
                .joinToString(", ") { it.text().trim().replace(Regex("\\s+"), " ") }

            InternetPackage(
                provider = "Zong",
                type = "MOBILE",
                packageName = if (validity.isNotBlank()) "$validity - $name" else name,
                price = price,
                speedOrData = specs
            )
        }
    }
}