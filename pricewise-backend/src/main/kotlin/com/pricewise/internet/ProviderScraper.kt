package com.pricewise.internet

interface ProviderScraper {
    fun scrape(): List<InternetPackage>
}
