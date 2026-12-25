package com.echocycle.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.composables.icons.lucide.R as LucideR
import com.echocycle.app.model.ChannelType
import com.echocycle.app.model.RotationMode
import com.echocycle.app.model.SoundPack
import com.echocycle.app.ui.components.AmbientBackdrop
import com.echocycle.app.ui.components.SkinSurface
import com.echocycle.app.ui.components.springClickable
import com.echocycle.app.ui.screens.HomeScreen
import com.echocycle.app.ui.screens.PackEditorSheet
import com.echocycle.app.ui.screens.PacksScreen
import com.echocycle.app.ui.screens.SettingsAndOemScreen
import com.echocycle.app.ui.theme.EchoTheme
import com.echocycle.app.ui.theme.LocalHazeState
import com.kyant.capsule.ContinuousRoundedRectangle
import dev.chrisbanes.haze.rememberHazeState

private enum class AppDestination(val label: String, val iconRes: Int) {
    HOME("Inicio", LucideR.drawable.lucide_ic_sparkles),
    PACKS("Packs", LucideR.drawable.lucide_ic_package),
    SETTINGS("Ajustes", LucideR.drawable.lucide_ic_settings)
}

@Composable
fun EchoAppRoot(vm: EchoViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var destination by remember { mutableStateOf(AppDestination.HOME) }
    var showPackEditor by remember { mutableStateOf(false) }
    var editingPack by remember { mutableStateOf<SoundPack?>(null) }

    // Refresh live permissions & silent/DND state every time user returns to the app.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // SAF Pickers & Runtime Permissions
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> vm.importAudioUris(uris) }

    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) vm.importPackZip(uri) }

    val postNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.refreshPermissions()
        if (granted) vm.sendTestNotification()
    }

    val phoneStateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        vm.refreshPermissions()
    }

    val seedColor = Color(uiState.activePack?.seedColorHex ?: 0xFFFF3B5CL)
    val hazeState = rememberHazeState()

    val statusPadding = WindowInsets.statusBars.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()
    val combinedPadding = androidx.compose.foundation.layout.PaddingValues(
        top = statusPadding.calculateTopPadding(),
        bottom = navPadding.calculateBottomPadding()
    )

    EchoTheme(
        seedColor = seedColor,
        skin = uiState.echoState.selectedSkin
    ) {
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            Box(modifier = Modifier.fillMaxSize()) {
                AmbientBackdrop(hazeState = hazeState)

                AnimatedContent(
                    targetState = destination,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "root_destination"
                ) { dest ->
                    when (dest) {
                        AppDestination.HOME -> HomeScreen(
                            uiState = uiState,
                            contentPadding = combinedPadding,
                            onSelectChannel = vm::selectChannel,
                            onToggleEnabled = vm::toggleRotationEnabled,
                            onActivatePack = vm::activatePack,
                            onOpenNewPack = {
                                editingPack = null
                                showPackEditor = true
                            },
                            onRotateNow = vm::rotateNow,
                            onTestNotification = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !uiState.permissions.hasPostNotifications
                                ) {
                                    postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.sendTestNotification()
                                }
                            },
                            onPickAudioFiles = { audioPicker.launch(arrayOf("audio/*")) },
                            onImportZip = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                            onExportActivePack = { pack ->
                                vm.exportPack(pack) { intent -> context.startActivity(intent) }
                            },
                            onToggleRotationMode = {
                                val next = if (uiState.echoState.rotationMode == RotationMode.SHUFFLE_BAG) {
                                    RotationMode.SEQUENTIAL
                                } else {
                                    RotationMode.SHUFFLE_BAG
                                }
                                vm.setRotationMode(next)
                            },
                            onSelectClipAsNext = vm::selectClipAsNext,
                            onTogglePreviewClip = vm::togglePreviewClip,
                            onRemoveClip = vm::removeClip,
                            onReorderClip = vm::reorderClips,
                            onOpenSettings = { destination = AppDestination.SETTINGS }
                        )

                        AppDestination.PACKS -> PacksScreen(
                            uiState = uiState,
                            contentPadding = combinedPadding,
                            onActivateAndViewPack = { pack ->
                                vm.selectChannel(pack.channelType)
                                vm.activatePack(pack.id)
                                destination = AppDestination.HOME
                            },
                            onOpenNewPackDialog = {
                                editingPack = null
                                showPackEditor = true
                            },
                            onEditPack = { pack ->
                                editingPack = pack
                                showPackEditor = true
                            },
                            onExportPack = { pack ->
                                vm.exportPack(pack) { intent -> context.startActivity(intent) }
                            },
                            onImportZip = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                            onDeletePack = vm::deletePack
                        )

                        AppDestination.SETTINGS -> SettingsAndOemScreen(
                            uiState = uiState,
                            contentPadding = combinedPadding,
                            onSelectSkin = vm::setAppSkin,
                            onSetSkipWhenSilent = vm::setSkipWhenSilent,
                            onSetDebounceMs = vm::setDebounceMs,
                            onRequestPhonePermission = {
                                phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                            },
                            onRequestPostNotifPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onRestoreOriginal = vm::restoreOriginalTone
                        )
                    }
                }

                // Snackbar positioned above floating nav pill
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 86.dp, start = 18.dp, end = 18.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = Color(0xE6141826),
                        contentColor = Color.White,
                        shape = ContinuousRoundedRectangle(16.dp)
                    )
                }

                // Floating Haze-blurred capsule bottom navigation bar
                FloatingNavPill(
                    selected = destination,
                    onSelect = { destination = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                )

                if (showPackEditor) {
                    PackEditorSheet(
                        editingPack = editingPack,
                        defaultChannel = uiState.selectedChannel,
                        onDismiss = { showPackEditor = false },
                        onSave = { name, subtitle, emblem, seedHex, channel ->
                            val cur = editingPack
                            if (cur == null) {
                                vm.createPack(name, subtitle, emblem, seedHex, channel)
                            } else {
                                vm.updatePack(cur.id, name, subtitle, emblem, seedHex)
                            }
                            showPackEditor = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingNavPill(
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    SkinSurface(
        shape = ContinuousRoundedRectangle(50),
        surfaceAlphaOverride = 0.68f,
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            AppDestination.entries.forEach { dest ->
                val isSelected = dest == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(ContinuousRoundedRectangle(50))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            else Color.Transparent
                        )
                        .springClickable(pressedScale = 0.94f) { onSelect(dest) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(dest.iconRes),
                            contentDescription = dest.label,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.60f),
                            modifier = Modifier.size(18.dp)
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
