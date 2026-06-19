package com.pricewise.internet

import org.springframework.stereotype.Service

@Service
class InternetService(
    private val scrapers: List<ProviderScraper>,
    private val repo: InternetRepository
) {
    // Re-scrape mobile networks (Jazz/Zong). Does NOT touch BROADBAND rows,
    // which are manually maintained.
    fun refresh() {
        val existingMobile = repo.findByType("MOBILE")
        repo.deleteAll(existingMobile)
        val scraped = scrapers.flatMap { runCatching { it.scrape() }.getOrElse { emptyList() } }
        repo.saveAll(scraped)
    }

    fun byType(type: String) = repo.findByType(type.uppercase()).sortedBy { it.price }
    fun all() = repo.findAll().sortedBy { it.price }

    // ---- Admin operations for manually-maintained broadband packages ----
    fun addPackage(p: InternetPackage): InternetPackage = repo.save(p)

    fun updatePackage(id: Long, p: InternetPackage): InternetPackage? {
        val existing = repo.findById(id).orElse(null) ?: return null
        val updated = InternetPackage(
            id = existing.id,
            provider = p.provider,
            type = p.type,
            packageName = p.packageName,
            price = p.price,
            speedOrData = p.speedOrData
        )
        return repo.save(updated)
    }

    fun deletePackage(id: Long): Boolean {
        if (!repo.existsById(id)) return false
        repo.deleteById(id)
        return true
    }
}