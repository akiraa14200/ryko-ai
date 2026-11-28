# Ryko AI

Ryko AI is a native Android anime and manga intelligence assistant. Its language model runs locally on the device; online services are used only as optional information sources.

## Product principles

- **Local inference:** no paid AI API, hosted LLM, or custom backend.
- **Local-first knowledge:** cache permitted metadata and user-selected research in an on-device database.
- **Evidence-led answers:** preserve source URLs, retrieval times, and confidence; disclose conflicts and uncertainty.
- **Selective research:** query only sources relevant to the user's question.
- **Privacy:** conversations, preferences, and model inference remain on the device.
- **Device-aware:** target the user's Realme RMX5070 (8 GB RAM) with adaptive model selection and memory safeguards.

## Current project status

The repository is being initialized from the approved architecture. See [the implementation specification](docs/IMPLEMENTATION_SPEC.md) for the architecture, source policies, module boundaries, performance requirements, and delivery phases.

## Non-goals

- No custom backend or cloud database.
- No paid AI inference APIs.
- No mandatory user account.
- No automatic mass collection or permanent mirroring of third-party catalogues.
- No assumption that a 4B model will run reliably until it passes physical-device tests.

## Initial development sequence

1. Establish the Android/Kotlin/Compose project foundation.
2. Implement local storage and the model-runtime abstraction.
3. Benchmark candidate on-device GGUF models on the target phone.
4. Add catalogue adapters and evidence provenance.
5. Add selective research, news aggregation, and background synchronization.
6. Add spoiler-aware answer generation and release-quality tests.
