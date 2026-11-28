package com.ryko.ai.ai.download

data class DownloadAsset(
    val id: String,
    val title: String,
    val description: String,
    val url: String,
    val fileName: String,
    val sizeLabel: String,
    val sha256: String? = null
)

object DownloadCatalog {
    val models = listOf(
        DownloadAsset(
            id = "qwen3-0.6b-q4km",
            title = "Qwen3 0.6B · Q4_K_M",
            description = "Small starter model for testing local inference. Lower capability than the larger candidates.",
            url = "https://huggingface.co/SandLogicTechnologies/Qwen3-GGUF/resolve/main/Qwen_Qwen3-0.6B-Q4_K_M.gguf",
            fileName = "Qwen3-0.6B-Q4_K_M.gguf",
            sizeLabel = "About 484 MB",
            sha256 = "9acfc1e001311f34b4252001b626f2e466d592a42065f66571bff3790d4e1b14"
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
