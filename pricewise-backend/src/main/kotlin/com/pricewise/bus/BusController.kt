package com.pricewise.bus

import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/bus")
class BusController(private val service: BusService) {
    // /api/bus/search?origin=7&destination=4&date=2026-06-18  (date optional -> today)
    @GetMapping("/search")
    fun search(
        @RequestParam origin: String,
        @RequestParam destination: String,
        @RequestParam(required = false, defaultValue = "") date: String
    ) = service.search(origin, destination, date)
}
