package com.thejawnpaul.gptinvestor.core.navigation

import io.ktor.http.encodeURLParameter

object ConversationRoutes {
    fun ask(question: String, ticker: String) =
        "conversation_screen?chatInput=${question.encodeURLParameter()}&ticker=${ticker.encodeURLParameter()}"
}
