package com.pricewise.bus

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.LocalDate

@Service
class BookmeScraper : BusOperatorScraper {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val mapper = ObjectMapper()

    private val http = HttpClient.newBuilder()
        .version(HttpClient.Version.HTTP_1_1)
        .connectTimeout(Duration.ofSeconds(15))
        .build()

    private val apiKey = "339b5853981492c85abb8169f5f00c61"
    private val authToken = "277dfc7a02fbe4885de4b7355f13e75b55bfda9c1b9fd1833536583302499e26"

    override fun scrape(originCityId: String, destCityId: String, date: String): List<BusTicket> {
        val travelDate = date.ifBlank { LocalDate.now().toString() }
        val origins = originCityId.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val dests = destCityId.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (origins.isEmpty() || dests.isEmpty()) {
            logger.warn("No valid city IDs: '$originCityId' -> '$destCityId'")
            return emptyList()
        }

        // One call per origin x destination, asking for ALL services (service_id = 0).
        val all = mutableListOf<BusTicket>()
        for (o in origins) for (d in dests) {
            try {
                val trips = fetchTrips(o, d, travelDate, 0)
                logger.info("Bookme $o->$d returned ${trips.size} trips")
                all += trips
            } catch (e: Exception) {
                logger.warn("Bookme $o->$d failed: ${e.message}")
            }
        }

        return all.distinctBy { "${it.operator}|${it.departure}|${it.price}" }
            .sortedBy { it.price }
    }

    private fun fetchTrips(originId: String, destId: String, date: String, serviceId: Int): List<BusTicket> {
        val payload = mapper.createObjectNode().apply {
            put("api_key", apiKey)
            put("service_id", serviceId)
            put("origin_city_id", originId)
            put("destination_city_id", destId)
            put("date", date)
            put("Currency", "PKR")
        }
        val resp = post("https://api.bookme.pk/REST/API/bus_times", mapper.writeValueAsString(payload))
        val root = mapper.readTree(resp)
        return firstTimesNode(root).mapNotNull { parseTrip(it) }
    }

    private fun firstTimesNode(root: JsonNode): JsonNode = when {
        root.has("times") -> root.path("times")
        root.path("data").has("times") -> root.path("data").path("times")
        root.path("result").has("times") -> root.path("result").path("times")
        else -> mapper.createArrayNode()
    }

    private fun post(url: String, body: String): String {
        val req = HttpRequest.newBuilder()
            .uri(URI.create(url)).timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/plain, */*")
            .header("authorization", authToken)
            .header("app-version", "84")
            .header("origin", "https://bookme.pk")
            .header("referer", "https://bookme.pk/")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build()
        return sendWithRetry(req).body()
    }

    private fun sendWithRetry(request: HttpRequest, attempts: Int = 3): HttpResponse<String> {
        var last: Exception? = null
        repeat(attempts) { i ->
            try { return http.send(request, HttpResponse.BodyHandlers.ofString()) }
            catch (e: Exception) {
                last = e
                logger.warn("Bookme attempt ${i + 1}/$attempts failed: ${e.message}")
                if (i < attempts - 1) Thread.sleep(500L * (i + 1))
            }
        }
        throw last ?: RuntimeException("Bookme request failed")
    }

    private fun parseTrip(t: JsonNode): BusTicket? {
        val operator = t.path("service_name").asText("")
        if (operator.isBlank()) return null
        return BusTicket(
            operator = operator,
            busType = t.path("bustype").asText(""),
            fromCity = t.path("departure_city_name").asText(""),
            toCity = t.path("arrival_city_name").asText(""),
            departure = t.path("time").asText(""),
            arrival = t.path("arrtime").asText(""),
            duration = t.path("duration").asText(""),
            price = t.path("fare").asDouble(0.0),
            originalFare = t.path("original_fare").asDouble(0.0),
            availableSeats = t.path("available_seats").asInt(0),
            rating = t.path("rating").asDouble(0.0),
            thumb = t.path("thumb").asText("")
        )
    }
}