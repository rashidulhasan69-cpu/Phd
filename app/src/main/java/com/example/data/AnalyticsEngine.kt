package com.example.data

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.core.AcademicCv
import com.example.core.ApplicantProfile
import com.example.core.ChildProfile
import com.example.core.CountryIntel
import com.example.core.CvTemplate
import com.example.core.DecisionWeights
import com.example.core.FinanceInputs
import com.example.core.PIPELINE_STAGES
import com.example.core.PipelineItem
import com.example.core.SpouseProfile
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

data class ScoredCountry(
    val country: CountryIntel,
    val score: Double
)

data class FamilyMilestoneRow(
    val milestone: String,
    val yearsFromNow: Double,
    val targetYear: Int,
    val ages: List<Pair<String, String>>
)

data class FinanceSummary(
    val upfrontTotalUsd: Double,
    val monthlyNetIncomeUsd: Double,
    val monthlyExpensesUsd: Double,
    val monthlyNetSavingsUsd: Double,
    val emergencyFund6mUsd: Double,
    val fourYearCumulativeUsd: List<Double>
)

data class SimulatorResult(
    val systemName: String,
    val projectedScore: Double,
    val cutoffScore: Double,
    val unit: String,
    val verdict: String
)

object AnalyticsEngine {

    fun scoreCountries(
        countries: List<CountryIntel>,
        weights: DecisionWeights
    ): List<ScoredCountry> {
        val total = max(
            0.001f,
            weights.funding + weights.familyRights + weights.prSpeed +
                weights.affordability + weights.uniQuality + weights.career
        )
        return countries.map { c ->
            val raw = (
                c.fundingScore * weights.funding +
                    c.familyScore * weights.familyRights +
                    c.prSpeedScore * weights.prSpeed +
                    c.affordabilityScore * weights.affordability +
                    c.uniQualityScore * weights.uniQuality +
                    c.careerScore * weights.career
                ) / total
            ScoredCountry(c, (raw * 10.0).roundToInt() / 10.0)
        }.sortedByDescending { it.score }
    }

    private fun parseBirthYear(dob: String): Double {
        val parts = dob.trim().split("-")
        val year = parts.getOrNull(0)?.toDoubleOrNull() ?: 1995.0
        val month = parts.getOrNull(1)?.toDoubleOrNull() ?: 6.0
        return year + ((month - 1.0) / 12.0)
    }

    fun calculateFamilyAgeMatrix(
        applicant: ApplicantProfile,
        spouse: SpouseProfile,
        children: List<ChildProfile>,
        country: CountryIntel
    ): List<FamilyMilestoneRow> {
        val nowCal = Calendar.getInstance()
        val nowFrac = nowCal.get(Calendar.YEAR) + nowCal.get(Calendar.MONTH) / 12.0
        val baseYear = nowCal.get(Calendar.YEAR)

        val milestones = listOf(
            "PhD Application" to 0.25,
            "Commencement" to 0.9,
            "Graduation (4 yr)" to 4.9,
            "Post-Study Work" to 5.9,
            "PR Application" to 0.9 + country.prYearsRealistic,
            "Citizenship Eligibility" to 0.9 + country.citizenshipYears
        )

        val members = buildList {
            add((applicant.fullName.ifBlank { "Applicant" }) to parseBirthYear(applicant.dob))
            if (spouse.dob.isNotBlank()) {
                add((spouse.fullName.ifBlank { "Spouse" }) to parseBirthYear(spouse.dob))
            }
            children.forEach { ch ->
                add((ch.name.ifBlank { "Child" }) to parseBirthYear(ch.dob))
            }
        }

        return milestones.map { (label, offset) ->
            val targetFrac = nowFrac + offset
            FamilyMilestoneRow(
                milestone = label,
                yearsFromNow = offset,
                targetYear = baseYear + offset.roundToInt(),
                ages = members.map { (name, by) ->
                    val age = (targetFrac - by).coerceAtLeast(0.0)
                    name to String.format("%.1f yrs", age)
                }
            )
        }
    }

    fun calculateFinance(inputs: FinanceInputs): FinanceSummary {
        val upfront = inputs.visaFeesUsd + inputs.flightsUsd + inputs.rentalDepositUsd
        val gross = inputs.monthlyPhdGrossUsd + inputs.monthlySpouseIncomeUsd
        val net = gross * (1.0 - (inputs.taxRatePct.coerceIn(0.0, 60.0) / 100.0))
        val exp = inputs.monthlyRentUsd + inputs.monthlyLivingUsd + inputs.monthlyChildcareHealthUsd
        val savings = net - exp
        val emergency = exp * 6.0
        val cumulative = (0..4).map { year ->
            if (year == 0) -upfront else -upfront + savings * 12.0 * year
        }
        return FinanceSummary(upfront, net, exp, savings, emergency, cumulative)
    }

    fun simulateCanadaCrs(
        age: Int,
        hasPhd: Boolean,
        englishClb: Int,
        frenchClb: Int,
        canadianExpYears: Int,
        spousePoints: Int
    ): SimulatorResult {
        val agePts = when {
            age in 20..29 -> 110
            age == 30 -> 105
            age == 31 -> 99
            age == 32 -> 94
            age == 33 -> 88
            age == 34 -> 83
            age == 35 -> 77
            age == 36 -> 72
            age == 37 -> 66
            age == 38 -> 61
            else -> max(0, 55 - (age - 39) * 5)
        }
        val eduPts = if (hasPhd) 150 else 135
        val langPts = when {
            englishClb >= 9 -> 124
            englishClb == 8 -> 92
            englishClb == 7 -> 68
            else -> 40
        }
        val frenchBonus = if (frenchClb >= 7) 50 else if (frenchClb >= 5) 12 else 0
        val expPts = when (canadianExpYears) {
            0 -> 0
            1 -> 40
            2 -> 53
            else -> 64
        }
        val transferability = if (hasPhd && englishClb >= 9) 50 else 25
        val total = (agePts + eduPts + langPts + frenchBonus + expPts + transferability + spousePoints).toDouble()
        val cutoff = if (frenchClb >= 7) 425.0 else 515.0
        val verdict = if (total >= cutoff) "Competitive vs. recent draw proxy" else "Consider French CLB 7 or PNP/Canadian exp"
        return SimulatorResult("Canada Express Entry (CRS)", total, cutoff, "pts", verdict)
    }

    fun simulateAustralia189(
        age: Int,
        hasPhd: Boolean,
        englishLevel: Int, // 0=Competent, 10=Proficient, 20=Superior
        auStudyYears: Int,
        partnerSkillPoints: Int
    ): SimulatorResult {
        val agePts = when (age) {
            in 18..24 -> 25
            in 25..32 -> 30
            in 33..39 -> 25
            in 40..44 -> 15
            else -> 0
        }
        val eduPts = if (hasPhd) 20 else 15
        val studyPts = if (auStudyYears >= 2) 10 else 0
        val total = (agePts + eduPts + englishLevel + studyPts + partnerSkillPoints).toDouble()
        val cutoff = 80.0
        val verdict = if (total >= cutoff) "Above typical 189/190 priority benchmark" else "Target Superior English (+20) or State 190 (+5)"
        return SimulatorResult("Australia SkillSelect (189)", total, cutoff, "pts", verdict)
    }

    fun simulateNzSmc(hasPhd: Boolean, nzSkilledYears: Int, hasJobOffer: Boolean): SimulatorResult {
        val base = if (hasPhd) 6.0 else 5.0
        val total = (base + nzSkilledYears.coerceIn(0, 3)).coerceAtMost(9.0)
        val verdict = when {
            !hasJobOffer -> "Qualifies on points once accredited job offer secured"
            total >= 6.0 -> "Meets 6-point SMC threshold with skilled job offer"
            else -> "Below 6-point threshold"
        }
        return SimulatorResult("New Zealand 6-Point SMC", total, 6.0, "pts", verdict)
    }

    fun exportCountriesCsv(scored: List<ScoredCountry>): String {
        val header = "Code,Country,Score,FundingType,MonthlyNetPhdUSD,MonthlyFamilyCostUSD,PRYearsRealistic,CitizenshipYears,SpouseWorkRight"
        val rows = scored.map { s ->
            val c = s.country
            "\"${c.code}\",\"${c.name}\",${s.score},\"${c.fundingType}\",${c.monthlyNetPhdUsd},${c.monthlyFamilyCostUsd},${c.prYearsRealistic},${c.citizenshipYears},\"${c.spouseWorkRight}\""
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun exportPipelineCsv(items: List<PipelineItem>): String {
        val header = "Title,University,Country,Stage,Deadline,Notes,UpdatedAt"
        val rows = items.map { p ->
            val stage = PIPELINE_STAGES.getOrElse(p.stageIndex) { PIPELINE_STAGES.first() }
            "\"${p.title}\",\"${p.university}\",\"${p.countryCode}\",\"$stage\",\"${p.deadline}\",\"${p.notes.replace("\"", "'")}\",\"${p.updatedAt}\""
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun exportScholarshipsCsv(entries: List<com.example.core.ScholarshipEntry>): String {
        val header = "University,Country,Scholarship,Funding,Deadline2027,GradOfficeEmail,Portal"
        val rows = entries.map { e ->
            "\"${e.university}\",\"${e.countryCode}\",\"${e.name}\",\"${e.fundingSummary}\",\"${e.deadline2027}\",\"${e.gradOfficeEmail}\",\"${e.portalUrl}\""
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun exportCvLatex(cv: AcademicCv): String = buildString {
        appendLine("\\documentclass[10pt,a4paper]{article}")
        appendLine("\\usepackage[margin=0.65in]{geometry}")
        appendLine("\\usepackage{enumitem}")
        appendLine("\\begin{document}")
        appendLine("\\begin{center}")
        appendLine("{\\Large \\textbf{${cv.headerName.ifBlank { "Academic Candidate" }}}} \\\\")
        appendLine("${cv.headerTitle} \\\\")
        appendLine("\\small ${cv.headerContact} | ${cv.headerLinks}")
        appendLine("\\end{center}")
        appendLine("\\section*{Research Profile}\n${cv.researchProfile}")
        appendLine("\\section*{Education}\n${cv.education}")
        appendLine("\\section*{Publications \\& Working Papers}\n${cv.publications}")
        appendLine("\\section*{Research \\& Professional Experience}\n${cv.experience}")
        appendLine("\\section*{Awards \\& Scholarships}\n${cv.awards}")
        appendLine("\\section*{Technical Skills \\& Referees}\n${cv.skillsAndReferees}")
        appendLine("\\end{document}")
    }

    fun exportCvPlainText(cv: AcademicCv): String = buildString {
        appendLine(cv.headerName.ifBlank { "ACADEMIC CANDIDATE" }.uppercase())
        appendLine(cv.headerTitle)
        appendLine("${cv.headerContact} | ${cv.headerLinks}")
        appendLine("\nRESEARCH PROFILE\n${cv.researchProfile}")
        appendLine("\nEDUCATION\n${cv.education}")
        appendLine("\nPUBLICATIONS & WORKING PAPERS\n${cv.publications}")
        appendLine("\nEXPERIENCE\n${cv.experience}")
        appendLine("\nAWARDS & SCHOLARSHIPS\n${cv.awards}")
        appendLine("\nSKILLS & REFEREES\n${cv.skillsAndReferees}")
    }

    fun exportCvWordHtml(cv: AcademicCv): String {
        val font = when (cv.template) {
            CvTemplate.HARVARD -> "Georgia, serif"
            CvTemplate.EUROPEAN -> "Arial, sans-serif"
            CvTemplate.LATEX -> "'Courier New', monospace"
        }
        val accent = when (cv.template) {
            CvTemplate.HARVARD -> "#0f172a"
            CvTemplate.EUROPEAN -> "#0369a1"
            CvTemplate.LATEX -> "#1e293b"
        }
        fun sec(title: String, body: String) = if (body.isBlank()) "" else
            "<h2 style='color:$accent;border-bottom:1px solid #cbd5e1;font-size:12pt;margin:14px 0 6px;padding-bottom:2px;'>$title</h2>" +
                "<p style='white-space:pre-line;font-size:10pt;line-height:1.45;margin:0;'>$body</p>"

        return """
            <!DOCTYPE html>
            <html><head><meta charset="utf-8"><title>${cv.headerName} CV</title>
            <style>body{font-family:$font;color:#0f172a;margin:28px;max-width:740px;}
            h1{font-size:20pt;margin:0;color:$accent;}
            .sub{font-size:10pt;color:#475569;margin-top:4px;}</style></head>
            <body>
            <h1>${cv.headerName.ifBlank { "Academic Candidate" }}</h1>
            <div class="sub"><strong>${cv.headerTitle}</strong><br>${cv.headerContact}<br>${cv.headerLinks}</div>
            ${sec("Research Profile", cv.researchProfile)}
            ${sec("Education", cv.education)}
            ${sec("Publications & Working Papers", cv.publications)}
            ${sec("Research & Professional Experience", cv.experience)}
            ${sec("Awards & Scholarships", cv.awards)}
            ${sec("Technical Skills & Academic Referees", cv.skillsAndReferees)}
            </body></html>
        """.trimIndent()
    }

    fun printCvToPdf(context: Context, cv: AcademicCv) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val adapter = webView.createPrintDocumentAdapter("Academic_CV_${cv.headerName.replace(" ", "_")}")
                pm.print("PhD Intel Academic CV", adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
            }
        }
        webView.loadDataWithBaseURL(null, exportCvWordHtml(cv), "text/html", "UTF-8", null)
    }
}
