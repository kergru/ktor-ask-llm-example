package com.kergru.service

import com.kergru.config.OpenAiConfig
import com.kergru.openai.OpenAiClient
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable

@Serializable
data class ModelAnswer(
    val model: String,
    val answer: String
)

class AskService(
    private val openAiClient: OpenAiClient,
    private val openAiConfig: OpenAiConfig
) {
    suspend fun askAI(prompt: String): List<ModelAnswer> = coroutineScope {
        require(prompt.isNotBlank()) { "Prompt should not be empty." }

        val models = openAiConfig.models
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(openAiConfig.maxModels)

        models.map { model ->
            async {
                try {
                    ModelAnswer(
                        model = model,
                        answer = openAiClient.ask(prompt, model)
                    )
                } catch (e: Exception) {
                    ModelAnswer(
                        model = model,
                        answer = "Error: ${e.message}"
                    )
                }
            }
        }.awaitAll()
    }
}