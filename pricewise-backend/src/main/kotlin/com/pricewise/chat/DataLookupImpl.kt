package com.pricewise.chat

import com.pricewise.internet.InternetService
import com.pricewise.product.ProductService
import com.pricewise.bus.BusService
import org.springframework.stereotype.Component

/**
 * Bridges the chatbot to your real services.
 *
 * InternetPackage fields (confirmed): provider, type, packageName, price (Double), speedOrData (String e.g. "6 Mbps")
 * Product fields are still assumed — adjust the lines marked // <-- CHECK if they differ.
 */
@Component
class DataLookupImpl(
    private val internetService: InternetService,
    private val productService: ProductService,
    private val busService: BusService
) : DataLookup {

    /** Pull the first number out of a string like "6 Mbps" -> 6.0, "100 Mbps" -> 100.0 */
    private fun parseSpeed(s: String?): Double? {
        if (s == null) return null
        val match = Regex("""\d+(\.\d+)?""").find(s) ?: return null
        return match.value.toDoubleOrNull()
    }

    override fun internet(f: ChatFilters): List<Map<String, Any?>> {
        val all = internetService.all()
        return all.filter { p ->
            val price = p.price
            val speed = parseSpeed(p.speedOrData)
            (f.maxPrice == null || price <= f.maxPrice) &&
                    (f.minPrice == null || price >= f.minPrice) &&
                    (f.maxSpeed == null || (speed != null && speed <= f.maxSpeed))
        }
            .sortedBy { it.price }              // cheapest first
            .take(10)
            .map { p ->
                mapOf(
                    "name" to p.packageName,
                    "isp" to p.provider,
                    "speed" to p.speedOrData,
                    "price" to p.price,
                    "type" to p.type
                )
            }
    }

    override fun products(f: ChatFilters): List<Map<String, Any?>> {
        val q = f.keyword ?: return emptyList()
        val list = productService.search(q)
        return list.filter { pr ->
            (f.maxPrice == null || pr.price <= f.maxPrice) &&
                    (f.minPrice == null || pr.price >= f.minPrice)
        }
            .sortedBy { it.price }            // cheapest first
            .take(10)
            .map { pr ->
                mapOf(
                    "title" to pr.name,
                    "price" to pr.price,
                    "source" to pr.platform,
                    "image" to pr.imageUrl,
                    "link" to pr.productUrl
                )
            }
    }

    override fun bus(f: ChatFilters): List<Map<String, Any?>> {
        // Bus needs city IDs; chat only has names. Navigate to Bus screen with
        // origin/destination prefilled instead of returning rows here.
        return emptyList()
    }

    override fun hotels(f: ChatFilters): List<Map<String, Any?>> = emptyList()
}