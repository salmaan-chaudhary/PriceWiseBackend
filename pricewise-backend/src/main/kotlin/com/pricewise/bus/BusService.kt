package com.pricewise.bus

import org.springframework.stereotype.Service

@Service
class BusService(
    private val scraper: BookmeScraper,
    private val repo: BusRepository
) {
    fun search(originCityId: String, destCityId: String, date: String): List<BusTicket> {
        val results = runCatching { scraper.scrape(originCityId, destCityId, date) }
            .getOrElse { emptyList() }
        if (results.isNotEmpty()) repo.saveAll(results)
        return results.sortedBy { it.price }
    }
}
