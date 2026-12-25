package com.thejawnpaul.gptinvestor.features.conversation.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.api.KtorApiService
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.features.conversation.data.local.dao.ConversationDao
import com.thejawnpaul.gptinvestor.features.conversation.data.local.dao.MessageDao
import com.thejawnpaul.gptinvestor.features.conversation.data.local.model.MessageEntity
import com.thejawnpaul.gptinvestor.features.conversation.data.repository.ConversationRepository
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.ConversationPrompt
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.GenAiTextMessage
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.StructuredConversation
import com.thejawnpaul.gptinvestor.features.sections.data.remote.SectionRemote
import com.thejawnpaul.gptinvestor.features.sections.domain.model.Section
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ConversationRepositorySectionsTest {

    private val saved = slot<List<SectionRemote>>()
    private val messageDao: MessageDao = mockk(relaxed = true) {
        coEvery { insertMessage(any()) } returns MESSAGE_ID
        coEvery { getSingleMessage(MESSAGE_ID) } returns MESSAGE
        coEvery { updateSections(MESSAGE_ID, capture(saved)) } returns Unit
    }
    private val conversationDao: ConversationDao = mockk(relaxed = true)
    private val sessionKindProvider: SessionKindProvider = mockk {
        every { sessionKind } returns flowOf(SessionKind.Registered)
    }

    private suspend fun answer(sectionsData: String): List<StructuredConversation> {
        val stream = listOf(
            "text" to """{"text":"Nvidia is up."}""",
            "completion" to "{}",
            "sections" to sectionsData,
            "title" to """{"title":"Nvidia"}"""
        ).joinToString("") { (event, data) -> "event: $event\ndata: $data\n\n" }
        val client = HttpClient(MockEngine { respond(stream) }) { install(ContentNegotiation) { json() } }
        val repository = ConversationRepository(
            apiService = KtorApiService(client),
            messageDao = messageDao,
            conversationDao = conversationDao,
            remoteConfig = mockk(relaxed = true),
            sessionKindProvider = sessionKindProvider
        )
        return repository.getInputResponse(ConversationPrompt(conversationId = 1L, query = "Nvidia?"))
            .toList()
            .map { (it as Either.Right).b as StructuredConversation }
    }

    private fun StructuredConversation.answer() = messageList.filterIsInstance<GenAiTextMessage>().last()

    @Test
    fun `should attach the sections to their answer and save them`() = runTest {
        val last = answer("""{"sections":[$STOCKS]}""").last()

        val stocks = last.answer().sections.single() as Section.StockList
        assertThat(stocks.items.single().ticker).isEqualTo("NVDA")
        assertThat(last.answer().response).isEqualTo("Nvidia is up.")
        assertThat(last.title).isEqualTo("Nvidia")
        assertThat(saved.captured.single().items.single().button?.label).isEqualTo("Practice buy")
    }

    @Test
    fun `should bring the saved sections back with the message`() = runTest {
        answer("""{"sections":[$STOCKS]}""")

        val restored = MESSAGE.copy(response = "Nvidia is up.", sections = saved.captured).toGenAiMessage()

        assertThat((restored as GenAiTextMessage).sections).hasSize(1)
    }

    @Test
    fun `should keep the answer when the sections cannot be read`() = runTest {
        listOf("not json", """{"sections":"nope"}""", """{"sections":[{"id":"a","type":"carousel"}]}""").forEach {
            val last = answer(it).last()

            assertThat(last.answer().response).isEqualTo("Nvidia is up.")
            assertThat(last.answer().sections).isEmpty()
            assertThat(last.title).isEqualTo("Nvidia")
        }
        coVerify(exactly = 0) { messageDao.updateSections(any(), any()) }
    }

    private companion object {
        const val MESSAGE_ID = 7L
        const val STOCKS = """{"id":"practice","type":"stock_list","items":[{"ticker":"NVDA","name":"NVIDIA",""" +
            """"button":{"label":"Practice buy","action":{"type":"practice_trade","ticker":"NVDA","market":"US"}}}]}"""
        val MESSAGE = MessageEntity(messageId = MESSAGE_ID, conversationId = 1L, createdAt = 0L, query = "Nvidia?")
    }
}
