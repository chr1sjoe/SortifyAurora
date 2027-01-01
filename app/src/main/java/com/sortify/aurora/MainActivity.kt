package com.sortify.aurora

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.sortify.aurora.ui.icons.SortifyIcons
import com.sortify.aurora.ui.components.DockItem
import com.sortify.aurora.ui.components.FloatingDock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.Destination
import com.sortify.aurora.ui.screens.AboutScreen
import com.sortify.aurora.ui.screens.AnalysisScreen
import com.sortify.aurora.ui.screens.AutomationScreen
import com.sortify.aurora.ui.screens.ConvertScreen
import com.sortify.aurora.ui.screens.DashboardScreen
import com.sortify.aurora.ui.screens.FilesScreen
import com.sortify.aurora.ui.screens.HistoryScreen
import com.sortify.aurora.ui.screens.LocationsScreen
import com.sortify.aurora.ui.screens.OnboardingScreen
import com.sortify.aurora.ui.screens.OrganizeScreen
import com.sortify.aurora.ui.screens.SearchScreen
import com.sortify.aurora.ui.screens.SettingsScreen
import com.sortify.aurora.ui.theme.SortifyTheme
import kotlinx.coroutines.flow.collect
import android.content.Context
import androidx.compose.ui.res.stringResource
import com.sortify.aurora.util.AppLocale
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.sortify.aurora.ui.theme.MotionTokens
import com.sortify.aurora.ui.components.ambientBlueGlow
import com.sortify.aurora.ui.screens.CircleIconButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalLayoutDirection
import com.sortify.aurora.ui.components.BlurContent
import com.sortify.aurora.ui.components.LocalDockPadding
import com.sortify.aurora.ui.components.blurContentSource
import com.sortify.aurora.ui.components.rememberBlurContent

class MainActivity : ComponentActivity() {
    private val mediaObserver = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            vm.onStorageChanged()
        }
    }

    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var downloadObserver: android.os.FileObserver? = null

    override fun onStart() {
        super.onStart()
        contentResolver.registerContentObserver(android.provider.MediaStore.Files.getContentUri("external"), true, mediaObserver)
        @Suppress("DEPRECATION")
        val downloads = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
        if (downloads.isDirectory) {
            val mask = android.os.FileObserver.CREATE or android.os.FileObserver.DELETE or
                android.os.FileObserver.MOVED_FROM or android.os.FileObserver.MOVED_TO or android.os.FileObserver.CLOSE_WRITE
            downloadObserver = object : android.os.FileObserver(downloads, mask) {
                override fun onEvent(event: Int, path: String?) {
                    mainHandler.post { vm.onStorageChanged() }
                }
            }.also { it.startWatching() }
        }
    }

    override fun onStop() {
        contentResolver.unregisterContentObserver(mediaObserver)
        downloadObserver?.stopWatching()
        downloadObserver = null
        super.onStop()
    }

    private val vm: AppViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AppViewModel(application as SortifyApp) as T
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        requestHighRefreshRate()
        vm.openFromNotification(intent)
        setContent { AppRoot(vm) }
    }

    private fun requestHighRefreshRate() {
        @Suppress("DEPRECATION")
        val display = windowManager.defaultDisplay ?: return
        val best = display.supportedModes.maxByOrNull { it.refreshRate } ?: return
        window.attributes = window.attributes.apply {
            preferredDisplayModeId = best.modeId
            preferredRefreshRate = best.refreshRate
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vm.openFromNotification(intent)
    }
}

private enum class Tab(val labelRes: Int, val icon: ImageVector) {
    BERANDA(R.string.nav_home, SortifyIcons.Home),
    FILES(R.string.nav_files, SortifyIcons.Folder),
    ORGANIZE(R.string.nav_organize, SortifyIcons.Layers),
    CONVERT(R.string.nav_convert, SortifyIcons.Convert),
    SETTINGS(R.string.nav_settings, SortifyIcons.Settings)
}

@Composable
private fun AppRoot(vm: AppViewModel) {
    val mode by vm.themeMode.collectAsStateWithLifecycle()
    SortifyTheme(mode) {
        AppContent(vm)
        com.sortify.aurora.external.EditReturnDialog()
    }
}

@Composable
private fun AppContent(vm: AppViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.BERANDA) }
    var overlay by rememberSaveable {
        mutableStateOf<Destination?>(if (vm.onboardingDone) null else Destination.ONBOARDING)
    }
    val snackbar = remember { SnackbarHostState() }
    val deepLink by vm.deepLink.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.notices.collect { message -> snackbar.showSnackbar(message) }
    }

    BackHandler(enabled = overlay != null) { overlay = null }
    BackHandler(enabled = tab == Tab.FILES && overlay == null) { tab = Tab.BERANDA }

    val navigate: (Destination) -> Unit = { dest ->
        when (dest) {
            Destination.SEARCH,
            Destination.ABOUT,
            Destination.ONBOARDING,
            Destination.AUTOMATION,
            Destination.LOCATIONS,
            Destination.ANALYSIS,
            Destination.HISTORY -> {
                overlay = dest
            }
            Destination.SETTINGS -> {
                overlay = null
                tab = Tab.SETTINGS
            }
            Destination.CONVERT -> {
                overlay = null
                tab = Tab.CONVERT
            }
            Destination.ORGANIZE -> {
                overlay = null
                tab = Tab.ORGANIZE
            }
        }
    }

    LaunchedEffect(deepLink) {
        val dest = deepLink
        if (dest != null) {
            navigate(dest)
            vm.consumeDeepLink()
        }
    }

    val dockVisible = overlay == null && tab != Tab.FILES
    val contentBlur = rememberBlurContent()
    LaunchedEffect(tab, overlay) {
        if (contentBlur != null) {
            repeat(40) {
                withFrameNanos { }
                contentBlur.invalidate()
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = if (overlay == Destination.ONBOARDING) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (dockVisible) {
                CapsuleDock(selected = tab, blur = contentBlur) { tab = it }
            }
        }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val bottomPadding = innerPadding.calculateBottomPadding()
        Box(
            Modifier
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = if (dockVisible) 0.dp else bottomPadding
                )
                .blurContentSource(if (dockVisible) contentBlur else null)
        ) {
            CompositionLocalProvider(LocalDockPadding provides (if (dockVisible) bottomPadding else 0.dp)) {
                AnimatedContent(
                    targetState = overlay,
                    transitionSpec = { overlayTransition() },
                    label = "overlay"
                ) { screen ->
                when (screen) {
                    Destination.SEARCH -> SearchScreen(vm) { overlay = null }
                    Destination.ABOUT -> AboutScreen {
                        overlay = null
                        tab = Tab.SETTINGS
                    }
                    Destination.ONBOARDING -> OnboardingScreen(vm) { overlay = null }
                    Destination.AUTOMATION -> AutomationScreen(vm) { overlay = null }
                    Destination.LOCATIONS -> FramedScreen(stringResource(R.string.locations_manage), { overlay = null }) {
                        LocationsScreen(vm)
                    }
                    Destination.ANALYSIS -> FramedScreen(stringResource(R.string.analysis_title), { overlay = null }) {
                        AnalysisScreen(vm, navigate)
                    }
                    Destination.HISTORY -> FramedScreen(stringResource(R.string.history_title), { overlay = null }) {
                        HistoryScreen(vm)
                    }
                    else -> AnimatedContent(
                        targetState = tab,
                        transitionSpec = { tabTransition() },
                        label = "tab"
                    ) { current ->
                        when (current) {
                        Tab.BERANDA -> DashboardScreen(vm, navigate)
                        Tab.FILES -> FilesScreen(
                            vm = vm,
                            onOpenLocations = { overlay = Destination.LOCATIONS },
                            onOpenSearch = { overlay = Destination.SEARCH },
                            onBack = { tab = Tab.BERANDA },
                            onOpenOrganize = { tab = Tab.ORGANIZE }
                        )
                        Tab.ORGANIZE -> OrganizeScreen(vm) { overlay = Destination.HISTORY }
                        Tab.CONVERT -> ConvertScreen(vm)
                        Tab.SETTINGS -> SettingsScreen(
                            vm = vm,
                            onBack = null,
                            onOpenAbout = { overlay = Destination.ABOUT },
                            onOpenOnboarding = { overlay = Destination.ONBOARDING }
                        )
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun FramedScreen(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .ambientBlueGlow()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(SortifyIcons.ArrowBack, label = stringResource(R.string.back), onClick = onBack)
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        Box(Modifier.fillMaxSize()) { content() }
    }
}

private fun AnimatedContentTransitionScope<Tab>.tabTransition(): ContentTransform {
    val enter = fadeIn(animationSpec = MotionTokens.defaultEffects<Float>()) +
        scaleIn(animationSpec = MotionTokens.defaultSpatial<Float>(), initialScale = 0.96f)
    val exit = fadeOut(animationSpec = MotionTokens.fastEffects<Float>())
    return enter.togetherWith(exit)
}

private fun AnimatedContentTransitionScope<Destination?>.overlayTransition(): ContentTransform {
    val enter = fadeIn(animationSpec = MotionTokens.defaultEffects<Float>()) +
        scaleIn(animationSpec = MotionTokens.defaultSpatial<Float>(), initialScale = 0.96f)
    val exit = fadeOut(animationSpec = MotionTokens.fastEffects<Float>())
    return enter.togetherWith(exit)
}

@Composable
private fun CapsuleDock(selected: Tab, blur: BlurContent?, onSelect: (Tab) -> Unit) {
    val items = Tab.entries
    FloatingDock(
        items = items.map { DockItem(it.labelRes, it.icon) },
        selectedIndex = items.indexOf(selected),
        onSelect = { onSelect(items[it]) },
        blur = blur
    )
}
