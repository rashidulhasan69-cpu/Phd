package com.example.core

import androidx.compose.runtime.Immutable

enum class ModuleId(
    val title: String,
    val shortTitle: String,
    val group: String,
    val badge: String? = null
) {
    DASHBOARD("Executive Dashboard", "Dashboard", "Overview & Strategy", "BI"),
    COUNTRIES("Countries & Rankings", "Countries", "Overview & Strategy", "17"),
    IMMIGRATION("Immigration Intelligence", "Immigration", "Overview & Strategy"),
    PR_FORECAST("PR & Citizenship Forecast", "PR Forecast", "Overview & Strategy"),
    PROFILE("Profile & Family Matrix", "Family", "Applicant & Academic"),
    CV_MAKER("Academic CV Maker", "CV Maker", "Applicant & Academic", "CV"),
    OPPORTUNITIES("PhD Finder & Scholarships", "Scholarships", "Applicant & Academic", "22+"),
    PROFESSORS("Professors & AI Matcher", "Professors", "Applicant & Academic", "LIVE"),
    EMAIL_STUDIO("AI Email Studio", "Email Studio", "Applicant & Academic"),
    FINANCE("Family Financial Planner", "Finance", "Execution & Ops"),
    PIPELINE("Pipeline & Academic Dev", "Pipeline", "Execution & Ops", "15"),
    ADVISOR("AI Advisor & Briefings", "AI Advisor", "Execution & Ops", "AI"),
    EXPORTS("Exports, Sources & Tests", "Sources", "Execution & Ops")
}

enum class Provenance(val label: String) {
    LIVE_API("LIVE API"),
    VERIFIED_REF("VERIFIED REFERENCE"),
    SAMPLE_DATA("SAMPLE / DEMO DATA"),
    AI_GENERATED("AI-GENERATED")
}

enum class FundingMode { ALL, SALARIED_ONLY }
enum class SearchMode(val label: String) {
    AUTO("Auto"),
    INSTITUTION("University"),
    TOPIC("Topic / Method"),
    AUTHOR("Professor Name")
}

enum class CvTemplate(val label: String, val subtitle: String) {
    HARVARD("Classic Harvard/Oxford", "Serif traditional academic hierarchy"),
    EUROPEAN("Modern European (ETH/TUM)", "Clean structured sidebar feel"),
    LATEX("Compact LaTeX Research", "Dense monospace-accented research layout")
}

@Immutable
data class CountryIntel(
    val code: String,
    val name: String,
    val region: String,
    val currency: String,
    val fundingType: String,
    val isSalaried: Boolean,
    val familyFriendly: Boolean,
    val monthlyNetPhdUsd: Int,
    val monthlyFamilyCostUsd: Int,
    val prYearsRealistic: Double,
    val prYearsOptimistic: Double,
    val prYearsConservative: Double,
    val citizenshipYears: Double,
    val phdCreditTowardPr: String,
    val spouseWorkRight: String,
    val childSchooling: String,
    val fundingScore: Int,
    val familyScore: Int,
    val prSpeedScore: Int,
    val affordabilityScore: Int,
    val uniQualityScore: Int,
    val careerScore: Int,
    val mapX: Float,
    val mapY: Float,
    val prPortalUrl: String,
    val latestPrNote: String,
    val dualCitizenship: String,
    val languageRequirement: String,
    val physicalPresenceRule: String,
    val visaSummary: String,
    val pointsSystem: String? = null
)

@Immutable
data class UniRanking(
    val id: String,
    val name: String,
    val countryCode: String,
    val overallRank: Int,
    val economicsRank: Int,
    val financeRank: Int,
    val businessRank: Int,
    val sustainabilityRank: Int,
    val dataScienceRank: Int,
    val city: String,
    val officialDomain: String
)

@Immutable
data class ScholarshipEntry(
    val id: String,
    val university: String,
    val countryCode: String,
    val name: String,
    val fundingSummary: String,
    val isSalaried: Boolean,
    val deadline2027: String,
    val gradOfficeEmail: String,
    val portalUrl: String,
    val notes: String,
    val isCustom: Boolean = false
)

@Immutable
data class ImmigrationPolicy(
    val id: String,
    val countryCode: String,
    val title: String,
    val status: String, // "Effective Rule" or "Proposed Legislation"
    val effectiveDate: String,
    val previousRule: String,
    val newRule: String,
    val phdImpact: String,
    val spouseImpact: String,
    val childImpact: String,
    val prImpact: String,
    val sourceUrl: String,
    val provenance: Provenance = Provenance.VERIFIED_REF
)

@Immutable
data class ApplicantProfile(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val dob: String = "1994-05-14",
    val citizenship: String = "",
    val degree: String = "MSc Economics & Finance",
    val institution: String = "",
    val gpa: String = "3.85 / 4.00",
    val englishTest: String = "IELTS 8.0 (L8.5 R8.5 W7.5 S7.5)",
    val researchInterests: String = "Empirical corporate finance, ESG disclosure, climate risk pricing, causal inference",
    val technicalSkills: String = "Stata, R, Python, Panel Econometrics, Diff-in-Diff, NLP, LaTeX",
    val orcidUrl: String = "",
    val scholarUrl: String = "",
    val websiteUrl: String = ""
)

@Immutable
data class SpouseProfile(
    val fullName: String = "",
    val dob: String = "1995-08-22",
    val qualification: String = "BSc Computer Science / Analytics",
    val englishScore: String = "IELTS 7.0",
    val expectedMonthlyIncomeUsd: Int = 1800
)

@Immutable
data class ChildProfile(
    val id: String,
    val name: String,
    val dob: String,
    val stage: String
)

@Immutable
data class VaultDocument(
    val id: String,
    val title: String,
    val category: String,
    val content: String,
    val updatedAt: String
)

@Immutable
data class AcademicCv(
    val headerName: String = "",
    val headerTitle: String = "Doctoral Candidate Applicant",
    val headerContact: String = "",
    val headerLinks: String = "",
    val researchProfile: String = "",
    val education: String = "",
    val publications: String = "",
    val experience: String = "",
    val awards: String = "",
    val skillsAndReferees: String = "",
    val template: CvTemplate = CvTemplate.HARVARD,
    val aiTailoredNotes: String = ""
)

@Immutable
data class OpenAlexInstitution(
    val id: String,
    val name: String,
    val countryCode: String,
    val worksCount: Int,
    val citedByCount: Int,
    val homepageUrl: String,
    val domain: String
)

@Immutable
data class PaperSummary(
    val id: String,
    val title: String,
    val year: Int,
    val venue: String,
    val citedBy: Int,
    val doiUrl: String
)

@Immutable
data class VerifiedEmail(
    val address: String,
    val kind: String, // "University Email", "Personal Email", "User Saved"
    val source: String
)

@Immutable
data class ProfessorRecord(
    val id: String,
    val name: String,
    val institutionName: String,
    val institutionId: String,
    val institutionDomain: String,
    val countryCode: String,
    val worksCount: Int,
    val citedByCount: Int,
    val orcidUrl: String,
    val openAlexUrl: String,
    val googleScholarUrl: String,
    val facultyPageUrl: String,
    val verifiedEmails: List<VerifiedEmail> = emptyList(),
    val userEditedNote: String = "",
    val topTopics: List<String> = emptyList(),
    val recentPapers: List<PaperSummary> = emptyList(),
    val orcidChecked: Boolean = false,
    val provenance: Provenance = Provenance.LIVE_API
)

@Immutable
data class MatchWeights(
    val topicOverlap: Float = 0.25f,
    val methodologyFit: Float = 0.20f,
    val dataAlignment: Float = 0.15f,
    val publicationRecency: Float = 0.15f,
    val fundingSignal: Float = 0.15f,
    val supervisionCapacity: Float = 0.10f
)

@Immutable
data class AiMatchResult(
    val professorId: String,
    val professorName: String,
    val docTitle: String,
    val score: Int,
    val sharedTopics: List<String>,
    val sharedMethods: List<String>,
    val researchGaps: List<String>,
    val suggestedPhdTitle: String,
    val rationale: String,
    val createdAt: String
)

@Immutable
data class EmailDraft(
    val id: String,
    val professorId: String,
    val professorName: String,
    val recipientEmail: String,
    val emailType: String,
    val subject: String,
    val body: String,
    val stage: String,
    val manuallyApproved: Boolean = false,
    val updatedAt: String
)

@Immutable
data class PipelineItem(
    val id: String,
    val title: String,
    val university: String,
    val countryCode: String,
    val stageIndex: Int, // 0..14 (1..15)
    val deadline: String,
    val notes: String,
    val updatedAt: String
)

@Immutable
data class DevMilestone(
    val id: String,
    val title: String,
    val category: String,
    val progressPct: Int
)

@Immutable
data class AlertRule(
    val id: String,
    val countryCode: String,
    val keyword: String,
    val enabled: Boolean = true
)

@Immutable
data class AppNotification(
    val id: String,
    val title: String,
    val detail: String,
    val timestamp: String,
    val isRead: Boolean = false,
    val provenance: Provenance = Provenance.VERIFIED_REF
)

@Immutable
data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestamp: String,
    val isError: Boolean = false
)

@Immutable
data class DecisionWeights(
    val funding: Float = 0.25f,
    val familyRights: Float = 0.20f,
    val prSpeed: Float = 0.20f,
    val affordability: Float = 0.15f,
    val uniQuality: Float = 0.10f,
    val career: Float = 0.10f
)

@Immutable
data class FinanceInputs(
    val countryCode: String = "DE",
    val displayCurrency: String = "USD",
    val visaFeesUsd: Double = 1400.0,
    val flightsUsd: Double = 3200.0,
    val rentalDepositUsd: Double = 3600.0,
    val monthlyRentUsd: Double = 1450.0,
    val monthlyLivingUsd: Double = 1150.0,
    val monthlyChildcareHealthUsd: Double = 380.0,
    val monthlyPhdGrossUsd: Double = 3650.0,
    val monthlySpouseIncomeUsd: Double = 1600.0,
    val taxRatePct: Double = 24.0
)

@Immutable
data class FxState(
    val ratesFromUsd: Map<String, Double> = mapOf(
        "USD" to 1.0, "EUR" to 0.92, "GBP" to 0.79, "CAD" to 1.38,
        "AUD" to 1.52, "NZD" to 1.66, "CHF" to 0.88, "SEK" to 10.6,
        "NOK" to 10.8, "DKK" to 6.86
    ),
    val source: String = "Offline Reference Fallback",
    val provenance: Provenance = Provenance.VERIFIED_REF,
    val updatedAt: String = "Reference"
)

@Immutable
data class ApiHealth(
    val service: String,
    val status: String, // "OK", "Degraded", "Offline", "Idle"
    val latencyMs: Long? = null,
    val lastChecked: String = "Not checked",
    val detail: String = ""
)

@Immutable
data class SelfTestResult(
    val name: String,
    val passed: Boolean,
    val latencyMs: Long,
    val detail: String
)

@Immutable
data class GlobalSearchHit(
    val category: String,
    val title: String,
    val subtitle: String,
    val targetModule: ModuleId,
    val queryPayload: String = "",
    val countryCode: String? = null,
    val institution: OpenAlexInstitution? = null
)

val PIPELINE_STAGES = listOf(
    "1. Country shortlisted",
    "2. Program & funding mapped",
    "3. Supervisor identified",
    "4. Papers reviewed",
    "5. Cold email drafted",
    "6. Outreach sent",
    "7. Positive reply received",
    "8. Research proposal refined",
    "9. Formal application submitted",
    "10. Interview scheduled",
    "11. Offer / scholarship received",
    "12. Visa & family docs filed",
    "13. Visa approved",
    "14. Housing & flights booked",
    "15. Relocation completed"
)

val EMAIL_DRAFT_TYPES = listOf(
    "Initial PhD Inquiry (Cold Email)",
    "Funded Vacancy Application Cover",
    "Follow-up After 14 Days",
    "Proposal Feedback Request",
    "Post-Interview Thank You",
    "Scholarship Reference Request",
    "Co-Supervision Introduction",
    "Visiting Researcher Inquiry"
)

val CORRESPONDENCE_STAGES = listOf(
    "Drafted",
    "Awaiting Approval",
    "Approved",
    "Sent",
    "Follow-Up Due",
    "Replied - Info Needed",
    "Replied - Interested",
    "Meeting Booked",
    "Declined / Full",
    "Archived"
)
