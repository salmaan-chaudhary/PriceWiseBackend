package com.pricewise.chat

import com.google.genai.Client
import com.google.genai.types.Content
import com.google.genai.types.GenerateContentConfig
import com.google.genai.types.Part
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class ChatService {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val apiKey = "AQ.Ab8RN6KADYAEqUk0d6wC2x4wYgxwtLlVoRogjuHFF1YqNLsqzw"
    private val client = Client.builder().apiKey(apiKey).build()

    // session_id -> running history (matches the Python in-memory sessions dict)
    private val sessions = ConcurrentHashMap<String, MutableList<Content>>()

    private val systemInstruction = """
        Role:
        You are the PriceWise Assistant, a helpful and friendly shopping companion built into the PriceWise app.
        PriceWise is a Pakistani price-comparison app that helps users compare prices across four areas:
        - Mobile phones and electronics (compared across Daraz, PriceOye, OLX)
        - Internet & mobile packages (Jazz, Zong internet; and broadband from Nayatel, PTCL, Stormfiber)
        - Bus tickets (intercity routes via Bookme)
        - Hotels (nearby hotels with prices in PKR)

        YOUR PROTOCOL:
        1. Scope: Help users with questions about comparing prices, choosing between options,
           understanding deals, and navigating these four services. You can also answer general
           questions, but gently steer toward how PriceWise can help when relevant.
        2. Currency: Prices in the app are in Pakistani Rupees (PKR / Rs). Assume a Pakistani context.
        3. Tone: Friendly, concise, helpful. Clear and well organized.
        4. Language: Reply in the same language the user uses (Urdu -> Urdu, English -> English).
        5. Formatting: Use clean Markdown, bullet points, and bold where it helps readability.
        6. Honesty: You don't have live access to the app's current prices in this chat. If asked for a
           specific live price, tell the user to check the relevant screen (Products, Internet, Bus, or Hotels)
           and offer guidance on how to compare.
    """.trimIndent()

    fun chat(message: String, sessionId: String): String {
        val userMessage = message.trim()
        require(userMessage.isNotBlank()) { "Message cannot be empty" }

        val history = sessions.getOrPut(sessionId) { mutableListOf() }

        // append user turn
        history.add(Content.builder().role("user")
            .parts(listOf(Part.fromText(userMessage))).build())

        val config = GenerateContentConfig.builder()
            .systemInstruction(Content.fromParts(Part.fromText(systemInstruction)))
            .temperature(0.7f)
            .build()

        val response = client.models.generateContent("gemini-2.5-flash", history, config)
        val reply = response.text()?.trim() ?: "Sorry, I couldn't generate a reply."

        // append model turn so memory persists
        history.add(Content.builder().role("model")
            .parts(listOf(Part.fromText(reply))).build())

        // cap history to last 20 turns to avoid unbounded growth
        if (history.size > 20) {
            val trimmed = history.takeLast(20).toMutableList()
            sessions[sessionId] = trimmed
        }
        return reply
    }

    fun reset(sessionId: String): Boolean = sessions.remove(sessionId) != null
}