package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CvTemplate
import com.example.core.Provenance
import com.example.data.AnalyticsEngine
import com.example.data.ReferenceDatasets
import com.example.ui.components.IntelCard
import com.example.ui.components.ModuleHeader
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.SearchFallbackBanner
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.LocalIntelColors
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WorkspaceUiState

@Composable
fun ProfileAndFamilyScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val ctx = LocalContext.current
    val intel = LocalIntelColors.current
    var newChildName by remember { mutableStateOf("") }
    var newChildDob by remember { mutableStateOf("2022-05-01") }
    var newDocTitle by remember { mutableStateOf("") }
    var newDocBody by remember { mutableStateOf("") }

    // Zero-permission SAF Document Picker for .txt/.md/.json/.csv
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (text.isNotBlank()) {
                    vm.addVaultDoc(uri.lastPathSegment?.substringAfterLast("/") ?: "Uploaded Document", "Uploaded File", text.take(12_000))
                }
            }.onFailure {
                vm.showToast("Could not read file")
            }
        }
    }

    val country = ReferenceDatasets.countryByCode(state.selectedCountryCode)
    val ageRows = remember(state.applicant, state.spouse, state.children, state.selectedCountryCode) {
        AnalyticsEngine.calculateFamilyAgeMatrix(state.applicant, state.spouse, state.children, country)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "Profile & Family Matrix",
            subtitle = "Applicant, spouse, dependants, milestone age matrix & document vault",
            provenance = if (state.sampleDataEnabled) Provenance.SAMPLE_DATA else Provenance.VERIFIED_REF
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        // Applicant Form
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Primary Applicant", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            val a = state.applicant
            OutlinedTextField(a.fullName, { vm.updateApplicant(a.copy(fullName = it)) }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(a.dob, { vm.updateApplicant(a.copy(dob = it)) }, label = { Text("DOB (YYYY-MM-DD)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(a.citizenship, { vm.updateApplicant(a.copy(citizenship = it)) }, label = { Text("Citizenship") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(a.degree, { vm.updateApplicant(a.copy(degree = it)) }, label = { Text("Highest Qualification") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(a.institution, { vm.updateApplicant(a.copy(institution = it)) }, label = { Text("University") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(a.gpa, { vm.updateApplicant(a.copy(gpa = it)) }, label = { Text("GPA") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(a.englishTest, { vm.updateApplicant(a.copy(englishTest = it)) }, label = { Text("English Score") }, modifier = Modifier.weight(1.4f), singleLine = true)
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(a.researchInterests, { vm.updateApplicant(a.copy(researchInterests = it)) }, label = { Text("Research Interests") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(a.technicalSkills, { vm.updateApplicant(a.copy(technicalSkills = it)) }, label = { Text("Technical & Empirical Skills") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        }

        // Spouse Form
        IntelCard(Modifier.fillMaxWidth()) {
            val s = state.spouse
            Text("Spouse / Partner", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(s.fullName, { vm.updateSpouse(s.copy(fullName = it)) }, label = { Text("Name") }, modifier = Modifier.weight(1.2f), singleLine = true)
                OutlinedTextField(s.dob, { vm.updateSpouse(s.copy(dob = it)) }, label = { Text("DOB") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(s.qualification, { vm.updateSpouse(s.copy(qualification = it)) }, label = { Text("Qualification") }, modifier = Modifier.weight(1.4f), singleLine = true)
                OutlinedTextField(s.englishScore, { vm.updateSpouse(s.copy(englishScore = it)) }, label = { Text("English") }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }

        // Children / Dependants
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Children / Dependants (${state.children.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            state.children.forEach { ch ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ch.name, style = MaterialTheme.typography.titleSmall)
                        Text("DOB: ${ch.dob} • ${ch.stage}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { vm.removeChild(ch.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove dependant", tint = intel.danger)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newChildName, { newChildName = it }, label = { Text("Name") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(newChildDob, { newChildDob = it }, label = { Text("DOB") }, modifier = Modifier.weight(1f), singleLine = true)
                IconButton(onClick = {
                    if (newChildName.isNotBlank()) {
                        vm.addChild(newChildName.trim(), newChildDob.trim(), "Dependent")
                        newChildName = ""
                    }
                }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Child", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Automatic Family Milestone Age Matrix
        IntelCard(Modifier.fillMaxWidth()) {
            Text("Family Milestone Age Matrix — ${country.name}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ReferenceDatasets.countries.forEach { c ->
                    FilterChip(selected = state.selectedCountryCode == c.code, onClick = { vm.setSelectedCountry(c.code) }, label = { Text(c.code) })
                }
            }
            Spacer(Modifier.height(8.dp))
            ageRows.forEachIndexed { idx, row ->
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(row.milestone, style = MaterialTheme.typography.titleSmall)
                        Text("~${row.targetYear}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        row.ages.joinToString("  •  ") { "${it.first}: ${it.second}" },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (idx < ageRows.lastIndex) HorizontalDivider(color = intel.cardBorder)
            }
        }

        // Academic Document Vault
        IntelCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Academic Document Vault (${state.vaultDocs.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { docPicker.launch(arrayOf("text/*", "application/json")) }) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Upload")
                }
            }
            Spacer(Modifier.height(8.dp))
            state.vaultDocs.forEach { doc ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(doc.title, style = MaterialTheme.typography.titleSmall)
                            Text("${doc.category} • ${doc.content.length} chars • ${doc.updatedAt}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { vm.deleteVaultDoc(doc.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete document", tint = intel.danger)
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = intel.cardBorder)
            OutlinedTextField(newDocTitle, { newDocTitle = it }, label = { Text("Paste CV / Proposal Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(newDocBody, { newDocBody = it }, label = { Text("Paste abstract, proposal, or CV text") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (newDocTitle.isNotBlank() && newDocBody.isNotBlank()) {
                        vm.addVaultDoc(newDocTitle.trim(), "Pasted Proposal", newDocBody.trim())
                        newDocTitle = ""; newDocBody = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Text to Vault")
            }
        }
    }
}

@Composable
fun AcademicCvMakerScreen(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var targetCountry by remember { mutableStateOf(ReferenceDatasets.countryByCode(state.selectedCountryCode).name) }
    var targetField by remember { mutableStateOf("Empirical Finance / Economics") }
    val cv = state.academicCv

    val texLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-tex")) { uri ->
        if (uri != null) {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(AnalyticsEngine.exportCvLatex(cv).toByteArray()) }
            vm.showToast("Exported LaTeX (.tex)")
        }
    }
    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/msword")) { uri ->
        if (uri != null) {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(AnalyticsEngine.exportCvWordHtml(cv).toByteArray()) }
            vm.showToast("Exported Word (.doc)")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleHeader(
            title = "Academic CV Maker",
            subtitle = "3 templates, live A4 preview, AI tailor & LaTeX / Word / PDF exports",
            provenance = Provenance.VERIFIED_REF
        )
        SearchFallbackBanner(state.globalSearchQuery, vm::clearGlobalSearch)

        // Template Picker & Sync
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CvTemplate.entries.forEach { t ->
                FilterChip(selected = cv.template == t, onClick = { vm.setCvTemplate(t) }, label = { Text(t.label) })
            }
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.syncCvFromProfile() }) {
                Icon(Icons.Outlined.Sync, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Sync Profile")
            }
            OutlinedButton(onClick = { vm.addVaultDoc("CV — ${cv.headerName.ifBlank { "Candidate" }}", "Academic CV", AnalyticsEngine.exportCvPlainText(cv)) }) {
                Text("Save to Vault")
            }
            OutlinedButton(onClick = { texLauncher.launch("academic_cv.tex") }) { Text(".tex") }
            OutlinedButton(onClick = { docLauncher.launch("academic_cv.doc") }) { Text(".doc") }
            OutlinedButton(onClick = { AnalyticsEngine.printCvToPdf(ctx, cv) }) {
                Icon(Icons.Outlined.Print, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("PDF")
            }
            OutlinedButton(onClick = {
                copyToClipboard(ctx, "Academic CV", AnalyticsEngine.exportCvPlainText(cv))
                vm.showToast("Copied plain-text CV")
            }) {
                Icon(Icons.Outlined.ContentCopy, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Copy")
            }
        }

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Form Editor") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Live A4 Preview") })
        }

        if (tab == 0) {
            IntelCard(Modifier.fillMaxWidth()) {
                OutlinedTextField(cv.headerName, { vm.updateCv(cv.copy(headerName = it)) }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(cv.headerTitle, { vm.updateCv(cv.copy(headerTitle = it)) }, label = { Text("Academic Headline") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(cv.headerContact, { vm.updateCv(cv.copy(headerContact = it)) }, label = { Text("Contact (Email • Phone • Country)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(cv.headerLinks, { vm.updateCv(cv.copy(headerLinks = it)) }, label = { Text("ORCID / Scholar / Website Links") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(cv.researchProfile, { vm.updateCv(cv.copy(researchProfile = it)) }, label = { Text("Research Profile") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(cv.education, { vm.updateCv(cv.copy(education = it)) }, label = { Text("Education") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(cv.publications, { vm.updateCv(cv.copy(publications = it)) }, label = { Text("Publications & Working Papers") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(cv.experience, { vm.updateCv(cv.copy(experience = it)) }, label = { Text("Research & Professional Experience") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(cv.awards, { vm.updateCv(cv.copy(awards = it)) }, label = { Text("Awards & Scholarships") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(cv.skillsAndReferees, { vm.updateCv(cv.copy(skillsAndReferees = it)) }, label = { Text("Skills & Academic Referees") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }

            IntelCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = LocalIntelColors.current.ai)
                    Text("AI Tailor & Polish", style = MaterialTheme.typography.titleMedium)
                    ProvenanceBadge(Provenance.AI_GENERATED)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(targetCountry, { targetCountry = it }, label = { Text("Target Country") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(targetField, { targetField = it }, label = { Text("Field") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.tailorCvWithAi(targetCountry, targetField) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Tailor CV with Gemini")
                }
                if (cv.aiTailoredNotes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(cv.aiTailoredNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else {
            // Live A4 White Paper Preview
            val paperFont = when (cv.template) {
                CvTemplate.HARVARD -> FontFamily.Serif
                CvTemplate.EUROPEAN -> FontFamily.SansSerif
                CvTemplate.LATEX -> FontFamily.Monospace
            }
            val accent = when (cv.template) {
                CvTemplate.HARVARD -> Color(0xFF0F172A)
                CvTemplate.EUROPEAN -> Color(0xFF0369A1)
                CvTemplate.LATEX -> Color(0xFF1E293B)
            }
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(cv.headerName.ifBlank { "Academic Candidate" }, fontFamily = paperFont, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent)
                    Text(cv.headerTitle, fontFamily = paperFont, fontSize = 12.sp, color = Color(0xFF334155))
                    Text(listOf(cv.headerContact, cv.headerLinks).filter { it.isNotBlank() }.joinToString("\n"), fontFamily = paperFont, fontSize = 10.sp, color = Color(0xFF475569))
                    HorizontalDivider(color = accent, thickness = 1.5.dp)
                    CvPreviewSection("RESEARCH PROFILE", cv.researchProfile, paperFont, accent)
                    CvPreviewSection("EDUCATION", cv.education, paperFont, accent)
                    CvPreviewSection("PUBLICATIONS & WORKING PAPERS", cv.publications, paperFont, accent)
                    CvPreviewSection("RESEARCH & PROFESSIONAL EXPERIENCE", cv.experience, paperFont, accent)
                    CvPreviewSection("AWARDS & SCHOLARSHIPS", cv.awards, paperFont, accent)
                    CvPreviewSection("SKILLS & REFEREES", cv.skillsAndReferees, paperFont, accent)
                }
            }
        }
    }
}

@Composable
private fun CvPreviewSection(title: String, body: String, font: FontFamily, accent: Color) {
    if (body.isBlank()) return
    Column {
        Text(title, fontFamily = font, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent)
        HorizontalDivider(color = Color(0xFFCBD5E1), modifier = Modifier.padding(vertical = 2.dp))
        Text(body, fontFamily = font, fontSize = 10.sp, color = Color(0xFF1E293B), lineHeight = 14.sp)
    }
}
