package com.example.bubblelevel.ui

import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bubblelevel.BubbleLevelViewModel
import com.example.bubblelevel.LevelMode
import com.example.bubblelevel.ThemeMode
import com.example.bubblelevel.ui.components.BubbleLevelView
import com.example.bubblelevel.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BubbleLevelScreen(viewModel: BubbleLevelViewModel) {
    val isMenuOpen by viewModel.isMenuOpen.collectAsState()
    val isRulerOpen by viewModel.isRulerOpen.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val rotateScreenEnabled by viewModel.rotateScreenEnabled.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val context = LocalContext.current

    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemDark
    }

    // Handle Keep Screen On
    LaunchedEffect(keepScreenOn) {
        val activity = context as? ComponentActivity
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Handle Screen Rotation
    LaunchedEffect(rotateScreenEnabled) {
        val activity = context as? ComponentActivity
        activity?.requestedOrientation = if (rotateScreenEnabled) {
            ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    when {
        isRulerOpen -> RulerScreen(viewModel, isDark)
        isMenuOpen -> MenuScreen(viewModel, isDark)
        else -> MainLevelContent(viewModel, isDark)
    }
}

@Composable
fun MainLevelContent(viewModel: BubbleLevelViewModel, isDark: Boolean) {
    val state by viewModel.orientation.collectAsState()
    val mode by viewModel.mode.collectAsState()
    val isFlashlightOn by viewModel.isFlashlightOn.collectAsState()
    val isLocked by viewModel.isLocked.collectAsState()
    val soundEnabled by viewModel.soundAlertEnabled.collectAsState()
    val vibrationEnabled by viewModel.vibrationAlertEnabled.collectAsState()
    val strings by viewModel.strings.collectAsState()
    
    var calibrationMessage by remember { mutableStateOf<String?>(null) }
    var lastMessage by remember { mutableStateOf("") }

    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val context = LocalContext.current
    val vibrator = remember { 
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(android.os.VibratorManager::class.java)
            vibratorManager!!.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator
        }
    }
    
    val toneGenerator = remember { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100) }
    DisposableEffect(Unit) {
        onDispose {
            toneGenerator.release()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.calibrationEvent.collect { result ->
            val message = when (result) {
                BubbleLevelViewModel.CalibrationResult.SUCCESS -> strings.calibrated
                BubbleLevelViewModel.CalibrationResult.FAILURE -> strings.failed
                BubbleLevelViewModel.CalibrationResult.RESET -> strings.reset
            }
            lastMessage = message
            calibrationMessage = message
        }
    }

    LaunchedEffect(calibrationMessage) {
        if (calibrationMessage != null) {
            delay(2000)
            calibrationMessage = null
        }
    }

    LaunchedEffect(state.isLevel) {
        if (state.isLevel) {
            if (soundEnabled) {
                toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 150)
            }
            if (vibrationEnabled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(android.os.VibrationEffect.createOneShot(100, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(100)
                }
            }
        }
    }
    
    val bgColor = if (isDark) BackgroundDark else BackgroundLight
    val highlightColor = if (isDark) Color(0xFF3D444F) else Color.White
    val textColor = if (isDark) Color.White else TextDark
    val cardBg = if (isDark) CardBackground else CardBackgroundLight
    val borderCol = if (isDark) Color.White.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                val highlightRadius = size.minDimension * 0.8f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(highlightColor.copy(alpha = if (isDark) 0.6f else 0.8f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = highlightRadius
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(highlightColor.copy(alpha = if (isDark) 0.6f else 0.8f), Color.Transparent),
                        center = Offset(this.size.width, this.size.height),
                        radius = highlightRadius
                    )
                )
            }
            .padding(top = 24.dp, bottom = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(if (state.isLevel) Color(0xFF8BC34A) else if (isDark) PrimaryNeon else PrimaryNeonLight, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.level,
                        color = textColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                
                ModeToggle(
                    currentMode = mode,
                    onModeSelected = { viewModel.setMode(it) },
                    strings = strings,
                    isDark = isDark
                )
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Box(
                modifier = Modifier.size(320.dp),
                contentAlignment = Alignment.Center
            ) {
                BubbleLevelView(
                    pitch = state.pitch,
                    roll = state.roll,
                    wallAngle = state.wallAngle,
                    isLevel = state.isLevel,
                    mode = mode,
                    isDark = isDark
                )
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Box(
                modifier = Modifier.height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (state.isLevel) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF8BC34A).copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = strings.levelPill,
                            color = Color.Black,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mode == LevelMode.SURFACE) {
                    InfoCard(label = strings.pitch, value = state.pitch, isDark = isDark)
                    Spacer(modifier = Modifier.width(16.dp))
                    InfoCard(label = strings.roll, value = state.roll, isDark = isDark)
                } else {
                    InfoCard(label = strings.angle, value = state.wallAngle, isDark = isDark)
                }
            }
            
            Box(
                modifier = Modifier.height(64.dp).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                this@Column.AnimatedVisibility(
                    visible = calibrationMessage != null,
                    enter = fadeIn(animationSpec = tween(600)),
                    exit = fadeOut(animationSpec = tween(2000))
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        (if (isDark) Color.White else Color.Black).copy(alpha = 0.15f),
                                        cardBg,
                                        (if (isDark) Color.Black else Color.White).copy(alpha = 0.2f)
                                    )
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                            .padding(horizontal = 24.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = lastMessage,
                            color = if (lastMessage == strings.failed) Color.Red else (if (isDark) PrimaryNeon else PrimaryNeonLight),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .background(cardBg, RoundedCornerShape(12.dp))
                    .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                                    viewModel.calibrate()
                                },
                                onLongPress = {
                                    if (vibrationEnabled) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            vibrator.vibrate(android.os.VibrationEffect.createOneShot(200, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                                        } else {
                                            @Suppress("DEPRECATION")
                                            vibrator.vibrate(200)
                                        }
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.resetCalibration()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CalibrateIcon(tint = textColor)
                }
                IconButton(onClick = {
                    view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                    viewModel.toggleFlashlight()
                }) {
                    Icon(
                        imageVector = if (isFlashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                        contentDescription = strings.flashlight,
                        tint = if (isFlashlightOn) (if (isDark) PrimaryNeon else PrimaryNeonLight) else textColor
                    )
                }
                IconButton(onClick = {
                    view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                    viewModel.toggleLock()
                }) {
                    Icon(
                        imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = strings.lock,
                        tint = if (isLocked) (if (isDark) PrimaryNeon else PrimaryNeonLight) else textColor
                    )
                }
                IconButton(onClick = {
                    view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                    viewModel.toggleRuler()
                }) {
                    Icon(
                        imageVector = Icons.Default.Straighten,
                        contentDescription = strings.ruler,
                        tint = textColor
                    )
                }
                IconButton(onClick = {
                    view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                    viewModel.toggleMenu()
                }) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = strings.menu,
                        tint = textColor
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun MenuScreen(viewModel: BubbleLevelViewModel, isDark: Boolean) {
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val rotateScreenEnabled by viewModel.rotateScreenEnabled.collectAsState()
    val soundAlert by viewModel.soundAlertEnabled.collectAsState()
    val vibrationAlert by viewModel.vibrationAlertEnabled.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val strings by viewModel.strings.collectAsState()
    val languages = viewModel.availableLanguages
    val view = LocalView.current

    var isLanguageMenuExpanded by remember { mutableStateOf(false) }
    var isThemeMenuExpanded by remember { mutableStateOf(false) }

    val bgColor = if (isDark) BackgroundDark else BackgroundLight
    val highlightColor = if (isDark) Color(0xFF3D444F) else Color.White
    val textColor = if (isDark) Color.White else TextDark

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                val highlightRadius = size.minDimension * 0.8f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(highlightColor.copy(alpha = if (isDark) 0.6f else 0.8f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = highlightRadius
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(highlightColor.copy(alpha = if (isDark) 0.6f else 0.8f), Color.Transparent),
                        center = Offset(this.size.width, this.size.height),
                        radius = highlightRadius
                    )
                )
            }
            .padding(top = 12.dp, start = 24.dp, end = 24.dp, bottom = 80.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                IconButton(onClick = {
                    view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                    viewModel.toggleMenu()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = textColor)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = strings.settings,
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsItem(
                label = strings.keepScreenOn,
                checked = keepScreenOn,
                onCheckedChange = { viewModel.setKeepScreenOn(it) },
                isDark = isDark
            )

            SettingsItem(
                label = strings.rotateScreen,
                checked = rotateScreenEnabled,
                onCheckedChange = { viewModel.setRotateScreen(it) },
                isDark = isDark
            )
            
            SettingsItem(
                label = strings.soundAlert,
                checked = soundAlert,
                onCheckedChange = { viewModel.setSoundAlert(it) },
                isDark = isDark
            )
            
            SettingsItem(
                label = strings.vibrationAlert,
                checked = vibrationAlert,
                onCheckedChange = { viewModel.setVibrationAlert(it) },
                isDark = isDark
            )

            val themeLabel = when (themeMode) {
                ThemeMode.DARK -> strings.dark
                ThemeMode.LIGHT -> strings.light
                ThemeMode.SYSTEM -> strings.system
            }
            SelectionSettingsItem(
                label = strings.colorTheme,
                selectedOption = themeLabel,
                options = listOf(strings.dark, strings.light, strings.system),
                isExpanded = isThemeMenuExpanded,
                onExpandedChange = { isThemeMenuExpanded = it },
                onOptionSelected = { 
                    val newMode = when (it) {
                        strings.dark -> ThemeMode.DARK
                        strings.light -> ThemeMode.LIGHT
                        else -> ThemeMode.SYSTEM
                    }
                    viewModel.setThemeMode(newMode)
                    isThemeMenuExpanded = false
                },
                isDark = isDark
            )

            SelectionSettingsItem(
                label = strings.language,
                selectedOption = currentLanguage,
                options = languages,
                isExpanded = isLanguageMenuExpanded,
                onExpandedChange = { isLanguageMenuExpanded = it },
                onOptionSelected = { 
                    viewModel.setLanguage(it)
                    isLanguageMenuExpanded = false
                },
                isDark = isDark
            )
        }
    }
}

@Composable
fun RulerScreen(viewModel: BubbleLevelViewModel, isDark: Boolean) {
    val rulerUnit by viewModel.rulerUnit.collectAsState()
    val caliperPos by viewModel.caliperPositionPx.collectAsState()
    val strings by viewModel.strings.collectAsState()
    val view = LocalView.current

    val bgColor = if (isDark) BackgroundDark else BackgroundLight
    val highlightColor = if (isDark) Color(0xFF3D444F) else Color.White
    val textColor = if (isDark) Color.White else TextDark

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                val highlightRadius = size.minDimension * 0.8f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(highlightColor.copy(alpha = if (isDark) 0.6f else 0.8f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = highlightRadius
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(highlightColor.copy(alpha = if (isDark) 0.6f else 0.8f), Color.Transparent),
                        center = Offset(this.size.width, this.size.height),
                        radius = highlightRadius
                    )
                )
            }
            .padding(top = 12.dp, start = 0.dp, end = 0.dp, bottom = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                IconButton(onClick = {
                    view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                    viewModel.toggleRuler()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = textColor)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = strings.rulerTitle,
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.weight(1f))
                
                Row(
                    modifier = Modifier
                        .background((if (isDark) Color.Black else Color.White).copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                        .padding(4.dp)
                ) {
                    listOf(BubbleLevelViewModel.RulerUnit.CM, BubbleLevelViewModel.RulerUnit.INCH).forEach { unit ->
                        val isSelected = rulerUnit == unit
                        val label = if (unit == BubbleLevelViewModel.RulerUnit.CM) strings.cm else strings.inch
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) ValueGold else Color.Transparent)
                                .clickable {
                                    view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                                    viewModel.setRulerUnit(unit)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) (if (isDark) Color.Black else Color.White) else (if (isDark) TextGray else TextGrayLight),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Ruler Area
            var rulerHeight by remember { mutableStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { rulerHeight = it.height.toFloat() }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val newPos = (caliperPos + dragAmount.y).coerceIn(0f, rulerHeight)
                            viewModel.setCaliperPositionPx(newPos)
                        }
                    }
            ) {
                RulerCanvas(unit = rulerUnit, isDark = isDark, caliperPos = caliperPos)
            }
        }
    }
}

@Composable
fun RulerCanvas(unit: BubbleLevelViewModel.RulerUnit, isDark: Boolean, caliperPos: Float) {
    val context = LocalContext.current
    val metrics = context.resources.displayMetrics
    
    // Physical pixels per inch/mm
    val yDpi = metrics.ydpi 
    val pixelsPerInch = yDpi
    val pixelsPerMm = pixelsPerInch / 25.4f

    val tickColor = if (isDark) Color.White.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.4f)
    val primary = if (isDark) PrimaryNeon else PrimaryNeonLight

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // 0. Shaded Area (Level Green color)
        if (caliperPos > 0) {
            drawRect(
                color = Color(0xFF8BC34A).copy(alpha = 0.25f),
                topLeft = Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(width, caliperPos)
            )
        }

        if (unit == BubbleLevelViewModel.RulerUnit.CM) {
            val totalMm = (height / pixelsPerMm).toInt()
            for (i in 0..totalMm) {
                val y = i * pixelsPerMm
                val isMajor = i % 10 == 0
                val isMedium = i % 5 == 0 && !isMajor
                val tickWidth = when {
                    isMajor -> 40.dp.toPx()
                    isMedium -> 25.dp.toPx()
                    else -> 15.dp.toPx()
                }
                drawLine(color = tickColor, start = Offset(0f, y), end = Offset(tickWidth, y), strokeWidth = 1.dp.toPx())
                drawLine(color = tickColor, start = Offset(width, y), end = Offset(width - tickWidth, y), strokeWidth = 1.dp.toPx())

                if (isMajor) {
                    val label = (i / 10).toString()
                    val paint = android.graphics.Paint().apply {
                        color = if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
                        alpha = (0.6f * 255).toInt()
                        textSize = 14.sp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                    
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        tickWidth + 16.dp.toPx(),
                        y + 5.dp.toPx(),
                        paint
                    )
                    
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        width - tickWidth - 16.dp.toPx(),
                        y + 5.dp.toPx(),
                        paint
                    )
                }
            }
        } else {
            val stepInch = pixelsPerInch / 16f
            val totalSteps = (height / stepInch).toInt()
            for (i in 0..totalSteps) {
                val y = i * stepInch
                val isInch = i % 16 == 0
                val isHalf = i % 8 == 0 && !isInch
                val isQuarter = i % 4 == 0 && !isHalf && !isInch
                val isEighth = i % 2 == 0 && !isQuarter && !isHalf && !isInch
                val tickWidth = when {
                    isInch -> 40.dp.toPx()
                    isHalf -> 30.dp.toPx()
                    isQuarter -> 20.dp.toPx()
                    isEighth -> 15.dp.toPx()
                    else -> 10.dp.toPx()
                }
                drawLine(color = tickColor, start = Offset(0f, y), end = Offset(tickWidth, y), strokeWidth = 1.dp.toPx())
                drawLine(color = tickColor, start = Offset(width, y), end = Offset(width - tickWidth, y), strokeWidth = 1.dp.toPx())

                if (isInch) {
                    val label = (i / 16).toString()
                    val paint = android.graphics.Paint().apply {
                        color = if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
                        alpha = (0.6f * 255).toInt()
                        textSize = 14.sp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                    
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        tickWidth + 16.dp.toPx(),
                        y + 5.dp.toPx(),
                        paint
                    )
                    
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        width - tickWidth - 16.dp.toPx(),
                        y + 5.dp.toPx(),
                        paint
                    )
                }
            }
        }

        // Draw Caliper
        if (caliperPos >= 0) {
            val handleRadius = 10.dp.toPx()
            val innerGlowRadius = handleRadius * 0.8f
            val markerOffset = 30.dp.toPx() // Moved 15dp more towards the edges (inner edge now at tick tip)
            val bubbleBaseColor = primary
            val bubbleDeepColor = if (isDark) Color(0xFF6B8E23) else Color(0xFF4C6A16)
            
            // Connecting Line (Extended to screen edges)
            drawLine(
                color = primary.copy(alpha = 0.6f),
                start = Offset(0f, caliperPos),
                end = Offset(width, caliperPos),
                strokeWidth = 1.dp.toPx()
            )

            // Left Marker (Green Gradient)
            val leftCenter = Offset(markerOffset, caliperPos)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(bubbleBaseColor, bubbleDeepColor),
                    center = leftCenter,
                    radius = handleRadius
                ),
                radius = handleRadius,
                center = leftCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.4f),
                radius = innerGlowRadius / 3f,
                center = Offset(leftCenter.x - 3.dp.toPx(), leftCenter.y - 3.dp.toPx())
            )

            // Right Marker (Green Gradient)
            val rightCenter = Offset(width - markerOffset, caliperPos)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(bubbleBaseColor, bubbleDeepColor),
                    center = rightCenter,
                    radius = handleRadius
                ),
                radius = handleRadius,
                center = rightCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.4f),
                radius = innerGlowRadius / 3f,
                center = Offset(rightCenter.x - 3.dp.toPx(), rightCenter.y - 3.dp.toPx())
            )
        }

        // 5. Measurement Value (Centrally located, traveling with line)
        if (caliperPos > 0) {
            val measurementValue = if (unit == BubbleLevelViewModel.RulerUnit.CM) {
                (caliperPos / pixelsPerMm) / 10f
            } else {
                caliperPos / pixelsPerInch
            }
            
            val text = "%.2f".format(measurementValue)
            
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.argb(255, 226, 192, 68) // ValueGold
                textSize = 32.sp.toPx()
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
            }

            val textLength = paint.measureText(text)
            val padding = 4.dp.toPx()
            val isNearBottom = caliperPos + padding + textLength > height
            
            paint.textAlign = if (isNearBottom) android.graphics.Paint.Align.RIGHT else android.graphics.Paint.Align.LEFT
            
            val fontMetrics = paint.fontMetrics
            val x = width / 2f + (fontMetrics.ascent + fontMetrics.descent) / 2f
            val y = if (isNearBottom) caliperPos - padding else caliperPos + padding
            
            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.rotate(90f, x, y)
            drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
            drawContext.canvas.nativeCanvas.restore()
        }
    }
}

@Composable
fun SettingsItem(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, isDark: Boolean) {
    val view = LocalView.current
    val cardBg = if (isDark) CardBackground else CardBackgroundLight
    val borderCol = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f)
    val textColor = if (isDark) Color.White else TextDark
    val primary = if (isDark) PrimaryNeon else PrimaryNeonLight

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(cardBg, RoundedCornerShape(12.dp))
            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp)
            .height(56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Switch(
            checked = checked,
            onCheckedChange = {
                view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = primary,
                checkedTrackColor = primary.copy(alpha = 0.5f),
                uncheckedThumbColor = if (isDark) TextGray else TextGrayLight,
                uncheckedTrackColor = (if (isDark) Color.Black else Color.White).copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
fun SelectionSettingsItem(
    label: String,
    selectedOption: String,
    options: List<String>,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onOptionSelected: (String) -> Unit,
    isDark: Boolean
) {
    val view = LocalView.current
    val cardBg = if (isDark) CardBackground else CardBackgroundLight
    val borderCol = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f)
    val textColor = if (isDark) Color.White else TextDark
    val primary = if (isDark) PrimaryNeon else PrimaryNeonLight

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(cardBg, RoundedCornerShape(12.dp))
            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
            .clickable { 
                view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                onExpandedChange(!isExpanded) 
            }
            .padding(horizontal = 16.dp)
            .height(56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = selectedOption, color = primary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Icon(imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, tint = if (isDark) TextGray else TextGrayLight, modifier = Modifier.size(20.dp))
            }
            DropdownMenu(
                expanded = isExpanded,
                onDismissRequest = { onExpandedChange(false) },
                modifier = Modifier.background(cardBg).border(1.dp, borderCol, RoundedCornerShape(8.dp))
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(text = option, color = if (option == selectedOption) primary else textColor, fontSize = 14.sp) },
                        onClick = {
                            view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                            onOptionSelected(option)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CalibrateIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(24.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = 7.dp.toPx()
        drawCircle(color = tint, radius = radius, center = center, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(color = tint, radius = 2.dp.toPx(), center = center)
        val tickLength = 4.dp.toPx()
        listOf(0.0, 90.0, 180.0, 270.0).forEach { angleDeg ->
            val angleRad = Math.toRadians(angleDeg)
            drawLine(
                color = tint,
                start = Offset((center.x + cos(angleRad) * radius).toFloat(), (center.y + sin(angleRad) * radius).toFloat()),
                end = Offset((center.x + cos(angleRad) * (radius + tickLength)).toFloat(), (center.y + sin(angleRad) * (radius + tickLength)).toFloat()),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

@Composable
fun ModeToggle(currentMode: LevelMode, onModeSelected: (LevelMode) -> Unit, strings: com.example.bubblelevel.AppStrings, isDark: Boolean) {
    val view = LocalView.current
    val textColor = if (isDark) Color.Black else Color.White
    val uncheckedTextColor = if (isDark) TextGray else TextGrayLight
    Row(modifier = Modifier.background((if (isDark) Color.Black else Color.White).copy(alpha = 0.3f), RoundedCornerShape(20.dp)).padding(4.dp)) {
        LevelMode.entries.forEach { mode ->
            val isSelected = currentMode == mode
            val label = if (mode == LevelMode.SURFACE) strings.surface else strings.wall
            Box(modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (isSelected) ValueGold else Color.Transparent).clickable {
                view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                onModeSelected(mode)
            }.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text(text = label, color = if (isSelected) textColor else uncheckedTextColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun InfoCard(label: String, value: Float, modifier: Modifier = Modifier, isDark: Boolean) {
    val cardBg = if (isDark) CardBackground else CardBackgroundLight
    val borderCol = if (isDark) Color.White.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.1f)
    val labelColor = if (isDark) TextGray else TextGrayLight
    Column(
        modifier = modifier.width(150.dp).background(cardBg, RoundedCornerShape(12.dp)).border(1.dp, borderCol, RoundedCornerShape(12.dp)).padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, color = labelColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "%+.1f°".format(value),
            color = ValueGold,
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            maxLines = 1,
            softWrap = false
        )
    }
}
