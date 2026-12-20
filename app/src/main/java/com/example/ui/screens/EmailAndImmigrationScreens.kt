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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.core.CORRESPONDENCE_STAGES
import com.example.core.EMAIL_DRAFT_TYPES
import com.example.core.Provenance
import com.example.data.PolicyAndPrDatasets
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

@Composable
fun AiEmailStudioScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val ctx = LocalContext.current
    val intel = LocalIntelColors.current
    var profIdx by remember { mutableIntStateOf(0) }
    var typeIdx by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "AI Email Studio",
            subtitle = "8 academic correspondence templates with Manual Approval Gate",
            provenance = Provenance.AI_GENERATED
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        IntelCard(Modifier.fillMaxWidth()) {
            Text("Generate Grounded Draft", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            if (state.shortlistedProfessors.isEmpty()) {
                Text("Shortlist a professor in Module 6 first so emails are grounded strictly in their real OpenAlex papers.", style = MaterialTheme.typography.bodySmall, color = intel.sample)
            } else {
                Text("Recipient Professor:", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.shortlistedProfessors.forEachIndexed { idx, p ->
                        FilterChip(selected = profIdx == idx, onClick = { profIdx = idx }, label = { Text(p.name) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Email Type (8 Templates):", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EMAIL_DRAFT_TYPES.forEachIndexed { idx, t ->
                        FilterChip(selected = typeIdx == idx, onClick = { typeIdx = idx }, label = { Text(t.take(22)) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val p = state.shortlistedProfessors.getOrNull(profIdx)
                        if (p != null) vm.draftEmailWithAi(p, EMAIL_DRAFT_TYPES[typeIdx])
                    },
                    enabled = !state.isDraftingEmail,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isDraftingEmail) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else { Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Draft with Gemini AI") }
                }
            }
        }

        state.emailDrafts.forEach { d ->
            IntelCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(d.professorName, style = MaterialTheme.typography.titleMedium)
                        Text(d.emailType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { vm.deleteEmailDraft(d.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, "Delete Draft", tint = intel.danger)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (d.recipientEmail.isNotBlank()) "Verified Recipient: ${d.recipientEmail}" else "No verified email yet — add via Professors tab before mailing.",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (d.recipientEmail.isNotBlank()) intel.live else intel.sample
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(d.subject, { vm.updateEmailDraft(d.copy(subject = it)) }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(d.body, { vm.updateEmailDraft(d.copy(body = it)) }, label = { Text("Body") }, modifier = Modifier.fillMaxWidth(), minLines = 5)
                Spacer(Modifier.height(6.dp))

                Text("Correspondence Stage (10 Stages):", style = MaterialTheme.typography.labelSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CORRESPONDENCE_STAGES.forEach { stg ->
                        FilterChip(selected = d.stage == stg, onClick = { vm.updateEmailDraft(d.copy(stage = stg)) }, label = { Text(stg) })
                    }
                }

                Spacer(Modifier.height(6.dp))
                // Mandatory Manual Approval Checkbox Gate
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = d.manuallyApproved,
                        onCheckedChange = { checked ->
                            vm.updateEmailDraft(d.copy(manuallyApproved = checked, stage = if (checked) "Approved" else "Awaiting Approval"))
                        }
                    )
                    Text(
                        "Manual Approval Gate: I verified the email address, faculty links, and cited papers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (d.manuallyApproved) intel.live else intel.sample
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = d.manuallyApproved,
                        onClick = {
                            copyToClipboard(ctx, "Email Draft", "Subject: ${d.subject}\n\n${d.body}")
                            vm.showToast("Approved email copied")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Approved")
                    }
                    OutlinedButton(
                        enabled = d.manuallyApproved && d.recipientEmail.isNotBlank(),
                        onClick = { openMailTo(ctx, d.recipientEmail, d.subject, d.body) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Email, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open Mail App")
                    }
                }
            }
        }
    }
}

@Composable
fun ImmigrationIntelScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val ctx = LocalContext.current
    val intel = LocalIntelColors.current
    var countryFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var newAlertKeyword by remember { mutableStateOf("") }

    val selectedCountry = ReferenceDatasets.countryByCode(if (countryFilter == "ALL") state.selectedCountryCode else countryFilter)
    val filtered = PolicyAndPrDatasets.policies.filter { p ->
        (countryFilter == "ALL" || p.countryCode == countryFilter) &&
            (statusFilter == "ALL" || p.status == statusFilter)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "Immigration Intelligence",
            subtitle = "Statutory rules vs. proposed legislation across all 17 countries",
            provenance = Provenance.VERIFIED_REF
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = countryFilter == "ALL", onClick = { countryFilter = "ALL" }, label = { Text("ALL (17)") })
            ReferenceDatasets.countries.forEach { c ->
                FilterChip(selected = countryFilter == c.code, onClick = { countryFilter = c.code; vm.setSelectedCountry(c.code) }, label = { Text(c.code) })
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL", "Effective Rule", "Proposed Legislation").forEach { st ->
                FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
            }
        }

        // Statutory Visa & Family Snapshot Card
        IntelCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Statutory Snapshot — ${selectedCountry.name}", style = MaterialTheme.typography.titleMedium)
                ProvenanceBadge(Provenance.VERIFIED_REF)
            }
            Spacer(Modifier.height(6.dp))
            Text("Visa Summary: ${selectedCountry.visaSummary}", style = MaterialTheme.typography.bodySmall)
            Text("Spouse Work Right: ${selectedCountry.spouseWorkRight}", style = MaterialTheme.typography.bodySmall, color = intel.live)
            Text("Children Schooling: ${selectedCountry.childSchooling}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { vm.generateFamilyImpactBrief(selectedCountry) },
                enabled = !state.isGeneratingBrief,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isGeneratingBrief) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text("Generate AI Family Impact Brief")
            }
            if (state.aiImmigrationBrief.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                ProvenanceBadge(Provenance.AI_GENERATED)
                Spacer(Modifier.height(4.dp))
                Text(state.aiImmigrationBrief, style = MaterialTheme.typography.bodySmall)
            }
        }

        filtered.forEach { p ->
            IntelCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text("${p.countryCode} • ${p.title}", style = MaterialTheme.typography.titleSmall)
                        Text("Effective: ${p.effectiveDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val isEff = p.status == "Effective Rule"
                    StatusPill(p.status, if (isEff) intel.live else intel.sample, if (isEff) intel.liveContainer else intel.sampleContainer)
                }
                Spacer(Modifier.height(6.dp))
                Text("Previous: ${p.previousRule}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("New Rule: ${p.newRule}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = intel.cardBorder)
                Spacer(Modifier.height(6.dp))
                Text("PhD Student: ${p.phdImpact}", style = MaterialTheme.typography.bodySmall)
                Text("Spouse: ${p.spouseImpact}", style = MaterialTheme.typography.bodySmall)
                Text("Children: ${p.childImpact}", style = MaterialTheme.typography.bodySmall)
                Text("PR Impact: ${p.prImpact}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { openExternalUrl(ctx, p.sourceUrl) }) {
                    Text("Official Gov Portal")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Outlined.OpenInNew, null, Modifier.size(14.dp))
                }
            }
        }

        // Alert Rules
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Change Detection Alert Rules", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            state.alertRules.forEach { rule ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${rule.countryCode}: ${rule.keyword}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = rule.enabled, onCheckedChange = { vm.toggleAlertRule(rule.id) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newAlertKeyword, { newAlertKeyword = it }, label = { Text("Add keyword alert...") }, modifier = Modifier.weight(1f), singleLine = true)
                Button(onClick = {
                    if (newAlertKeyword.isNotBlank()) {
                        vm.addAlertRule(selectedCountry.code, newAlertKeyword.trim())
                        newAlertKeyword = ""
                    }
                }) { Text("Add") }
            }
        }
    }
}
