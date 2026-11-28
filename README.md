# Ryko AI

Ryko AI is a native Android anime and manga intelligence assistant. Its language model will run locally on the device; online services are used only as optional information sources.

## Product principles

- **Local inference:** no paid AI API, hosted LLM, or custom backend.
- **Local-first knowledge:** cache permitted metadata and user-selected research in an on-device database.
- **Evidence-led answers:** preserve source URLs, retrieval times, and confidence; disclose conflicts and uncertainty.
- **Selective research:** query only sources relevant to the user's question.
- **Privacy:** conversations, preferences, and model inference remain on the device.
- **Device-aware:** target the Realme RMX5070 (8 GB RAM) with adaptive model selection and memory safeguards.

## Repository status

The architecture-foundation branch contains the approved implementation specification and the first Android project scaffold.

### Phase 1 foundation included

- Kotlin Android application with Jetpack Compose and Material 3.
- Home, Chat, Explore, and AI Control Centre navigation.
- Ryko dark theme.
- Hilt application setup.
- Room and DataStore dependencies.
- LocalModelRuntime interface and a clearly labelled preview-only implementation.
- GitHub Actions workflow for debug APK assembly and unit tests.

**Build status:** CI workflow has been added, but a successful Android build has not yet been verified. The preview runtime is not a real language model. Native inference is planned for Phase 2.

See the implementation specification at docs/IMPLEMENTATION_SPEC.md for architecture, source policies, module boundaries, performance requirements, and delivery phases.

## Non-goals

- No custom backend or cloud database.
- No paid AI inference APIs.
- No mandatory user account.
- No automatic mass collection or permanent mirroring of third-party catalogues.
- No assumption that a 4B model will run reliably until it passes physical-device tests.

## Development sequence

1. Android project foundation and CI.
2. Local AI runtime, model manager, and device benchmarks.
3. Local knowledge schema, FTS5, AniList and Jikan adapters.
4. Selective research, RSS, official sources, Wikipedia and Wikidata.
5. Evidence ranking, answer verification, and spoiler controls.
6. Background synchronization, news intelligence, and UI hardening.
