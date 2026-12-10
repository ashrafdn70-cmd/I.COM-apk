package com.example.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SearchSource(
    val title: String,
    val snippet: String,
    val url: String
)

data class WebImageResult(
    val title: String,
    val imageUrl: String,
    val pageUrl: String,
    val sourceLabel: String
)

class WebSearchService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String, langCode: String): List<SearchSource> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val results = mutableListOf<SearchSource>()

        // 1. DuckDuckGo Instant Answer API
        runCatching {
            val ddgUrl = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val req = Request.Builder()
                .url(ddgUrl)
                .header("User-Agent", "ICOM-Android/1.0 (INDRIVENT)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        val abstractText = json.optString("AbstractText")
                        val abstractUrl = json.optString("AbstractURL")
                        val heading = json.optString("Heading").ifBlank { trimmed }
                        if (abstractText.isNotBlank() && abstractUrl.isNotBlank()) {
                            results.add(SearchSource(heading, abstractText, abstractUrl))
                        }
                        val related = json.optJSONArray("RelatedTopics")
                        if (related != null) {
                            for (i in 0 until minOf(related.length(), 3)) {
                                val item = related.optJSONObject(i) ?: continue
                                val text = item.optString("Text")
                                val firstUrl = item.optString("FirstURL")
                                if (text.isNotBlank() && firstUrl.isNotBlank()) {
                                    results.add(
                                        SearchSource(
                                            title = text.substringBefore(" - ").take(80),
                                            snippet = text,
                                            url = firstUrl
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Wikipedia OpenSearch API (supports ar/en/fr cleanly)
        val wikiLang = when (langCode) {
            "ar" -> "ar"
            "fr" -> "fr"
            else -> "en"
        }
        runCatching {
            val wikiUrl =
                "https://$wikiLang.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=3&namespace=0&format=json"
            val req = Request.Builder()
                .url(wikiUrl)
                .header("User-Agent", "ICOM-Android/1.0 (INDRIVENT)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.startsWith("[")) {
                        val root = JSONArray(body)
                        val titles = root.optJSONArray(1)
                        val descriptions = root.optJSONArray(2)
                        val urls = root.optJSONArray(3)
                        if (titles != null && urls != null) {
                            for (i in 0 until titles.length()) {
                                val title = titles.optString(i)
                                val desc = descriptions?.optString(i).orEmpty()
                                val url = urls.optString(i)
                                if (title.isNotBlank() && url.isNotBlank()) {
                                    results.add(
                                        SearchSource(
                                            title = title,
                                            snippet = desc.ifBlank { "Wikipedia reference entry for $title" },
                                            url = url
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        results.distinctBy { it.url }.take(5)
    }

    /**
     * Retrieves genuine public thumbnail images (max 3) from Wikipedia PageImages & Wikimedia Commons
     * for recognizable people, characters, companies, products, or famous topics.
     */
    suspend fun searchImages(query: String, langCode: String): List<WebImageResult> = withContext(Dispatchers.IO) {
        val cleaned = extractSubjectQuery(query)
        if (cleaned.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(cleaned, "UTF-8")
        val wikiLang = when (langCode) {
            "ar" -> "ar"
            "fr" -> "fr"
            else -> "en"
        }

        val collected = mutableListOf<WebImageResult>()
        val langsToQuery = if (wikiLang == "en") listOf("en") else listOf(wikiLang, "en")

        for (lang in langsToQuery) {
            if (collected.size >= 3) break
            runCatching {
                val url =
                    "https://$lang.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=5&prop=pageimages|info&inprop=url&piprop=thumbnail&pithumbsize=640&format=json"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "ICOM-Android/1.0 (INDRIVENT)")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        if (body.isNotBlank()) {
                            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages")
                            if (pages != null) {
                                val keys = pages.keys()
                                while (keys.hasNext()) {
                                    val key = keys.next()
                                    val page = pages.optJSONObject(key) ?: continue
                                    val title = page.optString("title")
                                    val thumb = page.optJSONObject("thumbnail")?.optString("source").orEmpty()
                                    val fullUrl = page.optString("fullurl")
                                    if (thumb.startsWith("https://") && title.isNotBlank()) {
                                        collected.add(
                                            WebImageResult(
                                                title = title,
                                                imageUrl = thumb,
                                                pageUrl = fullUrl.ifBlank { thumb },
                                                sourceLabel = "$lang.wikipedia.org"
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        collected.distinctBy { it.imageUrl }.take(3)
    }

    companion object {
        private val SUBJECT_TRIGGERS = listOf(
            "who is", "what is", "show me", "tell me about", "image of", "photo of", "picture of",
            "من هو", "من هي", "ما هو", "ما هي", "صورة", "صور", "معلومات عن", "أخبرني عن",
            "openai", "google", "gemini", "sukuna", "manaji", "indrivent", "apple", "tesla",
            "nvidia", "microsoft", "algeria", "الجزائر", "سوكو", "أوبن إيه آي"
        )

        fun shouldSearchImagesForPrompt(prompt: String): Boolean {
            val lower = prompt.lowercase().trim()
            if (lower.length < 3) return false
            if ("indrivent" in lower || "i.com" in lower || "black.md" in lower || "vyora" in lower) {
                return false // Handled directly by OfficialAssetRegistry
            }
            return SUBJECT_TRIGGERS.any { it in lower } || lower.split(" ").size in 1..4
        }

        private fun extractSubjectQuery(raw: String): String {
            var q = raw.trim()
            val prefixes = listOf(
                "who is ", "what is ", "tell me about ", "show me ", "pictures of ", "image of ",
                "من هو ", "من هي ", "ما هو ", "ما هي ", "معلومات عن ", "أخبرني عن ", "صورة ", "صور "
            )
            for (p in prefixes) {
                if (q.lowercase().startsWith(p)) {
                    q = q.drop(p.length)
                    break
                }
            }
            return q.trim('?', '؟', '.', '!', ' ').take(90)
        }

        fun encodeImagesJson(images: List<WebImageResult>): String {
            if (images.isEmpty()) return ""
            val arr = JSONArray()
            images.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("title", item.title)
                        put("imageUrl", item.imageUrl)
                        put("pageUrl", item.pageUrl)
                        put("sourceLabel", item.sourceLabel)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeImagesJson(raw: String): List<WebImageResult> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val img = obj.optString("imageUrl")
                        if (img.isNotBlank()) {
                            add(
                                WebImageResult(
                                    title = obj.optString("title"),
                                    imageUrl = img,
                                    pageUrl = obj.optString("pageUrl"),
                                    sourceLabel = obj.optString("sourceLabel")
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
