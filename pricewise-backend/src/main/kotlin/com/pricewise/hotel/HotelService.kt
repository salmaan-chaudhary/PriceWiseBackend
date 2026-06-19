package com.pricewise.hotel

import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

@Service
class HotelService {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val mapper = ObjectMapper()
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build()
    private val apiKey = "9aa11ba9e059c90d0b7f8d0b0b715365c2c566e81b89577e451d57ea58f6acc1"
    private val usdToPkr = 278.0

    fun search(city: String): HotelResponse {
        val target = city.trim()
        require(target.isNotBlank()) { "City cannot be empty" }

        val q = URLEncoder.encode("hotels in $target", StandardCharsets.UTF_8)
        val url = "https://serpapi.com/search.json?engine=google_maps&q=$q&hl=en&api_key=$apiKey"

        val raw = try {
            val req = HttpRequest.newBuilder().uri(URI.create(url))
                .timeout(Duration.ofSeconds(30)).GET().build()
            http.send(req, HttpResponse.BodyHandlers.ofString()).body()
        } catch (e: Exception) {
            logger.error("SerpApi call failed: ${e.message}")
            return HotelResponse(target, 0, emptyList())
        }

        val root = mapper.readTree(raw)
        if (root.has("error")) {
            logger.warn("SerpApi error: ${root.path("error").asText()}")
            return HotelResponse(target, 0, emptyList())
        }

        val results = root.path("local_results")
        val parsed = mutableListOf<Pair<Hotel, Double>>()

        for (h in results) {
            try {
                val name = h.path("title").asText("")
                if (name.isBlank() || h.path("rating").isMissingNode) continue
                val rating = h.path("rating").asDouble(0.0)

                var priceStr = "Contact for Price"
                var priceNum = Double.MAX_VALUE
                val priceRaw = h.path("price").asText("")
                if (priceRaw.isNotBlank()) {
                    val digits = priceRaw.filter { it.isDigit() }
                    if (digits.isNotEmpty()) {
                        val pkr = (digits.toDouble() * usdToPkr).toInt()
                        priceStr = "PKR " + "%,d".format(pkr)
                        priceNum = pkr.toDouble()
                    }
                }

                // Prefer large thumbnail, then thumbnail, then SerpApi's own
                val image = when {
                    !h.path("thumbnail_large").isMissingNode -> h.path("thumbnail_large").asText("")
                    !h.path("thumbnail").isMissingNode -> h.path("thumbnail").asText("")
                    else -> h.path("serpapi_thumbnail").asText("")
                }

                parsed += Hotel(
                    hotelName = name,
                    rating = rating,
                    pricePkr = priceStr,
                    imageUrl = image
                ) to priceNum
            } catch (e: Exception) {
                logger.debug("Skipped a hotel: ${e.message}")
            }
        }

        val sorted = parsed.sortedBy { it.second }.map { it.first }
        return HotelResponse(target, sorted.size, sorted)
    }
}