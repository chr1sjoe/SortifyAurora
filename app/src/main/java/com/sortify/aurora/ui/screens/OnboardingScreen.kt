package com.sortify.aurora.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.R
import com.sortify.aurora.notify.Notifications
import com.sortify.aurora.permission.AllFilesAccess
import com.sortify.aurora.permission.AllFilesStatus
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.components.GlassButton
import com.sortify.aurora.ui.components.GlassCard
import com.sortify.aurora.ui.components.GradientButton
import com.sortify.aurora.ui.components.LocalBlurredBackdrop
import com.sortify.aurora.ui.components.blurredBackdropSource
import com.sortify.aurora.ui.components.rememberBlurredBackdrop
import com.sortify.aurora.ui.icons.SortifyIcons
import com.sortify.aurora.ui.theme.SortifyBodyFont
import com.sortify.aurora.ui.theme.SortifyEasing
import com.sortify.aurora.ui.theme.SortifyMotion
import com.sortify.aurora.ui.theme.SortifyTheme
import com.sortify.aurora.ui.theme.ThemeMode
import com.sortify.aurora.ui.theme.rememberReduceMotion
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val PAGE_COUNT = 7
private const val PAGE_STORAGE = 1
private const val PAGE_NOTIFICATIONS = 3

private val OnboardTitle = Color(0xFFF1F5F9)
private val OnboardBody = Color(0xFFB8C7DB)
private val OnboardAccent = Color(0xFF93C5FD)
private val OnboardDot = Color(0x66BFDBFE)
private val OnboardIconInk = Color(0xFF0B1220)

@Composable
fun OnboardingScreen(vm: AppViewModel, onDone: () -> Unit) {
    SortifyTheme(ThemeMode.DARK) {
        OnboardingContent(vm, onDone)
    }
}

@Composable
private fun OnboardingContent(vm: AppViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val allFiles by vm.allFiles.collectAsStateWithLifecycle()
    val reduceMotion = rememberReduceMotion()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshAllFiles()
                vm.seedDefaultLocations()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activity = context as? Activity
    DisposableEffect(activity) {
        val window = activity?.window
        if (window != null) WindowCompat.setDecorFitsSystemWindows(window, false)
        onDispose { if (window != null) WindowCompat.setDecorFitsSystemWindows(window, true) }
    }

    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val lastPage = PAGE_COUNT - 1
    val current = pagerState.currentPage

    var notifyGranted by remember { mutableStateOf(Notifications.canNotify(context)) }
    LaunchedEffect(current) { notifyGranted = Notifications.canNotify(context) }
    val notifyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifyGranted = Notifications.canNotify(context)
    }

    fun goTo(page: Int) {
        scope.launch { pagerState.animateScrollToPage(page) }
    }

    BackHandler(enabled = current > 0) { goTo(current - 1) }

    val blurredBackdrop = rememberBlurredBackdrop()
    CompositionLocalProvider(LocalBlurredBackdrop provides blurredBackdrop) {
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingBackdrop(
                progress = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                reduceMotion = reduceMotion,
                modifier = Modifier.blurredBackdropSource(blurredBackdrop)
            )
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                OnboardingTopBar(showSkip = current < lastPage, onSkip = { goTo(lastPage) })
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) { page ->
                    val pageOffset: () -> Float = {
                        page - pagerState.currentPage - pagerState.currentPageOffsetFraction
                    }
                    when (page) {
                        0 -> OnboardingPage(
                            icon = SortifyIcons.Layers,
                            title = stringResource(R.string.app_name),
                            body = stringResource(R.string.ob_intro),
                            pageOffset = pageOffset,
                            reduceMotion = reduceMotion,
                            hero = true
                        )
                        PAGE_STORAGE -> OnboardingPage(
                            icon = SortifyIcons.Folder,
                            title = stringResource(R.string.ob_all_files_title),
                            body = stringResource(R.string.ob_all_files_body),
                            pageOffset = pageOffset,
                            reduceMotion = reduceMotion
                        ) {
                            PermissionCard(
                                status = allFiles.status,
                                onOpenSettings = {
                                    try {
                                        context.startActivity(AllFilesAccess.settingsIntent(context))
                                    } catch (e: ActivityNotFoundException) {
                                    }
                                }
                            )
                        }
                        2 -> OnboardingPage(
                            icon = SortifyIcons.Refresh,
                            title = stringResource(R.string.ob_auto_title),
                            body = stringResource(R.string.ob_auto_body),
                            pageOffset = pageOffset,
                            reduceMotion = reduceMotion
                        )
                        PAGE_NOTIFICATIONS -> OnboardingPage(
                            icon = SortifyIcons.Bell,
                            title = stringResource(R.string.ob_notif_title),
                            body = stringResource(R.string.ob_notif_body),
                            pageOffset = pageOffset,
                            reduceMotion = reduceMotion
                        ) {
                            NotificationCard(
                                granted = notifyGranted,
                                onRequest = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            )
                        }
                        4 -> OnboardingPage(
                            icon = SortifyIcons.Eye,
                            title = stringResource(R.string.ob_preview_title),
                            body = stringResource(R.string.ob_preview_body),
                            pageOffset = pageOffset,
                            reduceMotion = reduceMotion
                        )
                        5 -> OnboardingPage(
                            icon = SortifyIcons.Check,
                            title = stringResource(R.string.ob_safety_title),
                            body = stringResource(R.string.ob_safety_body),
                            pageOffset = pageOffset,
                            reduceMotion = reduceMotion
                        )
                        else -> OnboardingPage(
                            icon = SortifyIcons.Settings,
                            title = stringResource(R.string.ob_look_title),
                            body = stringResource(R.string.ob_look_body),
                            pageOffset = pageOffset,
                            reduceMotion = reduceMotion
                        )
                    }
                }
                OnboardingControls(
                    current = current,
                    lastPage = lastPage,
                    onBack = { goTo(current - 1) },
                    onNext = {
                        if (current == lastPage) {
                            vm.completeOnboarding()
                            onDone()
                        } else {
                            goTo(current + 1)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun OnboardingTopBar(showSkip: Boolean, onSkip: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(start = 24.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = OnboardTitle
        )
        Spacer(Modifier.weight(1f))
        if (showSkip) {
            TextButton(onClick = onSkip) {
                Text(stringResource(R.string.ob_skip), color = OnboardBody)
            }
        }
    }
}

@Composable
private fun OnboardingPage(
    icon: ImageVector,
    title: String,
    body: String,
    pageOffset: () -> Float,
    reduceMotion: Boolean,
    hero: Boolean = false,
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ArchHero(
            icon = icon,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .graphicsLayer { translationX = if (reduceMotion) 0f else pageOffset() * 48.dp.toPx() }
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontFamily = SortifyBodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (hero) 34.sp else 28.sp,
                lineHeight = if (hero) 40.sp else 34.sp,
                letterSpacing = (-0.4).sp
            ),
            color = OnboardTitle,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = OnboardBody,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        extra()
    }
}

@Composable
private fun ArchHero(icon: ImageVector, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        val iconTop = maxHeight * 0.36f - 22.dp
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val orbCenter = Offset(w * 0.5f, h * 0.36f)
            val orbRadius = w * 0.13f

            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0x4D38BDF8), Color.Transparent),
                    center = orbCenter,
                    radius = w * 0.7f
                )
            )

            val back = archPath(w * 0.04f, h * 0.02f, w * 0.96f, h, w * 0.03f)
            drawPath(back, Brush.verticalGradient(listOf(Color(0x2A38BDF8), Color(0x0A38BDF8)), startY = h * 0.02f, endY = h))
            drawPath(back, Color(0x2EBAE6FD), style = Stroke(width = 1.dp.toPx()))

            val mid = archPath(w * 0.14f, h * 0.12f, w * 0.86f, h, w * 0.04f)
            drawPath(mid, Brush.verticalGradient(listOf(Color(0x1FBAE6FD), Color(0x08BAE6FD)), startY = h * 0.12f, endY = h))
            drawPath(
                mid,
                Brush.linearGradient(
                    colors = listOf(Color(0x80E0F2FE), Color(0x1A7DD3FC)),
                    start = Offset(0f, h * 0.12f),
                    end = Offset(w, h)
                ),
                style = Stroke(width = 1.dp.toPx())
            )

            val window = archPath(w * 0.24f, h * 0.22f, w * 0.76f, h * 0.92f, w * 0.06f)
            drawPath(window, Brush.verticalGradient(listOf(Color(0xE61A3A5C), Color(0xF2081A2E)), startY = h * 0.22f, endY = h * 0.92f))
            drawPath(window, Brush.radialGradient(listOf(Color(0x66BAE6FD), Color.Transparent), center = orbCenter, radius = w * 0.42f))
            drawPath(
                window,
                Brush.linearGradient(
                    colors = listOf(Color(0xCC7DD3FC), Color(0x3338BDF8)),
                    start = Offset(0f, h * 0.22f),
                    end = Offset(w, h * 0.92f)
                ),
                style = Stroke(width = 1.5.dp.toPx())
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE0F2FE), Color(0xFF7DD3FC), Color(0x0038BDF8)),
                    center = orbCenter,
                    radius = orbRadius
                ),
                radius = orbRadius,
                center = orbCenter
            )
        }
        Icon(
            icon,
            contentDescription = null,
            tint = OnboardIconInk,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = iconTop)
                .size(44.dp)
        )
    }
}

private fun archPath(left: Float, top: Float, right: Float, bottom: Float, corner: Float): Path {
    val radius = (right - left) / 2f
    val c = corner
    return Path().apply {
        moveTo(left, bottom - c)
        lineTo(left, top + radius)
        arcTo(Rect(left, top, right, top + 2 * radius), 180f, 180f, false)
        lineTo(right, bottom - c)
        arcTo(Rect(right - 2 * c, bottom - 2 * c, right, bottom), 0f, 90f, false)
        lineTo(left + c, bottom)
        arcTo(Rect(left, bottom - 2 * c, left + 2 * c, bottom), 90f, 90f, false)
        close()
    }
}

@Composable
private fun OnboardingBackdrop(progress: () -> Float, reduceMotion: Boolean, modifier: Modifier = Modifier) {
    val stars = remember { onboardingStars() }
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val far = maxOf(w, h)
        drawRect(
            Brush.verticalGradient(
                colors = listOf(Color(0xFF0F2F50), Color(0xFF0A2038), Color(0xFF050E1C)),
                startY = 0f,
                endY = h
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(Color(0x662F7DB8), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.36f),
                radius = far * 0.62f
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(Color(0x33245A8A), Color.Transparent),
                center = Offset(0f, h),
                radius = far * 0.5f
            )
        )
        val shift = if (reduceMotion) 0f else progress() * 16.dp.toPx()
        stars.forEach { star ->
            drawCircle(
                color = Color.White.copy(alpha = star.alpha),
                radius = star.radius.dp.toPx(),
                center = Offset(star.x * w - shift * star.depth, star.y * h)
            )
        }
    }
}

private class Star(val x: Float, val y: Float, val radius: Float, val alpha: Float, val depth: Float)

private fun onboardingStars(): List<Star> {
    val random = Random(seed = 20261227)
    val stars = ArrayList<Star>(124)
    repeat(70) {
        stars += Star(random.nextFloat(), random.nextFloat(), 0.6f + random.nextFloat() * 0.5f, 0.25f + random.nextFloat() * 0.45f, 0.6f)
    }
    repeat(14) {
        stars += Star(random.nextFloat(), random.nextFloat(), 1.3f, 0.6f + random.nextFloat() * 0.3f, 1f)
    }
    repeat(40) {
        stars += Star(random.nextFloat(), random.nextFloat(), 0.4f, 0.05f + random.nextFloat() * 0.06f, 0.3f)
    }
    return stars
}

@Composable
private fun OnboardingControls(current: Int, lastPage: Int, onBack: () -> Unit, onNext: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 28.dp, end = 28.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PageDots(current = current, total = PAGE_COUNT)
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (current > 0) {
                CircleIconButton(
                    icon = SortifyIcons.ArrowBack,
                    label = stringResource(R.string.back),
                    onClick = onBack
                )
                Spacer(Modifier.width(12.dp))
            }
            GradientButton(
                text = stringResource(if (current == lastPage) R.string.start_using else R.string.ob_next),
                onClick = onNext,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PermissionCard(status: AllFilesStatus, onOpenSettings: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.ob_restricted_body),
            style = MaterialTheme.typography.bodySmall,
            color = OnboardBody
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = when (status) {
                AllFilesStatus.GRANTED -> stringResource(R.string.status_granted)
                AllFilesStatus.NOT_APPLICABLE -> stringResource(R.string.status_na)
                AllFilesStatus.NOT_GRANTED -> stringResource(R.string.status_not_granted)
            },
            style = MaterialTheme.typography.labelLarge,
            color = OnboardTitle
        )
        if (status == AllFilesStatus.NOT_GRANTED) {
            Spacer(Modifier.height(12.dp))
            GlassButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.open_permission_settings), color = OnboardTitle)
            }
        }
    }
}

@Composable
private fun NotificationCard(granted: Boolean, onRequest: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(if (granted) R.string.notif_allowed else R.string.notif_not_allowed),
            style = MaterialTheme.typography.bodySmall,
            color = OnboardBody
        )
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Spacer(Modifier.height(12.dp))
            GlassButton(onClick = onRequest, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.allow_notifications), color = OnboardTitle)
            }
        }
    }
}

@Composable
private fun PageDots(current: Int, total: Int) {
    val stepLabel = stringResource(R.string.ob_step, current + 1, total)
    Row(
        modifier = Modifier
            .semantics { contentDescription = stepLabel }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { index ->
            val active = index == current
            val width by animateDpAsState(
                targetValue = if (active) 22.dp else 7.dp,
                animationSpec = SortifyMotion.fastSpatialSpec(),
                label = "dot-width"
            )
            val color by animateColorAsState(
                targetValue = if (active) OnboardAccent else OnboardDot,
                animationSpec = tween(200, easing = SortifyEasing),
                label = "dot-color"
            )
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .height(7.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
