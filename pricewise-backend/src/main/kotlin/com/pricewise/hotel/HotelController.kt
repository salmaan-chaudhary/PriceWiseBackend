package com.pricewise.hotel

import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/hotels")
class HotelController(private val service: HotelService) {
    // /api/hotels/search?city=Lahore
    @GetMapping("/search")
    fun search(@RequestParam city: String): HotelResponse = service.search(city)
}