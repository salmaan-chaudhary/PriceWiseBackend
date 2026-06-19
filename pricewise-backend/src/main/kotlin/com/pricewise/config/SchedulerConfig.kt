package com.pricewise.config

import com.pricewise.internet.InternetService
import com.pricewise.product.ProductService
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class SchedulerConfig(
    private val internetService: InternetService,
    private val productService: ProductService
) {
    @Scheduled(cron = "0 0 2 * * *")   // 2 AM daily
    fun nightlyRefresh() {
        runCatching { internetService.refresh() }
        listOf("iphone", "samsung", "pixel").forEach {
            runCatching { productService.search(it) }
        }
    }
}
