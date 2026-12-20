package com.example.data

import com.example.core.AlertRule
import com.example.core.AppNotification
import com.example.core.ApplicantProfile
import com.example.core.ChildProfile
import com.example.core.DevMilestone
import com.example.core.ImmigrationPolicy
import com.example.core.PipelineItem
import com.example.core.Provenance
import com.example.core.SpouseProfile
import com.example.core.VaultDocument

object PolicyAndPrDatasets {

    val policies: List<ImmigrationPolicy> = listOf(
        ImmigrationPolicy(
            "p_de_1", "DE", "Skilled Immigration Act (EU Blue Card)", "Effective Rule", "2024-03-01",
            "Higher Blue Card threshold & 33m PR (21m B1)",
            "Lowered threshold; 27m PR with A1 German or 21m with B1 German.",
            "Salaried TV-L E13 PhD positions may qualify for Blue Card or §18d researcher permit.",
            "Immediate unrestricted spouse work right without German exam.",
            "Full public school access + Kindergeld monthly child benefit.",
            "Fastest major EU salaried route to permanent settlement.",
            "https://www.make-it-in-germany.com/en/"
        ),
        ImmigrationPolicy(
            "p_de_2", "DE", "Modernized Citizenship Law (StAG)", "Effective Rule", "2024-06-27",
            "8 years residence; dual citizenship restricted",
            "5 years residence (3 yrs special integration); dual citizenship broadly allowed.",
            "PhD employment years count toward 5-year naturalization.",
            "Spouse qualifies independently or jointly with B1 German.",
            "Children born in DE gain citizenship sooner when one parent has 5 yrs stay.",
            "Significantly accelerates family passport timeline.",
            "https://www.bmi.bund.de/"
        ),
        ImmigrationPolicy(
            "p_ca_1", "CA", "Study Permit Cap Exemption for PhDs", "Effective Rule", "2024-01-22",
            "Provincial attestation letters applied broadly",
            "Master's and PhD applicants are exempt from the federal study permit cap.",
            "Streamlined doctoral intake with predictable IRCC processing.",
            "PhD spouses retain Open Work Permit (SOWP) eligibility.",
            "Minor children attend free public school while parent studies.",
            "Preserves 3-yr PGWP and Express Entry PhD point boost.",
            "https://www.canada.ca/en/immigration-refugees-citizenship.html"
        ),
        ImmigrationPolicy(
            "p_ca_2", "CA", "Express Entry Category-Based Draws", "Effective Rule", "2025-01-01",
            "General all-program CRS draws dominated cutoffs",
            "Targeted French, STEM, Healthcare & CEC draws operate alongside general rounds.",
            "PhD + CLB 9 English (+ French bonus) materially lifts CRS competitiveness.",
            "Spouse education, language & Canadian experience add up to +40 CRS points.",
            "Dependent children included on single PR application.",
            "Strongest predictability when paired with French or provincial PhD stream.",
            "https://www.canada.ca/en/immigration-refugees-citizenship/services/immigrate-canada/express-entry.html"
        ),
        ImmigrationPolicy(
            "p_gb_1", "GB", "Dependant Rules for Postgraduate Research", "Effective Rule", "2024-01-01",
            "All taught & research masters could bring dependants",
            "Taught masters restricted, while PhD / RQF 8 research students RETAIN dependant rights.",
            "PhD candidates remain fully eligible to relocate with spouse & children.",
            "Partner receives full work permission (excluding sportsperson).",
            "Free state education; Immigration Health Surcharge applies per member.",
            "Post-PhD Global Talent offers 3-yr ILR instead of 5-yr Skilled Worker.",
            "https://www.gov.uk/student-visa/family-members"
        ),
        ImmigrationPolicy(
            "p_au_1", "AU", "Postgraduate Research 485 & Visa Integrity", "Effective Rule", "2024-07-01",
            "Age cap proposed across all 485 streams",
            "PhD/Research 485 applicants retain higher age ceiling (up to 50 yrs) and 3-yr duration.",
            "Strong runway after graduation for Subclass 189/190 PR.",
            "Unlimited work hours on Subclass 500 research dependant visa.",
            "State-dependent public school fee waivers for PhD dependants.",
            "PhD awards +20 education points in SkillSelect.",
            "https://immi.homeaffairs.gov.au/"
        ),
        ImmigrationPolicy(
            "p_nz_1", "NZ", "6-Point Skilled Migrant Category (SMC)", "Effective Rule", "2023-10-09",
            "Complex 180-point draw matrix",
            "Simplified 6-point threshold: a PhD directly grants ALL 6 points needed.",
            "Domestic tuition rates apply to international PhDs nationwide.",
            "Partner eligible for Open Work Visa.",
            "Children receive domestic student status with free public schooling.",
            "Fastest points-based certainty once skilled job offer is secured.",
            "https://www.immigration.govt.nz/"
        ),
        ImmigrationPolicy(
            "p_se_1", "SE", "Citizenship Residence & Integration Proposal", "Proposed Legislation", "2026-06-01",
            "5 years habitual residence; no language exam",
            "Proposed extension toward 8 yrs residence and language/civics testing.",
            "Does not revoke current 4-year doctoral permanent residence rule.",
            "Check transition rules before relying on 5-yr passport timeline.",
            "Dependent children follow parents' residency status.",
            "Monitor Riksdag statutory passage carefully before choosing SE vs DE.",
            "https://www.migrationsverket.se/"
        ),
        ImmigrationPolicy(
            "p_fi_1", "FI", "Citizenship Act Residence Extension", "Effective Rule", "2024-10-01",
            "5 years residence (4 yrs with strong language)",
            "General residence requirement raised from 5 years to 8 years.",
            "4-year permanent residence permit via Type A doctoral stay remains intact.",
            "Full spouse work right preserved.",
            "Free public schooling unchanged.",
            "PR timeline remains rapid; citizenship timeline extended.",
            "https://migri.fi/en/citizenship"
        ),
        ImmigrationPolicy(
            "p_nl_1", "NL", "Civic Integration & 30% Tax Ruling Adjustments", "Effective Rule", "2025-01-01",
            "Full 30% expat ruling for 5 yrs",
            "Stepped cap reforms to 30% ruling; A2 civic integration remains standard for PR.",
            "Salaried CAO PhD contracts unaffected in status; net tax benefit recalibrated.",
            "Full unrestricted spouse work right.",
            "Free public education + childcare allowance for working parents.",
            "5-year continuous stay still yields EU Long-Term Residence.",
            "https://ind.nl/en"
        ),
        ImmigrationPolicy(
            "p_fr_1", "FR", "2024 Immigration Law Language Thresholds", "Effective Rule", "2026-01-01",
            "B1 French for citizenship; A2 for multi-yr PR",
            "Raised to B2 for citizenship and A2/B1 for multi-year/10-yr cards.",
            "Passeport Talent Chercheur still exempts early entry from labor test.",
            "Immediate work rights via Talent Famille.",
            "Free public school & CAF family support.",
            "French degree still unlocks 2-yr citizenship eligibility post-PhD.",
            "https://france-visas.gouv.fr/en/"
        ),
        ImmigrationPolicy(
            "p_no_1", "NO", "Salaried Researcher PR Stability", "Effective Rule", "2024-01-01",
            "3 yrs skilled residence + income threshold",
            "Stable 3-yr permanent residence eligibility for salaried Stipendiat holders.",
            "Full public employee pension and parental leave.",
            "Full spouse work right.",
            "Subsidized barnehage & free schooling.",
            "PR quick (3–3.5 yrs); citizenship remains 8 yrs.",
            "https://www.udi.no/en/"
        ),
        ImmigrationPolicy(
            "p_dk_1", "DK", "Supplementary PR Criteria Enforcement", "Effective Rule", "2024-01-01",
            "Standard 8-yr PR with strict integration points",
            "4-yr fast-track requires meeting ALL 4 supplementary criteria incl. PD3 Danish.",
            "High salaried PhD compensation helps income criterion.",
            "Partner can work full-time.",
            "Free public schools and municipal childcare subsidy.",
            "Longer citizenship path (9 yrs) requires dedicated Danish study.",
            "https://www.nyidanmark.dk/en-GB"
        ),
        ImmigrationPolicy(
            "p_ch_1", "CH", "Third-Country C-Permit Integration Checks", "Effective Rule", "2024-01-01",
            "10 yrs B-permit residence for C-permit",
            "PhD B-permit years require 2 yrs post-PhD permit before counting toward C-permit.",
            "World-class pay offsets cost; temporary stay nature scrutinized.",
            "Permitted to work with cantonal notification.",
            "Excellent cantonal public schooling.",
            "Best for career capital & savings; slowest PR for non-EU.",
            "https://www.sem.admin.ch/sem/en/home.html"
        ),
        ImmigrationPolicy(
            "p_ie_1", "IE", "Stamp 1G & Critical Skills Pathway", "Effective Rule", "2024-01-01",
            "2 yrs Stamp 1G post-PhD job search",
            "Hosting Agreement provides immediate family rights; Stamp 2 years do not count to citizenship.",
            "Prioritize universities issuing Hosting Agreements over standard Stamp 2.",
            "Spouse work right immediate ONLY under Hosting Agreement / Stamp 1G+.",
            "Free public schooling.",
            "5 yrs reckonable Stamp 1/4 stay needed for Irish passport.",
            "https://www.irishimmigration.ie/"
        ),
        ImmigrationPolicy(
            "p_at_1", "AT", "Red-White-Red Researcher Rules", "Effective Rule", "2024-01-01",
            "Points-based researcher transition",
            "Simplified Settlement Permit – Researcher with 14-month collective salary.",
            "Strong Vienna net purchasing power.",
            "Full labor market access on RWR Card Plus.",
            "Free public school + family allowance.",
            "EU Long-Term PR at 5 yrs; citizenship restricted (dual rarely allowed).",
            "https://www.migration.gv.at/en/"
        ),
        ImmigrationPolicy(
            "p_be_1", "BE", "Single Permit & Tax-Exempt Fellowships", "Effective Rule", "2024-01-01",
            "FWO/FNRS fellowships tax-exempt (social security applies)",
            "Hosting Agreement streamlines single permit for salaried doctoral staff.",
            "Excellent net-to-cost ratio in Leuven and Ghent.",
            "Full spouse labor market access.",
            "Free public school + regional child benefit.",
            "5-year EU Long-Term Residence & nationality path.",
            "https://dofi.ibz.be/en"
        ),
        ImmigrationPolicy(
            "p_lu_1", "LU", "FNR Researcher Residence Framework", "Effective Rule", "2024-01-01",
            "5 yrs residence + Sproochentest",
            "Stable salaried researcher permit with full family access & free public transit.",
            "High net doctoral compensation.",
            "Immediate spouse work right.",
            "Multilingual public education + monthly family benefit.",
            "5-year PR & citizenship with Luxembourgish A2/B1.",
            "https://guichet.public.lu/en.html"
        ),
        ImmigrationPolicy(
            "p_us_1", "US", "EB-2 NIW / EB-1A Self-Petition Guidance", "Effective Rule", "2024-01-01",
            "Employer sponsorship dominated doctoral PR",
            "Clarified USCIS guidance supports STEM & empirical researchers for EB-2 NIW.",
            "Strong citations during PhD open self-petition paths without H-1B lottery.",
            "CRITICAL: F-2 spouses CANNOT work; J-2 spouses may request EAD.",
            "Free K-12 public school; budget carefully for family health insurance.",
            "Retrogression varies by country of birth; verify visa bulletin.",
            "https://www.uscis.gov/"
        )
    )

    val defaultApplicant = ApplicantProfile(
        fullName = "Sample Candidate",
        email = "candidate@example.org",
        phone = "+880-1700-000000",
        dob = "1994-05-14",
        citizenship = "Bangladesh",
        degree = "MSc Economics & Finance",
        institution = "University of Dhaka (Sample)",
        gpa = "3.85 / 4.00",
        englishTest = "IELTS 8.0 (L8.5 R8.5 W7.5 S7.5)",
        researchInterests = "Empirical corporate finance, ESG disclosure, climate risk pricing, causal inference",
        technicalSkills = "Stata, R, Python, Panel Econometrics, Diff-in-Diff, NLP, LaTeX",
        orcidUrl = "",
        scholarUrl = "",
        websiteUrl = ""
    )

    val defaultSpouse = SpouseProfile(
        fullName = "Sample Spouse",
        dob = "1995-08-22",
        qualification = "BSc Computer Science / Analytics",
        englishScore = "IELTS 7.0",
        expectedMonthlyIncomeUsd = 1800
    )

    val defaultChildren = listOf(
        ChildProfile("c1", "Child 1 (Sample)", "2021-11-04", "Preschool / Early Primary")
    )

    val defaultVault = listOf(
        VaultDocument(
            id = "v1",
            title = "Sample PhD Concept Note — Climate Risk & Cost of Capital",
            category = "Research Proposal",
            content = "This doctoral proposal investigates how mandatory climate disclosure regimes reshape corporate cost of debt and equity across global listed firms. Using staggered difference-in-differences and panel fixed-effects models in Python and Stata, the study links firm-level emission disclosures with syndicated loan spreads and credit ratings. Potential contributions include causal identification of greenwashing penalties and cross-country regulatory spillover effects across EU, UK, and North American capital markets.",
            updatedAt = "2026-12-01"
        ),
        VaultDocument(
            id = "v2",
            title = "Sample Working Paper Abstract — ESG Ratings Divergence",
            category = "Abstract",
            content = "We examine ESG rating disagreement among major providers and its impact on institutional ownership, stock return volatility, and capital allocation efficiency. Exploiting quasi-experimental changes in sustainability reporting standards, we show that disclosure harmonization reduces disagreement primarily for carbon-intensive industries.",
            updatedAt = "2026-12-10"
        )
    )

    val defaultPipeline = listOf(
        PipelineItem("pl1", "DFG / TV-L E13 Finance PhD", "LMU Munich", "DE", 1, "2027-02-15", "Confirm 65% vs 100% E13 salary tier.", "2026-12-18"),
        PipelineItem("pl2", "Rotman Doctoral Fellowship", "University of Toronto", "CA", 2, "2027-01-15", "Check IELTS validity window & GMAT.", "2026-12-18"),
        PipelineItem("pl3", "ERIM Salaried PhD", "Erasmus University Rotterdam", "NL", 3, "2027-01-15", "Shortlist 2 empirical finance faculty via OpenAlex.", "2026-12-19"),
        PipelineItem("pl4", "UoA Doctoral Scholarship", "University of Auckland", "NZ", 0, "2027-03-01", "Strong 6-point SMC family backup option.", "2026-12-19")
    )

    val defaultMilestones = listOf(
        DevMilestone("m1", "Finalize 2-page research proposal draft", "Research", 65),
        DevMilestone("m2", "Submit working paper to SSRN / conference", "Publishing", 40),
        DevMilestone("m3", "Complete GRE/GMAT or IELTS refresh", "Testing", 80),
        DevMilestone("m4", "Replicate 3 target supervisor empirical papers", "Methods", 50),
        DevMilestone("m5", "Prepare spouse credentials & child school dossier", "Family", 35),
        DevMilestone("m6", "A1/A2 German or French CLB 5 starter study", "Language", 20)
    )

    val defaultAlertRules = listOf(
        AlertRule("a1", "CA", "Express Entry Researchers / PhD Cap", true),
        AlertRule("a2", "DE", "EU Blue Card Salary Threshold", true),
        AlertRule("a3", "SE", "Doctoral Permanent Residence Law", true),
        AlertRule("a4", "GB", "Global Talent & Dependants", true)
    )

    val defaultNotifications = listOf(
        AppNotification("n1", "Sample Data Mode Active", "Toggle Sample Data OFF in the top bar anytime to start from a clean blank workspace.", "Just now", false, Provenance.SAMPLE_DATA),
        AppNotification("n2", "2027 Intake Deadlines Approaching", "Oxford Clarendon, U of T, UBC, McGill, and Erasmus close in January 2027.", "Today", false, Provenance.VERIFIED_REF),
        AppNotification("n3", "Policy Watch: Sweden Citizenship", "Proposed legislation extending Swedish citizenship timeline is flagged for monitoring.", "Ref 2026", false, Provenance.VERIFIED_REF)
    )
}
