package com.pricewise.bus

interface BusOperatorScraper {
    // date format ISO: "yyyy-MM-dd"; empty = today
    fun scrape(originCityId: String, destCityId: String, date: String): List<BusTicket>
}
