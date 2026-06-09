package com.conley.pixelmask

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import kotlinx.coroutines.flow.SharedFlow
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.max

import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow

enum class EditMode {
    AUTO, BRUSH, RECT
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelMaskTheme {
                PixelMaskApp()
            }
        }
    }
}

// ─── 赛博朋克设计系统配色 ───
private val Accent = Color(0xFFFF0055)     // 霓虹桃红
private val AccentAlt = Color(0xFF00FFCC)  // 荧光青
private val CautionYellow = Color(0xFFFFF500) // 赛博黄
private val Surface = Color(0xFF030308)    // 暗夜纯黑
private val SurfaceCard = Color(0xFF0D0D1A) // 卡片深蓝黑
private val OnSurface = Color(0xFFE8E8F5)

private val PrivacyDarkScheme = darkColorScheme(
    primary = Accent,
    secondary = AccentAlt,
    background = Surface,
    surface = SurfaceCard,
    onBackground = OnSurface,
    onSurface = OnSurface,
    onPrimary = Color.White,
)

@Composable
fun PixelMaskTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PrivacyDarkScheme,
        content = content
    )
}

// ─── 主界面 ───
@Composable
fun PixelMaskApp(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()

    AnimatedContent(
        targetState = state,
        transitionSpec = {
            fadeIn(tween(300)) togetherWith fadeOut(tween(200))
        },
        contentKey = { it::class },
        label = "page"
    ) { uiState ->
        when (uiState) {
            is MainViewModel.UiState.Idle -> IdlePage(vm)
            is MainViewModel.UiState.Loading -> LoadingPage()
            is MainViewModel.UiState.Ready -> EditorPage(
                state = uiState,
                saveEventFlow = vm.saveEvent,
                onBack = { vm.reset() },
                onSave = { vm.saveResult(vm.getApplication()) },
                onToggleFace = { vm.toggleFace() },
                onToggleText = { vm.toggleText() },
                onSwitchMode = { vm.switchMaskMode(it) },
                onStrengthChange = { vm.updateStrength(it) },
                onAddCustomStroke = { vm.addCustomStroke(it) },
                onUndoCustom = { vm.undoCustomRegion() },
                onClearCustom = { vm.clearCustomRegions() }
            )
            is MainViewModel.UiState.Error -> ErrorPage(uiState.message) { vm.reset() }
        }
    }
}

// ─── 首页：选择图片 ───
@Composable
fun IdlePage(vm: MainViewModel) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { vm.loadAndDetect(vm.getApplication(), it) }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "float_and_rotate")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_offset"
    )
    val rotateAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val btnScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "btn_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface),
        contentAlignment = Alignment.Center
    ) {
        // 动态 3D 透视网格背景 (Cyber Perspective Grid)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridColor = AccentAlt.copy(alpha = 0.18f)
            val w = size.width
            val h = size.height
            val horizonY = h * 0.52f // 地平线位置
            
            // 1. 绘制纵向透视线（汇聚到地平线中心）
            val vpX = w / 2f
            val vpY = horizonY
            val lineCount = 14
            for (i in 0..lineCount) {
                val progress = i.toFloat() / lineCount
                val bottomX = w * progress
                drawLine(
                    color = gridColor,
                    start = Offset(vpX, vpY),
                    end = Offset(bottomX, h),
                    strokeWidth = 1.dp.toPx()
                )
            }
            
            // 2. 绘制水平透视线（按指数/幂级数压缩，带上下浮动的呼吸移动）
            val gridOffset = (floatOffset + 8f) / 16f // 0 到 1
            val horizontalLines = 14
            for (i in 1..horizontalLines) {
                val baseProgress = i.toFloat() / horizontalLines
                val progress = Math.pow(baseProgress.toDouble(), 2.4).toFloat()
                
                val currentProgress = (progress + gridOffset * 0.04f).coerceIn(0f, 1f)
                val lineY = vpY + (h - vpY) * currentProgress
                drawLine(
                    color = gridColor,
                    start = Offset(0f, lineY),
                    end = Offset(w, lineY),
                    strokeWidth = 1.dp.toPx()
                )
            }
            
            // 3. 绘制赛博霓虹地平线发光线
            drawLine(
                color = Accent.copy(alpha = 0.6f),
                start = Offset(0f, horizonY),
                end = Offset(w, horizonY),
                strokeWidth = 2.dp.toPx()
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            // 动态悬浮与发光 Logo (斜切机械光环)
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer { translationY = floatOffset.dp.toPx() },
                contentAlignment = Alignment.Center
            ) {
                // 旋转发光霓虹外圈（带斜切边）
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .rotate(rotateAngle)
                        .border(
                            width = 2.dp,
                            brush = Brush.sweepGradient(listOf(Accent, AccentAlt, CautionYellow, Accent)),
                            shape = CutCornerShape(24.dp) // 赛博斜切定位
                        )
                )

                // 玻璃态圆底（斜切盾牌外底）
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CutCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CutCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(56.dp)
                            .graphicsLayer { alpha = 0.9f }
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // 赛博故障霓虹艺术字
            Text(
                text = "PixelMask",
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                style = androidx.compose.ui.text.TextStyle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White, AccentAlt, Accent)
                    )
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.app_subtitle),
                fontSize = 13.sp,
                color = AccentAlt.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                style = androidx.compose.ui.text.TextStyle(
                    brush = Brush.horizontalGradient(listOf(AccentAlt, OnSurface.copy(alpha = 0.6f)))
                )
            )

            Spacer(modifier = Modifier.height(56.dp))

            // 弹性机甲斜切选择照片按钮
            Box(
                modifier = Modifier
                    .scale(btnScale)
                    .clip(CutCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Accent, AccentAlt)))
                    .border(2.dp, CautionYellow, CutCornerShape(12.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .padding(horizontal = 36.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(stringResource(R.string.btn_select_photo), fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = stringResource(R.string.secure_engine_footer),
                fontSize = 11.sp,
                color = OnSurface.copy(alpha = 0.35f),
                textAlign = TextAlign.Center
            )
        }
    }
}

// ─── 加载中 ───
@Composable
fun LoadingPage() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A071E)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = Color(0xFF00E5FF),
                strokeWidth = 3.dp,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(stringResource(R.string.loading_detecting), color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorPage(
    state: MainViewModel.UiState.Ready,
    saveEventFlow: SharedFlow<String>,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onToggleFace: () -> Unit,
    onToggleText: () -> Unit,
    onSwitchMode: (MainViewModel.MaskMode) -> Unit,
    onStrengthChange: (Float) -> Unit,
    onAddCustomStroke: (List<android.graphics.Rect>) -> Unit,
    onUndoCustom: () -> Unit,
    onClearCustom: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var activeEditMode by remember { mutableStateOf(EditMode.AUTO) }

    LaunchedEffect(saveEventFlow) {
        saveEventFlow.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A071E))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF00FF).copy(alpha = 0.18f), Color.Transparent),
                    radius = 380.dp.toPx()
                ),
                center = Offset(size.width * 0.9f, size.height * 0.1f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.15f), Color.Transparent),
                    radius = 320.dp.toPx()
                ),
                center = Offset(size.width * 0.1f, size.height * 0.8f)
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        containerColor = Color(0xFF0D0D1A),
                        contentColor = Color.White,
                        shape = CutCornerShape(4.dp),
                        modifier = Modifier.border(1.dp, Color(0xFFFF00FF), CutCornerShape(4.dp))
                    ) {
                        Text(data.visuals.message)
                    }
                }
            },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(R.string.title_editor),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onSave,
                    containerColor = Color(0xFFFF00FF),
                    contentColor = Color.White,
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier
                        .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
                        .border(1.5.dp, Color(0xFFFFD700), CutCornerShape(8.dp))
                ) {
                    Icon(Icons.Default.Save, contentDescription = stringResource(R.string.cd_save))
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                var containerSize by remember { mutableStateOf(IntSize.Zero) }
                var currentBrushPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
                var rectStartPoint by remember { mutableStateOf<Offset?>(null) }
                var rectCurrentPoint by remember { mutableStateOf<Offset?>(null) }
                var zoomScale by remember { mutableFloatStateOf(1f) }
                var panOffset by remember { mutableStateOf(Offset.Zero) }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(16.dp)
                        .clip(CutCornerShape(12.dp))
                        .background(Color(0xFF05050C))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), CutCornerShape(12.dp))
                        .onGloballyPositioned { coordinates ->
                            containerSize = coordinates.size
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }
                            )
                        }
                        .pointerInput(activeEditMode) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val containerW = containerSize.width.toFloat()
                                val containerH = containerSize.height.toFloat()
                                val containerCenter = Offset(containerW / 2f, containerH / 2f)
                                
                                val transformPoint: (Offset) -> Offset = { screenPoint ->
                                    if (zoomScale <= 1f) {
                                        screenPoint
                                    } else {
                                        val vCenter = screenPoint - containerCenter
                                        val vUntranslated = vCenter - panOffset
                                        val vUnscaled = vUntranslated / zoomScale
                                        vUnscaled + containerCenter
                                    }
                                }
                                
                                var isTransforming = false
                                val dragStartOffset = transformPoint(down.position)
                                
                                if (activeEditMode == EditMode.BRUSH) {
                                    currentBrushPoints = listOf(dragStartOffset)
                                } else if (activeEditMode == EditMode.RECT) {
                                    rectStartPoint = dragStartOffset
                                    rectCurrentPoint = dragStartOffset
                                }
                                
                                do {
                                    val event = awaitPointerEvent()
                                    val pointers = event.changes
                                    
                                    if (pointers.size > 1) {
                                        isTransforming = true
                                        currentBrushPoints = emptyList()
                                        rectStartPoint = null
                                        rectCurrentPoint = null
                                        
                                        val pan = event.calculatePan()
                                        val zoom = event.calculateZoom()
                                        
                                        zoomScale = (zoomScale * zoom).coerceIn(1f, 6f)
                                        val maxTx = (zoomScale - 1f) * (containerW / 2f)
                                        val maxTy = (zoomScale - 1f) * (containerH / 2f)
                                        panOffset = Offset(
                                            x = (panOffset.x + pan.x).coerceIn(-maxTx, maxTx),
                                            y = (panOffset.y + pan.y).coerceIn(-maxTy, maxTy)
                                        )
                                        
                                        pointers.forEach { it.consume() }
                                    } else if (pointers.size == 1 && !isTransforming) {
                                        val pointer = pointers.first()
                                        
                                        if (activeEditMode == EditMode.AUTO) {
                                            val pan = pointer.position - pointer.previousPosition
                                            val maxTx = (zoomScale - 1f) * (containerW / 2f)
                                            val maxTy = (zoomScale - 1f) * (containerH / 2f)
                                            panOffset = Offset(
                                                x = (panOffset.x + pan.x).coerceIn(-maxTx, maxTx),
                                                y = (panOffset.y + pan.y).coerceIn(-maxTy, maxTy)
                                            )
                                            pointer.consume()
                                        } else {
                                            if (pointer.pressed) {
                                                val currentPos = transformPoint(pointer.position)
                                                if (activeEditMode == EditMode.BRUSH) {
                                                    currentBrushPoints = currentBrushPoints + currentPos
                                                } else if (activeEditMode == EditMode.RECT) {
                                                    rectCurrentPoint = currentPos
                                                }
                                                pointer.consume()
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                                
                                if (!isTransforming) {
                                    val bitmapW = state.originalBitmap.width
                                    val bitmapH = state.originalBitmap.height
                                    
                                    if (bitmapW > 0 && bitmapH > 0 && containerW > 0 && containerH > 0) {
                                        val containerRatio = containerW / containerH
                                        val bitmapRatio = bitmapW.toFloat() / bitmapH.toFloat()
                                        
                                        val scaleFit = if (bitmapRatio > containerRatio) {
                                            containerW / bitmapW
                                        } else {
                                            containerH / bitmapH
                                        }
                                        val offsetX = (containerW - bitmapW * scaleFit) / 2f
                                        val offsetY = (containerH - bitmapH * scaleFit) / 2f
                                        
                                        val mapOffset: (Offset) -> Offset = { offset ->
                                            Offset(
                                                x = ((offset.x - offsetX) / scaleFit).coerceIn(0f, bitmapW.toFloat()),
                                                y = ((offset.y - offsetY) / scaleFit).coerceIn(0f, bitmapH.toFloat())
                                            )
                                        }
                                        
                                        when (activeEditMode) {
                                            EditMode.BRUSH -> {
                                                if (currentBrushPoints.isNotEmpty()) {
                                                    val filtered = mutableListOf<Offset>()
                                                    for (p in currentBrushPoints) {
                                                        if (filtered.isEmpty()) {
                                                            filtered.add(p)
                                                        } else {
                                                            val last = filtered.last()
                                                            val dist = Math.hypot((p.x - last.x).toDouble(), (p.y - last.y).toDouble())
                                                            if (dist > 15.0) {
                                                                filtered.add(p)
                                                            }
                                                        }
                                                    }
                                                    
                                                    val brushRadius = (max(bitmapW, bitmapH) * 0.025f).coerceAtLeast(15f)
                                                    val rects = filtered.map { p ->
                                                        val mapped = mapOffset(p)
                                                        val left = (mapped.x - brushRadius).toInt().coerceIn(0, bitmapW - 1)
                                                        val top = (mapped.y - brushRadius).toInt().coerceIn(0, bitmapH - 1)
                                                        val right = (mapped.x + brushRadius).toInt().coerceIn(left + 1, bitmapW)
                                                        val bottom = (mapped.y + brushRadius).toInt().coerceIn(top + 1, bitmapH)
                                                        android.graphics.Rect(left, top, right, bottom)
                                                    }
                                                    onAddCustomStroke(rects)
                                                }
                                            }
                                            EditMode.RECT -> {
                                                val start = rectStartPoint
                                                val current = rectCurrentPoint
                                                if (start != null && current != null) {
                                                    val mappedStart = mapOffset(start)
                                                    val mappedCurrent = mapOffset(current)
                                                    
                                                    val left = min(mappedStart.x, mappedCurrent.x).toInt().coerceIn(0, bitmapW - 1)
                                                    val top = min(mappedStart.y, mappedCurrent.y).toInt().coerceIn(0, bitmapH - 1)
                                                    val right = max(mappedStart.x, mappedCurrent.x).toInt().coerceIn(left + 1, bitmapW)
                                                    val bottom = max(mappedStart.y, mappedCurrent.y).toInt().coerceIn(top + 1, bitmapH)
                                                    
                                                    onAddCustomStroke(listOf(android.graphics.Rect(left, top, right, bottom)))
                                                }
                                            }
                                            else -> {}
                                        }
                                    }
                                }
                                
                                currentBrushPoints = emptyList()
                                rectStartPoint = null
                                rectCurrentPoint = null
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = state.processedBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_preview),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            },
                        contentScale = ContentScale.Fit
                    )

                    androidx.compose.foundation.Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            }
                    ) {
                        if (activeEditMode == EditMode.BRUSH && currentBrushPoints.isNotEmpty()) {
                            val strokeWidthPx = 20.dp.toPx()
                            val path = androidx.compose.ui.graphics.Path().apply {
                                val start = currentBrushPoints.first()
                                moveTo(start.x, start.y)
                                for (i in 1 until currentBrushPoints.size) {
                                    val p = currentBrushPoints[i]
                                    lineTo(p.x, p.y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = Color(0xFF00E5FF).copy(alpha = 0.6f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = strokeWidthPx,
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                                )
                            )
                        } else if (activeEditMode == EditMode.RECT) {
                            val start = rectStartPoint
                            val current = rectCurrentPoint
                            if (start != null && current != null) {
                                val left = min(start.x, current.x)
                                val top = min(start.y, current.y)
                                val w = abs(start.x - current.x)
                                val h = abs(start.y - current.y)
                                
                                drawRect(
                                    color = Color(0xFFFF00FF),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                                    )
                                )
                                drawRect(
                                    color = Color(0xFFFF00FF).copy(alpha = 0.15f),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h)
                                )
                            }
                        }
                    }

                    val tagShape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(tagShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), tagShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "👤 ${state.faceRegions.size}  📝 ${state.textRegions.size}  ✏️ ${state.customRegions.size}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeEditMode != EditMode.AUTO,
                        enter = fadeIn() + scaleIn(initialScale = 0.95f),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        val pillShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(Color.Black.copy(alpha = 0.75f))
                                .border(1.dp, Color(0xFF00E5FF), pillShape)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.zoom_hint_pill),
                                color = Color(0xFFFFD700),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                ControlPanel(
                    faceEnabled = state.faceEnabled,
                    textEnabled = state.textEnabled,
                    maskMode = state.maskMode,
                    maskStrength = state.maskStrength,
                    faceCount = state.faceRegions.size,
                    textCount = state.textRegions.size,
                    activeEditMode = activeEditMode,
                    onEditModeChange = { activeEditMode = it },
                    canUndo = state.canUndo,
                    onUndo = onUndoCustom,
                    onClear = onClearCustom,
                    onToggleFace = onToggleFace,
                    onToggleText = onToggleText,
                    onSwitchMode = onSwitchMode,
                    onStrengthChange = onStrengthChange
                )
            }
        }
    }
}

@Composable
fun ControlPanel(
    faceEnabled: Boolean,
    textEnabled: Boolean,
    maskMode: MainViewModel.MaskMode,
    maskStrength: Float,
    faceCount: Int,
    textCount: Int,
    activeEditMode: EditMode,
    onEditModeChange: (EditMode) -> Unit,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onToggleFace: () -> Unit,
    onToggleText: () -> Unit,
    onSwitchMode: (MainViewModel.MaskMode) -> Unit,
    onStrengthChange: (Float) -> Unit
) {
    var tempStrength by remember(maskStrength) { mutableFloatStateOf(maskStrength) }
    val panelShape = CutCornerShape(topStart = 28.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(panelShape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(Color(0xFFFF00FF), Color(0xFF00E5FF))),
                shape = panelShape
            )
            .padding(20.dp)
            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    ) {
        Text(
            text = stringResource(R.string.label_edit_tools),
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ModeCardMini(
                    label = stringResource(R.string.mode_auto),
                    icon = Icons.Default.Shield,
                    selected = activeEditMode == EditMode.AUTO,
                    onClick = { onEditModeChange(EditMode.AUTO) }
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                ModeCardMini(
                    label = stringResource(R.string.mode_brush),
                    icon = Icons.Default.Brush,
                    selected = activeEditMode == EditMode.BRUSH,
                    onClick = { onEditModeChange(EditMode.BRUSH) }
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                ModeCardMini(
                    label = stringResource(R.string.mode_rect),
                    icon = Icons.Default.CropFree,
                    selected = activeEditMode == EditMode.RECT,
                    onClick = { onEditModeChange(EditMode.RECT) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(
            targetState = activeEditMode,
            label = "secondary_panel"
        ) { mode ->
            when (mode) {
                EditMode.AUTO -> {
                    Column {
                        Text(
                            text = stringResource(R.string.label_detect_types),
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DetectChip(
                                label = stringResource(R.string.detect_face_fmt, faceCount),
                                icon = Icons.Default.Face,
                                selected = faceEnabled,
                                onClick = onToggleFace
                            )
                            DetectChip(
                                label = stringResource(R.string.detect_text_fmt, textCount),
                                icon = Icons.Default.TextFields,
                                selected = textEnabled,
                                onClick = onToggleText
                            )
                        }
                    }
                }
                EditMode.BRUSH -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.hint_brush_draw),
                            color = Color(0xFF00E5FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = onUndo,
                                enabled = canUndo,
                                shape = CutCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFFF00FF),
                                    disabledContentColor = Color.White.copy(alpha = 0.2f)
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (canUndo) Color(0xFFFF00FF) else Color.White.copy(alpha = 0.15f))
                            ) {
                                Text(stringResource(R.string.btn_undo), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onClear,
                                enabled = canUndo,
                                shape = CutCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFF00E5FF),
                                    disabledContentColor = Color.White.copy(alpha = 0.2f)
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (canUndo) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.15f))
                            ) {
                                Text(stringResource(R.string.btn_clear), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                EditMode.RECT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.hint_rect_draw),
                            color = Color(0xFF00E5FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = onUndo,
                                enabled = canUndo,
                                shape = CutCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFFF00FF),
                                    disabledContentColor = Color.White.copy(alpha = 0.2f)
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (canUndo) Color(0xFFFF00FF) else Color.White.copy(alpha = 0.15f))
                            ) {
                                Text(stringResource(R.string.btn_undo), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onClear,
                                enabled = canUndo,
                                shape = CutCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFF00E5FF),
                                    disabledContentColor = Color.White.copy(alpha = 0.2f)
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (canUndo) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.15f))
                            ) {
                                Text(stringResource(R.string.btn_clear), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.label_fx_effects),
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ModeCard(
                label = stringResource(R.string.mode_mosaic),
                icon = Icons.Default.GridOn,
                selected = maskMode == MainViewModel.MaskMode.MOSAIC,
                onClick = { onSwitchMode(MainViewModel.MaskMode.MOSAIC) }
            )
            ModeCard(
                label = stringResource(R.string.mode_blur),
                icon = Icons.Default.BlurOn,
                selected = maskMode == MainViewModel.MaskMode.BLUR,
                onClick = { onSwitchMode(MainViewModel.MaskMode.BLUR) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.label_strength),
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Slider(
                value = tempStrength,
                onValueChange = { 
                    tempStrength = it
                    onStrengthChange(it)
                },
                modifier = Modifier.weight(1f),
                colors = androidx.compose.material3.SliderDefaults.colors(
                    activeTrackColor = Color(0xFFFF00FF),
                    thumbColor = Color(0xFFFFD700),
                    inactiveTrackColor = Color(0xFFFF00FF).copy(alpha = 0.15f)
                )
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "${(tempStrength * 100).toInt()}%",
                color = Color(0xFF00E5FF),
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.width(42.dp),
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
fun ModeCardMini(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1f else 0.95f, label = "scale")
    val cardShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(cardShape)
            .then(
                if (selected) {
                    Modifier.border(
                        1.5.dp,
                        Brush.linearGradient(listOf(Color(0xFFFF00FF), Color(0xFF00E5FF))),
                        cardShape
                    )
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.08f), cardShape)
                }
            )
            .background(if (selected) Color(0xFFFF00FF).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.02f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                label,
                color = if (selected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DetectChip(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontWeight = FontWeight.Medium) },
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Color(0xFF00E5FF).copy(alpha = 0.2f),
            selectedLabelColor = Color(0xFF00E5FF),
            selectedLeadingIconColor = Color(0xFF00E5FF),
            containerColor = Color.Transparent,
            labelColor = Color.White.copy(alpha = 0.5f),
            iconColor = Color.White.copy(alpha = 0.5f)
        ),
        border = FilterChipDefaults.filterChipBorder(
            borderColor = Color.White.copy(alpha = 0.15f),
            selectedBorderColor = Color(0xFF00E5FF).copy(alpha = 0.5f),
            enabled = true,
            selected = selected
        )
    )
}

@Composable
fun ModeCard(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1f else 0.95f, label = "scale")
    val cardShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)

    Box(
        modifier = Modifier
            .scale(scale)
            .clip(cardShape)
            .then(
                if (selected) {
                    Modifier.border(
                        1.5.dp,
                        Brush.linearGradient(listOf(Color(0xFFFF00FF), Color(0xFF00E5FF))),
                        cardShape
                    )
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.08f), cardShape)
                }
            )
            .background(if (selected) Color(0xFFFF00FF).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.02f))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                label,
                color = if (selected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.5f),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
            if (selected) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ─── 错误页 ───
@Composable
fun ErrorPage(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("😵", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(message, color = OnSurface, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) {
                Text(stringResource(R.string.btn_retry))
            }
        }
    }
}
