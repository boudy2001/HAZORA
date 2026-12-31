package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.hazora.nfc.NfcHardwareManager
import com.example.hazora.ui.components.HardwareSimulatorBar
import com.example.hazora.ui.components.HazoraDrawerContent
import com.example.hazora.ui.components.OfflineBanner
import com.example.hazora.ui.components.PrintEquipmentLabelDialog
import com.example.hazora.ui.modules.*
import com.example.hazora.viewmodel.HazoraTab
import com.example.hazora.viewmodel.HazoraViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var hazoraViewModel: HazoraViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val app = application
                val viewModel: HazoraViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return HazoraViewModel(app) as T
                        }
                    }
                )
                hazoraViewModel = viewModel

                // Check and set hardware NFC support
                val isSupported = NfcHardwareManager.isNfcSupported(this)
                val isEnabled = NfcHardwareManager.isNfcEnabled(this)
                viewModel.setHardwareNfcStatus(isSupported, isEnabled)

                HazoraAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (NfcHardwareManager.isNfcSupported(this)) {
            NfcHardwareManager.enableReaderMode(this) { tag ->
                runOnUiThread {
                    hazoraViewModel?.onHardwareTagDiscovered(tag)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        NfcHardwareManager.disableReaderMode(this)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HazoraAppRoot(viewModel: HazoraViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val currentTab by viewModel.currentTab.collectAsState()
    val isOnlineMode by viewModel.isOnlineMode.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    val lastSyncTimestamp by viewModel.lastSyncTimestamp.collectAsState()
    val isPrintLabelModalOpen by viewModel.isPrintLabelModalOpen.collectAsState()
    val printableAsset by viewModel.printableAsset.collectAsState()
    val overallScore by viewModel.overallSafetyScore.collectAsState()
    val assets by viewModel.assets.collectAsState()

    // Handle drawer back press: close drawer first if open
    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    // Handle back button: return to Dashboard if on another sub-module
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HazoraDrawerContent(
                isOnline = isOnlineMode,
                overallScore = overallScore,
                pendingSyncCount = pendingSyncCount,
                onSelectTab = { tab ->
                    viewModel.setTab(tab)
                },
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
                    val first = assets.firstOrNull()
                    if (first != null) {
                        viewModel.openPrintLabelModal(first)
                    }
                },
                onToggleNetworkMode = {
                    viewModel.toggleNetworkMode()
                },
                onTestAudioVoice = {
                    viewModel.speak("Hazora Safety Command Center online. All equipment and egress channels nominal.")
                },
                onResetScenarios = {
                    viewModel.resetDrillTimer()
                    viewModel.speak("Emergency drill and evacuation scenarios reset to baseline.")
                },
                onCloseDrawer = {
                    coroutineScope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top App Bar in Crimson Safety Red
                    TopAppBar(
                        title = {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "HAZORA v3.2",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Black,
                                        color = PureWhite,
                                        letterSpacing = 1.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(BlazeOrange)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "WARDEN ACTIVE",
                                            color = PureWhite,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                                Text(
                                    text = "Dual-ID Offline Safety System • Anti-Metal NFC + QR",
                                    fontSize = 10.sp,
                                    color = PureWhite.copy(alpha = 0.85f)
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
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Open Enterprise Menu",
                                    tint = PureWhite
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    viewModel.speak("Hazora Offline System nominal. All local database tables verified.")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "System Status Audio",
                                    tint = PureWhite
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = CrimsonRed,
                            titleContentColor = PureWhite,
                            navigationIconContentColor = PureWhite,
                            actionIconContentColor = PureWhite
                        )
                    )

                    // Persistent Status Indicator Banner (Hybrid Online Cloud / Offline Local)
                    OfflineBanner(
                        isOnline = isOnlineMode,
                        pendingSyncCount = pendingSyncCount,
                        lastSyncTimestamp = lastSyncTimestamp,
                        onToggleNetworkMode = { viewModel.toggleNetworkMode() },
                        onSimulateSync = { viewModel.simulateCloudSync() }
                    )

                    // Interactive Hardware NFC/QR Tap Simulator Bar (7 Test Payloads)
                    HardwareSimulatorBar(
                        onSelectPayload = { payload ->
                            viewModel.processPayload(payload)
                        }
                    )
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = PureWhite,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("hazora_bottom_navigation")
                ) {
                    HazoraTab.values().forEach { tab ->
                        val isSelected = currentTab == tab
                        val icon = when (tab) {
                            HazoraTab.DASHBOARD -> Icons.Default.Dashboard
                            HazoraTab.SCANNER -> Icons.Default.QrCodeScanner
                            HazoraTab.PROVISIONING -> Icons.Default.Nfc
                            HazoraTab.ESCAPE_MAP -> Icons.Default.Navigation
                            HazoraTab.MUSTER -> Icons.Default.Group
                            HazoraTab.VISITOR_GATE -> Icons.Default.Badge
                        }

                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { viewModel.setTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.title,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CrimsonRed,
                                selectedTextColor = CrimsonRed,
                                indicatorColor = LightBlazeOrange,
                                unselectedIconColor = MutedSlate,
                                unselectedTextColor = MutedSlate
                            ),
                            modifier = Modifier.testTag("nav_item_${tab.name}")
                        )
                    }
                }
            },
            floatingActionButton = {
                if (currentTab != HazoraTab.SCANNER) {
                    FloatingActionButton(
                        onClick = {
                            viewModel.setTab(HazoraTab.SCANNER)
                            viewModel.triggerNfcWave()
                        },
                        containerColor = BlazeOrange,
                        contentColor = PureWhite,
                        shape = CircleShape,
                        modifier = Modifier.testTag("scanner_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan Asset QR or NFC",
                            modifier = Modifier.size(26.dp)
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
                    HazoraTab.DASHBOARD -> {
                        DashboardModule(
                            viewModel = viewModel,
                            onInspectAsset = { asset ->
                                viewModel.setTab(HazoraTab.SCANNER)
                                viewModel.processPayload(asset.tagPayload)
                            }
                        )
                    }
                    HazoraTab.SCANNER -> {
                        ScannerModule(viewModel = viewModel)
                    }
                    HazoraTab.PROVISIONING -> {
                        ProvisioningModule(viewModel = viewModel)
                    }
                    HazoraTab.ESCAPE_MAP -> {
                        EscapeMapModule(viewModel = viewModel)
                    }
                    HazoraTab.MUSTER -> {
                        MusterConsoleModule(viewModel = viewModel)
                    }
                    HazoraTab.VISITOR_GATE -> {
                        VisitorGateModule(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
