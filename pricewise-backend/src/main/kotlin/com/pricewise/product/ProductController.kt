package com.pricewise.product

import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/products")
class ProductController(private val service: ProductService) {
    @GetMapping("/search")
    fun search(@RequestParam q: String) = service.search(q)
}
