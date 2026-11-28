package com.ryko.ai.ai.runtime

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class ModelProfile(
    val id: String,
    val displayName: String,
    val quantization: String,
    val estimatedDownloadLabel: String
)

sealed interface ModelRuntimeState {
    data object NotInstalled : ModelRuntimeState
    data object Ready : ModelRuntimeState
    data object Loading : ModelRuntimeState
    data object Loaded : ModelRuntimeState
    data class Error(val message: String) : ModelRuntimeState
}

data class GenerationRequest(
    val prompt: String,
    val maxTokens: Int = 512,
    val localKnowledgeContext: String = ""
)

sealed interface GenerationEvent {
    data class Token(val value: String) : GenerationEvent
    data object Completed : GenerationEvent
}

interface LocalModelRuntime {
    val state: StateFlow<ModelRuntimeState>
    suspend fun load(profile: ModelProfile)
    fun generate(request: GenerationRequest): Flow<GenerationEvent>
    suspend fun cancel()
    suspend fun unload()
}
