# Ryko AI — Implementation Specification

**Status:** Approved architecture baseline  
**Repository:** akiraa14200/ryko-ai  
**Working branch:** architecture-foundation  
**Target device:** Realme RMX5070, 8 GB RAM, 128 GB storage  
**Platform:** Native Android

---

## 1. Product definition

Ryko AI is an anime, manga, manhwa, and manhua research assistant. It combines a locally running language model with a selective, evidence-based retrieval system.

### Locked requirements

- Android application only; Kotlin and Jetpack Compose.
- On-device LLM inference. No paid AI APIs, hosted LLM, custom backend, or cloud database.
- Enabled sources: AniList, Jikan, RSS news, official publisher sources, local knowledge, Wikipedia and Wikidata.
- Reddit is optional, permission-dependent, and disabled until the user explicitly enables a compliant access method.
- Smart automatic research, automatic and manual sync.
- Accuracy before speed.
- Offline chat and local knowledge search after model installation.

### Non-goals

- Bulk mirroring third-party catalogues or building a competing tracker.
- Scraping sites that prohibit it or bypassing API access controls.
- Training a model on retrieved articles or community posts.
- Uploading chat history or personal preferences to research providers.
- Guaranteeing a model size will run well before testing on the actual phone.

---

## 2. System architecture

Use a modular, local-first architecture:

- Compose UI and ViewModels
- Use cases and Intelligence Orchestrator
- Local AI Engine
- Research Planner and source adapters
- Knowledge Repository
- WorkManager sync engine
- Room/SQLite local storage

The orchestrator owns the request lifecycle. The model must not perform arbitrary networking. Source adapters retrieve data; normalizers validate and structure it; the evidence packer selects compact context for the model.

### Request lifecycle

1. Receive the query and current conversation context.
2. Detect intent, title/entity candidates, freshness requirement, answer type, and spoiler constraints.
3. Search local structured records and FTS5 first.
4. Evaluate whether local evidence is sufficient and fresh.
5. Build a minimal source plan for missing or time-sensitive evidence.
6. Retrieve relevant sources while respecting access rules and rate limits.
7. Normalize, resolve entities, deduplicate, and retain provenance.
8. Rank evidence by relevance, authority for the claim type, freshness, and agreement.
9. Build a bounded evidence packet for local inference.
10. Generate a response with source references and uncertainty labels.
11. Check for unsupported claims, contradictions, and spoiler leakage.
12. Save permitted normalized metadata and the local conversation.

---

## 3. Android technology baseline

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Clean Architecture |
| Async work | Kotlin Coroutines and Flow |
| Dependency injection | Hilt |
| Local persistence | Room / SQLite |
| Full-text search | SQLite FTS5 |
| Preferences | DataStore |
| HTTP | OkHttp + Retrofit or a small typed client |
| JSON | Kotlin Serialization |
| Background work | WorkManager |
| AI runtime | llama.cpp Android/NDK integration |
| Model format | GGUF |
| Tests | JUnit, coroutine tests, Android instrumentation |

Pin compatible dependency versions in the version catalog when implementation begins. Do not blindly copy versions from this document.

---

## 4. Suggested project structure

Start with a single Android application module if that keeps the first build simpler. Keep package boundaries clean and extract Gradle modules only when there is a measurable benefit.

Suggested packages:

- app: navigation, theme, application entry point
- core: common, database, network, model, preferences
- ai: runtime, model manager, prompt, inference, verification
- intelligence: orchestrator, intent, research, ranking, entity resolution, spoiler
- sources: anilist, jikan, rss, official, wikipedia, wikidata, reddit
- knowledge: repository, search, relations, provenance
- sync: workers, scheduler, retry, state
- feature: home, chat, explore, news, library, model settings, settings

UI must not call source APIs or native model classes directly. Define interfaces at boundaries.

---

## 5. Local AI engine

### Runtime boundary

Create a LocalModelRuntime interface with:
- StateFlow<ModelRuntimeState> for runtime status.
- load(model, config).
- generate(request) returning a Flow of generation events.
- cancel().
- unload().

The rest of the app depends on this interface, not llama.cpp-specific classes. This permits runtime replacement without rewriting orchestration or UI.

### Initial model candidates

- Qwen3 4B, 4-bit GGUF quantization.
- Qwen3 1.7B, 4-bit GGUF quantization as a lower-memory fallback.

These are candidates, not a compatibility guarantee or final endorsement. Confirm the exact model repository, licence, tokenizer/template compatibility, quantization, and file integrity before distribution.

### Initial inference profile

- Start testing at a 4,096-token context.
- Stream generated tokens to the UI.
- Keep one LLM loaded at a time.
- Load on demand; unload after idle time or under memory pressure.
- Use bounded output tokens and compact evidence context.
- Benchmark CPU threading; more threads do not always mean faster inference.
- Treat GPU acceleration as optional and enable only after correctness and stability testing.
- Do not include a vision model in the first release.

### Model manager responsibilities

- List available model profiles and installed models.
- Download only from an explicitly configured, trusted model source.
- Verify file size and cryptographic checksum where published.
- Store models in app-private storage.
- Support cancellation, interruption recovery, and deletion.
- Display model size and available storage before download.
- Prevent concurrent model loads.
- Detect low-memory conditions and fail gracefully.
- Offer the smaller model when the larger one fails acceptance tests.

### Device acceptance gate

Run repeated tests on the actual RMX5070. Record:
- Model load time and time to first token.
- Tokens per second.
- Peak app/process memory where measurable.
- Crash and out-of-memory frequency.
- Thermal behaviour over longer sessions.
- Answer quality on a fixed anime/manga benchmark set.

The 4B candidate becomes default only if it is stable and its quality improvement justifies its memory and latency cost. Otherwise use the smaller candidate. Do not hardcode assumed RAM available to the app.

---

## 6. Source adapters and source policy

Each source implements a common ResearchSource contract:
- source identifier
- search(request)
- fetch(request)

Use typed results, structured errors, cancellation, request timeouts, and per-source rate-limit handling.

### AniList

- Use the GraphQL API.
- Request only required fields and paginate carefully.
- Store AniList IDs as external identifiers mapped to internal IDs.
- Respect rate-limit headers, temporary service restrictions, and API terms.
- Do not bulk mirror or hoard catalogue data.
- Cache only fields and durations permitted by current terms.

### Jikan

- Use its read-only REST API as a secondary catalogue source.
- Respect published request limits and service availability.
- Use ETag/conditional requests when supported.
- Handle 429 and 503 with backoff.
- Do not treat Jikan as authoritative for every field.

### RSS / Atom news

- Maintain a user-visible feed registry.
- Parse title, canonical URL, publisher, publication date, update date, and summary/description.
- Fetch article pages only when permitted and needed.
- Store concise derived summaries and source links, not wholesale article copies.
- Deduplicate reports into event records with multiple source references.

### Official publisher and production sources

- Maintain a curated registry of official publisher, studio, production committee, and distributor feeds/pages.
- Prefer the official source for its own announcements and release statements.
- Record the exact announcement URL and publication date.
- Do not claim an announcement is official unless the source is verified as official.

### Wikipedia / Wikidata

- Use as supporting reference sources for background and entity relationships.
- Respect Wikimedia API policies, attribution, and applicable licences.
- Store entity identifiers and concise permitted metadata.
- Keep structured statements distinct from narrative summaries.

### Reddit (optional)

- Disabled by default.
- Enable only after user opt-in and a compliant access method is configured.
- Do not scrape Reddit or bypass access restrictions.
- Label posts and comments as community opinion, not verified fact.
- Minimize retained user-generated content and provide deletion/retention controls.
- Recheck current developer terms before enabling distribution.

### Source selection

Do not query all sources for every prompt.

| Intent | Preferred sources |
|---|---|
| Catalogue metadata | Local DB, AniList, Jikan |
| Current release/news | Official sources, RSS |
| Background/context | Local DB, Wikipedia/Wikidata |
| Community sentiment | Reddit only when enabled |
| Character/story analysis | Local records plus relevant permitted references |
| Conflicting claims | Independent sources with provenance |

---

## 7. Evidence, normalization, and confidence

All retrieved information must retain provenance. A fact without provenance must not be presented as freshly verified.

Recommended evidence fields:
- Internal evidence ID.
- Entity ID and optional relation/attribute.
- Claim text or normalized field/value.
- Source ID and canonical URL.
- Source publication/update timestamp, when known.
- Retrieval timestamp.
- Evidence category: official, catalogue, reference, or community.
- Source-specific identifier.
- Confidence/relevance score.
- Conflict group and superseded status.

Rank evidence by:
1. Authority for the specific claim type.
2. Directness of the evidence.
3. Relevance to the exact question.
4. Freshness for time-sensitive claims.
5. Agreement with independent sources.
6. Entity-match confidence.

Do not reduce trust to one opaque score. Keep the reasons available so the answer can explain uncertainty.

### Entity resolution

- Exact provider IDs are strongest.
- Use normalized title aliases as a secondary match.
- Compare format, year, season, creator, and other metadata as supporting signals.
- Do not merge records on title similarity alone.
- Preserve ambiguous matches for review rather than forcing a merge.

---

## 8. Local database

Use Room with migrations and transactions.

| Table | Purpose |
|---|---|
| Media | Internal anime/manga/manhwa/manhua record |
| MediaTitle | Native, English, romaji, alternative titles |
| ExternalId | Provider ID mappings |
| Person | Authors, artists, studios, creators |
| Character | Character metadata |
| MediaCharacter | Character-to-title relationships |
| MediaRelation | Adaptation, sequel, prequel, spin-off |
| GenreTag | Genres and tags |
| EpisodeChapter | Known episode/chapter metadata |
| NewsEvent | Deduplicated news event |
| NewsSource | Source links for an event |
| Source | Source registry and policy |
| Evidence | Claim-level provenance |
| SyncState | Last sync, validators, retry state |
| Conversation | Local conversation metadata |
| Message | Local chat messages |
| UserPreference | User-controlled interests and settings |
| SpoilerProgress | User-selected progress by title |

### Search

Initial release:
1. Exact internal/provider ID lookup.
2. Exact title and alias lookup.
3. FTS5 keyword search.
4. Structured relation traversal.

Do not add a vector database initially. Evaluate a small local embedding index only if FTS5 and relation retrieval fail measured relevance tests.

---

## 9. Smart research planner

Define explicit intent types:
- Static knowledge.
- Catalogue lookup.
- Current/news lookup.
- Community opinion.
- Comparison.
- Story/character analysis.
- Ambiguous entity.

The planner returns a structured plan containing required entities, facts, freshness requirement, selected sources, local-cache sufficiency, spoiler boundary, request budget, and timeout.

Research stops when evidence is sufficient, not when every source has been queried. For current information, prefer a fresh official announcement or multiple independent reliable reports. If a source is unavailable, continue with remaining sources and disclose the limitation.

---

## 10. Answer generation and verification

The prompt builder supplies:
- User question.
- Relevant conversation context.
- Spoiler mode and progress.
- Compact evidence records.
- Source labels and timestamps.
- Conflicts and uncertainty notes.
- Requested output style.

The answer verifier checks:
- Does each factual claim have supporting evidence?
- Are dates and title/character entities matched correctly?
- Is an opinion clearly labelled as opinion?
- Is an unconfirmed rumour incorrectly stated as fact?
- Does the answer exceed the spoiler boundary?
- Are source links included for externally retrieved facts?

If evidence is insufficient, the model must say so or ask a focused clarification. It must not invent chapter numbers, release dates, episode events, or citations.

---

## 11. Spoiler system

Store spoiler progress only when the user chooses to provide it. Support:
- No spoilers.
- Progress-aware.
- Full story, explicitly selected.

Track anime episode and manga/manhwa/manhua chapter independently. Novel progress may be added later. If progress is unknown, default to spoiler-safe answers. Clearly label spoiler-containing responses.

---

## 12. News intelligence

Represent a real-world announcement as one NewsEvent with multiple NewsSource records.

Deduplication signals:
- Canonical URL.
- Similar headline.
- Matching title/company/person entities.
- Publication times.
- Shared official announcement references.

Show headline, original short summary, first-seen and last-updated timestamps, related entities, official-confirmation state, and source links.

Do not copy complete articles. Summaries must be independently written and linked to their sources.

---

## 13. Synchronization

Use WorkManager for deferrable periodic work and one-time manual sync. Android controls when periodic work actually runs; schedules are targets, not exact-time guarantees.

Suggested user-adjustable defaults:
- RSS: every 6 hours.
- Official feeds: every 12 hours.
- AniList/Jikan: on demand, plus stale refresh for recently viewed titles.
- Wikipedia/Wikidata: on demand and stale refresh.
- Reddit: off unless opted in.

### Sync algorithm

1. Check network and battery constraints.
2. Load source sync state.
3. Send conditional requests when supported.
4. Validate status and payload.
5. Normalize and resolve entities.
6. Deduplicate and rank evidence.
7. Commit one source batch transactionally.
8. Advance sync state only after successful processing.
9. Retry transient failures with exponential backoff and jitter.
10. Keep per-source errors isolated so one failure does not block other sources.

Provide global sync and per-source sync controls, last-success timestamps, and readable failure messages.

---

## 14. UI requirements

Visual direction: dark frost-glass surfaces, restrained blur, rounded cards, clear contrast, and readable light text. Avoid excessive transparency and expensive blur on low-memory devices.

Screens:
- Home: chat entry, suggestions, recent activity, trending/news shortcuts.
- Chat: streaming responses, source chips, follow-up prompts, stop/cancel.
- Explore: anime/manga/manhwa/manhua search and filters.
- Intelligence Feed: deduplicated news with source links.
- Library/Knowledge: locally saved titles and research.
- AI Control Centre: model installed/loaded state, memory and runtime status, model management.
- Settings: source toggles, sync, privacy, spoiler controls, offline mode.

Keep the UI responsive during inference, networking, and indexing. Use paging for long lists and avoid loading full catalogues into memory.

---

## 15. Privacy and security

- Conversations, preferences, model files, and inference remain local.
- Never send chat transcripts to catalogue/news providers.
- Send only minimum query terms and identifiers needed for retrieval.
- Do not bundle private API keys or OAuth client secrets in the APK.
- Reddit access is opt-in and must use a compliant authorization model.
- Provide source controls and a way to clear local conversations/cache.
- Keep model downloads separate from source synchronization.
- Use app-private storage for model and database files.
- Do not log raw conversation content or tokens in production logs.

---

## 16. Performance and storage requirements

- One LLM loaded at a time.
- Bounded context and output lengths.
- Stream tokens.
- Avoid loading large article bodies or catalogues into memory.
- Use Room indexes and FTS5.
- Paginate feed and search results.
- Cache images with size limits and eviction.
- Respect Android memory pressure and lifecycle.
- Make model downloads resumable where feasible.
- Let users delete installed models and cached media.
- Degrade gracefully to a smaller model, lower context, or local search-only mode.

Benchmark on the actual Realme RMX5070. Emulator performance is not an acceptance substitute.

---

## 17. Testing and release gates

### Unit tests
- Intent classification and research planning.
- Entity normalization and matching.
- Evidence ranking and conflict detection.
- News deduplication.
- Spoiler filtering.
- Sync retry and state transitions.
- Prompt construction and answer verification.

### Integration tests
- AniList/Jikan adapters with recorded fixtures.
- RSS parsing and malformed feeds.
- Wikimedia response handling.
- Reddit disabled-by-default behaviour.
- Room migrations, transactions, and FTS5.
- Model load/generate/cancel/unload lifecycle.
- WorkManager constraints and retries.

### Device tests
- First launch without a model.
- Model download interrupted and resumed.
- Model checksum mismatch.
- Repeated chat sessions.
- Low-memory and thermal conditions.
- Offline operation.
- App process death during sync.
- Network unavailable or rate-limited.
- Long lists and large local databases.

### Release acceptance criteria

- No paid AI API or backend dependency.
- Chat inference works in airplane mode after model installation.
- Local database search works offline.
- No model runtime call blocks the main thread.
- No simultaneous LLM model loads.
- Research source failures do not crash chat.
- External factual claims are traceable to source metadata.
- Reddit requests never occur unless the user enables the feature.
- Spoiler-safe mode passes regression tests.
- No known reproducible crash or OOM on the target device during the benchmark suite.

---

## 18. Delivery phases

### Phase 1 — Foundation
- Android Gradle project, Kotlin, Compose, navigation, theme.
- Hilt, Room, DataStore.
- CI build and basic unit/instrumentation tests.

### Phase 2 — Local AI
- llama.cpp runtime adapter.
- Model manager and download verification.
- Streaming chat.
- Real-device model benchmarks and fallback selection.

### Phase 3 — Knowledge foundation
- Room schema and migrations.
- FTS5.
- AniList and Jikan adapters.
- Entity resolution and provenance.

### Phase 4 — Research and sources
- Research planner.
- RSS and official-source registry.
- Wikipedia/Wikidata adapters.
- Reddit opt-in adapter.

### Phase 5 — Intelligence
- Evidence ranking.
- Conflict handling.
- Answer verification.
- Spoiler-aware response generation.
- News event deduplication.

### Phase 6 — Sync and UX
- WorkManager and manual sync.
- AI Control Centre.
- Explore, Intelligence Feed, Knowledge screens.
- Privacy and cache controls.

### Phase 7 — Hardening
- Device performance and thermal tests.
- Offline and failure-mode tests.
- Accessibility and UI polish.
- Release build and install verification.

---

## 19. First implementation milestone

The first coding milestone is deliberately small and build-verifiable:

1. Create a compiling Android application shell.
2. Add Compose navigation and the Ryko AI dark visual theme.
3. Add Hilt, Room, and DataStore foundations.
4. Add a LocalModelRuntime interface and mock implementation for UI testing.
5. Add a model status screen without downloading a model yet.
6. Add CI to build the debug APK and run unit tests.

Do not integrate every provider and native inference in one giant first commit. Each phase must compile and be independently testable.
