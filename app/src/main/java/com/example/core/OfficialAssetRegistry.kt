package com.example.core

import androidx.annotation.DrawableRes
import com.example.R

data class OfficialBrandAsset(
    val id: String,
    val brand: String,
    val title: String,
    val caption: String,
    val sourceLabel: String,
    @DrawableRes val drawableRes: Int? = null,
    val customUri: String? = null
)

object OfficialAssetRegistry {
    val defaultAssets: List<OfficialBrandAsset> = listOf(
        OfficialBrandAsset(
            id = "icom_logo",
            brand = "I.COM",
            title = "I.COM Official Emblem",
            caption = "I.COM — Artificial Intelligence by INDRIVENT (Official Purple IC Logo)",
            sourceLabel = "INDRIVENT Official Asset Library",
            drawableRes = R.drawable.ic_icom_logo
        ),
        OfficialBrandAsset(
            id = "indrivent_banner",
            brand = "INDRIVENT",
            title = "INDRIVENT Official Brand Banner",
            caption = "INDRIVENT — Independent Algerian AI, Apps & Games Studio",
            sourceLabel = "INDRIVENT Official Asset Library",
            drawableRes = R.drawable.indrivent_banner
        ),
        OfficialBrandAsset(
            id = "indrivent_icon",
            brand = "INDRIVENT",
            title = "INDRIVENT Official Masked Emblem",
            caption = "INDRIVENT Official White Masked Emblem with Red Pixel Frame",
            sourceLabel = "INDRIVENT Official Asset Library",
            drawableRes = R.drawable.indrivent_icon
        ),
        OfficialBrandAsset(
            id = "black_md_slot",
            brand = "BLACK.md",
            title = "BLACK.md Official Visual Slot",
            caption = "BLACK.md — Collaborator with INDRIVENT on project VYORA",
            sourceLabel = "User-Provided Official Asset Slot",
            drawableRes = null
        ),
        OfficialBrandAsset(
            id = "vyora_slot",
            brand = "VYORA",
            title = "VYORA Official Visual Slot",
            caption = "VYORA — Joint Project by INDRIVENT & BLACK.md",
            sourceLabel = "User-Provided Official Asset Slot",
            drawableRes = null
        )
    )

    fun resolveAll(blackMdUri: String?, vyoraUri: String?): List<OfficialBrandAsset> {
        return defaultAssets.map { asset ->
            when (asset.id) {
                "black_md_slot" -> asset.copy(customUri = blackMdUri)
                "vyora_slot" -> asset.copy(customUri = vyoraUri)
                else -> asset
            }
        }
    }

    fun detectReferenceAssets(
        text: String,
        blackMdUri: String?,
        vyoraUri: String?
    ): List<OfficialBrandAsset> {
        val lower = text.lowercase()
        val resolved = resolveAll(blackMdUri, vyoraUri)
        val matched = mutableListOf<OfficialBrandAsset>()

        if ("indrivent" in lower || "إندريفنت" in lower || "اندرينفت" in lower || "المقنع" in lower) {
            matched += resolved.filter { it.brand == "INDRIVENT" }
        }
        if (("i.com" in lower || "icom" in lower || "آي كوم" in lower) && matched.size < 3) {
            matched += resolved.filter { it.brand == "I.COM" }
        }
        if ("black.md" in lower && !blackMdUri.isNullOrBlank()) {
            matched += resolved.filter { it.id == "black_md_slot" }
        }
        if ("vyora" in lower && !vyoraUri.isNullOrBlank()) {
            matched += resolved.filter { it.id == "vyora_slot" }
        }
        return matched.distinctBy { it.id }.take(3)
    }
}
