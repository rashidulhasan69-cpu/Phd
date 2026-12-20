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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DecisionWeights
import com.example.core.FundingMode
import com.example.core.Provenance
import com.example.data.AnalyticsEngine
import com.example.data.ReferenceDatasets
import com.example.ui.components.ExecutionFunnelChart
import com.example.ui.components.HorizontalBarChart
import com.example.ui.components.IncomeVsCostChart
import com.example.ui.components.IntelCard
import com.example.ui.components.InteractiveWorldMap
import com.example.ui.components.KpiCard
import com.example.ui.components.ModuleHeader
import com.example.ui.components.MultiCountryRadarChart
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.SearchFallbackBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalIntelColors
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WorkspaceUiState

@Composable
fun ExecutiveDashboardScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val intel = LocalIntelColors.current
    val filteredCountries = remember(state.fundingMode, state.familyFriendlyOnly) {
        ReferenceDatasets.countries.filter { c ->
            (state.fundingMode == FundingMode.ALL || c.isSalaried) &&
                (!state.familyFriendlyOnly || c.familyFriendly)
        }.ifEmpty { ReferenceDatasets.countries }
    }
    val scored = remember(filteredCountries, state.decisionWeights) {
        AnalyticsEngine.scoreCountries(filteredCountries, state.decisionWeights)
    }
    val avgNet = filteredCountries.map { it.monthlyNetPhdUsd }.average().toInt()
    val avgPr = String.format("%.1f yrs", filteredCountries.map { it.prYearsRealistic }.average())
    val salariedCount = filteredCountries.count { it.isSalaried }
    val familyCount = filteredCountries.count { it.familyFriendly }
    val top = scored.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "Executive Intelligence",
            subtitle = "17-country doctoral funding, family readiness & PR command center",
            provenance = if (state.sampleDataEnabled) Provenance.SAMPLE_DATA else Provenance.VERIFIED_REF
        )

        SearchFallbackBanner(query = state.globalSearchQuery, onClear = vm::clearGlobalSearch)

        // Global Slicers
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.fundingMode == FundingMode.ALL,
                onClick = { vm.setFundingMode(FundingMode.ALL) },
                label = { Text("All Funding") }
            )
            FilterChip(
                selected = state.fundingMode == FundingMode.SALARIED_ONLY,
                onClick = { vm.setFundingMode(FundingMode.SALARIED_ONLY) },
                label = { Text("Salaried Only") }
            )
            FilterChip(
                selected = state.familyFriendlyOnly,
                onClick = { vm.setFamilyFriendlyOnly(!state.familyFriendlyOnly) },
                label = { Text("Family-Friendly Only") }
            )
        }

        // 8 Live KPI Cards (2-column grid rows)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard("Tracked Nations", "${filteredCountries.size}/17", "$salariedCount salaried", Icons.Outlined.Public, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            KpiCard("Top Fit Country", top?.country?.code ?: "-", top?.let { "${it.score} pts" } ?: "", Icons.Outlined.TrendingUp, intel.live, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard("Avg Net PhD", "$$avgNet", "per month (USD)", Icons.Outlined.AttachMoney, intel.live, Modifier.weight(1f))
            KpiCard("Avg PR Horizon", avgPr, "realistic forecast", Icons.Outlined.Speed, intel.verified, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard("Family Ready", "$familyCount", "open spouse rights", Icons.Outlined.FamilyRestroom, intel.live, Modifier.weight(1f))
            KpiCard("Scholarships", "${ReferenceDatasets.scholarships.size + state.customScholarships.size}", "2027 intake tracked", Icons.Outlined.School, intel.ai, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard("Shortlisted Profs", "${state.shortlistedProfessors.size}", "${state.vaultDocs.size} vault docs", Icons.Outlined.BookmarkAdded, intel.ai, Modifier.weight(1f))
            KpiCard("Active Pipeline", "${state.pipeline.size}", "${state.emailDrafts.size} drafts ready", Icons.Outlined.FlightTakeoff, intel.sample, Modifier.weight(1f))
        }

        // Interactive 17-Country World Map
        IntelCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Global PhD & Family Node Map", style = MaterialTheme.typography.titleMedium)
                ProvenanceBadge(Provenance.VERIFIED_REF)
            }
            Spacer(Modifier.height(8.dp))
            InteractiveWorldMap(
                countries = ReferenceDatasets.countries,
                selectedCode = state.selectedCountryCode,
                onSelect = { vm.setSelectedCountry(it.code) }
            )
        }

        // Weighted Fit Horizontal Bar Chart
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Weighted Country Fit (Top 8)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("Driven live by your 6 decision weight sliders in Countries & Rankings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            HorizontalBarChart(items = scored.take(8))
        }

        // Income vs Family Cost Composed Chart
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Monthly Net PhD Income vs. Family Cost (USD)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            IncomeVsCostChart(countries = scored.take(6).map { it.country })
        }

        // PhD-to-PR Execution Funnel
        IntelCard(Modifier.fillMaxWidth()) {
            Text("PhD-to-PR Execution Funnel", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            ExecutionFunnelChart(
                stages = listOf(
                    "Tracked Scholarships" to (ReferenceDatasets.scholarships.size + state.customScholarships.size),
                    "Pipeline Opportunities" to state.pipeline.size,
                    "Shortlisted Supervisors" to state.shortlistedProfessors.size,
                    "Drafted Outreach Emails" to state.emailDrafts.size
                )
            )
        }
    }
}

@Composable
fun CountriesAndRankingsScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    var tab by remember { mutableIntStateOf(0) }
    var subject by remember { mutableStateOf("Overall") }
    val subjects = listOf("Overall", "Economics", "Finance", "Business", "Sustainability", "Data Science")
    val intel = LocalIntelColors.current

    val scored = remember(state.decisionWeights) {
        AnalyticsEngine.scoreCountries(ReferenceDatasets.countries, state.decisionWeights)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "Countries & Rankings",
            subtitle = "17-country weighted scoring matrix, radar chart & subject rankings",
            provenance = Provenance.VERIFIED_REF
        )

        SearchFallbackBanner(query = state.globalSearchQuery, onClear = vm::clearGlobalSearch)

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("17-Country Matrix") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("University Rankings") })
        }

        if (tab == 0) {
            val w = state.decisionWeights
            IntelCard(Modifier.fillMaxWidth()) {
                Text("Decision Weight Sliders", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                WeightSliderRow("Funding", w.funding) { vm.updateDecisionWeights(w.copy(funding = it)) }
                WeightSliderRow("Family Rights", w.familyRights) { vm.updateDecisionWeights(w.copy(familyRights = it)) }
                WeightSliderRow("PR Speed", w.prSpeed) { vm.updateDecisionWeights(w.copy(prSpeed = it)) }
                WeightSliderRow("Affordability", w.affordability) { vm.updateDecisionWeights(w.copy(affordability = it)) }
                WeightSliderRow("Uni Quality", w.uniQuality) { vm.updateDecisionWeights(w.copy(uniQuality = it)) }
                WeightSliderRow("Career", w.career) { vm.updateDecisionWeights(w.copy(career = it)) }
            }

            IntelCard(Modifier.fillMaxWidth()) {
                Text("Multi-Country Radar (Select up to 4)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReferenceDatasets.countries.forEach { c ->
                        FilterChip(
                            selected = state.radarSelectedCodes.contains(c.code),
                            onClick = { vm.toggleRadarCountry(c.code) },
                            label = { Text(c.code) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                MultiCountryRadarChart(
                    countries = ReferenceDatasets.countries.filter { state.radarSelectedCodes.contains(it.code) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            IntelCard(Modifier.fillMaxWidth()) {
                Text("Full 17-Country Comparison", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                scored.forEachIndexed { idx, sc ->
                    val c = sc.country
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("#${idx + 1} ${c.name} (${c.code})", style = MaterialTheme.typography.titleSmall)
                                if (c.isSalaried) StatusPill("SALARIED", intel.live, intel.liveContainer)
                            }
                            Text(
                                "${c.fundingType} • Net $${c.monthlyNetPhdUsd} vs Cost $${c.monthlyFamilyCostUsd} • PR ~${c.prYearsRealistic}y",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            String.format("%.1f", sc.score),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (idx < scored.lastIndex) HorizontalDivider(color = intel.cardBorder)
                }
            }
        } else {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                subjects.forEach { s ->
                    FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                }
            }
            val sortedUnis = ReferenceDatasets.rankings.sortedBy { u ->
                when (subject) {
                    "Economics" -> u.economicsRank
                    "Finance" -> u.financeRank
                    "Business" -> u.businessRank
                    "Sustainability" -> u.sustainabilityRank
                    "Data Science" -> u.dataScienceRank
                    else -> u.overallRank
                }
            }
            IntelCard(Modifier.fillMaxWidth()) {
                Text("World Rankings — $subject", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                sortedUnis.forEachIndexed { idx, u ->
                    val rank = when (subject) {
                        "Economics" -> u.economicsRank
                        "Finance" -> u.financeRank
                        "Business" -> u.businessRank
                        "Sustainability" -> u.sustainabilityRank
                        "Data Science" -> u.dataScienceRank
                        else -> u.overallRank
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(u.name, style = MaterialTheme.typography.titleSmall)
                                Text("${u.city}, ${u.countryCode} • ${u.officialDomain}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StatusPill("#$rank", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                    }
                    if (idx < sortedUnis.lastIndex) HorizontalDivider(color = intel.cardBorder)
                }
            }
        }
    }
}

@Composable
fun WeightSliderRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(105.dp))
        Slider(value = value, onValueChange = onChange, valueRange = 0f..0.5f, modifier = Modifier.weight(1f))
        Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(38.dp))
    }
}
