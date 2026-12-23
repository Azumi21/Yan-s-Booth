package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.PinKeypadDialog
import com.example.ui.screens.AdminSettingsScreen
import com.example.ui.screens.CameraCaptureScreen
import com.example.ui.screens.SessionPreviewScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.screens.TemplateEditorScreen
import com.example.ui.screens.TemplateManagerScreen
import com.example.ui.screens.UploadQueueScreen
import com.example.ui.viewmodel.BoothSessionState
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

object Routes {
    const val STUDIO = "studio"
    const val TEMPLATES = "templates"
    const val QUEUE = "queue"
    const val ADMIN = "admin"
    const val CAPTURE = "capture"
    const val PREVIEW = "preview"
    const val TEMPLATE_EDITOR = "template_editor/{templateId}"

    fun templateEditor(templateId: String) = "template_editor/$templateId"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@Composable
fun LensaBoothAppScaffold(
    uiState: MainUiState,
    session: BoothSessionState,
    viewModel: MainViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.STUDIO
    val scope = rememberCoroutineScope()

    val isKiosk = uiState.settings.kioskModeEnabled
    var showKioskExitPin by remember { mutableStateOf(false) }
    var showKioskSetupPin by remember { mutableStateOf(false) }
    var kioskPinError by remember { mutableStateOf<String?>(null) }

    if (isKiosk && currentRoute == Routes.STUDIO) {
        BackHandler { showKioskExitPin = true }
    }

    val tabs = remember {
        listOf(
            BottomTab(Routes.STUDIO, "Studio", Icons.Filled.CameraAlt, Icons.Outlined.CameraAlt),
            BottomTab(Routes.TEMPLATES, "Frame", Icons.Filled.GridView, Icons.Outlined.GridView),
            BottomTab(Routes.QUEUE, "Sync", Icons.Filled.CloudUpload, Icons.Outlined.CloudUpload),
            BottomTab(Routes.ADMIN, "Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
        )
    }

    val showBottomBar = !isKiosk && currentRoute in setOf(
        Routes.STUDIO,
        Routes.TEMPLATES,
        Routes.QUEUE,
        Routes.ADMIN,
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.STUDIO,
                modifier = if (currentRoute == Routes.CAPTURE || currentRoute == Routes.PREVIEW) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                },
            ) {
                composable(Routes.STUDIO) {
                    StudioHomeScreen(
                        uiState = uiState,
                        onStartBooth = { tpl ->
                            viewModel.startSession(tpl)
                            navController.navigate(Routes.CAPTURE)
                        },
                        onSelectTemplate = { viewModel.selectTemplateAsActive(it) },
                        onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                        onOpenQueue = { navController.navigate(Routes.QUEUE) },
                        onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                        onEnterKiosk = {
                            if (!uiState.settings.hasAdminPin) {
                                showKioskSetupPin = true
                            } else {
                                viewModel.setKioskModeEnabled(true)
                                uiState.activeTemplate?.let { tpl ->
                                    viewModel.startSession(tpl)
                                    navController.navigate(Routes.CAPTURE)
                                }
                            }
                        },
                    )
                }

                composable(Routes.TEMPLATES) {
                    TemplateManagerScreen(
                        templates = uiState.templates,
                        activeTemplateId = uiState.activeTemplate?.id,
                        onSelectActive = { viewModel.selectTemplateAsActive(it) },
                        onEditTemplate = { tpl -> navController.navigate(Routes.templateEditor(tpl.id)) },
                        onDeleteTemplate = { viewModel.deleteTemplate(it) },
                        onImportTemplate = { uri, name, desc, slots ->
                            viewModel.importTemplate(uri, name, desc, slots)
                        },
                        modifier = Modifier.padding(bottom = 96.dp),
                    )
                }

                composable(
                    route = Routes.TEMPLATE_EDITOR,
                    arguments = listOf(navArgument("templateId") { type = NavType.StringType }),
                ) { entry ->
                    val tplId = entry.arguments?.getString("templateId")
                    val template = uiState.templates.firstOrNull { it.id == tplId }
                    if (template != null) {
                        TemplateEditorScreen(
                            template = template,
                            slotsToJson = viewModel::slotsToJson,
                            parseSlotsJson = viewModel::parseSlotsJson,
                            onSave = { viewModel.updateTemplate(it) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                }

                composable(Routes.QUEUE) {
                    UploadQueueScreen(
                        jobs = uiState.uploadJobs,
                        onRetryJob = viewModel::retryUploadJob,
                        onDeleteJob = viewModel::deleteUploadJob,
                        onClearCompleted = viewModel::clearCompletedJobs,
                        modifier = Modifier.padding(bottom = 96.dp),
                    )
                }

                composable(Routes.ADMIN) {
                    AdminSettingsScreen(
                        uiState = uiState,
                        onSetupPin = viewModel::setupAdminPin,
                        onVerifyPin = viewModel::verifyAdminPin,
                        onLockAdmin = viewModel::lockAdmin,
                        onUpdateEventName = viewModel::updateEventName,
                        onSetCountdown = viewModel::setCountdownSeconds,
                        onSetMaxRetakes = viewModel::setMaxRetakesPerSlot,
                        onSetAutoUpload = viewModel::setAutoUploadDrive,
                        onSetMirrorFront = viewModel::setMirrorFrontCamera,
                        onSetDarkTheme = viewModel::setDarkTheme,
                        onSetKioskMode = { enabled ->
                            if (enabled && !uiState.settings.hasAdminPin) {
                                showKioskSetupPin = true
                            } else {
                                viewModel.setKioskModeEnabled(enabled)
                            }
                        },
                        onConnectDrive = viewModel::connectGoogleDrive,
                        onDisconnectDrive = viewModel::disconnectGoogleDrive,
                        onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                        modifier = Modifier.padding(bottom = 96.dp),
                    )
                }

                composable(Routes.CAPTURE) {
                    CameraCaptureScreen(
                        session = session,
                        mirrorFrontCamera = uiState.settings.mirrorFrontCamera,
                        isKioskLocked = isKiosk,
                        onSetCountdown = viewModel::setSessionCountdown,
                        onSetFilter = viewModel::setSessionFilter,
                        onPhotoCaptured = viewModel::onPhotoCaptured,
                        onSessionComplete = {
                            navController.navigate(Routes.PREVIEW) {
                                launchSingleTop = true
                            }
                        },
                        onExit = { navController.popBackStack() },
                    )
                }

                composable(Routes.PREVIEW) {
                    val queuedJob = uiState.uploadJobs.firstOrNull { it.id == session.lastQueuedJobId }
                    SessionPreviewScreen(
                        session = session,
                        maxRetakesPerSlot = uiState.settings.maxRetakesPerSlot,
                        queuedJob = queuedJob,
                        isKioskLocked = isKiosk,
                        onSetFilter = viewModel::setSessionFilter,
                        onRetakeSlot = viewModel::requestRetakeForSlot,
                        onExportAndUpload = { viewModel.finalizeAndExportSession() },
                        onPrint = viewModel::printCurrentResult,
                        onShare = viewModel::shareCurrentResult,
                        onNewSession = {
                            viewModel.startSession(session.template ?: uiState.activeTemplate)
                            navController.popBackStack(Routes.CAPTURE, inclusive = false)
                        },
                        onBack = { navController.popBackStack(Routes.STUDIO, inclusive = false) },
                        onNavigateToCapture = {
                            navController.popBackStack(Routes.CAPTURE, inclusive = false)
                        },
                    )
                }
            }

            // Floating Gen-Z Pill Navigation Dock
            if (showBottomBar) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.5.dp,
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
                                    )
                                ),
                                RoundedCornerShape(50),
                            ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val bgColor by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    label = "tabBg",
                                )
                                val contentColor by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    label = "tabFg",
                                )
                                val badgeCount = if (tab.route == Routes.QUEUE) {
                                    uiState.pendingCount + uiState.failedCount
                                } else 0

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(bgColor)
                                        .clickable {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                        .padding(horizontal = if (selected) 16.dp else 14.dp, vertical = 12.dp)
                                        .testTag("nav_tab_${tab.route}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        if (badgeCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.secondary,
                                                        contentColor = MaterialTheme.colorScheme.onSecondary,
                                                    ) { Text(badgeCount.toString()) }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label,
                                                    tint = contentColor,
                                                    modifier = Modifier.size(21.dp),
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                                tint = contentColor,
                                                modifier = Modifier.size(21.dp),
                                            )
                                        }
                                        if (selected) {
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = contentColor,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isKiosk) {
                SmallFloatingActionButton(
                    onClick = {
                        kioskPinError = null
                        showKioskExitPin = true
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                        .testTag("kiosk_unlock_fab"),
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = "Keluar Mode Kiosk")
                }
            }
        }
    }

    if (showKioskSetupPin) {
        PinKeypadDialog(
            title = "Buat PIN Kiosk",
            subtitle = "Sebelum mengunci layar, buat PIN Admin 4–6 digit agar Anda dapat keluar kembali.",
            confirmLabel = "Simpan & Kunci",
            onSubmit = { pin ->
                viewModel.setupAdminPin(pin)
                viewModel.setKioskModeEnabled(true)
                showKioskSetupPin = false
                uiState.activeTemplate?.let { tpl ->
                    viewModel.startSession(tpl)
                    navController.navigate(Routes.CAPTURE)
                }
            },
            onDismiss = { showKioskSetupPin = false },
        )
    }

    if (showKioskExitPin) {
        PinKeypadDialog(
            title = "Keluar Mode Kiosk",
            subtitle = "Masukkan PIN Admin untuk membuka kembali navigasi aplikasi.",
            confirmLabel = "Buka Kiosk",
            errorText = kioskPinError,
            onSubmit = { pin ->
                scope.launch {
                    if (viewModel.verifyAdminPin(pin)) {
                        viewModel.setKioskModeEnabled(false)
                        showKioskExitPin = false
                        kioskPinError = null
                    } else {
                        kioskPinError = "PIN salah."
                    }
                }
            },
            onDismiss = { showKioskExitPin = false },
        )
    }
}
