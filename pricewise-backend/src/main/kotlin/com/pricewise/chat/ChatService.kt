package com.pricewise.chat

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.ConcurrentHashMap

/**
 * Chat endpoint response.
 * - reply: text for the chat bubble
 * - navigateTo: "internet" | "products" | "bus" | "hotels" | null
 * - filters: extracted constraints for the target screen
 * - results: matched items (may be empty)
 */
data class ChatResult(
    val sessionId: String,
    val reply: String,
    val navigateTo: String? = null,
    val filters: ChatFilters? = null,
    val results: List<Map<String, Any?>> = emptyList()
)

data class ChatFilters(
    val maxPrice: Double? = null,
    val minPrice: Double? = null,
    val maxSpeed: Double? = null,
    val keyword: String? = null,
    val origin: String? = null,
    val destination: String? = null
)

private data class Intent(
    val category: String = "none",
    val maxPrice: Double? = null,
    val minPrice: Double? = null,
    val maxSpeed: Double? = null,
    val keyword: String? = null,
    val origin: String? = null,
    val destination: String? = null,
    val wantsNavigation: Boolean = false
)

interface DataLookup {
    fun internet(f: ChatFilters): List<Map<String, Any?>>
    fun products(f: ChatFilters): List<Map<String, Any?>>
    fun bus(f: ChatFilters): List<Map<String, Any?>>
    fun hotels(f: ChatFilters): List<Map<String, Any?>>
}

/** One chat turn (role = "system" | "user" | "assistant"). */
private data class Turn(val role: String, val content: String)

@Service
class ChatService(
    private val dataLookup: DataLookup
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    // ---- Groq config ----
    private val apiKey = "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"
    private val model = "llama-3.3-70b-versatile"
    private val endpoint = "https://api.groq.com/openai/v1/chat/completions"

    private val http = HttpClient.newHttpClient()
    private val mapper: ObjectMapper = jacksonObjectMapper()

    // session_id -> running history of {role, content}
    private val sessions = ConcurrentHashMap<String, MutableList<Turn>>()

    private val systemInstruction = """
        You are the PriceWise Assistant ("Elda"), a friendly shopping companion in the PriceWise app.
        PriceWise is a Pakistani price-comparison app covering four areas:
        - Mobile phones & electronics (Daraz, PriceOye, OLX)
        - Internet & mobile packages (Jazz, Zong; broadband from Nayatel, PTCL, Stormfiber)
        - Bus tickets (intercity via Bookme)
        - Hotels (nearby hotels in PKR)

        Rules:
        1. Help users compare prices, choose options, and navigate these services.
        2. Prices are in Pakistani Rupees (PKR / Rs).
        3. Tone: friendly, concise, helpful.
        4. Reply in the same language the user uses (Urdu -> Urdu, English -> English).
        5. Use clean formatting; bullets and bold where helpful.
        6. When matching items are provided, summarise the best options briefly and tell the user
           they can tap to view the full list in the relevant section.
    """.trimIndent()

    private val intentInstruction = """
        You are an intent extractor for a price-comparison app. Read the user's message and
        output ONLY a JSON object (no markdown, no backticks, no extra text) with these fields:
        {
          "category": "internet" | "products" | "bus" | "hotels" | "none",
          "maxPrice": number or null,
          "minPrice": number or null,
          "maxSpeed": number or null,
          "keyword": string or null,
          "origin": string or null,
          "destination": string or null,
          "wantsNavigation": true or false
        }

        Rules:
        - "category": the service asked about. "none" for greetings/general questions.
        - "maxPrice"/"minPrice": budget in PKR (e.g. "under 1800" -> maxPrice 1800).
        - "maxSpeed": internet only, Mbps (e.g. "up to 6 mb" -> 6).
        - "keyword": product/brand text (e.g. "iphone 13"). null if none.
        - "origin"/"destination": bus city names only.
        - "wantsNavigation": true if user wants to find/see/buy something specific.

        Examples:
        "I want up to 6 mb package under 1800" ->
        {"category":"internet","maxPrice":1800,"minPrice":null,"maxSpeed":6,"keyword":null,"origin":null,"destination":null,"wantsNavigation":true}
        "show me iphone 13 under 200000" ->
        {"category":"products","maxPrice":200000,"minPrice":null,"maxSpeed":null,"keyword":"iphone 13","origin":null,"destination":null,"wantsNavigation":true}
        "bus from lahore to multan" ->
        {"category":"bus","maxPrice":null,"minPrice":null,"maxSpeed":null,"keyword":null,"origin":"lahore","destination":"multan","wantsNavigation":true}
        "hi how are you" ->
        {"category":"none","maxPrice":null,"minPrice":null,"maxSpeed":null,"keyword":null,"origin":null,"destination":null,"wantsNavigation":false}
    """.trimIndent()

    fun chat(message: String, sessionId: String): ChatResult {
        val userMessage = message.trim()
        require(userMessage.isNotBlank()) { "Message cannot be empty" }

        // 1) Extract intent
        val intent = extractIntent(userMessage)

        // 2) Look up live matches if user wants something specific
        var navigateTo: String? = null
        var filters: ChatFilters? = null
        var results: List<Map<String, Any?>> = emptyList()

        if (intent.wantsNavigation && intent.category != "none") {
            filters = ChatFilters(
                maxPrice = intent.maxPrice, minPrice = intent.minPrice,
                maxSpeed = intent.maxSpeed, keyword = intent.keyword,
                origin = intent.origin, destination = intent.destination
            )
            results = try {
                when (intent.category) {
                    "internet" -> dataLookup.internet(filters)
                    "products" -> dataLookup.products(filters)
                    "bus"      -> dataLookup.bus(filters)
                    "hotels"   -> dataLookup.hotels(filters)
                    else       -> emptyList()
                }
            } catch (e: Exception) {
                logger.warn("Data lookup failed for ${intent.category}: ${e.message}")
                emptyList()
            }
            navigateTo = intent.category
        }

        // 3) Conversational reply
        val reply = generateReply(userMessage, sessionId, intent, results)

        return ChatResult(
            sessionId = sessionId,
            reply = reply,
            navigateTo = navigateTo,
            filters = filters,
            results = results.take(5)
        )
    }

    private fun extractIntent(userMessage: String): Intent {
        return try {
            val turns = listOf(
                Turn("system", intentInstruction),
                Turn("user", userMessage)
            )
            val raw = callGroq(turns, temperature = 0.0)
                .replace("```json", "").replace("```", "").trim()
            mapper.readValue(raw, Intent::class.java)
        } catch (e: Exception) {
            logger.warn("Intent extraction failed: ${e.message}")
            Intent()
        }
    }

    private fun generateReply(
        userMessage: String, sessionId: String, intent: Intent, results: List<Map<String, Any?>>
    ): String {
        val history = sessions.getOrPut(sessionId) { mutableListOf() }

        val userText = if (results.isNotEmpty()) {
            "$userMessage\n\n[System: ${results.size} matching ${intent.category} item(s) were found and " +
                    "will be shown to the user. Briefly summarise the best options and tell them they can tap to view " +
                    "the full list in the ${intent.category} section. Data: ${results.take(5)}]"
        } else if (intent.wantsNavigation && intent.category != "none") {
            "$userMessage\n\n[System: No matching ${intent.category} items found for those filters. " +
                    "Tell the user kindly and suggest relaxing the budget or checking the ${intent.category} section.]"
        } else userMessage

        history.add(Turn("user", userText))

        // Build full message list: system + history
        val turns = mutableListOf(Turn("system", systemInstruction))
        turns.addAll(history)

        val reply = try {
            callGroq(turns, temperature = 0.7).ifBlank { "Sorry, I couldn't generate a reply." }
        } catch (e: Exception) {
            logger.warn("Groq reply failed: ${e.message}")
            "The assistant is busy right now. Please try again in a few seconds."
        }

        history.add(Turn("assistant", reply))
        if (history.size > 20) sessions[sessionId] = history.takeLast(20).toMutableList()
        return reply
    }

    /** POST to Groq's OpenAI-compatible chat endpoint, with retry on transient errors. */
    private fun callGroq(turns: List<Turn>, temperature: Double): String {
        val body = mapper.writeValueAsString(
            mapOf(
                "model" to model,
                "temperature" to temperature,
                "messages" to turns.map { mapOf("role" to it.role, "content" to it.content) }
            )
        )

        repeat(3) { attempt ->
            try {
                val request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Authorization", "Bearer $apiKey")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build()

                val resp = http.send(request, HttpResponse.BodyHandlers.ofString())
                if (resp.statusCode() in 200..299) {
                    val json = mapper.readTree(resp.body())
                    return json["choices"][0]["message"]["content"].asText().trim()
                } else {
                    logger.warn("Groq HTTP ${resp.statusCode()} (attempt ${attempt + 1}/3): ${resp.body().take(200)}")
                    if (attempt < 2) Thread.sleep(1500L * (attempt + 1))
                }
            } catch (e: Exception) {
                logger.warn("Groq call failed (attempt ${attempt + 1}/3): ${e.message}")
                if (attempt < 2) Thread.sleep(1500L * (attempt + 1))
            }
        }
        return ""
    }

    fun reset(sessionId: String): Boolean = sessions.remove(sessionId) != null
}