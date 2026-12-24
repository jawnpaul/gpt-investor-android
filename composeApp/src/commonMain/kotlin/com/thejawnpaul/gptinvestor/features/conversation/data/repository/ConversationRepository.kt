package com.thejawnpaul.gptinvestor.features.conversation.data.repository

import co.touchlab.kermit.Logger
import com.thejawnpaul.gptinvestor.core.api.KtorApiService
import com.thejawnpaul.gptinvestor.core.api.parseApiError
import com.thejawnpaul.gptinvestor.core.api.sessionFailure
import com.thejawnpaul.gptinvestor.core.api.toRateLimitExceeded
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.remoteconfig.RemoteConfigClient
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.isTemporary
import com.thejawnpaul.gptinvestor.core.utility.Constants
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyDetailRemoteResponse
import com.thejawnpaul.gptinvestor.features.conversation.data.local.dao.ConversationDao
import com.thejawnpaul.gptinvestor.features.conversation.data.local.dao.MessageDao
import com.thejawnpaul.gptinvestor.features.conversation.data.local.model.ConversationEntity
import com.thejawnpaul.gptinvestor.features.conversation.data.local.model.MessageEntity
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.AiChatRequest
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.ConversationIdResponse
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.ConversationTitleResponse
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.ErrorResponse
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.SectionsResponse
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.SuggestionRemote
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.SuggestionResponse
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.TextStreamResponse
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.Conversation
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.ConversationPrompt
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.DefaultPrompt
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.DefaultPromptParser
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.GenAiEntityMessage
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.GenAiTextMessage
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.StructuredConversation
import com.thejawnpaul.gptinvestor.features.conversation.domain.repository.IConversationRepository
import com.thejawnpaul.gptinvestor.features.sections.data.remote.toDomain
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.utils.io.readUTF8Line
import kotlin.time.Clock
import kotlin.time.Clock.System
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Singleton

@Singleton(binds = [IConversationRepository::class])
class ConversationRepository(
    private val apiService: KtorApiService,
    private val messageDao: MessageDao,
    private val conversationDao: ConversationDao,
    private val remoteConfig: RemoteConfigClient,
    private val sessionKindProvider: SessionKindProvider
) : IConversationRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override fun getQueryCount(): Flow<Int> = messageDao.getMessageCount()

    override suspend fun getDefaultPrompts(): Flow<Either<Failure, List<DefaultPrompt>>> = flow {
        try {
            /*val response = apiService.getDefaultPrompts()
            if (response.isSuccessful) {
                response.body()?.let { prompts ->
                    val defaultPrompts = prompts.map { prompt ->
                        with(prompt) {
                            DefaultPrompt(title = label, query = query)
                        }
                    }.take(8)
                    emit(Either.Right(defaultPrompts))
                }
            }*/
            val defaultPromptsString =
                remoteConfig.fetchAndActivateStringValue(Constants.DEFAULT_PROMPTS_VERSION)
            val parser = DefaultPromptParser()
            val remoteConfigDefaultPrompt =
                parser.parseDefaultPrompts(defaultPromptsString ?: "")?.shuffled()?.take(8)
            val defaultPrompt = remoteConfigDefaultPrompt?.map { prompt ->
                with(prompt) {
                    DefaultPrompt(title = label ?: "", query = query ?: "")
                }
            } ?: emptyList()

            emit(Either.Right(defaultPrompt))
        } catch (e: Exception) {
            Logger.e(e.stackTraceToString())
            emit(Either.Left(Failure.ServerError))
        }
    }

    override suspend fun getDefaultPromptResponse(prompt: DefaultPrompt): Flow<Either<Failure, Conversation>> = flow {
        var structuredConversation: StructuredConversation? = null
        var messageId: Long? = null
        var streaming = false
        try {
            // Always create a new conversation entity
            val conversationId = conversationDao.insertConversation(
                ConversationEntity(
                    title = prompt.title,
                    createdAt = Clock.System.now().toEpochMilliseconds()
                )
            )

            messageId = messageDao.insertMessage(
                MessageEntity(
                    conversationId = conversationId,
                    query = prompt.query,
                    createdAt = Clock.System.now().toEpochMilliseconds()
                )
            )

            structuredConversation = StructuredConversation(
                id = conversationId,
                title = prompt.title,
                messageList = mutableListOf(
                    GenAiTextMessage(
                        id = messageId,
                        query = prompt.query,
                        loading = true,
                        feedbackStatus = 0
                    )
                )
            )
            emit(Either.Right(structuredConversation))

            val aiChatRequest = AiChatRequest(
                prompt = prompt.query,
                tickerSymbol = prompt.tickerSymbol,
                storyId = prompt.storyId
            )
            val hasLimitedSession = sessionKindProvider.sessionKind.first().isTemporary
            apiService.chatAiResponse(aiChatRequest) { chatResponse ->
                if (chatResponse.status.value in 200..299) {
                    streaming = true
                    handleSseStream(
                        response = chatResponse,
                        initialConversation = structuredConversation,
                        prompt = prompt.query,
                        messageId = messageId
                    )
                } else {
                    val errorBody = try {
                        chatResponse.bodyAsText()
                    } catch (_: Exception) {
                        null
                    }
                    structuredConversation.let { conversation ->
                        val updatedMessages = ArrayList(conversation.messageList)
                        val index = updatedMessages.indexOfFirst { it.id == messageId }
                        if (index != -1) {
                            val original = updatedMessages[index] as GenAiTextMessage
                            updatedMessages[index] = original.copy(
                                loading = false,
                                response = original.response ?: "Couldn't generate a response"
                            )
                            emit(Either.Right(conversation.copy(messageList = updatedMessages)))
                        }
                    }
                    emit(Either.Left(mapHttpCodeToFailure(chatResponse.status.value, errorBody, hasLimitedSession)))
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) {
                messageId?.let { if (!streaming) saveStoppedAnswer(it, "") }
                throw e
            }
            Logger.e(e.stackTraceToString())
            structuredConversation?.let { conversation ->
                val updatedMessages = ArrayList(conversation.messageList)
                val index = updatedMessages.indexOfFirst { it.id == messageId }
                if (index != -1) {
                    val original = updatedMessages[index] as GenAiTextMessage
                    updatedMessages[index] = original.copy(
                        loading = false,
                        response = original.response ?: "Couldn't generate a response"
                    )
                    emit(Either.Right(conversation.copy(messageList = updatedMessages)))
                }
            }
            emit(Either.Left(Failure.ServerError))
        }
    }

    override suspend fun getInputResponse(prompt: ConversationPrompt): Flow<Either<Failure, Conversation>> = flow {
        var currentConversation: StructuredConversation? = null
        var newMessageId: Long = -1L
        var streaming = false
        try {
            prompt.replacesMessageId?.let { saveStoppedAnswer(it, "") }
            // Use a non-null local var to allow safe reassignment of the conversation object
            var conversation: StructuredConversation = getConversation(prompt)
            currentConversation = conversation
            Logger.e(conversation.id.toString())

            newMessageId = messageDao.insertMessage(
                MessageEntity(
                    conversationId = conversation.id,
                    createdAt = Clock.System.now().toEpochMilliseconds(),
                    query = prompt.query
                )
            )

            // Ensure we are modifying a mutable list or creating new lists when copying
            val messagesWithNewQuery = ArrayList(conversation.messageList)
            messagesWithNewQuery.add(
                GenAiTextMessage(
                    id = newMessageId,
                    query = prompt.query,
                    loading = true,
                    feedbackStatus = 0
                )
            )
            conversation = conversation.copy(messageList = messagesWithNewQuery)
            currentConversation = conversation
            emit(Either.Right(conversation))

            val entity = conversationDao.getSingleConversation(conversation.id)
            val aiChatRequest = AiChatRequest(
                prompt = prompt.query,
                conversationId = entity?.remoteId,
                tickerSymbol = prompt.tickerSymbol,
                storyId = prompt.storyId
            )
            val hasLimitedSessionInput = sessionKindProvider.sessionKind.first().isTemporary
            apiService.chatAiResponse(aiChatRequest) { chatResponse ->
                if (chatResponse.status.value in 200..299) {
                    streaming = true
                    handleSseStream(
                        chatResponse,
                        conversation,
                        prompt.query,
                        newMessageId
                    )
                } else {
                    val errorBody = try {
                        chatResponse.bodyAsText()
                    } catch (_: Exception) {
                        null
                    }
                    val failure = mapHttpCodeToFailure(chatResponse.status.value, errorBody, hasLimitedSessionInput)
                    if (failure is Failure.SessionQuotaReached) {
                        saveStoppedAnswer(newMessageId, "")
                    } else {
                        val updatedMessages = ArrayList(conversation.messageList)
                        val index = updatedMessages.indexOfFirst { it.id == newMessageId }
                        if (index != -1) {
                            val original = updatedMessages[index] as GenAiTextMessage
                            updatedMessages[index] = original.copy(
                                loading = false,
                                response = original.response ?: "Couldn't generate a response"
                            )
                            emit(Either.Right(conversation.copy(messageList = updatedMessages)))
                        }
                    }
                    emit(Either.Left(failure))
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) {
                if (newMessageId != -1L && !streaming) saveStoppedAnswer(newMessageId, "")
                throw e
            }
            Logger.e(e.stackTraceToString())
            currentConversation?.let { conversation ->
                val updatedMessages = ArrayList(conversation.messageList)
                val index = updatedMessages.indexOfFirst { it.id == newMessageId }
                if (index != -1) {
                    val original = updatedMessages[index] as GenAiTextMessage
                    updatedMessages[index] = original.copy(
                        loading = false,
                        response = original.response ?: "Couldn't generate a response"
                    )
                    emit(Either.Right(conversation.copy(messageList = updatedMessages)))
                }
            }
            emit(Either.Left(if (e is IOException) Failure.NetworkConnection else Failure.ServerError))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun getConversation(conversation: ConversationPrompt): StructuredConversation =
        if (conversationDao.getSingleConversation(conversation.conversationId) != null) {
            val existingConversation =
                conversationDao.getSingleConversation(conversation.conversationId)!!
            val messages = messageDao.getMessagesForConversation(conversation.conversationId)
                .map { it.toGenAiMessage() }.toMutableList()
            StructuredConversation(
                id = existingConversation.conversationId,
                title = existingConversation.title,
                messageList = messages
            )
        } else {
            // create new conversation
            val id = conversationDao.insertConversation(
                ConversationEntity(
                    title = "",
                    createdAt = Clock.System.now().toEpochMilliseconds()
                )
            )

            StructuredConversation(
                id = id,
                title = "",
                messageList = mutableListOf()
            )
        }

    private suspend fun FlowCollector<Either<Failure, Conversation>>.handleSseStream(
        response: HttpResponse,
        initialConversation: StructuredConversation,
        prompt: String,
        messageId: Long
    ) {
        var currentConversation = initialConversation
        val chunk = StringBuilder()

        var currentEvent: String? = null

        try {
            val channel = response.bodyAsChannel()
            while (!channel.isClosedForRead) {
                val line = channel.readUTF8Line()?.trim() ?: continue
                if (line.isEmpty()) {
                    currentEvent = null
                    continue
                }

                if (line.startsWith("event:")) {
                    currentEvent = line.substring(6).trim()
                } else if (line.startsWith("data:")) {
                    val data = line.substring(5).trim()
                    Logger.d("SSE Event: $currentEvent, Data: $data")
                    when (currentEvent) {
                        "text" -> {
                            try {
                                val textResponse = json.decodeFromString<TextStreamResponse>(data)
                                textResponse.text.let { text ->
                                    chunk.append(text)
                                    val updatedMessages = ArrayList(currentConversation.messageList)
                                    val index =
                                        updatedMessages.indexOfFirst {
                                            it.id == messageId &&
                                                it is GenAiTextMessage
                                        }
                                    if (index != -1) {
                                        val original = updatedMessages[index] as GenAiTextMessage
                                        updatedMessages[index] =
                                            original.copy(
                                                response = chunk.toString(),
                                                loading = true // Keep loading true during stream
                                            )
                                        currentConversation =
                                            currentConversation.copy(messageList = updatedMessages)
                                        emit(Either.Right(currentConversation))
                                    }
                                }
                            } catch (e: Exception) {
                                Logger.e("Error parsing text event")
                            }
                        }

                        "conversation_id" -> {
                            try {
                                val conversationIdResponse =
                                    json.decodeFromString<ConversationIdResponse>(
                                        data
                                    )
                                conversationIdResponse.id.let { remoteId ->
                                    Logger.d("Syncing Remote ID: $remoteId")
                                    conversationDao.getSingleConversation(currentConversation.id)
                                        ?.let { entity ->
                                            conversationDao.updateConversation(
                                                entity.copy(remoteId = remoteId)
                                            )
                                        }
                                }
                            } catch (e: Exception) {
                                Logger.e("Error parsing conversation_id event")
                            }
                        }

                        "entity" -> {
                            try {
                                val entity = json.decodeFromString<CompanyDetailRemoteResponse>(
                                    data
                                )
                                if (currentConversation.messageList.any {
                                        it is GenAiEntityMessage &&
                                            it.entity?.ticker == entity.ticker
                                    }
                                ) {
                                    // continue
                                } else {
                                    val updatedMessages = ArrayList(currentConversation.messageList)
                                    val newId = messageDao.insertMessage(
                                        MessageEntity(
                                            conversationId = currentConversation.id,
                                            companyDetailRemoteResponse = entity,
                                            createdAt = System.now().toEpochMilliseconds()
                                        )
                                    )
                                    // Try to insert before the current text message
                                    val textMsgIndex =
                                        updatedMessages.indexOfFirst { it.id == messageId }
                                    if (textMsgIndex != -1) {
                                        updatedMessages.add(
                                            textMsgIndex,
                                            GenAiEntityMessage(id = newId, entity = entity)
                                        )
                                    } else {
                                        updatedMessages.add(
                                            GenAiEntityMessage(
                                                id = newId,
                                                entity = entity
                                            )
                                        )
                                    }
                                    currentConversation =
                                        currentConversation.copy(messageList = updatedMessages)
                                    emit(Either.Right(currentConversation))
                                }
                            } catch (e: Exception) {
                                Logger.e("Error parsing entity event")
                            }
                        }

                        "suggestions" -> {
                            try {
                                val suggestionsResponse = json.decodeFromString<SuggestionResponse>(
                                    data
                                )
                                suggestionsResponse.suggestions.let { suggestions ->
                                    val domainSuggestions = suggestions.map {
                                        SuggestionRemote(
                                            label = it.label ?: "",
                                            query =
                                            it.query ?: ""
                                        )
                                    }
                                    currentConversation =
                                        currentConversation.copy(
                                            suggestedPrompts = domainSuggestions
                                        )
                                    emit(Either.Right(currentConversation))
                                }
                            } catch (e: Exception) {
                                Logger.e("Error parsing suggestions event")
                            }
                        }

                        "sections" -> {
                            try {
                                val sections = json.decodeFromString<SectionsResponse>(data).sections
                                val drawn = sections.mapNotNull { it.toDomain() }
                                if (drawn.isNotEmpty()) {
                                    messageDao.updateSections(messageId, sections)
                                    currentConversation = currentConversation.copy(
                                        messageList = currentConversation.messageList.map {
                                            if (it is GenAiTextMessage && it.id == messageId) {
                                                it.copy(sections = drawn)
                                            } else {
                                                it
                                            }
                                        }.toMutableList()
                                    )
                                    emit(Either.Right(currentConversation))
                                }
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                Logger.e("Error parsing sections event")
                            }
                        }

                        "title" -> {
                            try {
                                val titleResponse =
                                    json.decodeFromString<ConversationTitleResponse>(
                                        data
                                    )
                                titleResponse.title.let { title ->
                                    currentConversation = currentConversation.copy(title = title)
                                    emit(Either.Right(currentConversation))
                                    conversationDao.getSingleConversation(
                                        currentConversation.id
                                    )?.let {
                                        conversationDao.updateConversation(it.copy(title = title))
                                    }
                                }
                            } catch (e: Exception) {
                                Logger.e("Error parsing title event")
                            }
                        }

                        "error" -> {
                            try {
                                val errorResponse = json.decodeFromString<ErrorResponse>(data)
                                errorResponse.error.let { error ->
                                    Logger.e("SSE Error: $error")
                                    val failure = mapSseErrorToFailure(data)
                                    if (failure is Failure.SessionQuotaReached) {
                                        saveStoppedAnswer(messageId, "")
                                    } else {
                                        val updatedMessages = ArrayList(currentConversation.messageList)
                                        val index =
                                            updatedMessages.indexOfFirst {
                                                it.id == messageId &&
                                                    it is GenAiTextMessage
                                            }
                                        if (index != -1) {
                                            val original = updatedMessages[index] as GenAiTextMessage
                                            updatedMessages[index] =
                                                original.copy(
                                                    loading = false,
                                                    response =
                                                    original.response
                                                        ?: "Couldn't generate a response"
                                                )
                                            currentConversation =
                                                currentConversation.copy(messageList = updatedMessages)
                                            emit(Either.Right(currentConversation))
                                        }
                                    }
                                    emit(Either.Left(failure))
                                }
                            } catch (e: Exception) {
                                Logger.e("Error parsing error event")
                            }
                        }

                        "completion" -> {
                            Logger.d("SSE Stream Completed")
                            val finalResponseText = chunk.toString()
                            val updatedMessageEntity = messageDao.getSingleMessage(messageId)
                                .copy(response = finalResponseText)
                            messageDao.updateMessage(updatedMessageEntity)

                            // Final UI update to stop loading
                            val updatedMessages = ArrayList(currentConversation.messageList)
                            val index =
                                updatedMessages.indexOfFirst {
                                    it.id == messageId &&
                                        it is GenAiTextMessage
                                }
                            if (index != -1) {
                                val original = updatedMessages[index] as GenAiTextMessage
                                updatedMessages[index] =
                                    original.copy(response = finalResponseText, loading = false)
                                currentConversation =
                                    currentConversation.copy(
                                        messageList = updatedMessages,
                                        streamComplete = true
                                    )
                                emit(Either.Right(currentConversation))
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) {
                saveStoppedAnswer(messageId, chunk.toString())
                throw e
            }
            Logger.e("Error during SSE stream")
            val updatedMessages = ArrayList(currentConversation.messageList)
            val index =
                updatedMessages.indexOfFirst { it.id == messageId && it is GenAiTextMessage }
            if (index != -1) {
                val original = updatedMessages[index] as GenAiTextMessage
                updatedMessages[index] =
                    original.copy(
                        loading = false,
                        response = original.response ?: "Couldn't generate a response"
                    )
                currentConversation =
                    currentConversation.copy(messageList = updatedMessages)
                emit(Either.Right(currentConversation))
            }
            emit(Either.Left(Failure.ServerError))
        }
    }

    private suspend fun saveStoppedAnswer(messageId: Long, partialResponse: String) = withContext(NonCancellable) {
        try {
            val message = messageDao.getSingleMessage(messageId)
            if (partialResponse.isNotBlank()) {
                messageDao.updateMessage(message.copy(response = partialResponse))
            } else {
                messageDao.deleteMessage(message)
                messageDao.getMessagesForConversation(message.conversationId)
                    .filter { it.companyDetailRemoteResponse != null && it.messageId > messageId }
                    .forEach { messageDao.deleteMessage(it) }
                if (messageDao.getMessagesForConversation(message.conversationId).isEmpty()) {
                    conversationDao.getSingleConversation(message.conversationId)?.let {
                        conversationDao.deleteConversation(it)
                    }
                }
            }
        } catch (e: Exception) {
            Logger.e("Couldn't save stopped answer: ${e.message}")
        }
    }

    private fun mapHttpCodeToFailure(code: Int, errorBody: String?, hasLimitedSession: Boolean): Failure {
        val apiError = parseApiError(errorBody)
        return apiError.sessionFailure() ?: when {
            apiError.code == "rate_limited" -> apiError.toRateLimitExceeded()

            code == 401 && hasLimitedSession && apiError.code == null -> Failure.SessionExpired

            code == 429 -> apiError.toRateLimitExceeded()

            code == 413 -> Failure.ContextLimitReached

            else -> Failure.ServerError
        }
    }

    private fun mapSseErrorToFailure(data: String): Failure {
        val apiError = parseApiError(data)
        val normalized = data.lowercase()
        return apiError.sessionFailure() ?: when {
            apiError.code == "rate_limited" -> apiError.toRateLimitExceeded()

            normalized.contains("429") || normalized.contains("rate_limit") -> Failure.RateLimitExceeded()

            normalized.contains("413") || normalized.contains("context_limit") -> Failure.ContextLimitReached

            else -> Failure.ServerError
        }
    }
}
