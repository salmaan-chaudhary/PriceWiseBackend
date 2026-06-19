package com.pricewise.chat

import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/chat")
class ChatController(private val service: ChatService) {

    @PostMapping
    fun chat(@RequestBody req: ChatRequest): ChatResponse {
        val reply = service.chat(req.message, req.sessionId)
        return ChatResponse(req.sessionId, reply)
    }

    @DeleteMapping("/{sessionId}")
    fun reset(@PathVariable sessionId: String): Map<String, String> {
        val ok = service.reset(sessionId)
        return mapOf("sessionId" to sessionId,
            "message" to if (ok) "Session cleared" else "Session not found")
    }
}