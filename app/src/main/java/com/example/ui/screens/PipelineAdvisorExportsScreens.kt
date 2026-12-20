package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.PIPELINE_STAGES
import com.example.core.Provenance
import com.example.data.AnalyticsEngine
import com.example.data.ReferenceDatasets
import com.example.ui.components.IntelCard
import com.example.ui.components.ModuleHeader
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.SearchFallbackBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalIntelColors
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WorkspaceUiState
import kotlin.math.roundToInt

@Composable
fun PipelineAndDevScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val intel = LocalIntelColors.current
    var newTitle by remember { mutableStateOf("") }
    var newUni by remember { mutableStateOf("") }
    var newCc by remember { mutableStateOf("DE") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "Pipeline & Academic Dev",
            subtitle = "15-stage application tracker, milestone sliders & AI 90-day roadmap",
            provenance = if (state.sampleDataEnabled) Provenance.SAMPLE_DATA else Provenance.VERIFIED_REF
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        // Add Quick Pipeline Item
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Add Application to 15-Stage Pipeline", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(newTitle, { newTitle = it }, label = { Text("Program / Fellowship") }, modifier = Modifier.weight(1.2f), singleLine = true)
                OutlinedTextField(newCc, { newCc = it.uppercase() }, label = { Text("CC") }, modifier = Modifier.width(68.dp), singleLine = true)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newUni, { newUni = it }, label = { Text("University") }, modifier = Modifier.weight(1f), singleLine = true)
                Button(onClick = {
                    if (newTitle.isNotBlank() && newUni.isNotBlank()) {
                        vm.addToPipeline(newTitle.trim(), newUni.trim(), newCc.trim())
                        newTitle = ""; newUni = ""
                    }
                }) { Text("Add") }
            }
        }

        state.pipeline.forEach { item ->
            IntelCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        Text("${item.university} (${item.countryCode}) • Due ${item.deadline}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { vm.deletePipelineItem(item.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, "Delete pipeline item", tint = intel.danger)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PIPELINE_STAGES.forEachIndexed { idx, stg ->
                        FilterChip(
                            selected = item.stageIndex == idx,
                            onClick = { vm.updatePipelineItem(item.copy(stageIndex = idx)) },
                            label = { Text(stg) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    item.notes,
                    { vm.updatePipelineItem(item.copy(notes = it)) },
                    label = { Text("Stage Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        // Academic Development Centre
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Academic Development Centre", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            state.milestones.forEach { m ->
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${m.title} (${m.category})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text("${m.progressPct}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = m.progressPct.toFloat(),
                        onValueChange = { vm.updateMilestone(m.id, it.roundToInt()) },
                        valueRange = 0f..100f
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(onClick = { vm.generate90DayRoadmap() }, enabled = !state.isGeneratingRoadmap, modifier = Modifier.fillMaxWidth()) {
                if (state.isGeneratingRoadmap) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else { Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Generate AI 90-Day Roadmap") }
            }
            if (state.aiRoadmap90.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                ProvenanceBadge(Provenance.AI_GENERATED)
                Spacer(Modifier.height(4.dp))
                Text(state.aiRoadmap90, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun AiAdvisorScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val ctx = LocalContext.current
    val intel = LocalIntelColors.current
    var input by remember { mutableStateOf("") }

    val dailyTxtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(state.dailyReport.toByteArray()) }
            vm.showToast("Exported Daily Report (.txt)")
        }
    }
    val weeklyTxtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(state.weeklyReport.toByteArray()) }
            vm.showToast("Exported Weekly Review (.txt)")
        }
    }

    val quickPrompts = listOf(
        "Compare my top 3 countries for family PR speed",
        "Which 2027 scholarships should I prioritize first?",
        "How should I sequence cold emails to supervisors?"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "AI Advisor & Briefings",
            subtitle = "Context-aware Gemini advisor + 10-point daily & weekly briefings",
            provenance = Provenance.AI_GENERATED
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        // Quick-start prompt pills
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            quickPrompts.forEach { qp ->
                FilterChip(selected = false, onClick = { vm.sendAdvisorMessage(qp) }, label = { Text(qp) })
            }
        }

        // Chat History Card
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Personal PhD & Family Advisor", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (state.chatMessages.isEmpty()) {
                Text("Ask anything grounded in your applicant profile, family matrix, weighted countries, shortlist, and pipeline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                state.chatMessages.forEach { msg ->
                    Surface(
                        color = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(if (msg.isUser) "You • ${msg.timestamp}" else "Advisor • ${msg.timestamp}", style = MaterialTheme.typography.labelSmall, color = if (msg.isError) intel.danger else MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(2.dp))
                            Text(msg.text.ifBlank { "Thinking..." }, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(input, { input = it }, label = { Text("Ask your AI advisor...") }, modifier = Modifier.weight(1f), singleLine = true)
                Button(
                    onClick = {
                        if (input.isNotBlank()) { vm.sendAdvisorMessage(input); input = "" }
                    },
                    enabled = !state.isAdvisorBusy
                ) {
                    if (state.isAdvisorBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else Icon(Icons.Outlined.Send, "Send")
                }
            }
        }

        // Daily & Weekly Briefings
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Executive Briefings", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.generateDailyReport() }, enabled = !state.isGeneratingReport, modifier = Modifier.weight(1f)) {
                    Text("10-Pt Daily Report")
                }
                OutlinedButton(onClick = { vm.generateWeeklyReport() }, enabled = !state.isGeneratingReport, modifier = Modifier.weight(1f)) {
                    Text("Weekly Review")
                }
            }
            if (state.dailyReport.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Daily Report", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { dailyTxtLauncher.launch("phd_daily_report.txt") }) { Text("Export .txt") }
                }
                Text(state.dailyReport, style = MaterialTheme.typography.bodySmall)
            }
            if (state.weeklyReport.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Weekly Review", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { weeklyTxtLauncher.launch("phd_weekly_review.txt") }) { Text("Export .txt") }
                }
                Text(state.weeklyReport, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun ExportsSourcesTestsScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val ctx = LocalContext.current
    val intel = LocalIntelColors.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val scored = AnalyticsEngine.scoreCountries(ReferenceDatasets.countries, state.decisionWeights)

    val countriesCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(AnalyticsEngine.exportCountriesCsv(scored).toByteArray()) }; vm.showToast("Exported Country Comparison CSV") }
    }
    val pipelineCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(AnalyticsEngine.exportPipelineCsv(state.pipeline).toByteArray()) }; vm.showToast("Exported Pipeline CSV") }
    }
    val jsonBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportWorkspaceJson().toByteArray()) }; vm.showToast("Exported Full Workspace JSON") }
    }
    val jsonImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                vm.restoreFromJson(raw)
                vm.showToast("Restored workspace JSON backup")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "Exports, Sources & Tests",
            subtitle = "Backup center, live source health monitor & automated diagnostic suite",
            provenance = Provenance.VERIFIED_REF
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        // Export Center
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Export & Backup Center", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { countriesCsv.launch("phd_countries_17.csv") }, modifier = Modifier.weight(1f)) { Text("Countries CSV") }
                OutlinedButton(onClick = { pipelineCsv.launch("phd_pipeline.csv") }, modifier = Modifier.weight(1f)) { Text("Pipeline CSV") }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { jsonBackup.launch("phd_workspace_backup.json") }, modifier = Modifier.weight(1f)) { Text("Backup JSON") }
                OutlinedButton(onClick = { jsonImport.launch(arrayOf("application/json", "text/*")) }, modifier = Modifier.weight(1f)) { Text("Restore JSON") }
            }
            Spacer(Modifier.height(6.dp))
            Button(onClick = { AnalyticsEngine.printCvToPdf(ctx, state.academicCv) }, modifier = Modifier.fillMaxWidth()) {
                Text("Print / Save A4 Academic CV (PDF)")
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = { vm.toggleCloudAuth(true) }, modifier = Modifier.fillMaxWidth()) {
                Text("Cloud Sync Settings (${state.cloudSyncStatus})")
            }
        }

        // Source Health Monitor
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Source Health Monitor", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            state.apiHealth.forEachIndexed { idx, h ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(h.service, style = MaterialTheme.typography.titleSmall)
                        Text("${h.lastChecked}${h.latencyMs?.let { " • ${it}ms" } ?: ""}${if (h.detail.isNotBlank()) " • ${h.detail}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val ok = h.status == "OK" || h.status == "Ready"
                    StatusPill(h.status, if (ok) intel.live else intel.sample, if (ok) intel.liveContainer else intel.sampleContainer)
                }
                if (idx < state.apiHealth.lastIndex) HorizontalDivider(color = intel.cardBorder)
            }
        }

        // Automated Self-Test Suite
        IntelCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Automated System Self-Test Suite", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { vm.runSelfTestSuite() }, enabled = !state.isRunningSelfTests) {
                    if (state.isRunningSelfTests) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else { Icon(Icons.Outlined.PlayArrow, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Run") }
                }
            }
            Spacer(Modifier.height(6.dp))
            if (state.selfTestResults.isEmpty()) {
                Text("Tests live OpenAlex, Crossref, FX Rates, Weighted Country Scoring, and Family Age Math with latency in ms.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                state.selfTestResults.forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(if (r.passed) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline, null, tint = if (r.passed) intel.live else intel.danger, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(r.name, style = MaterialTheme.typography.titleSmall)
                                Text(r.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text("${r.latencyMs}ms", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Privacy Control
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Privacy & Data Control", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("Clear all local workspace profiles, vault documents, pipeline records, and shortlisted professors.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { showClearConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = intel.danger),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear Workspace Data")
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Local Workspace?") },
            text = { Text("This removes your saved local profile, vault documents, shortlisted faculty, and pipeline. Export a JSON backup first if needed.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = intel.danger),
                    onClick = { vm.clearAllWorkspaceData(); showClearConfirm = false }
                ) { Text("Clear Everything") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } }
        )
    }
}
