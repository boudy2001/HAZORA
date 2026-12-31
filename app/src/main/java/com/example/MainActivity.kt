package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.hazora.auth.signOutUser
import com.example.hazora.data.HazoraFirestoreRepository
import com.example.hazora.model.CloudUiState
import com.example.hazora.model.OrgRole
import com.example.hazora.nfc.NfcHardwareManager
import com.example.hazora.ui.components.HardwareSimulatorBar
import com.example.hazora.ui.components.HazoraDrawerContent
import com.example.hazora.ui.components.OrgManagementDialog
import com.example.hazora.ui.components.PlanEntitlementsDialog
import com.example.hazora.ui.components.PrintEquipmentLabelDialog
import com.example.hazora.ui.modules.*
import com.example.hazora.ui.screens.AuthScreen
import com.example.hazora.ui.screens.OrganizationOnboardingScreen
import com.example.hazora.viewmodel.HazoraSaasViewModel
import com.example.hazora.viewmodel.HazoraTab
import com.example.hazora.viewmodel.HazoraViewModel
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var hazoraViewModel: HazoraViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = application
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            var guestArabic by remember { mutableStateOf(false) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            if (currentUser == null) {
                MyApplicationTheme(darkTheme = false, isArabic = guestArabic) {
                    AuthScreen(
                        isArabic = guestArabic,
                        onToggleLanguage = { guestArabic = !guestArabic },
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                }
            } else {
                val user = currentUser!!
                val uid = user.uid
                key(uid) {
                    val saasViewModel: HazoraSaasViewModel = viewModel(
                        key = "saas_$uid",
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                val repo = HazoraFirestoreRepository(app)
                                return HazoraSaasViewModel(
                                    repository = repo,
                                    currentUserId = uid,
                                    displayName = user.displayName ?: "Safety Officer",
                                    email = user.email ?: "",
                                    photoUrl = user.photoUrl?.toString()
                                ) as T
                            }
                        }
                    )

                    val fieldViewModel: HazoraViewModel = viewModel(
                        key = "field_$uid",
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return HazoraViewModel(app) as T
                            }
                        }
                    )
                    DisposableEffect(fieldViewModel) {
                        hazoraViewModel = fieldViewModel
                        onDispose {
                            if (hazoraViewModel === fieldViewModel) {
                                hazoraViewModel = null
                            }
                        }
                    }

                    val isArabic by saasViewModel.isArabic.collectAsState()
                    val isDarkMode by saasViewModel.isDarkMode.collectAsState()

                    // Sync field NFC status off the main thread after first frame
                    LaunchedEffect(Unit) {
                        val (isSupported, isEnabled) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            NfcHardwareManager.isNfcSupported(this@MainActivity) to
                                NfcHardwareManager.isNfcEnabled(this@MainActivity)
                        }
                        fieldViewModel.setHardwareNfcStatus(isSupported, isEnabled)
                    }

                    // Bind inspection cloud write-through hook
                    LaunchedEffect(saasViewModel, fieldViewModel) {
                        fieldViewModel.onCloudInspectionSubmitted = { asset, status, summary, notes, photo ->
                            saasViewModel.recordInspection(asset, status, summary, notes, photo)
                        }
                    }

                    // Sync cloud assets down into field engine when available
                    val cloudAssets by saasViewModel.cloudAssets.collectAsState()
                    LaunchedEffect(cloudAssets) {
                        if (cloudAssets.isNotEmpty()) {
                            fieldViewModel.replaceAssetsFromCloud(cloudAssets)
                        }
                    }

                    MyApplicationTheme(darkTheme = isDarkMode, isArabic = isArabic) {
                        HazoraAuthenticatedRoot(
                            fieldViewModel = fieldViewModel,
                            saasViewModel = saasViewModel
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        window.decorView.post {
            if (!isFinishing && !isDestroyed && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                if (NfcHardwareManager.isNfcSupported(this)) {
                    NfcHardwareManager.enableReaderMode(this) { tag ->
                        runOnUiThread {
                            hazoraViewModel?.onHardwareTagDiscovered(tag)
                        }
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        NfcHardwareManager.disableReaderMode(this)
    }
}

@Composable
private fun HazoraAuthenticatedRoot(
    fieldViewModel: HazoraViewModel,
    saasViewModel: HazoraSaasViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val orgsState by saasViewModel.orgsState.collectAsState()
    val isArabic by saasViewModel.isArabic.collectAsState()
    val isMutating by saasViewModel.isMutating.collectAsState()
    val statusMessage by saasViewModel.statusMessage.collectAsState()

    val performSignOut: () -> Unit = {
        signOutUser(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeSignOut = { saasViewModel.cancelAllListeners() }
        )
    }

    when (val state = orgsState) {
        is CloudUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        is CloudUiState.Error -> {
            // Graceful fallback: still allow offline command center while showing warning
            HazoraAppRoot(
                viewModel = fieldViewModel,
                saasViewModel = saasViewModel,
                onSignOut = performSignOut
            )
        }
        is CloudUiState.Success -> {
            if (state.data.isEmpty()) {
                OrganizationOnboardingScreen(
                    isArabic = isArabic,
                    isSubmitting = isMutating,
                    errorMessage = statusMessage,
                    onToggleLanguage = { saasViewModel.toggleLanguage() },
                    onCreateWorkspace = { orgName, industry, siteName, siteAddress ->
                        saasViewModel.createWorkspace(orgName, industry, siteName, siteAddress)
                    },
                    onSignOut = performSignOut
                )
            } else {
                HazoraAppRoot(
                    viewModel = fieldViewModel,
                    saasViewModel = saasViewModel,
                    onSignOut = performSignOut
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HazoraAppRoot(
    viewModel: HazoraViewModel,
    saasViewModel: HazoraSaasViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val currentTab by viewModel.currentTab.collectAsState()
    val isOnlineMode by viewModel.isOnlineMode.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    val isPrintLabelModalOpen by viewModel.isPrintLabelModalOpen.collectAsState()
    val printableAsset by viewModel.printableAsset.collectAsState()
    val overallScore by viewModel.overallSafetyScore.collectAsState()
    val assets by viewModel.assets.collectAsState()

    val activeOrg by saasViewModel.activeOrg.collectAsState()
    val sites by saasViewModel.sites.collectAsState()
    val activeSiteId by saasViewModel.activeSiteId.collectAsState()
    val inspections by saasViewModel.inspections.collectAsState()
    val isArabic by saasViewModel.isArabic.collectAsState()
    val isDarkMode by saasViewModel.isDarkMode.collectAsState()
    val isDemoMode by saasViewModel.isDemoMode.collectAsState()
    val statusMessage by saasViewModel.statusMessage.collectAsState()

    var showOrgDialog by remember { mutableStateOf(false) }
    var showPlanDialog by remember { mutableStateOf(false) }

    val activeSite = sites.firstOrNull { it.id == activeSiteId } ?: sites.firstOrNull()
    val userRole = OrgRole.safeValueOf(activeOrg?.memberRoles?.get(saasViewModel.currentUserId))
    val canEdit = activeOrg?.ownerUid == saasViewModel.currentUserId ||
        userRole == OrgRole.ADMIN || userRole == OrgRole.MANAGER || userRole == OrgRole.INSPECTOR

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            saasViewModel.clearStatusMessage()
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    BackHandler(enabled = !drawerState.isOpen && currentTab != HazoraTab.DASHBOARD) {
        viewModel.setTab(HazoraTab.DASHBOARD)
    }

    if (isPrintLabelModalOpen && printableAsset != null) {
        val asset = printableAsset!!
        PrintEquipmentLabelDialog(
            asset = asset,
            nfpaRating = viewModel.getNfpaRatingForAsset(asset),
            onDismiss = { viewModel.closePrintLabelModal() },
            onProgramNfc = { payload ->
                viewModel.startNfcWriteMode(payload, lock = false)
                viewModel.setTab(HazoraTab.PROVISIONING)
            }
        )
    }

    if (showOrgDialog) {
        OrgManagementDialog(
            currentUid = saasViewModel.currentUserId,
            activeOrg = activeOrg,
            sites = sites,
            activeSiteId = activeSiteId,
            isArabic = isArabic,
            onSelectSite = { saasViewModel.selectSite(it) },
            onCreateSite = { name, addr -> saasViewModel.createSite(name, addr) },
            onAddMember = { uid, role -> saasViewModel.addMember(uid, role) },
            onUpdateIndustry = { saasViewModel.updateIndustry(it) },
            onDismiss = { showOrgDialog = false }
        )
    }

    if (showPlanDialog) {
        PlanEntitlementsDialog(
            activeOrg = activeOrg,
            sitesCount = sites.size,
            onDismiss = { showPlanDialog = false }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HazoraDrawerContent(
                orgName = activeOrg?.name ?: "HAZORA Workspace",
                siteName = activeSite?.name ?: "Primary Site",
                userDisplayName = saasViewModel.displayName,
                userEmail = saasViewModel.email,
                userRoleLabel = if (isArabic) userRole.labelAr else userRole.labelEn,
                isOnline = isOnlineMode,
                overallScore = overallScore,
                pendingSyncCount = pendingSyncCount,
                isArabic = isArabic,
                isDarkMode = isDarkMode,
                isDemoMode = isDemoMode,
                onSelectTab = { viewModel.setTab(it) },
                onOpenOrgManager = { showOrgDialog = true },
                onOpenPlanTier = { showPlanDialog = true },
                onOpenComplianceReport = {
                    viewModel.setTab(HazoraTab.DASHBOARD)
                    viewModel.openComplianceReport()
                },
                onOpenSignaturePad = {
                    viewModel.setTab(HazoraTab.DASHBOARD)
                    viewModel.openSignaturePad()
                },
                onTriggerMaintenanceAlarm = {
                    viewModel.setTab(HazoraTab.DASHBOARD)
                    viewModel.triggerMaintenanceAlarm(context)
                },
                onOpenSponsorRoiBrief = {
                    viewModel.setTab(HazoraTab.DASHBOARD)
                    viewModel.openSponsorRoiBrief()
                },
                onOpenPrintLabel = {
                    assets.firstOrNull()?.let { viewModel.openPrintLabelModal(it) }
                },
                onToggleLanguage = { saasViewModel.toggleLanguage() },
                onToggleDarkMode = { saasViewModel.toggleDarkMode() },
                onToggleDemoMode = { saasViewModel.toggleDemoMode() },
                onToggleNetworkMode = { viewModel.toggleNetworkMode() },
                onTestAudioVoice = {
                    viewModel.speak("Hazora Safety Command Center online. All equipment and egress channels nominal.")
                },
                onResetScenarios = {
                    viewModel.resetDrillTimer()
                    viewModel.speak("Emergency drill and evacuation scenarios reset to baseline.")
                },
                onSignOut = onSignOut,
                onCloseDrawer = { coroutineScope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        title = {
                            Column(
                                modifier = Modifier
                                    .clickable { showOrgDialog = true }
                                    .testTag("top_bar_org_switcher")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = activeOrg?.name ?: "HAZORA",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PureWhite,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Switch Site",
                                        tint = PureWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = activeSite?.name ?: "All Sites",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                    }
                                },
                                modifier = Modifier.testTag("open_navigation_drawer_button")
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = "Open Menu", tint = PureWhite)
                            }
                        },
                        actions = {
                            // Compact live sync indicator pill
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PureWhite.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .clickable { viewModel.toggleNetworkMode() }
                                    .testTag("topbar_sync_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isOnlineMode) LightEmeraldGreen else LightBlazeOrange)
                                    )
                                    Text(
                                        text = if (isOnlineMode) "SYNC" else "OFFLINE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            titleContentColor = PureWhite,
                            navigationIconContentColor = PureWhite,
                            actionIconContentColor = PureWhite
                        )
                    )

                    // Simulator bar is HIDDEN by default in SaaS mode; enabled via Drawer > Demo Mode
                    if (isDemoMode) {
                        HardwareSimulatorBar(
                            onSelectPayload = { payload -> viewModel.processPayload(payload) }
                        )
                    }
                }
            },
            bottomBar = {
                // Streamlined 5-Tab SaaS Navigation Bar
                val navItems = listOf(
                    Triple(HazoraTab.DASHBOARD, Icons.Default.Dashboard, stringResource(R.string.nav_overview)),
                    Triple(HazoraTab.ASSETS, Icons.Default.Inventory2, stringResource(R.string.nav_assets)),
                    Triple(HazoraTab.SCANNER, Icons.Default.QrCodeScanner, stringResource(R.string.nav_scan)),
                    Triple(HazoraTab.ESCAPE_MAP, Icons.Default.Map, stringResource(R.string.nav_map)),
                    Triple(HazoraTab.MUSTER, Icons.Default.Group, stringResource(R.string.nav_muster))
                )

                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("hazora_bottom_navigation")
                ) {
                    navItems.forEach { (tab, icon, label) ->
                        val isSelected = currentTab == tab ||
                            (tab == HazoraTab.MUSTER && currentTab == HazoraTab.VISITOR_GATE) ||
                            (tab == HazoraTab.ASSETS && currentTab == HazoraTab.PROVISIONING)

                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { viewModel.setTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_item_${tab.name}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    HazoraTab.DASHBOARD -> DashboardModule(
                        viewModel = viewModel,
                        onInspectAsset = { asset ->
                            viewModel.setTab(HazoraTab.SCANNER)
                            viewModel.processPayload(asset.tagPayload)
                        }
                    )
                    HazoraTab.ASSETS -> AssetsModule(
                        viewModel = viewModel,
                        inspectionHistory = inspections,
                        canEdit = canEdit,
                        onInspectAsset = { asset ->
                            viewModel.setTab(HazoraTab.SCANNER)
                            viewModel.processPayload(asset.tagPayload)
                        },
                        onAddAssetCloud = { name, subtype, floorId, loc, psi, exp ->
                            val latest = viewModel.assets.value.firstOrNull { it.name == name && it.floorId == floorId }
                            if (latest != null) saasViewModel.saveAsset(latest)
                        },
                        onDeleteAssetCloud = { id -> saasViewModel.deleteAsset(id) },
                        onOpenTagStudio = { viewModel.setTab(HazoraTab.PROVISIONING) }
                    )
                    HazoraTab.SCANNER -> ScannerModule(viewModel = viewModel)
                    HazoraTab.PROVISIONING -> ProvisioningModule(viewModel = viewModel)
                    HazoraTab.ESCAPE_MAP -> EscapeMapModule(viewModel = viewModel)
                    HazoraTab.MUSTER -> MusterAndGateHub(viewModel = viewModel, initialVisitorMode = false)
                    HazoraTab.VISITOR_GATE -> MusterAndGateHub(viewModel = viewModel, initialVisitorMode = true)
                }
            }
        }
    }
}
