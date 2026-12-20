package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.Provenance
import com.example.data.AnalyticsEngine
import com.example.data.ReferenceDatasets
import com.example.ui.components.CumulativeCashflowAreaChart
import com.example.ui.components.IntelCard
import com.example.ui.components.KpiCard
import com.example.ui.components.ModuleHeader
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.ScenarioTimelineBarChart
import com.example.ui.components.SearchFallbackBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.LocalIntelColors
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WorkspaceUiState
import kotlin.math.roundToInt

@Composable
fun PrForecastScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val ctx = LocalContext.current
    val intel = LocalIntelColors.current
    val country = ReferenceDatasets.countryByCode(state.selectedCountryCode)

    // Score Simulator states
    var simAge by remember { mutableIntStateOf(32) }
    var simFrenchClb by remember { mutableIntStateOf(5) }
    var simEnglishClb by remember { mutableIntStateOf(9) }
    var simCaExp by remember { mutableIntStateOf(1) }
    var simAuStudy by remember { mutableStateOf(true) }
    var simNzOffer by remember { mutableStateOf(true) }

    val crs = AnalyticsEngine.simulateCanadaCrs(simAge, true, simEnglishClb, simFrenchClb, simCaExp, 25)
    val au = AnalyticsEngine.simulateAustralia189(simAge, true, 20, if (simAuStudy) 2 else 0, 5)
    val nz = AnalyticsEngine.simulateNzSmc(true, 0, simNzOffer)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "PR & Citizenship Forecast",
            subtitle = "Statutory cutoffs, points simulators & 3-scenario timeline (no invented approval %)",
            provenance = Provenance.VERIFIED_REF
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReferenceDatasets.countries.forEach { c ->
                FilterChip(selected = state.selectedCountryCode == c.code, onClick = { vm.setSelectedCountry(c.code) }, label = { Text(c.code) })
            }
        }

        // Country PR & Cutoff Summary
        IntelCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${country.name} — Verified PR Route", style = MaterialTheme.typography.titleMedium)
                ProvenanceBadge(Provenance.VERIFIED_REF)
            }
            Spacer(Modifier.height(6.dp))
            Text(country.latestPrNote, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            Text("PhD Credit: ${country.phdCreditTowardPr}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { openExternalUrl(ctx, country.prPortalUrl) }) {
                    Text("Official Gov Portal")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Outlined.OpenInNew, null, Modifier.size(14.dp))
                }
                Button(onClick = { vm.generatePrStrategicUpdate(country) }, enabled = !state.isGeneratingPrUpdate) {
                    if (state.isGeneratingPrUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else { Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Fetch AI Update") }
                }
            }
            if (state.aiPrUpdate.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                ProvenanceBadge(Provenance.AI_GENERATED)
                Spacer(Modifier.height(4.dp))
                Text(state.aiPrUpdate, style = MaterialTheme.typography.bodySmall)
            }
        }

        // Citizenship Rules Card
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Citizenship Rules — ${country.name}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text("Physical Presence: ${country.physicalPresenceRule}", style = MaterialTheme.typography.bodySmall)
            Text("Language / Civics: ${country.languageRequirement}", style = MaterialTheme.typography.bodySmall)
            Text("Dual Citizenship: ${country.dualCitizenship}", style = MaterialTheme.typography.bodySmall, color = intel.live)
            Text("Projected Eligibility: ~${country.citizenshipYears} years from commencement", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }

        // 3-Scenario Timeline Bar Chart
        IntelCard(Modifier.fillMaxWidth()) {
            Text("3-Scenario PR Timeline Forecast (${country.code})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ScenarioTimelineBarChart(
                optimistic = country.prYearsOptimistic,
                realistic = country.prYearsRealistic,
                conservative = country.prYearsConservative
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = intel.cardBorder)
            Spacer(Modifier.height(8.dp))
            Text("4-Step PhD → PR → Citizenship Roadmap", style = MaterialTheme.typography.titleSmall)
            Text("1. Secure salaried / Hosting Agreement or cap-exempt doctoral offer.", style = MaterialTheme.typography.bodySmall)
            Text("2. Build language benchmark (B1 DE / CLB 7 FR / Superior EN) during Years 1–3.", style = MaterialTheme.typography.bodySmall)
            Text("3. Convert to permanent or fast-track permit (Blue Card / Global Talent / EE / SMC).", style = MaterialTheme.typography.bodySmall)
            Text("4. Complete physical presence & citizenship civics requirement.", style = MaterialTheme.typography.bodySmall)
        }

        // Interactive PhD Score Simulator (Canada CRS / Australia 189 / NZ SMC)
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Interactive PhD Score Simulator", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text("Applicant Age: $simAge yrs", style = MaterialTheme.typography.bodySmall)
            Slider(value = simAge.toFloat(), onValueChange = { simAge = it.roundToInt() }, valueRange = 22f..48f)
            Text("English CLB: $simEnglishClb  |  French CLB: $simFrenchClb  |  CA Exp: ${simCaExp}y", style = MaterialTheme.typography.bodySmall)
            Slider(value = simFrenchClb.toFloat(), onValueChange = { simFrenchClb = it.roundToInt() }, valueRange = 0f..10f)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("2+ yrs Australian PhD study bonus", style = MaterialTheme.typography.bodySmall)
                Switch(checked = simAuStudy, onCheckedChange = { simAuStudy = it })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Accredited NZ skilled job offer", style = MaterialTheme.typography.bodySmall)
                Switch(checked = simNzOffer, onCheckedChange = { simNzOffer = it })
            }
            Spacer(Modifier.height(8.dp))
            listOf(crs, au, nz).forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.systemName, style = MaterialTheme.typography.titleSmall)
                        Text(r.verdict, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val ok = r.projectedScore >= r.cutoffScore
                    StatusPill("${r.projectedScore.toInt()} / ${r.cutoffScore.toInt()} ${r.unit}", if (ok) intel.live else intel.sample, if (ok) intel.liveContainer else intel.sampleContainer)
                }
            }
        }
    }
}

@Composable
fun FamilyFinanceScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val intel = LocalIntelColors.current
    val fi = state.financeInputs
    val fx = state.fxState
    val cur = fi.displayCurrency
    val rate = fx.ratesFromUsd[cur] ?: 1.0
    val sym = when (cur) { "EUR" -> "€"; "GBP" -> "£"; "CHF" -> "CHF "; "SEK" -> "kr "; "NOK" -> "kr "; "DKK" -> "kr "; else -> "$cur " }
    val summary = remember(fi) { AnalyticsEngine.calculateFinance(fi) }

    fun fmt(usd: Double) = "$sym${(usd * rate).roundToInt()}"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "Family Financial Planner",
            subtitle = "Live multi-currency FX rates & 4-year cumulative family cashflow",
            provenance = fx.provenance,
            trailing = {
                OutlinedButton(onClick = { vm.refreshFxRates() }) {
                    Icon(Icons.Outlined.Refresh, "Refresh FX", Modifier.size(16.dp))
                }
            }
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("USD", "EUR", "GBP", "CAD", "AUD", "NZD", "CHF", "SEK", "NOK", "DKK").forEach { code ->
                FilterChip(selected = cur == code, onClick = { vm.updateFinanceInputs(fi.copy(displayCurrency = code)) }, label = { Text(code) })
            }
        }
        Text("FX Source: ${fx.source} (${fx.updatedAt}) • 1 USD = ${String.format("%.3f", rate)} $cur", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        // 4 Summary KPIs
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Upfront Cost", fmt(summary.upfrontTotalUsd), "Visa + flights + deposit", Icons.Outlined.AccountBalanceWallet, intel.sample, Modifier.weight(1f))
            KpiCard("Monthly Net", fmt(summary.monthlyNetIncomeUsd), "After ${fi.taxRatePct.toInt()}% tax", Icons.Outlined.Savings, intel.live, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val savingOk = summary.monthlyNetSavingsUsd >= 0
            KpiCard("Monthly Savings", fmt(summary.monthlyNetSavingsUsd), if (savingOk) "Surplus" else "Deficit", if (savingOk) Icons.Outlined.Savings else Icons.Outlined.WarningAmber, if (savingOk) intel.live else intel.danger, Modifier.weight(1f))
            KpiCard("6m Emergency", fmt(summary.emergencyFund6mUsd), "Reserve buffer", Icons.Outlined.Shield, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }

        // 4-Year Cumulative Cashflow Area Chart
        IntelCard(Modifier.fillMaxWidth()) {
            Text("4-Year Cumulative Family Cashflow ($cur)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            CumulativeCashflowAreaChart(
                values = summary.fourYearCumulativeUsd,
                currencySymbol = if (cur == "USD") "$" else if (cur == "EUR") "€" else if (cur == "GBP") "£" else "",
                fxRate = rate
            )
        }

        // Interactive Cost & Income Sliders
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Interactive Calculator (USD Baseline)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            FinanceSlider("Visa Fees", fi.visaFeesUsd, 0.0..6000.0) { vm.updateFinanceInputs(fi.copy(visaFeesUsd = it)) }
            FinanceSlider("Flights", fi.flightsUsd, 500.0..9000.0) { vm.updateFinanceInputs(fi.copy(flightsUsd = it)) }
            FinanceSlider("Rental Deposit", fi.rentalDepositUsd, 500.0..9000.0) { vm.updateFinanceInputs(fi.copy(rentalDepositUsd = it)) }
            FinanceSlider("Monthly Rent", fi.monthlyRentUsd, 500.0..4500.0) { vm.updateFinanceInputs(fi.copy(monthlyRentUsd = it)) }
            FinanceSlider("Living Costs", fi.monthlyLivingUsd, 500.0..3500.0) { vm.updateFinanceInputs(fi.copy(monthlyLivingUsd = it)) }
            FinanceSlider("Childcare / Health", fi.monthlyChildcareHealthUsd, 0.0..2000.0) { vm.updateFinanceInputs(fi.copy(monthlyChildcareHealthUsd = it)) }
            FinanceSlider("PhD Gross Income", fi.monthlyPhdGrossUsd, 1000.0..7500.0) { vm.updateFinanceInputs(fi.copy(monthlyPhdGrossUsd = it)) }
            FinanceSlider("Spouse Income", fi.monthlySpouseIncomeUsd, 0.0..6000.0) { vm.updateFinanceInputs(fi.copy(monthlySpouseIncomeUsd = it)) }
            FinanceSlider("Effective Tax %", fi.taxRatePct, 0.0..48.0, isPercent = true) { vm.updateFinanceInputs(fi.copy(taxRatePct = it)) }
        }
    }
}

@Composable
private fun FinanceSlider(label: String, value: Double, range: ClosedFloatingPointRange<Double>, isPercent: Boolean = false, onChange: (Double) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(116.dp))
        Slider(value = value.toFloat(), onValueChange = { onChange(it.toDouble()) }, valueRange = range.start.toFloat()..range.endInclusive.toFloat(), modifier = Modifier.weight(1f))
        Text(if (isPercent) "${value.roundToInt()}%" else "$${value.roundToInt()}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(52.dp))
    }
}
