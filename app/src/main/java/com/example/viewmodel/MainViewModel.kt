package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AcademicCv
import com.example.core.AiMatchResult
import com.example.core.AlertRule
import com.example.core.ApiHealth
import com.example.core.AppNotification
import com.example.core.ApplicantProfile
import com.example.core.ChatMessage
import com.example.core.ChildProfile
import com.example.core.CountryIntel
import com.example.core.CvTemplate
import com.example.core.DecisionWeights
import com.example.core.DevMilestone
import com.example.core.EmailDraft
import com.example.core.FinanceInputs
import com.example.core.FundingMode
import com.example.core.FxState
import com.example.core.GlobalSearchHit
import com.example.core.MatchWeights
import com.example.core.ModuleId
import com.example.core.OpenAlexInstitution
import com.example.core.PIPELINE_STAGES
import com.example.core.PipelineItem
import com.example.core.ProfessorRecord
import com.example.core.Provenance
import com.example.core.ScholarshipEntry
import com.example.core.SearchMode
import com.example.core.SelfTestResult
import com.example.core.SpouseProfile
import com.example.core.VaultDocument
import com.example.core.VerifiedEmail
import com.example.data.AiRepository
import com.example.data.AnalyticsEngine
import com.example.data.CloudSyncRepository
import com.example.data.ExternalApis
import com.example.data.LocalWorkspaceStore
import com.example.data.PolicyAndPrDatasets
import com.example.data.ReferenceDatasets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class WorkspaceUiState(
    val activeModule: ModuleId = ModuleId.DASHBOARD,
    val darkTheme: Boolean = true,
    val sampleDataEnabled: Boolean = true,
    val globalSearchQuery: String = "",
    val globalLiveInstitutions: List<OpenAlexInstitution> = emptyList(),
    val isGlobalSearching: Boolean = false,
    val showNotifications: Boolean = false,
    val showCloudAuth: Boolean = false,
    val toastMessage: String? = null,

    // Global slicers
    val fundingMode: FundingMode = FundingMode.ALL,
    val familyFriendlyOnly: Boolean = false,
    val selectedCountryCode: String = "DE",
    val decisionWeights: DecisionWeights = DecisionWeights(),
    val radarSelectedCodes: Set<String> = setOf("DE", "CA", "SE", "NZ"),

    // Profile, Family, Vault & CV
    val applicant: ApplicantProfile = PolicyAndPrDatasets.defaultApplicant,
    val spouse: SpouseProfile = PolicyAndPrDatasets.defaultSpouse,
    val children: List<ChildProfile> = PolicyAndPrDatasets.defaultChildren,
    val vaultDocs: List<VaultDocument> = PolicyAndPrDatasets.defaultVault,
    val academicCv: AcademicCv = AcademicCv(),

    // Custom scholarships & inline supervisor lookup
    val customScholarships: List<ScholarshipEntry> = emptyList(),
    val inlineSupervisors: Map<String, List<ProfessorRecord>> = emptyMap(),
    val inlineLoadingScholarshipId: String? = null,

    // Professors & AI Matcher
    val profSearchQuery: String = "",
    val profSearchMode: SearchMode = SearchMode.AUTO,
    val profCountryFilter: String = "ALL",
    val matchedInstitution: OpenAlexInstitution? = null,
    val profResults: List<ProfessorRecord> = emptyList(),
    val shortlistedProfessors: List<ProfessorRecord> = emptyList(),
    val isSearchingProfs: Boolean = false,
    val profError: String? = null,
    val matchWeights: MatchWeights = MatchWeights(),
    val matchResults: List<AiMatchResult> = emptyList(),
    val isMatching: Boolean = false,

    // Email Studio
    val emailDrafts: List<EmailDraft> = emptyList(),
    val isDraftingEmail: Boolean = false,

    // Immigration & PR
    val alertRules: List<AlertRule> = PolicyAndPrDatasets.defaultAlertRules,
    val aiImmigrationBrief: String = "",
    val isGeneratingBrief: Boolean = false,
    val aiPrUpdate: String = "",
    val isGeneratingPrUpdate: Boolean = false,

    // Finance
    val financeInputs: FinanceInputs = FinanceInputs(),
    val fxState: FxState = FxState(),
    val isRefreshingFx: Boolean = false,

    // Pipeline & Academic Dev
    val pipeline: List<PipelineItem> = PolicyAndPrDatasets.defaultPipeline,
    val milestones: List<DevMilestone> = PolicyAndPrDatasets.defaultMilestones,
    val aiRoadmap90: String = "",
    val isGeneratingRoadmap: Boolean = false,

    // AI Advisor & Briefings
    val chatMessages: List<ChatMessage> = emptyList(),
    val isAdvisorBusy: Boolean = false,
    val dailyReport: String = "",
    val weeklyReport: String = "",
    val isGeneratingReport: Boolean = false,

    // Notifications, Health & Self-Test
    val notifications: List<AppNotification> = PolicyAndPrDatasets.defaultNotifications,
    val apiHealth: List<ApiHealth> = listOf(
        ApiHealth("OpenAlex API", "Idle"),
        ApiHealth("ORCID Public v3", "Idle"),
        ApiHealth("Crossref API", "Idle"),
        ApiHealth("FX Rates API", "Idle"),
        ApiHealth("Gemini AI Logic", "Ready", detail = "gemini-4-hydrogen + flash-lite"),
        ApiHealth("Cloud Sync (Firestore)", "Optional")
    ),
    val selfTestResults: List<SelfTestResult> = emptyList(),
    val isRunningSelfTests: Boolean = false,
    val cloudSyncStatus: String = "Local workspace only",
    val isSyncingCloud: Boolean = false
)

class MainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val apis = ExternalApis()
    private val ai = AiRepository()
    private val localStore = LocalWorkspaceStore(application)
    private val cloudSync = CloudSyncRepository(application)

    private val _state = MutableStateFlow(WorkspaceUiState())
    val state: StateFlow<WorkspaceUiState> = _state.asStateFlow()

    private var globalSearchJob: Job? = null

    init {
        val dark = localStore.isDarkTheme()
        val sample = localStore.isSampleDataOn()
        _state.update { it.copy(darkTheme = dark, sampleDataEnabled = sample) }
        val saved = localStore.readWorkspaceJson()
        if (!saved.isNullOrBlank()) {
            restoreFromJson(saved)
        } else if (!sample) {
            clearSampleDataOnly()
        } else {
            syncCvFromProfile()
        }
        refreshFxRates(silent = true)
    }

    private fun nowDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    private fun nowTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    fun showToast(msg: String) {
        _state.update { it.copy(toastMessage = msg) }
        viewModelScope.launch {
            delay(3000)
            if (_state.value.toastMessage == msg) {
                _state.update { it.copy(toastMessage = null) }
            }
        }
    }

    fun dismissToast() = _state.update { it.copy(toastMessage = null) }
    fun selectModule(module: ModuleId) = _state.update { it.copy(activeModule = module) }
    fun toggleNotifications(show: Boolean) {
        _state.update { st ->
            st.copy(
                showNotifications = show,
                notifications = if (show) st.notifications.map { it.copy(isRead = true) } else st.notifications
            )
        }
    }
    fun toggleCloudAuth(show: Boolean) = _state.update { it.copy(showCloudAuth = show) }

    fun toggleTheme() {
        val next = !_state.value.darkTheme
        localStore.setDarkTheme(next)
        _state.update { it.copy(darkTheme = next) }
    }

    fun toggleSampleData(enabled: Boolean) {
        localStore.setSampleDataOn(enabled)
        _state.update { st ->
            if (enabled) {
                st.copy(
                    sampleDataEnabled = true,
                    applicant = st.applicant.ifBlankProfile(PolicyAndPrDatasets.defaultApplicant),
                    spouse = if (st.spouse.fullName.isBlank()) PolicyAndPrDatasets.defaultSpouse else st.spouse,
                    children = st.children.ifEmpty { PolicyAndPrDatasets.defaultChildren },
                    vaultDocs = st.vaultDocs.ifEmpty { PolicyAndPrDatasets.defaultVault },
                    pipeline = st.pipeline.ifEmpty { PolicyAndPrDatasets.defaultPipeline },
                    milestones = st.milestones.ifEmpty { PolicyAndPrDatasets.defaultMilestones }
                )
            } else {
                st.copy(
                    sampleDataEnabled = false,
                    applicant = if (st.applicant.fullName.contains("Sample")) ApplicantProfile() else st.applicant,
                    spouse = if (st.spouse.fullName.contains("Sample")) SpouseProfile() else st.spouse,
                    children = st.children.filterNot { it.name.contains("Sample") },
                    vaultDocs = st.vaultDocs.filterNot { it.title.startsWith("Sample ") }
                )
            }
        }
        persistLocal()
        showToast(if (enabled) "Sample data enabled" else "Sample data hidden")
    }

    private fun ApplicantProfile.ifBlankProfile(fallback: ApplicantProfile): ApplicantProfile =
        if (fullName.isBlank()) fallback else this

    // Global slicers & weights
    fun setFundingMode(mode: FundingMode) = _state.update { it.copy(fundingMode = mode) }
    fun setFamilyFriendlyOnly(only: Boolean) = _state.update { it.copy(familyFriendlyOnly = only) }
    fun setSelectedCountry(code: String) = _state.update { it.copy(selectedCountryCode = code) }
    fun updateDecisionWeights(w: DecisionWeights) = _state.update { it.copy(decisionWeights = w) }
    fun toggleRadarCountry(code: String) {
        _state.update { st ->
            val current = st.radarSelectedCodes.toMutableSet()
            if (current.contains(code)) {
                if (current.size > 1) current.remove(code)
            } else if (current.size < 4) {
                current.add(code)
            } else {
                current.remove(current.first())
                current.add(code)
            }
            st.copy(radarSelectedCodes = current)
        }
    }

    // Universal live search
    fun updateGlobalSearch(query: String) {
        _state.update { it.copy(globalSearchQuery = query) }
        globalSearchJob?.cancel()
        if (query.trim().length < 2) {
            _state.update { it.copy(globalLiveInstitutions = emptyList(), isGlobalSearching = false) }
            return
        }
        globalSearchJob = viewModelScope.launch {
            delay(320)
            _state.update { it.copy(isGlobalSearching = true) }
            try {
                val insts = apis.searchInstitutions(query)
                _state.update { it.copy(globalLiveInstitutions = insts, isGlobalSearching = false) }
                updateHealth("OpenAlex API", "OK", null, "${insts.size} insts matched")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(globalLiveInstitutions = emptyList(), isGlobalSearching = false) }
                updateHealth("OpenAlex API", "Degraded", null, e.localizedMessage.orEmpty())
            }
        }
    }

    fun clearGlobalSearch() {
        globalSearchJob?.cancel()
        _state.update { it.copy(globalSearchQuery = "", globalLiveInstitutions = emptyList(), isGlobalSearching = false) }
    }

    fun onGlobalSearchHit(hit: GlobalSearchHit) {
        val inst = hit.institution
        if (inst != null) {
            _state.update {
                it.copy(
                    activeModule = ModuleId.PROFESSORS,
                    profSearchQuery = inst.name,
                    profSearchMode = SearchMode.INSTITUTION,
                    profCountryFilter = "ALL",
                    globalSearchQuery = ""
                )
            }
            searchProfessorsLive(explicitInstitutionId = inst.id)
        } else {
            _state.update {
                it.copy(
                    activeModule = hit.targetModule,
                    selectedCountryCode = hit.countryCode ?: it.selectedCountryCode,
                    profSearchQuery = if (hit.targetModule == ModuleId.PROFESSORS && hit.queryPayload.isNotBlank()) hit.queryPayload else it.profSearchQuery
                )
            }
            if (hit.targetModule == ModuleId.PROFESSORS && hit.queryPayload.isNotBlank()) {
                searchProfessorsLive()
            }
        }
    }

    fun submitGlobalSearchEnter() {
        val q = _state.value.globalSearchQuery.trim()
        if (q.isEmpty()) return
        _state.update {
            it.copy(
                activeModule = ModuleId.PROFESSORS,
                profSearchQuery = q,
                profSearchMode = SearchMode.AUTO,
                globalSearchQuery = ""
            )
        }
        searchProfessorsLive()
    }

    fun computeGlobalHits(query: String): List<GlobalSearchHit> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.length < 2) return emptyList()
        val st = _state.value
        return buildList {
            st.globalLiveInstitutions.take(4).forEach { inst ->
                add(
                    GlobalSearchHit(
                        "Live Universities (OpenAlex)", inst.name,
                        "${inst.countryCode} • ${inst.worksCount} works • ${inst.citedByCount} cites",
                        ModuleId.PROFESSORS, inst.name, inst.countryCode, inst
                    )
                )
            }
            ReferenceDatasets.countries.filter {
                it.name.lowercase(Locale.ROOT).contains(q) || it.code.lowercase(Locale.ROOT).contains(q)
            }.take(4).forEach { c ->
                add(GlobalSearchHit("17 Countries", "${c.name} (${c.code})", c.fundingType, ModuleId.COUNTRIES, c.name, c.code))
            }
            ReferenceDatasets.rankings.filter {
                it.name.lowercase(Locale.ROOT).contains(q) || it.city.lowercase(Locale.ROOT).contains(q)
            }.take(4).forEach { u ->
                add(GlobalSearchHit("Rankings", u.name, "#${u.overallRank} Overall • ${u.countryCode}", ModuleId.COUNTRIES, u.name, u.countryCode))
            }
            (ReferenceDatasets.scholarships + st.customScholarships).filter {
                it.name.lowercase(Locale.ROOT).contains(q) || it.university.lowercase(Locale.ROOT).contains(q)
            }.take(4).forEach { s ->
                add(GlobalSearchHit("Scholarships", s.name, "${s.university} (${s.countryCode})", ModuleId.OPPORTUNITIES, s.name, s.countryCode))
            }
            PolicyAndPrDatasets.policies.filter {
                it.title.lowercase(Locale.ROOT).contains(q) || it.newRule.lowercase(Locale.ROOT).contains(q)
            }.take(3).forEach { p ->
                add(GlobalSearchHit("Immigration Policies", p.title, "${p.countryCode} • ${p.status}", ModuleId.IMMIGRATION, p.title, p.countryCode))
            }
            st.shortlistedProfessors.filter {
                it.name.lowercase(Locale.ROOT).contains(q) || it.institutionName.lowercase(Locale.ROOT).contains(q)
            }.take(3).forEach { pr ->
                add(GlobalSearchHit("Shortlisted Professors", pr.name, pr.institutionName, ModuleId.PROFESSORS, pr.name, pr.countryCode))
            }
            st.pipeline.filter {
                it.title.lowercase(Locale.ROOT).contains(q) || it.university.lowercase(Locale.ROOT).contains(q)
            }.take(3).forEach { pl ->
                add(GlobalSearchHit("Pipeline Items", pl.title, "${pl.university} • Stage ${pl.stageIndex + 1}", ModuleId.PIPELINE, pl.title, pl.countryCode))
            }
        }
    }

    // Profile, Family, Vault
    fun updateApplicant(p: ApplicantProfile) { _state.update { it.copy(applicant = p) }; persistLocal() }
    fun updateSpouse(s: SpouseProfile) { _state.update { it.copy(spouse = s) }; persistLocal() }
    fun addChild(name: String, dob: String, stage: String) {
        _state.update { it.copy(children = it.children + ChildProfile(UUID.randomUUID().toString(), name, dob, stage)) }
        persistLocal()
    }
    fun removeChild(id: String) { _state.update { it.copy(children = it.children.filterNot { c -> c.id == id }) }; persistLocal() }
    fun addVaultDoc(title: String, category: String, content: String) {
        _state.update {
            it.copy(vaultDocs = listOf(VaultDocument(UUID.randomUUID().toString(), title, category, content, nowDate())) + it.vaultDocs)
        }
        persistLocal()
        showToast("Saved \"$title\" to Document Vault")
    }
    fun deleteVaultDoc(id: String) { _state.update { it.copy(vaultDocs = it.vaultDocs.filterNot { d -> d.id == id }) }; persistLocal() }

    // Academic CV
    fun updateCv(cv: AcademicCv) { _state.update { it.copy(academicCv = cv) }; persistLocal() }
    fun setCvTemplate(t: CvTemplate) { _state.update { it.copy(academicCv = it.academicCv.copy(template = t)) }; persistLocal() }
    fun syncCvFromProfile() {
        val a = _state.value.applicant
        val links = listOf(a.orcidUrl, a.scholarUrl, a.websiteUrl).filter { it.isNotBlank() }.joinToString(" | ")
        _state.update { st ->
            st.copy(
                academicCv = st.academicCv.copy(
                    headerName = a.fullName.ifBlank { st.academicCv.headerName },
                    headerContact = listOf(a.email, a.phone, a.citizenship).filter { it.isNotBlank() }.joinToString(" • "),
                    headerLinks = links,
                    researchProfile = if (a.researchInterests.isNotBlank()) "Research interests: ${a.researchInterests}." else st.academicCv.researchProfile,
                    education = if (a.degree.isNotBlank()) "${a.degree} — ${a.institution} (GPA: ${a.gpa})\nEnglish: ${a.englishTest}" else st.academicCv.education,
                    skillsAndReferees = if (a.technicalSkills.isNotBlank()) "Technical & Empirical Skills: ${a.technicalSkills}\nReferees: Available upon request." else st.academicCv.skillsAndReferees
                )
            )
        }
        persistLocal()
        showToast("CV synced from Applicant Profile")
    }

    fun tailorCvWithAi(targetCountry: String, targetField: String) {
        val cv = _state.value.academicCv
        viewModelScope.launch {
            _state.update { it.copy(academicCv = it.academicCv.copy(aiTailoredNotes = "Tailoring CV with Gemini...")) }
            val prompt = """
                You are an executive academic CV advisor. Tailor and polish this PhD applicant's CV summary and section recommendations for $targetCountry programs in $targetField.
                Keep strictly truthful to the provided facts — do not invent degrees or papers.
                Name: ${cv.headerName}
                Research Profile: ${cv.researchProfile}
                Education: ${cv.education}
                Publications: ${cv.publications}
                Experience: ${cv.experience}
                Skills: ${cv.skillsAndReferees}
                Provide concise ready-to-paste improvements (country CV conventions, photo/DOB norms, polished research profile paragraph, and top 3 action bullets).
            """.trimIndent()
            val res = ai.generateTextStream(prompt) { partial ->
                _state.update { it.copy(academicCv = it.academicCv.copy(aiTailoredNotes = partial)) }
            }
            res.onFailure { err ->
                _state.update { it.copy(academicCv = it.academicCv.copy(aiTailoredNotes = "AI unavailable: ${err.localizedMessage}")) }
            }
        }
    }

    // Scholarships & Inline Supervisor Lookup
    fun addCustomScholarship(entry: ScholarshipEntry): Boolean {
        val exists = (ReferenceDatasets.scholarships + _state.value.customScholarships).any {
            it.university.equals(entry.university, true) && it.name.equals(entry.name, true)
        }
        if (exists) {
            showToast("Duplicate detected: already in directory")
            return false
        }
        _state.update { it.copy(customScholarships = listOf(entry) + it.customScholarships) }
        persistLocal()
        showToast("Custom vacancy logged")
        return true
    }

    fun loadInlineSupervisors(scholarship: ScholarshipEntry) {
        viewModelScope.launch {
            _state.update { it.copy(inlineLoadingScholarshipId = scholarship.id) }
            try {
                val (_, rawProfs) = apis.searchProfessors(scholarship.university, SearchMode.INSTITUTION, scholarship.countryCode)
                val enriched = rawProfs.take(4).map { prof ->
                    if (prof.orcidUrl.isNotBlank()) apis.enrichWithOrcid(prof) else prof
                }
                _state.update {
                    it.copy(
                        inlineSupervisors = it.inlineSupervisors + (scholarship.id to enriched),
                        inlineLoadingScholarshipId = null
                    )
                }
                showToast("Loaded ${enriched.size} real faculty from ${scholarship.university}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(inlineLoadingScholarshipId = null) }
                showToast("Lookup failed: ${e.localizedMessage}")
            }
        }
    }

    // Professors & AI Matcher
    fun updateProfSearchQuery(q: String) = _state.update { it.copy(profSearchQuery = q) }
    fun updateProfSearchMode(m: SearchMode) = _state.update { it.copy(profSearchMode = m) }
    fun updateProfCountry(cc: String) = _state.update { it.copy(profCountryFilter = cc) }
    fun updateMatchWeights(w: MatchWeights) = _state.update { it.copy(matchWeights = w) }

    fun searchProfessorsLive(explicitInstitutionId: String? = null) {
        val st = _state.value
        val q = st.profSearchQuery.trim()
        if (q.isEmpty() && explicitInstitutionId.isNullOrBlank()) {
            showToast("Enter a university, topic, or professor name")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSearchingProfs = true, profError = null) }
            val t0 = System.currentTimeMillis()
            try {
                val (inst, results) = apis.searchProfessors(
                    query = q,
                    mode = st.profSearchMode,
                    countryCode = st.profCountryFilter.takeIf { it != "ALL" },
                    explicitInstitutionId = explicitInstitutionId
                )
                val elapsed = System.currentTimeMillis() - t0
                updateHealth("OpenAlex API", "OK", elapsed, "Returned ${results.size} faculty")
                _state.update {
                    it.copy(
                        matchedInstitution = inst,
                        profResults = results,
                        isSearchingProfs = false
                    )
                }
                // Automatically enrich first 6 with ORCID public API
                results.take(6).forEachIndexed { idx, prof ->
                    if (prof.orcidUrl.isNotBlank()) {
                        launch {
                            val enr = apis.enrichWithOrcid(prof)
                            updateHealth("ORCID Public v3", "OK", null, "Enriched ${enr.verifiedEmails.size} public email(s)")
                            _state.update { cur ->
                                cur.copy(
                                    profResults = cur.profResults.map { if (it.id == enr.id) enr else it },
                                    shortlistedProfessors = cur.shortlistedProfessors.map { if (it.id == enr.id) enr else it }
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateHealth("OpenAlex API", "Degraded", null, e.localizedMessage.orEmpty())
                _state.update { it.copy(isSearchingProfs = false, profError = e.localizedMessage ?: "OpenAlex search failed") }
            }
        }
    }

    fun saveProfEmailAndLink(profId: String, email: String, facultyUrl: String, note: String) {
        fun patch(p: ProfessorRecord): ProfessorRecord {
            if (p.id != profId) return p
            val newEmails = if (email.isNotBlank() && email.contains("@")) {
                (p.verifiedEmails + VerifiedEmail(email.trim(), "User Saved", "Manual Entry")).distinctBy { it.address.lowercase(Locale.ROOT) }
            } else p.verifiedEmails
            return p.copy(
                verifiedEmails = newEmails,
                facultyPageUrl = facultyUrl.ifBlank { p.facultyPageUrl },
                userEditedNote = note
            )
        }
        _state.update {
            it.copy(
                profResults = it.profResults.map(::patch),
                shortlistedProfessors = it.shortlistedProfessors.map(::patch)
            )
        }
        persistLocal()
        showToast("Professor contact info updated")
    }

    fun toggleShortlist(prof: ProfessorRecord) {
        val exists = _state.value.shortlistedProfessors.any { it.id == prof.id }
        if (exists) {
            _state.update { it.copy(shortlistedProfessors = it.shortlistedProfessors.filterNot { p -> p.id == prof.id }) }
            persistLocal()
            showToast("Removed ${prof.name} from shortlist")
        } else {
            _state.update { it.copy(shortlistedProfessors = listOf(prof) + it.shortlistedProfessors) }
            persistLocal()
            showToast("Shortlisted ${prof.name} — fetching 5 recent papers...")
            viewModelScope.launch {
                try {
                    val papers = apis.fetchRecentPapers(prof.id)
                    val enr = if (!prof.orcidChecked && prof.orcidUrl.isNotBlank()) apis.enrichWithOrcid(prof) else prof
                    val updated = enr.copy(recentPapers = papers)
                    _state.update { st ->
                        st.copy(shortlistedProfessors = st.shortlistedProfessors.map { if (it.id == prof.id) updated else it })
                    }
                    persistLocal()
                } catch (_: Exception) { }
            }
        }
    }

    fun runAiPublicationMatch(prof: ProfessorRecord, doc: VaultDocument) {
        val w = _state.value.matchWeights
        val papersCtx = if (prof.recentPapers.isEmpty()) {
            "No papers fetched yet. Topics listed on OpenAlex: ${prof.topTopics.joinToString()}"
        } else {
            prof.recentPapers.joinToString("\n") { "- (${it.year}) ${it.title} [${it.venue}, ${it.citedBy} cites]" }
        }
        val wSum = "Topic:${(w.topicOverlap*100).toInt()}%, Methods:${(w.methodologyFit*100).toInt()}%, Data:${(w.dataAlignment*100).toInt()}%, Recency:${(w.publicationRecency*100).toInt()}%, Funding:${(w.fundingSignal*100).toInt()}%, Capacity:${(w.supervisionCapacity*100).toInt()}%"
        viewModelScope.launch {
            _state.update { it.copy(isMatching = true) }
            val res = ai.runPublicationMatch(prof.id, prof.name, papersCtx, doc.title, doc.content, wSum)
            res.onSuccess { match ->
                _state.update { st ->
                    st.copy(
                        matchResults = listOf(match) + st.matchResults.filterNot { it.professorId == prof.id && it.docTitle == doc.title },
                        isMatching = false
                    )
                }
                persistLocal()
                showToast("AI match score: ${match.score}/100")
            }.onFailure { err ->
                _state.update { it.copy(isMatching = false) }
                showToast("AI Match failed: ${err.localizedMessage}")
            }
        }
    }

    // AI Email Studio
    fun draftEmailWithAi(prof: ProfessorRecord, emailType: String) {
        val a = _state.value.applicant
        val recipient = prof.verifiedEmails.firstOrNull()?.address.orEmpty()
        val papersCtx = if (prof.recentPapers.isEmpty()) {
            "Topics: ${prof.topTopics.joinToString()}"
        } else {
            prof.recentPapers.take(3).joinToString("\n") { "- (${it.year}) ${it.title}" }
        }
        viewModelScope.launch {
            _state.update { it.copy(isDraftingEmail = true) }
            val prompt = """
                Draft a concise, high-impact academic email of type "$emailType" to Professor ${prof.name} at ${prof.institutionName}.
                Strict grounding: reference ONLY the real OpenAlex works listed below. Do NOT fabricate publications or personal facts.
                Real Papers:
                $papersCtx
                Applicant Profile:
                Name: ${a.fullName.ifBlank { "[Your Name]" }}
                Degree: ${a.degree} (${a.institution}, GPA ${a.gpa})
                English: ${a.englishTest}
                Research Interests: ${a.researchInterests}
                Skills: ${a.technicalSkills}
                Format with "Subject: ..." on line 1, then a blank line, then the email body (max 220 words).
            """.trimIndent()
            val res = ai.generateTextStream(prompt) { }
            res.onSuccess { text ->
                val lines = text.trim().lines()
                val subjLine = lines.firstOrNull { it.startsWith("Subject:", true) }
                val subject = subjLine?.substringAfter(":")?.trim() ?: "PhD Supervision Inquiry — ${a.fullName.ifBlank { "Prospective Candidate" }}"
                val body = if (subjLine != null) lines.dropWhile { !it.startsWith("Subject:", true) }.drop(1).joinToString("\n").trim() else text.trim()
                val draft = EmailDraft(
                    id = UUID.randomUUID().toString(),
                    professorId = prof.id,
                    professorName = prof.name,
                    recipientEmail = recipient,
                    emailType = emailType,
                    subject = subject,
                    body = body,
                    stage = "Awaiting Approval",
                    manuallyApproved = false,
                    updatedAt = nowDate()
                )
                _state.update { st -> st.copy(emailDrafts = listOf(draft) + st.emailDrafts, isDraftingEmail = false) }
                persistLocal()
                showToast("Draft created — manual approval required before sending")
            }.onFailure { err ->
                _state.update { it.copy(isDraftingEmail = false) }
                showToast("Email AI failed: ${err.localizedMessage}")
            }
        }
    }

    fun updateEmailDraft(draft: EmailDraft) {
        _state.update { st -> st.copy(emailDrafts = st.emailDrafts.map { if (it.id == draft.id) draft else it }) }
        persistLocal()
    }

    fun deleteEmailDraft(id: String) {
        _state.update { st -> st.copy(emailDrafts = st.emailDrafts.filterNot { it.id == id }) }
        persistLocal()
    }

    // Immigration & PR AI helpers
    fun addAlertRule(countryCode: String, keyword: String) {
        _state.update { it.copy(alertRules = listOf(AlertRule(UUID.randomUUID().toString(), countryCode, keyword, true)) + it.alertRules) }
        persistLocal()
        showToast("Alert rule added")
    }
    fun toggleAlertRule(id: String) {
        _state.update { st -> st.copy(alertRules = st.alertRules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }) }
        persistLocal()
    }
    fun generateFamilyImpactBrief(country: CountryIntel) {
        val st = _state.value
        val policies = PolicyAndPrDatasets.policies.filter { it.countryCode == country.code }
        viewModelScope.launch {
            _state.update { it.copy(isGeneratingBrief = true, aiImmigrationBrief = "") }
            val prompt = """
                Produce a crisp AI Family Impact Brief for relocating to ${country.name} (${country.code}) for a PhD.
                Distinguish statutory rules clearly from planning forecasts. Never invent visa approval percentages.
                Family: Applicant DOB ${st.applicant.dob}, Spouse DOB ${st.spouse.dob} (${st.spouse.qualification}), Children: ${st.children.size}.
                Known statutory reference: ${country.visaSummary} | Spouse: ${country.spouseWorkRight} | Children: ${country.childSchooling} | PR: ${country.latestPrNote}
                Active policy notes: ${policies.joinToString("; ") { "${it.title} (${it.status}): ${it.newRule}" }}
            """.trimIndent()
            val res = ai.generateTextStream(prompt) { chunk ->
                _state.update { it.copy(aiImmigrationBrief = chunk) }
            }
            _state.update { it.copy(isGeneratingBrief = false) }
            res.onFailure { _state.update { s -> s.copy(aiImmigrationBrief = "Error: ${it.localizedMessage}") } }
        }
    }

    fun generatePrStrategicUpdate(country: CountryIntel) {
        viewModelScope.launch {
            _state.update { it.copy(isGeneratingPrUpdate = true, aiPrUpdate = "") }
            val prompt = """
                Provide a factual strategic briefing on PhD-to-PR & citizenship planning for ${country.name} (${country.code}).
                Include: (1) Latest verified statutory framework summary based on: ${country.latestPrNote}, (2) Citizenship physical presence: ${country.physicalPresenceRule}, (3) Actionable 4-step doctoral positioning checklist, (4) What to verify manually on the official portal: ${country.prPortalUrl}.
                Never fabricate approval probabilities or unverified draw dates. Clearly mark uncertain items as "Verify on official portal".
            """.trimIndent()
            val res = ai.generateTextStream(prompt) { chunk ->
                _state.update { it.copy(aiPrUpdate = chunk) }
            }
            _state.update { it.copy(isGeneratingPrUpdate = false) }
            res.onFailure { _state.update { s -> s.copy(aiPrUpdate = "Error: ${it.localizedMessage}") } }
        }
    }

    // Finance & FX
    fun updateFinanceInputs(inputs: FinanceInputs) { _state.update { it.copy(financeInputs = inputs) }; persistLocal() }
    fun refreshFxRates(silent: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshingFx = true) }
            val t0 = System.currentTimeMillis()
            val fx = apis.fetchLiveFxRates()
            val ms = System.currentTimeMillis() - t0
            updateHealth("FX Rates API", if (fx.provenance == Provenance.LIVE_API) "OK" else "Degraded", ms, fx.source)
            _state.update { it.copy(fxState = fx, isRefreshingFx = false) }
            if (!silent) showToast("FX updated from ${fx.source}")
        }
    }

    // Pipeline & Academic Dev
    fun addToPipeline(title: String, university: String, countryCode: String, deadline: String = "2027-02-01", notes: String = "") {
        val dup = _state.value.pipeline.any { it.title.equals(title, true) && it.university.equals(university, true) }
        if (dup) {
            showToast("Already tracked in Pipeline")
            return
        }
        val item = PipelineItem(UUID.randomUUID().toString(), title, university, countryCode, 0, deadline, notes, nowDate())
        _state.update { it.copy(pipeline = listOf(item) + it.pipeline) }
        persistLocal()
        showToast("Added \"$title\" to Pipeline")
    }
    fun updatePipelineItem(item: PipelineItem) {
        _state.update { st -> st.copy(pipeline = st.pipeline.map { if (it.id == item.id) item.copy(updatedAt = nowDate()) else it }) }
        persistLocal()
    }
    fun deletePipelineItem(id: String) {
        _state.update { st -> st.copy(pipeline = st.pipeline.filterNot { it.id == id }) }
        persistLocal()
    }
    fun updateMilestone(id: String, progress: Int) {
        _state.update { st -> st.copy(milestones = st.milestones.map { if (it.id == id) it.copy(progressPct = progress.coerceIn(0, 100)) else it }) }
        persistLocal()
    }
    fun generate90DayRoadmap() {
        val st = _state.value
        viewModelScope.launch {
            _state.update { it.copy(isGeneratingRoadmap = true, aiRoadmap90 = "") }
            val prompt = """
                Build a concise 90-day PhD upskilling & publishing roadmap (Weeks 1-4, 5-8, 9-12).
                Applicant: ${st.applicant.degree}, Interests: ${st.applicant.researchInterests}, Skills: ${st.applicant.technicalSkills}.
                Current milestones: ${st.milestones.joinToString("; ") { "${it.title} (${it.progressPct}%)" }}.
                Target pipeline countries: ${st.pipeline.map { it.countryCode }.distinct().joinToString()}.
            """.trimIndent()
            val res = ai.generateTextStream(prompt) { chunk -> _state.update { it.copy(aiRoadmap90 = chunk) } }
            _state.update { it.copy(isGeneratingRoadmap = false) }
            res.onFailure { _state.update { s -> s.copy(aiRoadmap90 = "Error: ${it.localizedMessage}") } }
        }
    }

    // AI Advisor & Briefings
    fun sendAdvisorMessage(text: String) {
        if (text.isBlank()) return
        val st = _state.value
        val userMsg = ChatMessage(UUID.randomUUID().toString(), true, text.trim(), nowTime())
        val botId = UUID.randomUUID().toString()
        val placeholder = ChatMessage(botId, false, "", nowTime())
        _state.update { it.copy(chatMessages = it.chatMessages + userMsg + placeholder, isAdvisorBusy = true) }

        val topCountries = AnalyticsEngine.scoreCountries(ReferenceDatasets.countries, st.decisionWeights).take(5)
            .joinToString { "${it.country.name} (${it.score})" }
        val contextBlock = """
            Workspace Context (strictly truthful, never invent professor emails or visa approval odds):
            Applicant: ${st.applicant.fullName.ifBlank { "Unnamed" }}, ${st.applicant.degree}, ${st.applicant.englishTest}
            Family: Spouse ${st.spouse.qualification}, ${st.children.size} child(ren)
            Top Weighted Countries: $topCountries
            Shortlisted Professors: ${st.shortlistedProfessors.joinToString { "${it.name} (${it.institutionName})" }.ifBlank { "None yet" }}
            Pipeline Count: ${st.pipeline.size} items (${st.pipeline.take(4).joinToString { "${it.university}: Stage ${it.stageIndex + 1}" }})
        """.trimIndent()
        viewModelScope.launch {
            val res = ai.generateTextStream("$contextBlock\n\nUser Question: $text") { chunk ->
                _state.update { cur ->
                    cur.copy(chatMessages = cur.chatMessages.map { if (it.id == botId) it.copy(text = chunk) else it })
                }
            }
            res.onFailure { err ->
                _state.update { cur ->
                    cur.copy(chatMessages = cur.chatMessages.map {
                        if (it.id == botId) it.copy(text = "AI Error: ${err.localizedMessage}", isError = true) else it
                    })
                }
            }
            _state.update { it.copy(isAdvisorBusy = false) }
        }
    }

    fun generateDailyReport() = generateReport(isDaily = true)
    fun generateWeeklyReport() = generateReport(isDaily = false)

    private fun generateReport(isDaily: Boolean) {
        val st = _state.value
        val prompt = if (isDaily) {
            "Generate a crisp 10-Point Daily PhD Intelligence Report covering top actions, upcoming 2027 deadlines, professor outreach, family planning, and policy checks. Pipeline: ${st.pipeline.size} items, Shortlist: ${st.shortlistedProfessors.size}, Vault docs: ${st.vaultDocs.size}. Top countries: ${AnalyticsEngine.scoreCountries(ReferenceDatasets.countries, st.decisionWeights).take(3).joinToString { it.country.name }}."
        } else {
            "Generate a Weekly PhD Progress Review with achievements, bottlenecks, priority next week actions, and risk checklist. Milestones: ${st.milestones.joinToString { "${it.title}:${it.progressPct}%" }}. Drafts: ${st.emailDrafts.size}. Pipeline: ${st.pipeline.size} items."
        }
        viewModelScope.launch {
            _state.update { it.copy(isGeneratingReport = true) }
            val res = ai.generateTextStream(prompt) { chunk ->
                _state.update { cur -> if (isDaily) cur.copy(dailyReport = chunk) else cur.copy(weeklyReport = chunk) }
            }
            _state.update { it.copy(isGeneratingReport = false) }
            res.onFailure { showToast("Report error: ${it.localizedMessage}") }
        }
    }

    // Source Health & Self-Test Suite
    private fun updateHealth(service: String, status: String, latencyMs: Long?, detail: String) {
        _state.update { st ->
            st.copy(
                apiHealth = st.apiHealth.map { h ->
                    if (h.service == service) h.copy(status = status, latencyMs = latencyMs ?: h.latencyMs, lastChecked = nowTime(), detail = detail) else h
                }
            )
        }
    }

    fun runSelfTestSuite() {
        viewModelScope.launch {
            _state.update { it.copy(isRunningSelfTests = true, selfTestResults = emptyList()) }
            val results = mutableListOf<SelfTestResult>()

            // 1. OpenAlex
            try {
                val ms = apis.pingOpenAlex()
                updateHealth("OpenAlex API", "OK", ms, "HTTP 200")
                results.add(SelfTestResult("OpenAlex /institutions", true, ms, "Live endpoint reachable"))
            } catch (e: Exception) {
                updateHealth("OpenAlex API", "Offline", null, e.localizedMessage.orEmpty())
                results.add(SelfTestResult("OpenAlex /institutions", false, 0, e.localizedMessage ?: "Failed"))
            }

            // 2. Crossref
            try {
                val ms = apis.pingCrossref()
                updateHealth("Crossref API", "OK", ms, "HTTP 200")
                results.add(SelfTestResult("Crossref /works", true, ms, "Live endpoint reachable"))
            } catch (e: Exception) {
                updateHealth("Crossref API", "Offline", null, e.localizedMessage.orEmpty())
                results.add(SelfTestResult("Crossref /works", false, 0, e.localizedMessage ?: "Failed"))
            }

            // 3. Live FX
            val tFx = System.currentTimeMillis()
            val fx = apis.fetchLiveFxRates()
            val fxMs = System.currentTimeMillis() - tFx
            results.add(SelfTestResult("Live FX Rates", fx.provenance == Provenance.LIVE_API, fxMs, fx.source))

            // 4. Weighted Country Scoring
            val tSc = System.currentTimeMillis()
            val scored = AnalyticsEngine.scoreCountries(ReferenceDatasets.countries, _state.value.decisionWeights)
            results.add(SelfTestResult("Weighted Country Scoring", scored.size == 17 && scored.first().score > 0, System.currentTimeMillis() - tSc, "Top: ${scored.first().country.code} (${scored.first().score})"))

            // 5. Family Age Math
            val tAge = System.currentTimeMillis()
            val rows = AnalyticsEngine.calculateFamilyAgeMatrix(_state.value.applicant, _state.value.spouse, _state.value.children, ReferenceDatasets.countryByCode("DE"))
            results.add(SelfTestResult("Family Milestone Age Math", rows.size == 6 && rows.first().ages.isNotEmpty(), System.currentTimeMillis() - tAge, "${rows.size} milestones verified"))

            _state.update { it.copy(selfTestResults = results, isRunningSelfTests = false) }
            showToast("Self-test completed: ${results.count { it.passed }}/${results.size} passed")
        }
    }

    // Cloud Sync (Firestore optional, gated behind Google Sign-In)
    fun pushToCloud() {
        viewModelScope.launch {
            _state.update { it.copy(isSyncingCloud = true) }
            val json = exportWorkspaceJson()
            val st = _state.value
            val res = cloudSync.pushWorkspace(json, st.pipeline.size, st.shortlistedProfessors.size)
            res.onSuccess {
                updateHealth("Cloud Sync (Firestore)", "OK", null, "Synced at ${nowTime()}")
                _state.update { it.copy(cloudSyncStatus = "Synced at ${nowTime()}", isSyncingCloud = false) }
                showToast("Workspace synced to Firestore")
            }.onFailure { err ->
                updateHealth("Cloud Sync (Firestore)", "Degraded", null, err.localizedMessage.orEmpty())
                _state.update { it.copy(cloudSyncStatus = "Sync error: ${err.localizedMessage}", isSyncingCloud = false) }
                showToast("Cloud sync failed: ${err.localizedMessage}")
            }
        }
    }

    fun pullFromCloud() {
        viewModelScope.launch {
            _state.update { it.copy(isSyncingCloud = true) }
            val res = cloudSync.pullWorkspace()
            res.onSuccess { json ->
                if (json.isNullOrBlank()) {
                    showToast("No cloud backup found yet")
                } else {
                    restoreFromJson(json)
                    localStore.writeWorkspaceJson(json)
                    updateHealth("Cloud Sync (Firestore)", "OK", null, "Restored at ${nowTime()}")
                    showToast("Restored workspace from Firestore")
                }
                _state.update { it.copy(isSyncingCloud = false, cloudSyncStatus = "Checked at ${nowTime()}") }
            }.onFailure { err ->
                _state.update { it.copy(isSyncingCloud = false, cloudSyncStatus = "Pull error: ${err.localizedMessage}") }
                showToast("Pull failed: ${err.localizedMessage}")
            }
        }
    }

    // Local Persistence & JSON Backup
    fun exportWorkspaceJson(): String {
        val st = _state.value
        val root = JSONObject()
        root.put("version", 1)
        root.put("applicant", JSONObject().apply {
            put("fullName", st.applicant.fullName); put("email", st.applicant.email)
            put("phone", st.applicant.phone); put("dob", st.applicant.dob)
            put("citizenship", st.applicant.citizenship); put("degree", st.applicant.degree)
            put("institution", st.applicant.institution); put("gpa", st.applicant.gpa)
            put("englishTest", st.applicant.englishTest); put("researchInterests", st.applicant.researchInterests)
            put("technicalSkills", st.applicant.technicalSkills)
            put("orcidUrl", st.applicant.orcidUrl); put("scholarUrl", st.applicant.scholarUrl)
            put("websiteUrl", st.applicant.websiteUrl)
        })
        root.put("spouse", JSONObject().apply {
            put("fullName", st.spouse.fullName); put("dob", st.spouse.dob)
            put("qualification", st.spouse.qualification); put("englishScore", st.spouse.englishScore)
            put("expectedMonthlyIncomeUsd", st.spouse.expectedMonthlyIncomeUsd)
        })
        root.put("children", JSONArray().apply {
            st.children.forEach { c ->
                put(JSONObject().apply { put("id", c.id); put("name", c.name); put("dob", c.dob); put("stage", c.stage) })
            }
        })
        root.put("pipeline", JSONArray().apply {
            st.pipeline.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("title", p.title); put("university", p.university)
                    put("countryCode", p.countryCode); put("stageIndex", p.stageIndex)
                    put("deadline", p.deadline); put("notes", p.notes); put("updatedAt", p.updatedAt)
                })
            }
        })
        root.put("vault", JSONArray().apply {
            st.vaultDocs.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("title", d.title); put("category", d.category)
                    put("content", d.content); put("updatedAt", d.updatedAt)
                })
            }
        })
        return root.toString()
    }

    fun restoreFromJson(raw: String) {
        try {
            val root = JSONObject(raw)
            val a = root.optJSONObject("applicant")
            val sp = root.optJSONObject("spouse")
            val chArr = root.optJSONArray("children")
            val plArr = root.optJSONArray("pipeline")
            val vArr = root.optJSONArray("vault")
            _state.update { st ->
                st.copy(
                    applicant = if (a != null) ApplicantProfile(
                        fullName = a.optString("fullName"), email = a.optString("email"),
                        phone = a.optString("phone"), dob = a.optString("dob", "1994-05-14"),
                        citizenship = a.optString("citizenship"), degree = a.optString("degree"),
                        institution = a.optString("institution"), gpa = a.optString("gpa"),
                        englishTest = a.optString("englishTest"), researchInterests = a.optString("researchInterests"),
                        technicalSkills = a.optString("technicalSkills"),
                        orcidUrl = a.optString("orcidUrl"), scholarUrl = a.optString("scholarUrl"),
                        websiteUrl = a.optString("websiteUrl")
                    ) else st.applicant,
                    spouse = if (sp != null) SpouseProfile(
                        sp.optString("fullName"), sp.optString("dob"),
                        sp.optString("qualification"), sp.optString("englishScore"),
                        sp.optInt("expectedMonthlyIncomeUsd", 1800)
                    ) else st.spouse,
                    children = if (chArr != null) (0 until chArr.length()).mapNotNull { i ->
                        chArr.optJSONObject(i)?.let {
                            ChildProfile(it.optString("id"), it.optString("name"), it.optString("dob"), it.optString("stage"))
                        }
                    } else st.children,
                    pipeline = if (plArr != null) (0 until plArr.length()).mapNotNull { i ->
                        plArr.optJSONObject(i)?.let {
                            PipelineItem(
                                it.optString("id"), it.optString("title"), it.optString("university"),
                                it.optString("countryCode"), it.optInt("stageIndex", 0).coerceIn(0, PIPELINE_STAGES.lastIndex),
                                it.optString("deadline"), it.optString("notes"), it.optString("updatedAt")
                            )
                        }
                    } else st.pipeline,
                    vaultDocs = if (vArr != null) (0 until vArr.length()).mapNotNull { i ->
                        vArr.optJSONObject(i)?.let {
                            VaultDocument(it.optString("id"), it.optString("title"), it.optString("category"), it.optString("content"), it.optString("updatedAt"))
                        }
                    } else st.vaultDocs
                )
            }
        } catch (_: Exception) { }
    }

    private fun persistLocal() {
        localStore.writeWorkspaceJson(exportWorkspaceJson())
    }

    private fun clearSampleDataOnly() {
        _state.update {
            it.copy(
                applicant = ApplicantProfile(),
                spouse = SpouseProfile(),
                children = emptyList(),
                vaultDocs = emptyList(),
                pipeline = emptyList()
            )
        }
    }

    fun clearAllWorkspaceData() {
        localStore.clearWorkspace()
        _state.update {
            WorkspaceUiState(
                darkTheme = it.darkTheme,
                sampleDataEnabled = false,
                fxState = it.fxState,
                applicant = ApplicantProfile(),
                spouse = SpouseProfile(),
                children = emptyList(),
                vaultDocs = emptyList(),
                pipeline = emptyList(),
                shortlistedProfessors = emptyList(),
                emailDrafts = emptyList(),
                matchResults = emptyList(),
                customScholarships = emptyList(),
                notifications = emptyList()
            )
        }
        showToast("Workspace cleared locally")
    }
}
