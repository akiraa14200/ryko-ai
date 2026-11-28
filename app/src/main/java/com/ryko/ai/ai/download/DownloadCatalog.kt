package com.ryko.ai.ai.download

data class DownloadAsset(
    val id: String,
    val title: String,
    val description: String,
    val url: String,
    val fileName: String,
    val sizeLabel: String,
    val sha256: String? = null,
    val expectedSizeBytes: Long? = null
)

object DownloadCatalog {
    val models = listOf(
        DownloadAsset(
            id = "qwen3-0.6b-q4km",
            title = "Qwen3 0.6B · Q4_K_M",
            description = "Small starter model for checking that local inference works. Less capable than the larger models.",
            url = "https://huggingface.co/SandLogicTechnologies/Qwen3-GGUF/resolve/main/Qwen_Qwen3-0.6B-Q4_K_M.gguf",
            fileName = "Qwen3-0.6B-Q4_K_M.gguf",
            sizeLabel = "About 484 MB",
            sha256 = "9acfc1e001311f34b4252001b626f2e466d592a42065f66571bff3790d4e1b14",
            expectedSizeBytes = 484_000_000L
        ),
        DownloadAsset(
            id = "qwen3-1.7b-q4km",
            title = "Qwen3 1.7B · Q4_K_M",
            description = "Recommended first serious model candidate. Still needs a real-device memory and speed benchmark.",
            url = "https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/resolve/daeb8e2d528a760970442092f6bf1e55c3b659eb/Qwen3-1.7B-Q4_K_M.gguf",
            fileName = "Qwen3-1.7B-Q4_K_M.gguf",
            sizeLabel = "About 1.28 GB",
            sha256 = "d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5",
            expectedSizeBytes = 1_280_000_000L
        ),
        DownloadAsset(
            id = "qwen3-4b-q4km",
            title = "Qwen3 4B · Q4_K_M",
            description = "Advanced experimental option. Around 2.5 GB on disk; may exceed comfortable RAM once runtime and context cache are included. Not recommended as the default until tested.",
            url = "https://huggingface.co/Qwen/Qwen3-4B-GGUF/resolve/main/Qwen3-4B-Q4_K_M.gguf",
            fileName = "Qwen3-4B-Q4_K_M.gguf",
            sizeLabel = "About 2.5 GB",
            sha256 = "7485fe6f11af29433bc51cab58009521f205840f5b4ae3a32fa7f92e8534fdf5",
            expectedSizeBytes = 2_500_000_000L
        )
    )

    val intelligencePacks = listOf(
        DownloadAsset(
            id = "anime-foundations",
            title = "Anime Foundations",
            description = "Anime formats, production terms, seasons, cour, adaptations and release terminology.",
            url = "https://raw.githubusercontent.com/akiraa14200/ryko-ai/phase-2-model-manager/knowledge/packs/anime-foundations.json",
            fileName = "anime-foundations.json",
            sizeLabel = "Small · offline"
        ),
        DownloadAsset(
            id = "manga-webtoon-guide",
            title = "Manga & Webtoon Guide",
            description = "Manga, manhwa, manhua, webtoons, reading formats, publishing and chapter terminology.",
            url = "https://raw.githubusercontent.com/akiraa14200/ryko-ai/phase-2-model-manager/knowledge/packs/manga-webtoon-guide.json",
            fileName = "manga-webtoon-guide.json",
            sizeLabel = "Small · offline"
        ),
        DownloadAsset(
            id = "storytelling-genres",
            title = "Storytelling & Genres",
            description = "Genre definitions, narrative structures, character roles and common story concepts.",
            url = "https://raw.githubusercontent.com/akiraa14200/ryko-ai/phase-2-model-manager/knowledge/packs/storytelling-genres.json",
            fileName = "storytelling-genres.json",
            sizeLabel = "Small · offline"
        )
    )
}
