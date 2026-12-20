package com.example.data

import com.example.core.FxState
import com.example.core.OpenAlexInstitution
import com.example.core.PaperSummary
import com.example.core.ProfessorRecord
import com.example.core.Provenance
import com.example.core.SearchMode
import com.example.core.VerifiedEmail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class ExternalApis {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun nowStamp(): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    private fun extractDomain(url: String?): String {
        if (url.isNullOrBlank()) return ""
        return try {
            val host = URI(url).host.orEmpty().lowercase(Locale.ROOT)
            host.removePrefix("www.")
        } catch (_: Exception) {
            url.lowercase(Locale.ROOT)
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .substringBefore("/")
        }
    }

    private fun getJson(url: String, accept: String = "application/json"): JSONObject {
        val req = Request.Builder()
            .url(url)
            .header("Accept", accept)
            .header("User-Agent", "PhDIntelAndroid/1.0 (https://openalex.org)")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} from ${URI(url).host}")
            }
            val body = resp.body?.string().orEmpty()
            return JSONObject(body)
        }
    }

    suspend fun searchInstitutions(
        query: String,
        countryCode: String? = null
    ): List<OpenAlexInstitution> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        val filter = buildString {
            if (!countryCode.isNullOrBlank() && countryCode != "ALL") {
                append("&filter=country_code:")
                append(countryCode.lowercase(Locale.ROOT))
            }
        }
        val url = "https://api.openalex.org/institutions?search=${enc(query.trim())}$filter&per_page=8"
        val json = getJson(url)
        val arr = json.optJSONArray("results") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val homepage = obj.optString("homepage_url", "")
                add(
                    OpenAlexInstitution(
                        id = obj.optString("id").substringAfterLast("/"),
                        name = obj.optString("display_name", "Unknown Institution"),
                        countryCode = obj.optString("country_code", ""),
                        worksCount = obj.optInt("works_count", 0),
                        citedByCount = obj.optInt("cited_by_count", 0),
                        homepageUrl = homepage,
                        domain = extractDomain(homepage)
                    )
                )
            }
        }
    }

    suspend fun searchProfessors(
        query: String,
        mode: SearchMode,
        countryCode: String?,
        explicitInstitutionId: String? = null
    ): Pair<OpenAlexInstitution?, List<ProfessorRecord>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        var matchedInst: OpenAlexInstitution? = null

        val url = when {
            !explicitInstitutionId.isNullOrBlank() -> {
                val instJson = getJson("https://api.openalex.org/institutions/$explicitInstitutionId")
                val homepage = instJson.optString("homepage_url", "")
                matchedInst = OpenAlexInstitution(
                    id = explicitInstitutionId,
                    name = instJson.optString("display_name", clean),
                    countryCode = instJson.optString("country_code", ""),
                    worksCount = instJson.optInt("works_count", 0),
                    citedByCount = instJson.optInt("cited_by_count", 0),
                    homepageUrl = homepage,
                    domain = extractDomain(homepage)
                )
                "https://api.openalex.org/authors?filter=last_known_institutions.id:$explicitInstitutionId&sort=cited_by_count:desc&per_page=15"
            }

            mode == SearchMode.INSTITUTION ||
                (mode == SearchMode.AUTO && listOf("university", "college", "eth", "mit", "lmu", "institute", "school", "oxford", "cambridge", "mcgill", "waterloo", "alberta", "toronto", "ubc", "melbourne", "auckland", "erasmus", "kuleuven").any {
                    clean.lowercase(Locale.ROOT).contains(it)
                }) -> {
                val insts = searchInstitutions(clean, countryCode)
                matchedInst = insts.firstOrNull()
                if (matchedInst != null) {
                    "https://api.openalex.org/authors?filter=last_known_institutions.id:${matchedInst.id}&sort=cited_by_count:desc&per_page=15"
                } else {
                    "https://api.openalex.org/authors?search=${enc(clean)}&sort=cited_by_count:desc&per_page=12"
                }
            }

            mode == SearchMode.TOPIC -> {
                val cc = if (!countryCode.isNullOrBlank() && countryCode != "ALL") {
                    "&filter=authorships.countries:${countryCode.lowercase(Locale.ROOT)}"
                } else ""
                val works = getJson("https://api.openalex.org/works?search=${enc(clean)}$cc&sort=cited_by_count:desc&per_page=15")
                return@withContext null to extractAuthorsFromWorks(works)
            }

            else -> {
                val cc = if (!countryCode.isNullOrBlank() && countryCode != "ALL") {
                    "&filter=last_known_institutions.country_code:${countryCode.lowercase(Locale.ROOT)}"
                } else ""
                "https://api.openalex.org/authors?search=${enc(clean)}$cc&sort=cited_by_count:desc&per_page=15"
            }
        }

        val json = getJson(url)
        val results = json.optJSONArray("results") ?: return@withContext matchedInst to emptyList()
        val profs = buildList {
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val id = obj.optString("id").substringAfterLast("/")
                val name = obj.optString("display_name", "Unknown Researcher")
                val orcid = obj.optString("orcid", "")
                val instArr = obj.optJSONArray("last_known_institutions")
                val firstInst = instArr?.optJSONObject(0)
                val instName = firstInst?.optString("display_name")
                    ?: matchedInst?.name ?: "Affiliated Institution"
                val instId = firstInst?.optString("id")?.substringAfterLast("/")
                    ?: matchedInst?.id.orEmpty()
                val instCountry = firstInst?.optString("country_code")
                    ?: matchedInst?.countryCode.orEmpty()
                val instDomain = matchedInst?.domain.orEmpty()
                val topics = buildList {
                    val tArr = obj.optJSONArray("topics")
                    if (tArr != null) {
                        for (t in 0 until minOf(4, tArr.length())) {
                            val tName = tArr.optJSONObject(t)?.optString("display_name").orEmpty()
                            if (tName.isNotBlank()) add(tName)
                        }
                    }
                }
                val scholarUrl =
                    "https://scholar.google.com/scholar?q=${enc("$name $instName")}"
                add(
                    ProfessorRecord(
                        id = id,
                        name = name,
                        institutionName = instName,
                        institutionId = instId,
                        institutionDomain = instDomain,
                        countryCode = instCountry,
                        worksCount = obj.optInt("works_count", 0),
                        citedByCount = obj.optInt("cited_by_count", 0),
                        orcidUrl = orcid,
                        openAlexUrl = "https://openalex.org/$id",
                        googleScholarUrl = scholarUrl,
                        facultyPageUrl = matchedInst?.homepageUrl.orEmpty(),
                        topTopics = topics,
                        provenance = Provenance.LIVE_API
                    )
                )
            }
        }
        matchedInst to profs
    }

    private fun extractAuthorsFromWorks(worksJson: JSONObject): List<ProfessorRecord> {
        val seen = linkedMapOf<String, ProfessorRecord>()
        val results = worksJson.optJSONArray("results") ?: return emptyList()
        for (i in 0 until results.length()) {
            val w = results.optJSONObject(i) ?: continue
            val authorships = w.optJSONArray("authorships") ?: continue
            for (j in 0 until minOf(3, authorships.length())) {
                val aShip = authorships.optJSONObject(j) ?: continue
                val author = aShip.optJSONObject("author") ?: continue
                val rawId = author.optString("id")
                val id = rawId.substringAfterLast("/")
                if (id.isBlank() || seen.containsKey(id)) continue
                val name = author.optString("display_name", "Unknown Researcher")
                val inst = aShip.optJSONArray("institutions")?.optJSONObject(0)
                val instName = inst?.optString("display_name", "Research Institution") ?: "Research Institution"
                val instCountry = inst?.optString("country_code", "") ?: ""
                seen[id] = ProfessorRecord(
                    id = id,
                    name = name,
                    institutionName = instName,
                    institutionId = inst?.optString("id")?.substringAfterLast("/").orEmpty(),
                    institutionDomain = "",
                    countryCode = instCountry,
                    worksCount = 0,
                    citedByCount = w.optInt("cited_by_count", 0),
                    orcidUrl = author.optString("orcid", ""),
                    openAlexUrl = "https://openalex.org/$id",
                    googleScholarUrl = "https://scholar.google.com/scholar?q=${enc("$name $instName")}",
                    facultyPageUrl = "",
                    topTopics = listOf(w.optString("title", "").take(60)).filter { it.isNotBlank() },
                    provenance = Provenance.LIVE_API
                )
                if (seen.size >= 14) return seen.values.toList()
            }
        }
        return seen.values.toList()
    }

    suspend fun enrichWithOrcid(prof: ProfessorRecord): ProfessorRecord = withContext(Dispatchers.IO) {
        val orcidId = prof.orcidUrl.substringAfterLast("/").trim()
        if (orcidId.isBlank() || !orcidId.contains("-")) {
            return@withContext prof.copy(orcidChecked = true)
        }
        try {
            val json = getJson("https://pub.orcid.org/v3.0/$orcidId/person")
            val emails = mutableListOf<VerifiedEmail>()
            val emailArr = json.optJSONObject("emails")?.optJSONArray("email")
            if (emailArr != null) {
                for (i in 0 until emailArr.length()) {
                    val em = emailArr.optJSONObject(i)?.optString("email").orEmpty().trim()
                    if (em.contains("@")) {
                        val domain = em.substringAfter("@").lowercase(Locale.ROOT)
                        val uniDomain = prof.institutionDomain.lowercase(Locale.ROOT)
                        val isUni = (uniDomain.isNotBlank() && domain.contains(uniDomain)) ||
                            domain.endsWith(".edu") || domain.contains(".ac.") ||
                            domain.contains("uni-") || domain.endsWith(".ethz.ch") ||
                            domain.endsWith(".ox.ac.uk")
                        emails.add(
                            VerifiedEmail(
                                address = em,
                                kind = if (isUni) "University Email" else "Personal Email",
                                source = "ORCID Public API"
                            )
                        )
                    }
                }
            }
            var bestUrl = prof.facultyPageUrl
            val urlArr = json.optJSONObject("researcher-urls")?.optJSONArray("researcher-url")
            if (urlArr != null) {
                for (i in 0 until urlArr.length()) {
                    val u = urlArr.optJSONObject(i)?.optJSONObject("url")?.optString("value").orEmpty()
                    if (u.startsWith("http")) {
                        bestUrl = u
                        break
                    }
                }
            }
            val merged = (prof.verifiedEmails.filter { it.kind == "User Saved" } + emails).distinctBy { it.address.lowercase(Locale.ROOT) }
            prof.copy(
                verifiedEmails = merged,
                facultyPageUrl = bestUrl,
                orcidChecked = true
            )
        } catch (_: Exception) {
            prof.copy(orcidChecked = true)
        }
    }

    suspend fun fetchRecentPapers(authorId: String): List<PaperSummary> = withContext(Dispatchers.IO) {
        val url = "https://api.openalex.org/works?filter=authorships.author.id:$authorId&sort=publication_year:desc&per_page=5"
        val json = getJson(url)
        val arr = json.optJSONArray("results") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val w = arr.optJSONObject(i) ?: continue
                val venue = w.optJSONObject("primary_location")
                    ?.optJSONObject("source")
                    ?.optString("display_name")
                    ?.takeIf { it.isNotBlank() } ?: "Working Paper / Preprint"
                val doi = w.optString("doi", "")
                val oaId = w.optString("id", "")
                add(
                    PaperSummary(
                        id = oaId.substringAfterLast("/"),
                        title = w.optString("title", "Untitled Work"),
                        year = w.optInt("publication_year", 2026),
                        venue = venue,
                        citedBy = w.optInt("cited_by_count", 0),
                        doiUrl = if (doi.startsWith("http")) doi else oaId
                    )
                )
            }
        }
    }

    suspend fun fetchLiveFxRates(): FxState = withContext(Dispatchers.IO) {
        // Primary: open.er-api.com
        try {
            val json = getJson("https://open.er-api.com/v6/latest/USD")
            val ratesObj = json.optJSONObject("rates")
            if (ratesObj != null) {
                val wanted = listOf("USD", "EUR", "GBP", "CAD", "AUD", "NZD", "CHF", "SEK", "NOK", "DKK")
                val map = wanted.associateWith { code -> ratesObj.optDouble(code, 1.0) }
                return@withContext FxState(
                    ratesFromUsd = map,
                    source = "open.er-api.com",
                    provenance = Provenance.LIVE_API,
                    updatedAt = nowStamp()
                )
            }
        } catch (_: Exception) {
            // Fall through to ECB Frankfurter
        }
        // Fallback: api.frankfurter.app
        try {
            val json = getJson("https://api.frankfurter.app/latest?from=USD&to=EUR,GBP,CAD,AUD,NZD,CHF,SEK,NOK,DKK")
            val ratesObj = json.optJSONObject("rates")
            if (ratesObj != null) {
                val map = mutableMapOf("USD" to 1.0)
                listOf("EUR", "GBP", "CAD", "AUD", "NZD", "CHF", "SEK", "NOK", "DKK").forEach { code ->
                    map[code] = ratesObj.optDouble(code, 1.0)
                }
                return@withContext FxState(
                    ratesFromUsd = map,
                    source = "ECB Frankfurter",
                    provenance = Provenance.LIVE_API,
                    updatedAt = nowStamp()
                )
            }
        } catch (_: Exception) {
            // Offline fallback
        }
        FxState(
            source = "Offline Reference Fallback",
            provenance = Provenance.VERIFIED_REF,
            updatedAt = nowStamp()
        )
    }

    suspend fun pingOpenAlex(): Long = withContext(Dispatchers.IO) {
        val t0 = System.currentTimeMillis()
        getJson("https://api.openalex.org/institutions?search=oxford&per_page=1")
        System.currentTimeMillis() - t0
    }

    suspend fun pingCrossref(): Long = withContext(Dispatchers.IO) {
        val t0 = System.currentTimeMillis()
        getJson("https://api.crossref.org/works?rows=1&query=climate")
        System.currentTimeMillis() - t0
    }
}
