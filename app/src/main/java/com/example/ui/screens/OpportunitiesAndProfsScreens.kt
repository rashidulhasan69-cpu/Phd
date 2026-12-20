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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ProfessorRecord
import com.example.core.Provenance
import com.example.core.ScholarshipEntry
import com.example.core.SearchMode
import com.example.data.AnalyticsEngine
import com.example.data.ReferenceDatasets
import com.example.ui.components.IntelCard
import com.example.ui.components.ModuleHeader
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.SearchFallbackBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.openExternalUrl
import com.example.ui.components.openMailTo
import com.example.ui.theme.LocalIntelColors
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WorkspaceUiState
import java.util.UUID

@Composable
fun PhdOpportunitiesScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val ctx = LocalContext.current
    val intel = LocalIntelColors.current
    var tableView by remember { mutableStateOf(false) }
    var countryFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val allEntries = ReferenceDatasets.scholarships + state.customScholarships
    val filtered = allEntries.filter { countryFilter == "ALL" || it.countryCode == countryFilter }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "PhD Finder & Scholarships",
            subtitle = "Verified portals, 22+ flagship fellowships & inline live faculty lookup",
            provenance = Provenance.VERIFIED_REF
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        // Official Portals Strip
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Official Scholarship & Vacancy Portals", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReferenceDatasets.officialPortals.forEach { (name, _, url) ->
                    OutlinedButton(onClick = { openExternalUrl(ctx, url) }) {
                        Text(name)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Outlined.OpenInNew, null, Modifier.size(14.dp))
                    }
                }
            }
        }

        // Toolbar
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !tableView, onClick = { tableView = false }, label = { Text("Detailed Cards") })
            FilterChip(selected = tableView, onClick = { tableView = true }, label = { Text("Master Table") })
            OutlinedButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Outlined.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Log Vacancy")
            }
            OutlinedButton(onClick = {
                copyToClipboard(ctx, "Scholarships CSV", AnalyticsEngine.exportScholarshipsCsv(filtered))
                vm.showToast("Copied scholarships CSV to clipboard")
            }) { Text("Copy CSV") }
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = countryFilter == "ALL", onClick = { countryFilter = "ALL" }, label = { Text("ALL") })
            ReferenceDatasets.countries.forEach { c ->
                FilterChip(selected = countryFilter == c.code, onClick = { countryFilter = c.code }, label = { Text(c.code) })
            }
        }

        if (tableView) {
            IntelCard(Modifier.fillMaxWidth()) {
                Text("All Scholarships Master Table (${filtered.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                filtered.forEachIndexed { idx, s ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${s.university} (${s.countryCode})", style = MaterialTheme.typography.titleSmall)
                            Text("${s.name} • Due ${s.deadline2027}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { vm.addToPipeline(s.name, s.university, s.countryCode, s.deadline2027) }) {
                            Text("+ Track")
                        }
                    }
                    if (idx < filtered.lastIndex) HorizontalDivider(color = intel.cardBorder)
                }
            }
        } else {
            filtered.forEach { s ->
                IntelCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(s.university, style = MaterialTheme.typography.titleMedium)
                            Text(s.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        StatusPill(s.countryCode, if (s.isSalaried) intel.live else intel.verified, if (s.isSalaried) intel.liveContainer else intel.verifiedContainer)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Funding: ${s.fundingSummary}", style = MaterialTheme.typography.bodySmall)
                    Text("2027 Deadline: ${s.deadline2027}", style = MaterialTheme.typography.bodySmall, color = intel.sample)
                    Text("Notes: ${s.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Grad Office: ${s.gradOfficeEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            copyToClipboard(ctx, "Grad Office Email", s.gradOfficeEmail)
                            vm.showToast("Email copied")
                        }) { Icon(Icons.Outlined.ContentCopy, "Copy email", Modifier.size(16.dp)) }
                        IconButton(onClick = { openMailTo(ctx, s.gradOfficeEmail, "PhD Inquiry — ${s.name}") }) {
                            Icon(Icons.Outlined.Email, "Email office", Modifier.size(16.dp))
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.addToPipeline(s.name, s.university, s.countryCode, s.deadline2027) }) {
                            Text("+ Track in Pipeline")
                        }
                        OutlinedButton(onClick = { vm.loadInlineSupervisors(s) }) {
                            if (state.inlineLoadingScholarshipId == s.id) {
                                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Load Real Supervisors")
                            }
                        }
                        OutlinedButton(onClick = { openExternalUrl(ctx, s.portalUrl) }) {
                            Text("Portal")
                        }
                    }

                    // Inline Live Supervisors fetched from OpenAlex + ORCID
                    val inlineProfs = state.inlineSupervisors[s.id]
                    if (!inlineProfs.isNullOrEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = intel.cardBorder)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Live Faculty (${inlineProfs.size})", style = MaterialTheme.typography.labelLarge)
                            ProvenanceBadge(Provenance.LIVE_API)
                        }
                        inlineProfs.forEach { p ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    val em = p.verifiedEmails.firstOrNull()
                                    Text(
                                        if (em != null) "${em.address} (${em.kind})" else "No public ORCID email listed — use profile link",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { vm.toggleShortlist(p) }) {
                                    Text(if (state.shortlistedProfessors.any { it.id == p.id }) "Saved" else "Shortlist")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var uni by remember { mutableStateOf("") }
        var cc by remember { mutableStateOf("CA") }
        var name by remember { mutableStateOf("") }
        var fund by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("2027-02-01") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Log Custom PhD Vacancy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(uni, { uni = it }, label = { Text("University") }, singleLine = true)
                    OutlinedTextField(cc, { cc = it.uppercase() }, label = { Text("Country Code (e.g., CA, DE)") }, singleLine = true)
                    OutlinedTextField(name, { name = it }, label = { Text("Scholarship / Vacancy Name") }, singleLine = true)
                    OutlinedTextField(fund, { fund = it }, label = { Text("Funding Summary") }, singleLine = true)
                    OutlinedTextField(due, { due = it }, label = { Text("Deadline") }, singleLine = true)
                    OutlinedTextField(email, { email = it }, label = { Text("Verified Grad Office Email") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (uni.isNotBlank() && name.isNotBlank()) {
                        val added = vm.addCustomScholarship(
                            ScholarshipEntry(UUID.randomUUID().toString(), uni.trim(), cc.trim(), name.trim(), fund.trim(), false, due.trim(), email.trim(), "", "Custom entry", true)
                        )
                        if (added) showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ProfessorsAndMatcherScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val ctx = LocalContext.current
    val intel = LocalIntelColors.current
    var tab by remember { mutableIntStateOf(0) }
    var editingProf by remember { mutableStateOf<ProfessorRecord?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "Professors & AI Matcher",
            subtitle = "Live OpenAlex + ORCID v3.0 enrichment (zero fabricated emails)",
            provenance = Provenance.LIVE_API
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Live Search") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Shortlist (${state.shortlistedProfessors.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("AI Matcher") })
        }

        if (tab == 0) {
            IntelCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.profSearchQuery,
                        onValueChange = vm::updateProfSearchQuery,
                        label = { Text("University, topic, or professor...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { vm.searchProfessorsLive() }) {
                        if (state.isSearchingProfs) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Icon(Icons.Outlined.Search, contentDescription = "Search OpenAlex")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SearchMode.entries.forEach { m ->
                        FilterChip(selected = state.profSearchMode == m, onClick = { vm.updateProfSearchMode(m) }, label = { Text(m.label) })
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = state.profCountryFilter == "ALL", onClick = { vm.updateProfCountry("ALL") }, label = { Text("All Countries") })
                    ReferenceDatasets.countries.forEach { c ->
                        FilterChip(selected = state.profCountryFilter == c.code, onClick = { vm.updateProfCountry(c.code) }, label = { Text(c.code) })
                    }
                }
            }

            state.matchedInstitution?.let { inst ->
                IntelCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(inst.name, style = MaterialTheme.typography.titleMedium)
                            Text("${inst.countryCode} • ${inst.worksCount} works • ${inst.citedByCount} citations • ${inst.domain}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(onClick = { vm.addToPipeline("PhD Target", inst.name, inst.countryCode.ifBlank { "DE" }) }) {
                            Text("+ Pipeline")
                        }
                    }
                }
            }

            if (state.profError != null) {
                IntelCard(Modifier.fillMaxWidth()) {
                    Text("Live Search Error: ${state.profError}", color = intel.danger, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (state.profResults.isEmpty() && !state.isSearchingProfs) {
                IntelCard(Modifier.fillMaxWidth()) {
                    Text("Search real faculty directly from OpenAlex (e.g., \"University of Toronto\", \"ETH Zurich\", \"climate finance\"). Emails are shown ONLY if publicly listed on ORCID v3.0 or saved by you.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            state.profResults.forEach { p ->
                ProfessorCard(
                    prof = p,
                    isShortlisted = state.shortlistedProfessors.any { it.id == p.id },
                    onToggleShortlist = { vm.toggleShortlist(p) },
                    onEdit = { editingProf = p },
                    onOpenUrl = { openExternalUrl(ctx, it) }
                )
            }
        } else if (tab == 1) {
            if (state.shortlistedProfessors.isEmpty()) {
                IntelCard(Modifier.fillMaxWidth()) {
                    Text("No professors shortlisted yet. Search via OpenAlex and tap Shortlist to automatically fetch their 5 most recent papers.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            state.shortlistedProfessors.forEach { p ->
                ProfessorCard(
                    prof = p,
                    isShortlisted = true,
                    onToggleShortlist = { vm.toggleShortlist(p) },
                    onEdit = { editingProf = p },
                    onOpenUrl = { openExternalUrl(ctx, it) },
                    showPapers = true
                )
            }
        } else {
            // AI Publication Matcher Tab
            val profs = state.shortlistedProfessors
            val docs = state.vaultDocs
            var selectedProfIdx by remember { mutableIntStateOf(0) }
            var selectedDocIdx by remember { mutableIntStateOf(0) }
            val mw = state.matchWeights

            IntelCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = intel.ai)
                    Text("Explainable AI Publication Matcher", style = MaterialTheme.typography.titleMedium)
                    ProvenanceBadge(Provenance.AI_GENERATED)
                }
                Spacer(Modifier.height(8.dp))
                Text("Select Shortlisted Professor:", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    profs.forEachIndexed { idx, p ->
                        FilterChip(selected = selectedProfIdx == idx, onClick = { selectedProfIdx = idx }, label = { Text(p.name) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Select Vault Document:", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    docs.forEachIndexed { idx, d ->
                        FilterChip(selected = selectedDocIdx == idx, onClick = { selectedDocIdx = idx }, label = { Text(d.title.take(26)) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                WeightSliderRow("Topic Overlap", mw.topicOverlap) { vm.updateMatchWeights(mw.copy(topicOverlap = it)) }
                WeightSliderRow("Methodology", mw.methodologyFit) { vm.updateMatchWeights(mw.copy(methodologyFit = it)) }
                WeightSliderRow("Data Fit", mw.dataAlignment) { vm.updateMatchWeights(mw.copy(dataAlignment = it)) }
                WeightSliderRow("Recency", mw.publicationRecency) { vm.updateMatchWeights(mw.copy(publicationRecency = it)) }
                WeightSliderRow("Funding Signal", mw.fundingSignal) { vm.updateMatchWeights(mw.copy(fundingSignal = it)) }
                WeightSliderRow("Capacity", mw.supervisionCapacity) { vm.updateMatchWeights(mw.copy(supervisionCapacity = it)) }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val p = profs.getOrNull(selectedProfIdx)
                        val d = docs.getOrNull(selectedDocIdx)
                        if (p != null && d != null) vm.runAiPublicationMatch(p, d)
                        else vm.showToast("Shortlist a professor and add a vault doc first")
                    },
                    enabled = !state.isMatching,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isMatching) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else Text("Run Explainable AI Matching")
                }
            }

            state.matchResults.forEach { res ->
                IntelCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(res.professorName, style = MaterialTheme.typography.titleMedium)
                            Text("vs. ${res.docTitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill("${res.score}/100", intel.ai, intel.aiContainer)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Suggested PhD Title: ${res.suggestedPhdTitle}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text("Shared Topics: ${res.sharedTopics.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    Text("Shared Methods: ${res.sharedMethods.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    Text("Research Gaps: ${res.researchGaps.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall, color = intel.sample)
                    Spacer(Modifier.height(4.dp))
                    Text(res.rationale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    editingProf?.let { prof ->
        var em by remember { mutableStateOf(prof.verifiedEmails.firstOrNull()?.address.orEmpty()) }
        var link by remember { mutableStateOf(prof.facultyPageUrl) }
        var note by remember { mutableStateOf(prof.userEditedNote) }
        AlertDialog(
            onDismissRequest = { editingProf = null },
            title = { Text("Add / Edit Email & Link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(prof.name, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(em, { em = it }, label = { Text("Verified Email (User Saved)") }, singleLine = true)
                    OutlinedTextField(link, { link = it }, label = { Text("Official Faculty Page URL") }, singleLine = true)
                    OutlinedTextField(note, { note = it }, label = { Text("Notes") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.saveProfEmailAndLink(prof.id, em, link, note)
                    editingProf = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingProf = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfessorCard(
    prof: ProfessorRecord,
    isShortlisted: Boolean,
    onToggleShortlist: () -> Unit,
    onEdit: () -> Unit,
    onOpenUrl: (String) -> Unit,
    showPapers: Boolean = false
) {
    val intel = LocalIntelColors.current
    IntelCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    prof.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text("${prof.institutionName} (${prof.countryCode})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${prof.worksCount} works • ${prof.citedByCount} citations", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, "Add or Edit Email & Link") }
                IconButton(onClick = onToggleShortlist) {
                    Icon(
                        if (isShortlisted) Icons.Outlined.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                        "Toggle Shortlist",
                        tint = if (isShortlisted) intel.live else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (prof.verifiedEmails.isNotEmpty()) {
            prof.verifiedEmails.forEach { ve ->
                StatusPill("${ve.address} • ${ve.kind}", intel.live, intel.liveContainer, Modifier.padding(bottom = 4.dp))
            }
        } else {
            Text(
                if (prof.orcidChecked) "No public ORCID email listed — check official faculty page or add manually." else "Checking ORCID public records...",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (prof.topTopics.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text("Topics: ${prof.topTopics.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (prof.facultyPageUrl.isNotBlank()) OutlinedButton(onClick = { onOpenUrl(prof.facultyPageUrl) }) { Text("Univ. Page") }
            OutlinedButton(onClick = { onOpenUrl(prof.googleScholarUrl) }) { Text("Scholar") }
            if (prof.orcidUrl.isNotBlank()) OutlinedButton(onClick = { onOpenUrl(prof.orcidUrl) }) { Text("ORCID") }
            OutlinedButton(onClick = { onOpenUrl(prof.openAlexUrl) }) { Text("OpenAlex") }
        }
        if (showPapers && prof.recentPapers.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = intel.cardBorder)
            Spacer(Modifier.height(6.dp))
            Text("5 Most Recent OpenAlex Papers", style = MaterialTheme.typography.labelLarge)
            prof.recentPapers.forEach { paper ->
                Text("• (${paper.year}) ${paper.title} [${paper.citedBy} cites]", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}
