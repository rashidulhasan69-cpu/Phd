package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ModuleId
import com.example.core.Provenance
import com.example.core.configureAppCheck
import com.example.ui.components.StatusPill
import com.example.ui.screens.AcademicCvMakerScreen
import com.example.ui.screens.AiAdvisorScreen
import com.example.ui.screens.AiEmailStudioScreen
import com.example.ui.screens.CloudSyncDialog
import com.example.ui.screens.CountriesAndRankingsScreen
import com.example.ui.screens.ExecutiveDashboardScreen
import com.example.ui.screens.ExportsSourcesTestsScreen
import com.example.ui.screens.FamilyFinanceScreen
import com.example.ui.screens.ImmigrationIntelScreen
import com.example.ui.screens.NotificationsDialog
import com.example.ui.screens.PhdOpportunitiesScreen
import com.example.ui.screens.PipelineAndDevScreen
import com.example.ui.screens.PrForecastScreen
import com.example.ui.screens.ProfessorsAndMatcherScreen
import com.example.ui.screens.ProfileAndFamilyScreen
import com.example.ui.theme.LocalIntelColors
import com.example.ui.theme.PhdIntelTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WorkspaceUiState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val state by vm.state.collectAsStateWithLifecycle()
            PhdIntelTheme(darkTheme = state.darkTheme) {
                PhdIntelApp(state = state, vm = vm)
            }
        }
    }
}

private fun iconForModule(m: ModuleId): ImageVector = when (m) {
    ModuleId.DASHBOARD -> Icons.Outlined.Dashboard
    ModuleId.COUNTRIES -> Icons.Outlined.Public
    ModuleId.IMMIGRATION -> Icons.Outlined.Gavel
    ModuleId.PR_FORECAST -> Icons.Outlined.Assessment
    ModuleId.PROFILE -> Icons.Outlined.FamilyRestroom
    ModuleId.CV_MAKER -> Icons.Outlined.Description
    ModuleId.OPPORTUNITIES -> Icons.Outlined.School
    ModuleId.PROFESSORS -> Icons.Outlined.Science
    ModuleId.EMAIL_STUDIO -> Icons.Outlined.Email
    ModuleId.FINANCE -> Icons.Outlined.AccountBalanceWallet
    ModuleId.PIPELINE -> Icons.Outlined.TrackChanges
    ModuleId.ADVISOR -> Icons.Outlined.AutoAwesome
    ModuleId.EXPORTS -> Icons.Outlined.Download
}

@Composable
private fun PhdIntelApp(
    state: WorkspaceUiState,
    vm: MainViewModel
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Return to Executive Dashboard on back press from secondary modules
    if (state.activeModule != ModuleId.DASHBOARD) {
        BackHandler { vm.selectModule(ModuleId.DASHBOARD) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isExpanded = maxWidth >= 840.dp

        val mainContent: @Composable (showMenuButton: Boolean) -> Unit = { showMenu ->
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopCommandBar(
                        state = state,
                        vm = vm,
                        showMenuButton = showMenu,
                        onMenuClick = { scope.launch { drawerState.open() } }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .navigationBarsPadding(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
                            when (state.activeModule) {
                                ModuleId.DASHBOARD -> ExecutiveDashboardScreen(state, vm)
                                ModuleId.PROFILE -> ProfileAndFamilyScreen(state, vm)
                                ModuleId.CV_MAKER -> AcademicCvMakerScreen(state, vm)
                                ModuleId.COUNTRIES -> CountriesAndRankingsScreen(state, vm)
                                ModuleId.OPPORTUNITIES -> PhdOpportunitiesScreen(state, vm)
                                ModuleId.PROFESSORS -> ProfessorsAndMatcherScreen(state, vm)
                                ModuleId.EMAIL_STUDIO -> AiEmailStudioScreen(state, vm)
                                ModuleId.IMMIGRATION -> ImmigrationIntelScreen(state, vm)
                                ModuleId.PR_FORECAST -> PrForecastScreen(state, vm)
                                ModuleId.FINANCE -> FamilyFinanceScreen(state, vm)
                                ModuleId.PIPELINE -> PipelineAndDevScreen(state, vm)
                                ModuleId.ADVISOR -> AiAdvisorScreen(state, vm)
                                ModuleId.EXPORTS -> ExportsSourcesTestsScreen(state, vm)
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }

                    // Toast Notification Banner
                    AnimatedVisibility(
                        visible = state.toastMessage != null,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                            .navigationBarsPadding()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.inverseSurface,
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 6.dp,
                            modifier = Modifier.clickable { vm.dismissToast() }
                        ) {
                            Text(
                                text = state.toastMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            Row(Modifier.fillMaxSize()) {
                SidebarContent(
                    active = state.activeModule,
                    onSelect = vm::selectModule,
                    onOpenCloud = { vm.toggleCloudAuth(true) },
                    modifier = Modifier
                        .width(248.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, LocalIntelColors.current.cardBorder)
                )
                Box(Modifier.weight(1f)) { mainContent(false) }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                        SidebarContent(
                            active = state.activeModule,
                            onSelect = { m ->
                                vm.selectModule(m)
                                scope.launch { drawerState.close() }
                            },
                            onOpenCloud = {
                                scope.launch { drawerState.close() }
                                vm.toggleCloudAuth(true)
                            }
                        )
                    }
                }
            ) {
                mainContent(true)
            }
        }
    }

    if (state.showNotifications) {
        NotificationsDialog(
            notifications = state.notifications,
            onDismiss = { vm.toggleNotifications(false) }
        )
    }

    if (state.showCloudAuth) {
        CloudSyncDialog(
            state = state,
            vm = vm,
            onDismiss = { vm.toggleCloudAuth(false) }
        )
    }
}

@Composable
private fun SidebarContent(
    active: ModuleId,
    onSelect: (ModuleId) -> Unit,
    onOpenCloud: () -> Unit,
    modifier: Modifier = Modifier
) {
    val groups = remember { ModuleId.entries.groupBy { it.group } }
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text("PhD Intel Platform", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text("13 Research & PR Modules", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 6.dp), color = LocalIntelColors.current.cardBorder)
        groups.forEach { (groupName, modules) ->
            Text(
                groupName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp)
            )
            modules.forEach { mod ->
                NavigationDrawerItem(
                    label = {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(mod.title, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            if (mod.badge != null) {
                                Text(mod.badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    icon = { Icon(iconForModule(mod), contentDescription = mod.title, modifier = Modifier.size(18.dp)) },
                    selected = active == mod,
                    onClick = { onSelect(mod) },
                    modifier = Modifier.padding(vertical = 1.dp)
                )
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = LocalIntelColors.current.cardBorder)
        NavigationDrawerItem(
            label = { Text("Cloud Sync (Google)", style = MaterialTheme.typography.bodySmall) },
            icon = { Icon(Icons.Outlined.CloudSync, contentDescription = "Cloud Sync", modifier = Modifier.size(18.dp)) },
            selected = false,
            onClick = onOpenCloud
        )
    }
}

@Composable
private fun TopCommandBar(
    state: WorkspaceUiState,
    vm: MainViewModel,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit
) {
    val intel = LocalIntelColors.current
    val unread = state.notifications.count { !it.isRead }
    val hits = remember(state.globalSearchQuery, state.globalLiveInstitutions, state.shortlistedProfessors, state.pipeline) {
        vm.computeGlobalHits(state.globalSearchQuery)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(0.5.dp, intel.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (showMenuButton) {
                    IconButton(onClick = onMenuClick, modifier = Modifier.testTag("menu_button")) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Open navigation drawer")
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        state.activeModule.shortTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Text(
                        if (state.fxState.provenance == Provenance.LIVE_API) "FX LIVE • OpenAlex Ready" else "FX Ref • OpenAlex Ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.fxState.provenance == Provenance.LIVE_API) intel.live else intel.sample
                    )
                }

                // Sample Data ON/OFF quick pill
                FilterChip(
                    selected = state.sampleDataEnabled,
                    onClick = { vm.toggleSampleData(!state.sampleDataEnabled) },
                    label = { Text(if (state.sampleDataEnabled) "Demo: ON" else "Demo: OFF", style = MaterialTheme.typography.labelSmall) }
                )

                // Alerts Bell Drawer
                IconButton(onClick = { vm.toggleNotifications(true) }, modifier = Modifier.testTag("alerts_button")) {
                    BadgedBox(
                        badge = {
                            if (unread > 0) Badge { Text("$unread") }
                        }
                    ) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                    }
                }

                // Dark/Light Theme Toggle
                IconButton(onClick = vm::toggleTheme, modifier = Modifier.testTag("theme_toggle_button")) {
                    Icon(
                        if (state.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Toggle Dark or Light Theme"
                    )
                }
            }

            // Universal Live Search Bar
            OutlinedTextField(
                value = state.globalSearchQuery,
                onValueChange = vm::updateGlobalSearch,
                placeholder = { Text("Search universities (live), 17 countries, scholarships, policies...", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Global search", modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.isGlobalSearching) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(4.dp))
                        }
                        if (state.globalSearchQuery.isNotEmpty()) {
                            IconButton(onClick = vm::clearGlobalSearch) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.submitGlobalSearchEnter() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .testTag("global_search_input")
            )

            // Instant Categorized Dropdown
            AnimatedVisibility(visible = state.globalSearchQuery.trim().length >= 2) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, intel.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .heightIn(max = 260.dp)
                ) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(8.dp)) {
                        if (hits.isEmpty()) {
                            Text(
                                "Press Enter to search live OpenAlex faculty for \"${state.globalSearchQuery}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.submitGlobalSearchEnter() }
                                    .padding(8.dp)
                            )
                        } else {
                            hits.groupBy { it.category }.forEach { (cat, list) ->
                                Text(cat, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp))
                                list.forEach { hit ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { vm.onGlobalSearchHit(hit) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(hit.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                                            Text(hit.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                        if (hit.institution != null) {
                                            StatusPill("LIVE", intel.live, intel.liveContainer)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
