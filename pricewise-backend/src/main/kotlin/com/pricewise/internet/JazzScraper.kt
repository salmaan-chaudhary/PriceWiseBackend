package com.pricewise.internet

import org.jsoup.Jsoup
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class JazzScraper : ProviderScraper {
    private val logger = LoggerFactory.getLogger(javaClass)

    // Try multiple Jazz URLs; first one that yields cards wins.
    private val urls = listOf(
        "https://jazz.com.pk/prepaid/location-based-offers"
    )

    override fun scrape(): List<InternetPackage> {
        for (url in urls) {
            try {
                logger.info("🔍 Jazz: trying $url")
                val doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .timeout(15000)
                    .get()

                // Broad selector net — matches offer-box AND generic package/plan cards.
                val cards = doc.select("div.offer-box, div.package-card, div[class*=package], div[class*=plan]")
                logger.info("   -> found ${cards.size} candidate cards at $url")

                val packages = mutableListOf<InternetPackage>()
                cards.forEach { card ->
                    val name = card.selectFirst("h3, h4, h5.color-red, span[class*=name], span[class*=title]")
                        ?.text()?.trim().orEmpty()
                    if (name.isBlank()) return@forEach

                    val priceText = card.selectFirst("span[class*=price], div[class*=price], .offer-price, span[class*=cost]")
                        ?.text().orEmpty()
                    val price = Regex("[0-9][0-9,]*").find(priceText)?.value
                        ?.replace(",", "")?.toDoubleOrNull() ?: 0.0

                    val data = card.selectFirst("h5.color-grey.l-h-5, span[class*=data], span[class*=gb], span[class*=quota]")
                        ?.text()?.trim().orEmpty()

                    packages.add(
                        InternetPackage(
                            provider = "Jazz",
                            type = "MOBILE",
                            packageName = name,
                            price = price,
                            speedOrData = data
                        )
                    )
                }

                if (packages.isNotEmpty()) {
                    logger.info("✅ Jazz: ${packages.size} packages from $url")
                    return packages
                }
            } catch (e: Exception) {
                logger.warn("Jazz url failed ($url): ${e.message}")
            }
        }
        logger.error("❌ Jazz: no packages from any URL")
        return emptyList()
    }
}