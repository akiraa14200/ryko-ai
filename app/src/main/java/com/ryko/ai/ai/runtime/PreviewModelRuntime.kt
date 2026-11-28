package com.ryko.ai.ai.runtime

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

/**
 * UI-only placeholder. It does not run an LLM and must be replaced by the
 * llama.cpp adapter before real inference is advertised.
 */
class PreviewModelRuntime : LocalModelRuntime {
    private val mutableState = MutableStateFlow<ModelRuntimeState>(ModelRuntimeState.NotInstalled)
    override val state = mutableState.asStateFlow()

    override suspend fun load(profile: ModelProfile) {
        mutableState.value = ModelRuntimeState.Ready
    }

    override fun generate(request: GenerationRequest): Flow<GenerationEvent> = flow {
        emit(GenerationEvent.Token("Ryko AI's local model runtime is not connected yet. "))
        emit(GenerationEvent.Token("This preview confirms the chat interface only."))
        emit(GenerationEvent.Completed)
    }

    override suspend fun cancel() = Unit
    override suspend fun unload() {
        mutableState.value = ModelRuntimeState.Ready
    }
}
