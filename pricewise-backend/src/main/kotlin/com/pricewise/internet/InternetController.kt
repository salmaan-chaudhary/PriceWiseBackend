package com.pricewise.internet

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/internet")
class InternetController(private val service: InternetService) {

    @GetMapping
    fun all() = service.all()

    // /api/internet/mobile  or  /api/internet/broadband
    @GetMapping("/type/{type}")
    fun byType(@PathVariable type: String) = service.byType(type)

    // Re-scrape mobile networks on demand (broadband rows are preserved).
    @GetMapping("/refresh")
    fun refresh(): Map<String, Any> {
        service.refresh()
        val all = service.all()
        return mapOf("status" to "done", "count" to all.size)
    }

    // ---- Admin: manage broadband (ISP) packages manually ----
    @PostMapping("/admin/package")
    fun add(@RequestBody p: InternetPackage) = service.addPackage(p)

    @PutMapping("/admin/package/{id}")
    fun update(@PathVariable id: Long, @RequestBody p: InternetPackage): ResponseEntity<Any> {
        val updated = service.updatePackage(id, p)
        return if (updated != null) ResponseEntity.ok(updated)
        else ResponseEntity.notFound().build()
    }

    @DeleteMapping("/admin/package/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Any> =
        if (service.deletePackage(id)) ResponseEntity.ok(mapOf("status" to "deleted"))
        else ResponseEntity.notFound().build()
}