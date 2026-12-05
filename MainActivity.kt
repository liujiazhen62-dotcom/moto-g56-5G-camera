app/src/main/java/com/motorola/g56/camera/package com.motorola.g56.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.RggbChannelVector
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Range
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ConcurrentCamera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object HardwareVolumeKeyBridge {
    var onVolumeKeyAction: ((isVolumeUp: Boolean) -> Boolean)? = null
}

data class CustomCubeLut3D(
    val name: String,
    val size: Int,
    val table: FloatArray
)

object CustomLutRepository {
    var activeCubeLut: CustomCubeLut3D? = null
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val initialModeExtra = intent?.getStringExtra("launch_mode")
        val initialMode = when {
            initialModeExtra == "NIGHT_SIGHT" -> AppMode.NIGHT_SIGHT
            initialModeExtra == "CINEMATIC_VIDEO" -> AppMode.CINEMATIC_VIDEO
            intent?.action == "android.media.action.VIDEO_CAMERA" -> AppMode.PRO_VIDEO
            else -> AppMode.PIXEL_ZOOM_PHOTO
        }

        setContent {
            MaterialTheme {
                MotoApexAIAutoSceneMasterApp(initialLaunchMode = initialMode)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            val handled = HardwareVolumeKeyBridge.onVolumeKeyAction?.invoke(keyCode == KeyEvent.KEYCODE_VOLUME_UP) ?: false
            if (handled) return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

private val DarkroomBlack = Color(0xFF050507)
private val ChassisSurface = Color(0xFF101014)
private val FrostedPanel = Color(0xD916161C)
private val FrostedPill = Color(0xB322222A)
private val ChampagneGold = Color(0xFFE6B450)
private val MoonlitAmber = Color(0xFFF5CE6C)
private val PeakingCyan = Color(0xFF00E5FF)
private val VuEmerald = Color(0xFF2ECC71)
private val LeicaRedDot = Color(0xFFE03131)
private val IvoryWhite = Color(0xFFF6F6F8)
private val SlateSilver = Color(0xFF8E8E98)
private val SubtleStroke = Color(0x26FFFFFF)

enum class AppMode(val title: String) {
    NIGHT_SIGHT("NIGHT"),
    NIGHT_VIDEO("NIGHT VID"),
    LONG_EXPOSURE("LONG EXP"),
    TIME_LAPSE("TIMELAPSE"),
    CINEMATIC_VIDEO("CINEMATIC"),
    PRO_VIDEO("VIDEO"),
    PIXEL_ZOOM_PHOTO("PHOTO"),
    FOCUS_STACK("STACK MACRO"),
    DOC_SCAN("DOC SCAN"),
    DOUBLE_EXPOSURE("DOUBLE EXP"),
    ULTRA_WIDE_8MP("0.5× WIDE"),
    SELFIE_32MP("32MP SELFIE"),
    PRO_MANUAL("PRO"),
    DUAL_CAMERA("DUAL"),
    FRONT_WIDE_VIDEO("WIDE VID"),
    SLOW_MOTION("SLO-MO")
}

enum class AiProcessingEngineMode(val label: String) {
    GPU_SUPER_AI("GPU⚡AI"),
    LOG_10BIT("10-BIT LOG"),
    DNG_RAW_AI("DNG+AI"),
    PROCESS_ZERO("ZERO")
}

enum class VolumeButtonMode(val label: String) {
    SHUTTER("VOL:SHUTTER"),
    ZOOM("VOL:ZOOM"),
    SYSTEM("VOL:SYS")
}

enum class AnamorphicDeSqueeze(val label: String, val factorX: Float) {
    OFF("ANA OFF", 1.0f),
    X1_33("ANA 1.33×", 1.33f),
    X1_55("ANA 1.55×", 1.55f)
}

enum class TelemetryScopeMode {
    LUMA_HISTOGRAM,
    RGB_PARADE
}

enum class CustomPresetSlot(val code: String, val desc: String) {
    NONE("STD", "Manual"),
    C1_STREET("C1", "Street 35mm"),
    C2_PORTRAIT("C2", "Cinema f/2.0"),
    C3_ASTRO("C3", "Astro 6S")
}

enum class LongExposureStyle(val label: String, val durationSec: Int) {
    LIGHT_TRAILS("TRAILS 6S", 6),
    SILKY_WATER("SILKY 4S", 4),
    ASTRO_TRAILS("STAR 12S", 12)
}

enum class DoubleExposureBlend(val label: String) {
    SCREEN("SCREEN LIGHT"),
    OVERLAY("ART OVERLAY")
}

enum class CompositionGridStyle(val label: String) {
    OFF("GRID OFF"),
    THIRDS("3×3 GRID"),
    GOLDEN_RATIO("PHI GRID")
}

enum class OpticalLutProfile(val label: String, val badgeColor: Color, val tintOverlay: Color) {
    NATURAL("STD", IvoryWhite, Color.Transparent),
    LEICA_VIVID("VIVID", ChampagneGold, Color(0x12E5A93C)),
    CLASSIC_CHROME("CHROME", Color(0xFF74A9D8), Color(0x143B5978)),
    KODAK_GOLD("GOLD", Color(0xFFF5B041), Color(0x16F5B041)),
    NOIR_BW("MONO", SlateSilver, Color(0x22000000)),
    CUSTOM_CUBE("3D .CUBE", PeakingCyan, Color(0x1000E5FF))
}

enum class NightExposureTier(val label: String, val frames: Int) {
    HANDHELD("AUTO 2S", 4),
    TRIPOD_ASTRO("ASTRO 6S", 7)
}

enum class NightVideoProfile(val label: String, val minFps: Int, val maxFps: Int) {
    ULTRA_LOW_LIGHT("24FPS +LUX", 15, 24),
    BALANCED_30FPS("30FPS", 24, 30)
}

enum class ProParameterTab(val label: String) {
    ISO("ISO"),
    SHUTTER("SHUTTER"),
    WHITE_BALANCE("TEMP"),
    MANUAL_FOCUS("FOCUS")
}

enum class ViewfinderAspect(val label: String, val ratio: Float?) {
    RATIO_4_3("4:3", 3f / 4f),
    RATIO_16_9("16:9", 9f / 16f),
    FULL("FULL", null)
}

data class MediaGalleryItem(
    val uri: Uri,
    val name: String,
    val isVideo: Boolean,
    val dateAdded: Long
)

private fun buildOpticalColorMatrix(lut: OpticalLutProfile): ColorMatrix {
    val cm = ColorMatrix()
    when (lut) {
        OpticalLutProfile.LEICA_VIVID -> {
            cm.setSaturation(1.22f)
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.14f, 0f, 0f, 0f, -14f,
                        0f, 1.10f, 0f, 0f, -10f,
                        0f, 0f, 1.06f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        OpticalLutProfile.CLASSIC_CHROME -> {
            cm.setSaturation(0.76f)
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.05f, 0f, 0f, 0f, -4f,
                        0f, 1.04f, 0f, 0f, 2f,
                        0f, 0f, 1.12f, 0f, 8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        OpticalLutProfile.KODAK_GOLD -> {
            cm.setSaturation(1.12f)
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.12f, 0.04f, 0f, 0f, 8f,
                        0f, 1.05f, 0f, 0f, 4f,
                        0f, 0f, 0.88f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        OpticalLutProfile.NOIR_BW -> {
            cm.setSaturation(0f)
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.28f, 0f, 0f, 0f, -24f,
                        0f, 1.28f, 0f, 0f, -24f,
                        0f, 0f, 1.28f, 0f, -24f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        else -> {}
    }
    return cm
}

@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun MotoApexAIAutoSceneMasterApp(initialLaunchMode: AppMode = AppMode.PIXEL_ZOOM_PHOTO) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var hasPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermissions = permissions.values.all { it }
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions) {
            val perms = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.READ_MEDIA_IMAGES)
                perms.add(Manifest.permission.READ_MEDIA_VIDEO)
            } else {
                perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    var rollAngleDeg by remember { mutableFloatStateOf(0f) }
    var isSteady by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val gyro = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                when (event?.sensor?.type) {
                    Sensor.TYPE_GYROSCOPE -> {
                        val v = event.values
                        val movement = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                        isSteady = movement < 0.35f
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        val x = event.values[0]
                        val y = event.values[1]
                        val angle = Math.toDegrees(atan2(x.toDouble(), y.toDouble())).toFloat()
                        rollAngleDeg = angle.coerceIn(-45f, 45f)
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        gyro?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        accel?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    var windCutEnabled by remember { mutableStateOf(true) }
    var vuLevelLeft by remember { mutableFloatStateOf(0.15f) }
    var vuLevelRight by remember { mutableFloatStateOf(0.18f) }

    LaunchedEffect(hasPermissions, windCutEnabled, isRecording) {
        if (!hasPermissions) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val sampleRate = 16000
            val bufSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(1024)
            var audioRecord: AudioRecord? = null
            try {
                val source = if (windCutEnabled) MediaRecorder.AudioSource.VOICE_RECOGNITION else MediaRecorder.AudioSource.UNPROCESSED
                @SuppressLint("MissingPermission")
                audioRecord = AudioRecord(source, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize)
                if (audioRecord.state == AudioRecord.STATE_INITIALIZED) {
                    audioRecord.startRecording()
                    val buffer = ShortArray(bufSize / 2)
                    while (isActive) {
                        val read = audioRecord.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            var sumSq = 0.0
                            for (i in 0 until read) {
                                val s = buffer[i].toDouble()
                                sumSq += s * s
                            }
                            val rms = sqrt(sumSq / read)
                            val normDb = (ln(rms.coerceAtLeast(1.0)) / ln(32768.0)).toFloat().coerceIn(0.05f, 1.0f)
                            vuLevelLeft = normDb
                            vuLevelRight = (normDb * 0.94f + 0.03f).coerceIn(0.05f, 1.0f)
                        }
                        delay(120)
                    }
                }
            } catch (_: Exception) {
            } finally {
                try {
                    audioRecord?.stop()
                    audioRecord?.release()
                } catch (_: Exception) {}
            }
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var currentMode by remember { mutableStateOf(initialLaunchMode) }
    var activeLut by remember { mutableStateOf(OpticalLutProfile.NATURAL) }
    var customCubeLutName by remember { mutableStateOf<String?>(null) }
    var viewfinderAspect by remember { mutableStateOf(ViewfinderAspect.RATIO_4_3) }
    var aiEngineMode by remember { mutableStateOf(AiProcessingEngineMode.GPU_SUPER_AI) }

    // v32.0 Advanced Multi-Scene AI Recommendation States
    var suggestedAiMode by remember { mutableStateOf<AppMode?>(null) }
    var suggestedModeLabel by remember { mutableStateOf("") }

    val cubeLutPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val parsed = parseCube3dLutFile(context, uri)
                if (parsed != null) {
                    CustomLutRepository.activeCubeLut = parsed
                    customCubeLutName = parsed.name
                    activeLut = OpticalLutProfile.CUSTOM_CUBE
                    Toast.makeText(context, "已載入 3D LUT：${parsed.name} (${parsed.size}³)", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "無效的 .cube 3D LUT 檔案格式", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var falseColorEnabled by remember { mutableStateOf(false) }
    var falseColorOverlayBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var detectedQrPayload by remember { mutableStateOf<String?>(null) }

    var anamorphicMode by remember { mutableStateOf(AnamorphicDeSqueeze.OFF) }
    var scopeMode by remember { mutableStateOf(TelemetryScopeMode.LUMA_HISTOGRAM) }
    var autoHorizonLock by remember { mutableStateOf(false) }
    var activePresetSlot by remember { mutableStateOf(CustomPresetSlot.NONE) }

    var leicaWatermarkEnabled by remember { mutableStateOf(true) }
    var volumeButtonMode by remember { mutableStateOf(VolumeButtonMode.SHUTTER) }
    var faceTrackingEnabled by remember { mutableStateOf(true) }
    var detectedFacesNormalized by remember { mutableStateOf<List<RectF>>(emptyList()) }

    var controlDrawerExpanded by remember { mutableStateOf(false) }

    var nightTier by remember { mutableStateOf(NightExposureTier.HANDHELD) }
    var nightVideoProfile by remember { mutableStateOf(NightVideoProfile.ULTRA_LOW_LIGHT) }
    var nightVideoBoostEnabled by remember { mutableStateOf(true) }
    var longExpStyle by remember { mutableStateOf(LongExposureStyle.LIGHT_TRAILS) }
    var hardwareNightExtensionActive by remember { mutableStateOf(false) }

    var timeLapseSpeed by remember { mutableIntStateOf(30) }
    var doubleExpBlend by remember { mutableStateOf(DoubleExposureBlend.SCREEN) }
    var doubleExpFirstExposure by remember { mutableStateOf<Bitmap?>(null) }

    var targetZoomRatio by remember { mutableFloatStateOf(1.0f) }
    val smoothAnimatedZoom by animateFloatAsState(
        targetValue = targetZoomRatio,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "SmoothOpticalZoom"
    )
    var isPinchingZoom by remember { mutableStateOf(false) }
    val activeZoomRatio = if (isPinchingZoom) targetZoomRatio else smoothAnimatedZoom

    var showZoomRuler by remember { mutableStateOf(false) }
    var gridStyle by remember { mutableStateOf(CompositionGridStyle.THIRDS) }
    var showZebraHighlight by remember { mutableStateOf(false) }
    var focusPeakingEnabled by remember { mutableStateOf(true) }
    var macroLockEnabled by remember { mutableStateOf(false) }
    var frontScreenRingFlash by remember { mutableStateOf(false) }
    var selfTimerSec by remember { mutableIntStateOf(0) }
    var countdownRemaining by remember { mutableIntStateOf(0) }

    var lumaHistogram by remember { mutableStateOf(FloatArray(32) { 0.1f }) }
    var overexposedRatio by remember { mutableFloatStateOf(0f) }
    var peakingPointsNormalized by remember { mutableStateOf<List<Offset>>(emptyList()) }

    var activeProTab by remember { mutableStateOf(ProParameterTab.ISO) }
    var proIsoValue by remember { mutableIntStateOf(200) }
    var proShutterDenom by remember { mutableIntStateOf(125) }
    var proWhiteBalanceK by remember { mutableIntStateOf(5200) }
    var proManualFocusNorm by remember { mutableFloatStateOf(0.5f) }
    var proManualFocusActive by remember { mutableStateOf(false) }

    var dualPipCorner by remember { mutableIntStateOf(0) }
    var dualSupported by remember { mutableStateOf(true) }
    val latestFrontDualFrameRef = remember { AtomicReference<Bitmap?>(null) }

    var slowMoFactor by remember { mutableIntStateOf(2) }

    var portraitFocusLocked by remember { mutableStateOf(true) }
    var focusPointNormalized by remember { mutableStateOf(Offset(0.5f, 0.45f)) }
    var showFocusReticle by remember { mutableStateOf(true) }
    var evCompensationIndex by remember { mutableIntStateOf(0) }
    var evRange by remember { mutableStateOf(Range(-12, 12)) }
    var cinematicAperture by remember { mutableFloatStateOf(2.0f) }

    var isRecording by remember { mutableStateOf(false) }
    var recordingDurationSec by remember { mutableIntStateOf(0) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }

    var shutterFlashAlpha by remember { mutableFloatStateOf(0f) }
    val animatedFlashAlpha by animateFloatAsState(
        targetValue = shutterFlashAlpha,
        animationSpec = tween(durationMillis = 160),
        finishedListener = { shutterFlashAlpha = 0f },
        label = "ShutterFlash"
    )

    var galleryItems by remember { mutableStateOf<List<MediaGalleryItem>>(emptyList()) }
    var latestThumbnail by remember { mutableStateOf<Bitmap?>(null) }
    var showInAppGallery by remember { mutableStateOf(false) }

    var showPostRefocusEditor by remember { mutableStateOf(false) }
    var lastRecordedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var extractedFrameBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var isProcessing by remember { mutableStateOf(false) }
    var progressVal by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var processingTitle by remember { mutableStateOf("APEX AI AUTO MASTER") }
    var processingSubBadge by remember { mutableStateOf("GLES 3.0 • MULTI-SCENE AI • ZERO-THERMAL") }

    fun applyCustomPreset(slot: CustomPresetSlot) {
        activePresetSlot = slot
        val prefs = context.getSharedPreferences("lytia_camera_presets", Context.MODE_PRIVATE)
        when (slot) {
            CustomPresetSlot.C1_STREET -> {
                currentMode = AppMode.PIXEL_ZOOM_PHOTO
                lensFacing = CameraSelector.LENS_FACING_BACK
                targetZoomRatio = prefs.getFloat("C1_ZOOM", 1.35f)
                activeLut = OpticalLutProfile.valueOf(prefs.getString("C1_LUT", OpticalLutProfile.LEICA_VIVID.name)!!)
                leicaWatermarkEnabled = true
                autoHorizonLock = true
                selfTimerSec = 0
                Toast.makeText(context, "C1 街拍預設：35mm + LEICA VIVID + 水平鎖定", Toast.LENGTH_SHORT).show()
            }
            CustomPresetSlot.C2_PORTRAIT -> {
                currentMode = AppMode.CINEMATIC_VIDEO
                lensFacing = CameraSelector.LENS_FACING_BACK
                targetZoomRatio = prefs.getFloat("C2_ZOOM", 2.0f)
                activeLut = OpticalLutProfile.valueOf(prefs.getString("C2_LUT", OpticalLutProfile.KODAK_GOLD.name)!!)
                cinematicAperture = 1.8f
                faceTrackingEnabled = true
                Toast.makeText(context, "C2 電影人像預設：52mm f/1.8 + KODAK GOLD + 人眼追焦", Toast.LENGTH_SHORT).show()
            }
            CustomPresetSlot.C3_ASTRO -> {
                currentMode = AppMode.NIGHT_SIGHT
                lensFacing = CameraSelector.LENS_FACING_BACK
                targetZoomRatio = 1.0f
                nightTier = NightExposureTier.TRIPOD_ASTRO
                activeLut = OpticalLutProfile.NATURAL
                selfTimerSec = 3
                autoHorizonLock = true
                Toast.makeText(context, "C3 星空夜拍預設：ASTRO 6S + 3秒防震自拍 + 水平鎖定", Toast.LENGTH_SHORT).show()
            }
            CustomPresetSlot.NONE -> {}
        }
    }

    fun saveCurrentToPreset(slot: CustomPresetSlot) {
        if (slot == CustomPresetSlot.NONE) return
        val prefs = context.getSharedPreferences("lytia_camera_presets", Context.MODE_PRIVATE)
        val prefix = slot.code
        prefs.edit()
            .putFloat("${prefix}_ZOOM", activeZoomRatio)
            .putString("${prefix}_LUT", activeLut.name)
            .apply()
        Toast.makeText(context, "已將目前焦距與色彩存入 ${slot.code} 記憶槽！", Toast.LENGTH_SHORT).show()
    }

    fun refreshGallery() {
        coroutineScope.launch {
            val items = loadMotoGalleryItems(context)
            galleryItems = items
            if (items.isNotEmpty()) {
                val first = items.first()
                latestThumbnail = loadMediaThumbnail(context, first)
                if (first.isVideo && lastRecordedVideoUri == null) {
                    lastRecordedVideoUri = first.uri
                }
            }
        }
    }

    LaunchedEffect(hasPermissions) {
        if (hasPermissions) refreshGallery()
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingDurationSec = 0
            while (isRecording) {
                delay(1000)
                recordingDurationSec++
            }
        }
    }

    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val frontPipPreviewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()
    }
    val videoCapture = remember {
        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.FHD))
            .build()
        VideoCapture.withOutput(recorder)
    }

    // v32.0 Advanced Multi-Scene AI Auto-Switch Engine (Low-Power, Zero-Thermal, High-Accuracy)
    val imageAnalysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build().apply {
                setAnalyzer(analysisExecutor) { imageProxy ->
                    try {
                        val yPlane = imageProxy.planes[0]
                        val buffer = yPlane.buffer
                        val rowStride = yPlane.rowStride
                        val w = imageProxy.width
                        val h = imageProxy.height

                        val bins = IntArray(32)
                        var totalSamples = 0
                        var clippedSamples = 0
                        var sumLuma = 0L
                        var highEdgeCount = 0
                        val peakPts = ArrayList<Offset>(120)

                        val stepX = 24
                        val stepY = 24
                        var y = stepY
                        while (y < h - stepY) {
                            val rowOffset = y * rowStride
                            var x = stepX
                            while (x < w - stepX) {
                                val idx = rowOffset + x
                                if (idx + 2 < buffer.limit() && idx - 2 >= 0) {
                                    val luma = buffer.get(idx).toInt() and 0xFF
                                    sumLuma += luma
                                    val binIdx = (luma shr 3).coerceIn(0, 31)
                                    bins[binIdx]++
                                    if (luma >= 242) clippedSamples++
                                    totalSamples++

                                    val lLeft = buffer.get(idx - 2).toInt() and 0xFF
                                    val lRight = buffer.get(idx + 2).toInt() and 0xFF
                                    val grad = abs(lRight - lLeft)
                                    if (grad > 48) highEdgeCount++
                                    if (grad > 58 && peakPts.size < 150) {
                                        val normX = 1.0f - (y.toFloat() / h.toFloat())
                                        val normY = x.toFloat() / w.toFloat()
                                        peakPts.add(Offset(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f)))
                                    }
                                }
                                x += stepX
                            }
                            y += stepY
                        }

                        if (totalSamples > 0) {
                            val avgLuma = sumLuma / totalSamples
                            val maxBin = (bins.maxOrNull() ?: 1).coerceAtLeast(1)
                            lumaHistogram = FloatArray(32) { idx ->
                                (bins[idx].toFloat() / maxBin.toFloat()).coerceIn(0.05f, 1.0f)
                            }
                            overexposedRatio = clippedSamples.toFloat() / totalSamples.toFloat()
                            peakingPointsNormalized = peakPts

                            val edgeDensity = highEdgeCount.toFloat() / totalSamples.toFloat()

                            // Advanced Multi-Scene AI Recommendation Logic
                            when {
                                avgLuma < 38 && currentMode != AppMode.NIGHT_SIGHT -> {
                                    suggestedAiMode = AppMode.NIGHT_SIGHT
                                    suggestedModeLabel = "💡 建議切換至 NIGHT 夜拍模式"
                                }
                                overexposedRatio > 0.18 && avgLuma > 195 && currentMode != AppMode.DOC_SCAN -> {
                                    suggestedAiMode = AppMode.DOC_SCAN
                                    suggestedModeLabel = "💡 偵測到文件，建議切換至 DOC SCAN"
                                }
                                edgeDensity > 0.42 && activeZoomRatio <= 1.05f && currentMode != AppMode.FOCUS_STACK -> {
                                    suggestedAiMode = AppMode.FOCUS_STACK
                                    suggestedModeLabel = "💡 偵測到微距物體，建議切換 STACK 微距堆疊"
                                }
                                detectedFacesNormalized.isNotEmpty() && currentMode == AppMode.PIXEL_ZOOM_PHOTO -> {
                                    suggestedAiMode = AppMode.CINEMATIC_VIDEO
                                    suggestedModeLabel = "💡 偵測到人像，建議切換至 CINEMATIC 電影人像"
                                }
                                else -> {
                                    suggestedAiMode = null
                                    suggestedModeLabel = ""
                                }
                            }
                        }
                    } catch (_: Exception) {
                    } finally {
                        imageProxy.close()
                    }
                }
            }
    }

    val frontDualAnalyzer = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build().apply {
                setAnalyzer(analysisExecutor) { imageProxy ->
                    try {
                        val bmp = imageProxy.toBitmap()
                        val matrix = Matrix().apply {
                            postRotate(imageProxy.imageInfo.rotationDegrees.toFloat())
                            postScale(-1f, 1f)
                        }
                        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                        if (rotated != bmp) bmp.recycle()
                        val old = latestFrontDualFrameRef.getAndSet(rotated)
                        old?.recycle()
                    } catch (_: Exception) {
                    } finally {
                        imageProxy.close()
                    }
                }
            }
    }

    var cameraInstance by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(hasPermissions, lensFacing, currentMode) {
        if (!hasPermissions) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val provider = providerFuture.get()
            coroutineScope.launch {
                try {
                    provider.unbindAll()
                    hardwareNightExtensionActive = false
                    detectedFacesNormalized = emptyList()

                    val previewBuilder = Preview.Builder()
                    val extPreview = Camera2Interop.Extender(previewBuilder)
                    extPreview.setCaptureRequestOption(
                        CaptureRequest.STATISTICS_FACE_DETECT_MODE,
                        CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL
                    )
                    extPreview.setSessionCaptureCallback(object : CameraCaptureSession.CaptureCallback() {
                        override fun onCaptureCompleted(
                            session: CameraCaptureSession,
                            request: CaptureRequest,
                            result: TotalCaptureResult
                        ) {
                            val faces = result.get(CaptureResult.STATISTICS_FACES)
                            val sensorRect = request.get(CaptureRequest.SCALER_CROP_REGION)
                            if (faces != null && faces.isNotEmpty() && sensorRect != null && sensorRect.width() > 0 && sensorRect.height() > 0) {
                                val mapped = faces.take(2).map { face ->
                                    val b = face.bounds
                                    val nx1 = 1.0f - ((b.bottom - sensorRect.top).toFloat() / sensorRect.height().toFloat())
                                    val ny1 = (b.left - sensorRect.left).toFloat() / sensorRect.width().toFloat()
                                    val nx2 = 1.0f - ((b.top - sensorRect.top).toFloat() / sensorRect.height().toFloat())
                                    val ny2 = (b.right - sensorRect.left).toFloat() / sensorRect.width().toFloat()
                                    val finalX1 = if (lensFacing == CameraSelector.LENS_FACING_FRONT) (1f - nx2) else nx1
                                    val finalX2 = if (lensFacing == CameraSelector.LENS_FACING_FRONT) (1f - nx1) else nx2
                                    RectF(
                                        finalX1.coerceIn(0.02f, 0.98f),
                                        ny1.coerceIn(0.02f, 0.98f),
                                        finalX2.coerceIn(0.02f, 0.98f),
                                        ny2.coerceIn(0.02f, 0.98f)
                                    )
                                }
                                detectedFacesNormalized = mapped
                            } else if (detectedFacesNormalized.isNotEmpty()) {
                                detectedFacesNormalized = emptyList()
                            }
                        }
                    })

                    if (currentMode == AppMode.DUAL_CAMERA) {
                        val concurrentInfos = provider.availableConcurrentCameraInfos
                        if (concurrentInfos.isNotEmpty()) {
                            dualSupported = true
                            val backInfo = concurrentInfos.first().firstOrNull { it.lensFacing == CameraSelector.LENS_FACING_BACK }
                            val frontInfo = concurrentInfos.first().firstOrNull { it.lensFacing == CameraSelector.LENS_FACING_FRONT }
                            if (backInfo != null && frontInfo != null) {
                                val backPreview = previewBuilder.build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                                val frontPreview = Preview.Builder().build().also { it.setSurfaceProvider(frontPipPreviewView.surfaceProvider) }

                                val primaryConfig = ConcurrentCamera.SingleCameraConfig(
                                    backInfo.cameraSelector,
                                    UseCaseGroup.Builder().addUseCase(backPreview).addUseCase(videoCapture).build(),
                                    lifecycleOwner
                                )
                                val secondaryConfig = ConcurrentCamera.SingleCameraConfig(
                                    frontInfo.cameraSelector,
                                    UseCaseGroup.Builder().addUseCase(frontPreview).addUseCase(frontDualAnalyzer).build(),
                                    lifecycleOwner
                                )
                                val concurrentCam = provider.bindToLifecycle(listOf(primaryConfig, secondaryConfig))
                                cameraInstance = concurrentCam.cameras.firstOrNull()
                            }
                        } else {
                            dualSupported = false
                            val preview = previewBuilder.build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                            cameraInstance = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture, videoCapture, imageAnalysis)
                        }
                    } else if (currentMode == AppMode.NIGHT_SIGHT) {
                        val baseSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                        val preview = previewBuilder.build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                        var boundWithExtension = false
                        try {
                            val extManagerFuture = ExtensionsManager.getInstanceAsync(context, provider)
                            val extManager = withContext(Dispatchers.IO) { extManagerFuture.get() }
                            if (extManager.isExtensionAvailable(baseSelector, ExtensionMode.NIGHT)) {
                                val nightSelector = extManager.getExtensionEnabledCameraSelector(baseSelector, ExtensionMode.NIGHT)
                                cameraInstance = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    nightSelector,
                                    preview,
                                    imageCapture
                                )
                                hardwareNightExtensionActive = true
                                boundWithExtension = true
                            }
                        } catch (_: Exception) {
                            boundWithExtension = false
                        }
                        if (!boundWithExtension) {
                            cameraInstance = provider.bindToLifecycle(
                                lifecycleOwner,
                                baseSelector,
                                preview,
                                imageCapture,
                                imageAnalysis
                            )
                        }
                    } else {
                        val preview = previewBuilder.build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                        val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                        cameraInstance = provider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            imageCapture,
                            videoCapture,
                            imageAnalysis
                        )
                    }

                    cameraInstance?.cameraInfo?.exposureState?.let { expState ->
                        if (expState.isExposureCompensationSupported) {
                            evRange = expState.exposureCompensationRange
                            evCompensationIndex = if (currentMode == AppMode.NIGHT_VIDEO && nightVideoBoostEnabled) {
                                (evRange.upper / 4).coerceIn(0, evRange.upper)
                            } else {
                                0
                            }
                        }
                    }
                    if (activePresetSlot == CustomPresetSlot.NONE) {
                        targetZoomRatio = if (currentMode == AppMode.ULTRA_WIDE_8MP && lensFacing == CameraSelector.LENS_FACING_BACK) 0.5f else 1.0f
                    }
                    triggerPortraitFocusLock(previewView, cameraInstance, 0.5f, 0.45f, true)
                } catch (e: Exception) {
                    Toast.makeText(context, "Camera init error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(
        activeZoomRatio,
        evCompensationIndex,
        aiEngineMode,
        cameraInstance,
        lensFacing,
        currentMode,
        slowMoFactor,
        nightVideoProfile,
        nightVideoBoostEnabled,
        macroLockEnabled,
        proIsoValue,
        proShutterDenom,
        proWhiteBalanceK,
        proManualFocusNorm,
        proManualFocusActive
    ) {
        cameraInstance?.let { cam ->
            val maxZoom = if (lensFacing == CameraSelector.LENS_FACING_FRONT) 4.0f else 100.0f
            val minZoom = if (lensFacing == CameraSelector.LENS_FACING_FRONT) 1.0f else 0.5f
            cam.cameraControl.setZoomRatio(activeZoomRatio.coerceIn(minZoom, maxZoom))

            if (cam.cameraInfo.exposureState.isExposureCompensationSupported && currentMode != AppMode.PRO_MANUAL) {
                cam.cameraControl.setExposureCompensationIndex(
                    evCompensationIndex.coerceIn(evRange.lower, evRange.upper)
                )
            }

            try {
                val c2 = Camera2CameraControl.from(cam.cameraControl)
                val builder = CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_HIGH_QUALITY)
                    .setCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY)

                if (currentMode == AppMode.FRONT_WIDE_VIDEO && lensFacing == CameraSelector.LENS_FACING_FRONT && activeZoomRatio <= 1.05f) {
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
                    )
                } else {
                    builder.setCaptureRequestOption(
                        CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                        CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON
                    )
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
                    )
                }

                if (macroLockEnabled && lensFacing == CameraSelector.LENS_FACING_BACK) {
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_MACRO
                    )
                }

                if (currentMode == AppMode.PRO_MANUAL) {
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                    builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, proIsoValue)
                    val exposureNs = (1_000_000_000L / proShutterDenom.coerceAtLeast(1)).coerceIn(250_000L, 1_000_000_000L)
                    builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, exposureNs)

                    val wbNorm = ((proWhiteBalanceK - 2800f) / (7500f - 2800f)).coerceIn(0f, 1f)
                    val rGain = 1.4f + wbNorm * 1.1f
                    val bGain = 2.4f - wbNorm * 1.1f
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_OFF)
                    builder.setCaptureRequestOption(CaptureRequest.COLOR_CORRECTION_MODE, CaptureRequest.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX)
                    builder.setCaptureRequestOption(CaptureRequest.COLOR_CORRECTION_GAINS, RggbChannelVector(rGain, 1.0f, 1.0f, bGain))

                    if (proManualFocusActive) {
                        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                        val diopters = ((1.0f - proManualFocusNorm) * 10.0f).coerceIn(0f, 10f)
                        builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, diopters)
                    }
                } else if (currentMode == AppMode.NIGHT_VIDEO) {
                    val fpsRange = if (nightVideoBoostEnabled) {
                        Range(nightVideoProfile.minFps, nightVideoProfile.maxFps)
                    } else {
                        Range(30, 30)
                    }
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fpsRange)
                } else if (currentMode == AppMode.SLOW_MOTION) {
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, Range(60, 60))
                }

                c2.setCaptureRequestOptions(builder.build())
            } catch (_: Exception) {
            }
        }
    }

    val equivMm = when {
        lensFacing == CameraSelector.LENS_FACING_FRONT -> "${(24 * activeZoomRatio).toInt()}mm"
        activeZoomRatio <= 0.5f -> "13mm"
        else -> "${(26 * activeZoomRatio).toInt()}mm"
    }

    val isAnyVideoMode = currentMode == AppMode.NIGHT_VIDEO ||
        currentMode == AppMode.TIME_LAPSE ||
        currentMode == AppMode.CINEMATIC_VIDEO ||
        currentMode == AppMode.PRO_VIDEO ||
        currentMode == AppMode.DUAL_CAMERA ||
        currentMode == AppMode.FRONT_WIDE_VIDEO ||
        currentMode == AppMode.SLOW_MOTION

    fun executeCapturePipeline() {
        val isFront = lensFacing == CameraSelector.LENS_FACING_FRONT
        val capturedRollDeg = if (autoHorizonLock) rollAngleDeg else 0f
        if (isAnyVideoMode) {
            if (isRecording) {
                activeRecording?.stop()
                activeRecording = null
                isRecording = false
            } else {
                startRealVideoRecording(
                    context = context,
                    videoCapture = videoCapture,
                    mode = currentMode,
                    slowMoFactor = slowMoFactor,
                    timeLapseSpeed = timeLapseSpeed,
                    isFront = isFront,
                    onStarted = { rec ->
                        activeRecording = rec
                        isRecording = true
                    },
                    onFinalized = { rawVideoUri ->
                        isRecording = false
                        if (rawVideoUri != null) {
                            lastRecordedVideoUri = rawVideoUri
                            if (aiEngineMode != AiProcessingEngineMode.PROCESS_ZERO) {
                                coroutineScope.launch {
                                    processingTitle = "APEX AI AUTO MASTER"
                                    processingSubBadge = if (aiEngineMode == AiProcessingEngineMode.LOG_10BIT) "10-BIT LOG • PIXEL AI" else "GLES 3.0 • 1080P MASTER"
                                    isProcessing = true
                                    progressVal = 0.06f
                                    statusText = if (aiEngineMode == AiProcessingEngineMode.LOG_10BIT) "正在渲染 10-bit Log 電影對数曲線與超解析..." else "啟動 GPU 零拷貝著色器 1080p 影片超解析重建..."

                                    val frontSnapshot = latestFrontDualFrameRef.get()?.copy(Bitmap.Config.ARGB_8888, false)
                                    val aiVideoUri = enhanceRecordedVideoWithGpuAndBilateralAI(
                                        context = context,
                                        sourceUri = rawVideoUri,
                                        mode = currentMode,
                                        slowMoFactor = slowMoFactor,
                                        timeLapseSpeed = timeLapseSpeed,
                                        dualPipCorner = dualPipCorner,
                                        frontDualOverlayBmp = frontSnapshot,
                                        anamorphicFactor = anamorphicMode.factorX,
                                        horizonRollDeg = capturedRollDeg,
                                        zoomRatio = activeZoomRatio,
                                        isFront = isFront,
                                        activeLut = activeLut,
                                        is10BitLog = aiEngineMode == AiProcessingEngineMode.LOG_10BIT,
                                        onProgress = { prog, msg ->
                                            progressVal = prog
                                            statusText = msg
                                        }
                                    )
                                    frontSnapshot?.recycle()

                                    if (aiVideoUri != null) {
                                        lastRecordedVideoUri = aiVideoUri
                                    }
                                    refreshGallery()
                                    progressVal = 1.0f
                                    isProcessing = false
                                    Toast.makeText(context, "Apex AI 影片處理完成！", Toast.LENGTH_LONG).show()
                                }
                            } else {
                                refreshGallery()
                                Toast.makeText(context, "Process Zero 原始影片已儲存", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }
        } else if (currentMode == AppMode.FOCUS_STACK) {
            shutterFlashAlpha = 0.7f
            captureAndProcessFocusStacking(
                context = context,
                imageCapture = imageCapture,
                zoomRatio = activeZoomRatio,
                isFront = isFront,
                activeLut = activeLut,
                addWatermark = leicaWatermarkEnabled,
                equivMm = equivMm,
                iso = proIsoValue,
                shutterDenom = proShutterDenom,
                onStart = {
                    processingTitle = "FOCUS STACKING MACRO"
                    processingSubBadge = "MULTI-FOCUS MERGE • ZERO-LAG"
                    isProcessing = true
                    progressVal = 0.25f
                    statusText = "正在連續拍攝不同焦距微距照片並進行全景深疊加..."
                },
                onProgress = { prog, msg ->
                    progressVal = prog
                    statusText = msg
                },
                onComplete = {
                    isProcessing = false
                    refreshGallery()
                }
            )
        } else if (currentMode == AppMode.DOC_SCAN) {
            shutterFlashAlpha = 0.7f
            captureAndProcessSmartDocumentScan(
                context = context,
                imageCapture = imageCapture,
                onStart = {
                    processingTitle = "SMART DOCUMENT SCAN"
                    processingSubBadge = "GPU FAST DEWARP • ZERO-LAG"
                    isProcessing = true
                    progressVal = 0.25f
                    statusText = "正在執行極速文件透視拉平與文字對比強化..."
                },
                onProgress = { prog, msg ->
                    progressVal = prog
                    statusText = msg
                },
                onComplete = {
                    isProcessing = false
                    refreshGallery()
                }
            )
        } else if (currentMode == AppMode.DOUBLE_EXPOSURE) {
            shutterFlashAlpha = 0.7f
            captureDoubleExposureShot(
                context = context,
                imageCapture = imageCapture,
                firstShot = doubleExpFirstExposure,
                blendMode = doubleExpBlend,
                zoomRatio = activeZoomRatio,
                isFront = isFront,
                activeLut = activeLut,
                anamorphicFactor = anamorphicMode.factorX,
                horizonRollDeg = capturedRollDeg,
                addWatermark = leicaWatermarkEnabled,
                equivMm = equivMm,
                iso = proIsoValue,
                shutterDenom = proShutterDenom,
                onFirstShotCaptured = { bmp ->
                    doubleExpFirstExposure = bmp
                    Toast.makeText(context, "第 1 張底片已捕捉！請拍攝第 2 張重曝", Toast.LENGTH_SHORT).show()
                },
                onProcessingStart = {
                    processingTitle = "DOUBLE EXPOSURE GPU"
                    processingSubBadge = "${doubleExpBlend.label} • ZERO-COPY"
                    isProcessing = true
                    progressVal = 0.25f
                    statusText = "正在進行極速雙重曝光底片疊加..."
                },
                onComplete = {
                    doubleExpFirstExposure?.recycle()
                    doubleExpFirstExposure = null
                    isProcessing = false
                    refreshGallery()
                }
            )
        } else if (currentMode == AppMode.LONG_EXPOSURE) {
            shutterFlashAlpha = 0.65f
            captureAndProcessSpectreLongExposure(
                context = context,
                imageCapture = imageCapture,
                style = longExpStyle,
                zoomRatio = activeZoomRatio,
                isFront = isFront,
                activeLut = activeLut,
                anamorphicFactor = anamorphicMode.factorX,
                horizonRollDeg = capturedRollDeg,
                addWatermark = leicaWatermarkEnabled,
                equivMm = equivMm,
                iso = proIsoValue,
                shutterDenom = proShutterDenom,
                onStart = {
                    processingTitle = "SPECTRE ${longExpStyle.label}"
                    processingSubBadge = "SUB-PIXEL ALIGNED • GLSL SHADER"
                    isProcessing = true
                    progressVal = 0.05f
                    statusText = "正在啟動亞像素對齊計算長曝光光軌引擎..."
                },
                onProgress = { prog, msg ->
                    progressVal = prog
                    statusText = msg
                },
                onComplete = {
                    isProcessing = false
                    refreshGallery()
                }
            )
        } else if (currentMode == AppMode.NIGHT_SIGHT) {
            shutterFlashAlpha = 0.65f
            captureAndProcessNightSight(
                context = context,
                imageCapture = imageCapture,
                nightTier = nightTier,
                zoomRatio = activeZoomRatio,
                isFront = isFront,
                aiMode = aiEngineMode,
                activeLut = activeLut,
                anamorphicFactor = anamorphicMode.factorX,
                horizonRollDeg = capturedRollDeg,
                addWatermark = leicaWatermarkEnabled,
                equivMm = equivMm,
                iso = proIsoValue,
                shutterDenom = proShutterDenom,
                onStart = {
                    processingTitle = "NIGHT ${nightTier.frames}× APEX AI"
                    processingSubBadge = "SUB-PIXEL ECC ALIGN • GLSL SHADER"
                    isProcessing = true
                    progressVal = 0.08f
                    statusText = "Hold steady • Capturing frames..."
                },
                onProgress = { prog, msg ->
                    progressVal = prog
                    statusText = msg
                },
                onComplete = {
                    isProcessing = false
                    refreshGallery()
                }
            )
        } else {
            shutterFlashAlpha = 0.75f
            captureAndProcessUniversalPhotoAI(
                context = context,
                imageCapture = imageCapture,
                cameraInstance = cameraInstance,
                mode = currentMode,
                zoomRatio = activeZoomRatio,
                isFront = isFront,
                aiMode = aiEngineMode,
                activeLut = activeLut,
                anamorphicFactor = anamorphicMode.factorX,
                horizonRollDeg = capturedRollDeg,
                addWatermark = leicaWatermarkEnabled,
                equivMm = equivMm,
                iso = proIsoValue,
                shutterDenom = proShutterDenom,
                onStart = {
                    processingTitle = when {
                        aiEngineMode == AiProcessingEngineMode.DNG_RAW_AI -> "16-BIT DNG + APEX AI"
                        aiEngineMode == AiProcessingEngineMode.PROCESS_ZERO -> "PROCESS ZERO (PURE)"
                        activeZoomRatio >= 20.0f && !isFront -> "MULTI-FRAME TELEPHOTO SR"
                        else -> "APEX AI SUPER ENGINE"
                    }
                    processingSubBadge = "GLES 3.0 PIPELINE • ZERO-LAG QUEUE"
                    isProcessing = true
                    progressVal = 0.12f
                    statusText = "Decoding sensor matrix..."
                },
                onProgress = { prog, msg ->
                    progressVal = prog
                    statusText = msg
                },
                onComplete = {
                    isProcessing = false
                    refreshGallery()
                }
            )
        }
    }

    DisposableEffect(volumeButtonMode, isRecording, isProcessing, lensFacing) {
        HardwareVolumeKeyBridge.onVolumeKeyAction = { isVolumeUp ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            when (volumeButtonMode) {
                VolumeButtonMode.SHUTTER -> {
                    if (!isProcessing && countdownRemaining == 0) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        executeCapturePipeline()
                    }
                    true
                }
                VolumeButtonMode.ZOOM -> {
                    val maxZ = if (lensFacing == CameraSelector.LENS_FACING_FRONT) 4.0f else 100.0f
                    val minZ = if (lensFacing == CameraSelector.LENS_FACING_FRONT) 1.0f else 0.5f
                    val factor = if (isVolumeUp) 1.25f else 0.8f
                    targetZoomRatio = (targetZoomRatio * factor).coerceIn(minZ, maxZ)
                    showZoomRuler = true
                    true
                }
                VolumeButtonMode.SYSTEM -> false
            }
        }
        onDispose {
            HardwareVolumeKeyBridge.onVolumeKeyAction = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkroomBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // =========================================================================
        // 1. TOP DYNAMIC GLASS ISLAND TELEMETRY BAR
        // =========================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isSteady) LeicaRedDot else ChampagneGold)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = if (lensFacing == CameraSelector.LENS_FACING_FRONT) "32M • $equivMm" else "LYTIA • $equivMm",
                    color = IvoryWhite,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            Canvas(
                modifier = Modifier
                    .size(width = 50.dp, height = 20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ChassisSurface)
                    .border(0.5.dp, SubtleStroke, RoundedCornerShape(4.dp))
                    .padding(horizontal = 3.dp, vertical = 2.dp)
            ) {
                val path = Path()
                val w = size.width
                val h = size.height
                path.moveTo(0f, h)
                lumaHistogram.forEachIndexed { idx, value ->
                    val x = (idx.toFloat() / (lumaHistogram.size - 1).toFloat()) * w
                    val y = h - (value * h)
                    path.lineTo(x, y)
                }
                path.lineTo(w, h)
                path.close()
                drawPath(path = path, color = ChampagneGold.copy(alpha = 0.65f))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (aiEngineMode != AiProcessingEngineMode.PROCESS_ZERO) ChampagneGold.copy(alpha = 0.22f) else ChassisSurface)
                        .border(0.6.dp, if (aiEngineMode != AiProcessingEngineMode.PROCESS_ZERO) ChampagneGold else SubtleStroke, RoundedCornerShape(6.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val entries = AiProcessingEngineMode.entries
                            aiEngineMode = entries[(aiEngineMode.ordinal + 1) % entries.size]
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = aiEngineMode.label,
                        color = if (aiEngineMode != AiProcessingEngineMode.PROCESS_ZERO) ChampagneGold else SlateSilver,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ChassisSurface)
                        .border(0.6.dp, SubtleStroke, RoundedCornerShape(6.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val entries = ViewfinderAspect.entries
                            viewfinderAspect = entries[(viewfinderAspect.ordinal + 1) % entries.size]
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = viewfinderAspect.label,
                        color = IvoryWhite,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (controlDrawerExpanded) ChampagneGold.copy(alpha = 0.22f) else ChassisSurface)
                        .border(
                            width = 0.75.dp,
                            color = if (controlDrawerExpanded) ChampagneGold else SubtleStroke,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            controlDrawerExpanded = !controlDrawerExpanded
                        }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (controlDrawerExpanded) "TUNE ▲" else "TUNE ▼",
                        color = if (controlDrawerExpanded) ChampagneGold else SlateSilver,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // =========================================================================
        // 2. FRAMED CINEMA VIEWFINDER (with Google Pixel AI Scene Recommendation Pill)
        // =========================================================================
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = if (viewfinderAspect == ViewfinderAspect.FULL) 0.dp else 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val effectiveAspect = if (anamorphicMode != AnamorphicDeSqueeze.OFF) {
                (3f / 4f) * anamorphicMode.factorX
            } else {
                viewfinderAspect.ratio
            }

            val frameModifier = if (effectiveAspect != null) {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(effectiveAspect.coerceIn(0.55f, 1.35f))
                    .clip(RoundedCornerShape(22.dp))
                    .border(0.75.dp, SubtleStroke, RoundedCornerShape(22.dp))
            } else {
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
            }

            Box(
                modifier = frameModifier
                    .background(Color.Black)
                    .pointerInput(cameraInstance, lensFacing) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            isPinchingZoom = true
                            val maxZ = if (lensFacing == CameraSelector.LENS_FACING_FRONT) 4.0f else 100.0f
                            val minZ = if (lensFacing == CameraSelector.LENS_FACING_FRONT) 1.0f else 0.5f
                            targetZoomRatio = (targetZoomRatio * zoomChange).coerceIn(minZ, maxZ)
                            showZoomRuler = true
                        }
                    }
                    .pointerInput(cameraInstance, portraitFocusLocked) {
                        detectTapGestures { offset ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isPinchingZoom = false
                            val normX = (offset.x / size.width).coerceIn(0.08f, 0.88f)
                            val normY = (offset.y / size.height).coerceIn(0.12f, 0.85f)
                            focusPointNormalized = Offset(normX, normY)
                            showFocusReticle = true
                            showZoomRuler = false
                            triggerPortraitFocusLock(previewView, cameraInstance, normX, normY, portraitFocusLocked)
                        }
                    }
                    .pointerInput(evRange) {
                        detectVerticalDragGestures { _, dragAmount ->
                            val stepDelta = (-dragAmount / 24f).toInt()
                            if (stepDelta != 0) {
                                evCompensationIndex = (evCompensationIndex + stepDelta).coerceIn(evRange.lower, evRange.upper)
                                showFocusReticle = true
                            }
                        }
                    }
            ) {
                if (hasPermissions) {
                    val previewModifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (autoHorizonLock) {
                                rotationZ = -rollAngleDeg
                                scaleX = 1.18f * anamorphicMode.factorX
                                scaleY = 1.18f
                            } else if (anamorphicMode != AnamorphicDeSqueeze.OFF) {
                                scaleX = anamorphicMode.factorX
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && activeLut != OpticalLutProfile.NATURAL && activeLut != OpticalLutProfile.CUSTOM_CUBE) {
                                val cm = buildOpticalColorMatrix(activeLut)
                                val androidCm = android.graphics.ColorMatrix(cm.array)
                                renderEffect = RenderEffect
                                    .createColorFilterEffect(ColorMatrixColorFilter(androidCm))
                                    .asComposeRenderEffect()
                            }
                        }
                    AndroidView(factory = { previewView }, modifier = previewModifier)
                }

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && activeLut != OpticalLutProfile.NATURAL) {
                    Box(modifier = Modifier.fillMaxSize().background(activeLut.tintOverlay))
                }

                // Google Pixel Style AI Scene Recommendation Pill (v32.0)
                if (suggestedAiMode != null && suggestedModeLabel.isNotEmpty() && !isRecording) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                            .clip(CircleShape)
                            .background(FrostedPanel)
                            .border(1.dp, ChampagneGold, CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentMode = suggestedAiMode!!
                                suggestedAiMode = null
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = suggestedModeLabel,
                            color = ChampagneGold,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (currentMode == AppMode.DOUBLE_EXPOSURE && doubleExpFirstExposure != null) {
                    Image(
                        bitmap = doubleExpFirstExposure!!.asImageBitmap(),
                        contentDescription = "First Exposure Ghost",
                        contentScale = ContentScale.Crop,
                        alpha = 0.42f,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (frontScreenRingFlash && lensFacing == CameraSelector.LENS_FACING_FRONT) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(20.dp, Color(0xF0FFF5E4), RoundedCornerShape(22.dp))
                    )
                }

                if (animatedFlashAlpha > 0f) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = animatedFlashAlpha)))
                }

                if (currentMode == AppMode.DUAL_CAMERA && dualSupported) {
                    val pipAlign = when (dualPipCorner % 4) {
                        0 -> Alignment.TopEnd
                        1 -> Alignment.TopStart
                        2 -> Alignment.BottomStart
                        else -> Alignment.BottomEnd
                    }
                    Box(
                        modifier = Modifier
                            .align(pipAlign)
                            .padding(14.dp)
                            .size(width = 104.dp, height = 144.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.25.dp, ChampagneGold, RoundedCornerShape(14.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dualPipCorner = (dualPipCorner + 1) % 4
                            }
                    ) {
                        AndroidView(factory = { frontPipPreviewView }, modifier = Modifier.fillMaxSize())
                    }
                }

                if (isAnyVideoMode) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(FrostedPanel)
                            .border(0.5.dp, SubtleStroke, RoundedCornerShape(6.dp))
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        listOf(vuLevelLeft, vuLevelRight).forEach { lvl ->
                            Canvas(modifier = Modifier.size(width = 4.dp, height = 74.dp)) {
                                drawRect(color = Color.White.copy(alpha = 0.14f))
                                val barH = size.height * lvl
                                val barColor = when {
                                    lvl > 0.85f -> LeicaRedDot
                                    lvl > 0.65f -> ChampagneGold
                                    else -> VuEmerald
                                }
                                drawRect(
                                    color = barColor,
                                    topLeft = Offset(0f, size.height - barH),
                                    size = Size(size.width, barH)
                                )
                            }
                        }
                    }
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (focusPeakingEnabled && (proManualFocusActive || macroLockEnabled || currentMode == AppMode.PRO_MANUAL)) {
                        peakingPointsNormalized.forEach { pt ->
                            drawCircle(
                                color = PeakingCyan.copy(alpha = 0.72f),
                                radius = 1.6.dp.toPx(),
                                center = Offset(size.width * pt.x, size.height * pt.y)
                            )
                        }
                    }

                    if (gridStyle != CompositionGridStyle.OFF) {
                        val gridColor = Color.White.copy(alpha = 0.15f)
                        val strokeW = 0.65.dp.toPx()
                        val r1 = if (gridStyle == CompositionGridStyle.THIRDS) 1f / 3f else 0.382f
                        val r2 = 1f - r1
                        drawLine(gridColor, Offset(size.width * r1, 0f), Offset(size.width * r1, size.height), strokeW)
                        drawLine(gridColor, Offset(size.width * r2, 0f), Offset(size.width * r2, size.height), strokeW)
                        drawLine(gridColor, Offset(0f, size.height * r1), Offset(size.width, size.height * r1), strokeW)
                        drawLine(gridColor, Offset(0f, size.height * r2), Offset(size.width, size.height * r2), strokeW)
                    }

                    val center = Offset(size.width / 2f, size.height / 2f)
                    val displayAngle = if (autoHorizonLock) 0f else -rollAngleDeg
                    val isLevel = autoHorizonLock || abs(rollAngleDeg) < 1.5f
                    val levelColor = if (isLevel) ChampagneGold.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.3f)
                    val lineHalf = 28.dp.toPx()
                    val gap = 9.dp.toPx()

                    rotate(degrees = displayAngle, pivot = center) {
                        drawLine(levelColor, Offset(center.x - lineHalf, center.y), Offset(center.x - gap, center.y), 1.4.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(levelColor, Offset(center.x + gap, center.y), Offset(center.x + lineHalf, center.y), 1.4.dp.toPx(), cap = StrokeCap.Round)
                    }
                }

                if (countdownRemaining > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$countdownRemaining",
                            color = ChampagneGold,
                            fontSize = 72.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (isRecording) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(LeicaRedDot)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            val mins = recordingDurationSec / 60
                            val secs = recordingDurationSec % 60
                            val prefixTag = if (currentMode == AppMode.TIME_LAPSE) "● TL ${timeLapseSpeed}×" else "●"
                            Text(
                                text = String.format("%s %02d:%02d", prefixTag, mins, secs),
                                color = IvoryWhite,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (currentMode != AppMode.DUAL_CAMERA) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .clip(CircleShape)
                            .background(FrostedPanel)
                            .border(0.6.dp, SubtleStroke, CircleShape)
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        val zoomOptions = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                            listOf(1.0f to "1×", 1.5f to "1.5×", 2.0f to "2×")
                        } else if (isAnyVideoMode) {
                            listOf(0.5f to "0.5×", 1.0f to "1×", 3.0f to "3×", 10.0f to "10×", 30.0f to "30×")
                        } else {
                            listOf(0.5f to "0.5×", 1.0f to "1×", 3.0f to "3×", 30.0f to "30×", 100.0f to "100×")
                        }
                        zoomOptions.forEach { (ratio, label) ->
                            val active = abs(activeZoomRatio - ratio) < 0.08f
                            val pillSize by animateDpAsState(
                                targetValue = if (active) 36.dp else 30.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "ZoomDiscSize"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(pillSize)
                                    .clip(CircleShape)
                                    .background(if (active) ChampagneGold.copy(alpha = 0.24f) else Color.Transparent)
                                    .border(
                                        width = if (active) 1.dp else 0.dp,
                                        color = if (active) ChampagneGold else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isPinchingZoom = false
                                        if (active) {
                                            showZoomRuler = !showZoomRuler
                                        } else {
                                            targetZoomRatio = ratio
                                        }
                                    }
                            ) {
                                Text(
                                    text = if (active && showZoomRuler) String.format("%.1f×", activeZoomRatio) else label,
                                    color = if (active) ChampagneGold else IvoryWhite.copy(alpha = 0.85f),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 3. COLLAPSIBLE PRO TUNING DRAWER
        // =========================================================================
        AnimatedVisibility(
            visible = controlDrawerExpanded || showZoomRuler || currentMode == AppMode.PRO_MANUAL ||
                currentMode == AppMode.LONG_EXPOSURE || currentMode == AppMode.TIME_LAPSE ||
                currentMode == AppMode.DOUBLE_EXPOSURE ||
                (currentMode == AppMode.CINEMATIC_VIDEO && lastRecordedVideoUri != null && !isRecording),
            enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ChassisSurface)
                    .border(0.6.dp, SubtleStroke, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (controlDrawerExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OpticalLutProfile.entries.forEach { lut ->
                            val active = activeLut == lut
                            val displayTitle = if (lut == OpticalLutProfile.CUSTOM_CUBE && customCubeLutName != null) {
                                customCubeLutName!!.take(10)
                            } else lut.label
                            BespokeChip(
                                label = displayTitle,
                                active = active,
                                accentColor = lut.badgeColor,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (lut == OpticalLutProfile.CUSTOM_CUBE && CustomLutRepository.activeCubeLut == null) {
                                        cubeLutPickerLauncher.launch(arrayOf("*/*"))
                                    } else {
                                        activeLut = lut
                                    }
                                }
                            )
                        }
                        BespokeChip(
                            label = "+ .CUBE",
                            active = false,
                            accentColor = PeakingCyan,
                            onClick = { cubeLutPickerLauncher.launch(arrayOf("*/*")) }
                        )
                        BespokeChip(
                            label = "STAMP",
                            active = leicaWatermarkEnabled,
                            accentColor = LeicaRedDot,
                            onClick = { leicaWatermarkEnabled = !leicaWatermarkEnabled }
                        )
                        BespokeChip(
                            label = "HORIZON",
                            active = autoHorizonLock,
                            accentColor = ChampagneGold,
                            onClick = { autoHorizonLock = !autoHorizonLock }
                        )
                        BespokeChip(
                            label = "PEAKING",
                            active = focusPeakingEnabled,
                            accentColor = PeakingCyan,
                            onClick = { focusPeakingEnabled = !focusPeakingEnabled }
                        )
                    }
                }
            }
        }

        // =========================================================================
        // 4. LOWER TACTILE SHUTTER DECK
        // =========================================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                AppMode.entries.forEach { mode ->
                    val selected = currentMode == mode
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) ChampagneGold.copy(alpha = 0.16f) else Color.Transparent,
                        label = "ModePillBg"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) ChampagneGold else SlateSilver,
                        label = "ModePillText"
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bgColor)
                            .clickable(enabled = !isRecording && !isProcessing && countdownRemaining == 0) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentMode = mode
                                when (mode) {
                                    AppMode.SELFIE_32MP, AppMode.FRONT_WIDE_VIDEO -> {
                                        if (lensFacing != CameraSelector.LENS_FACING_FRONT) {
                                            lensFacing = CameraSelector.LENS_FACING_FRONT
                                        }
                                    }
                                    AppMode.ULTRA_WIDE_8MP -> {
                                        if (lensFacing != CameraSelector.LENS_FACING_BACK) {
                                            lensFacing = CameraSelector.LENS_FACING_BACK
                                        }
                                        targetZoomRatio = 0.5f
                                    }
                                    else -> {}
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = mode.title,
                            color = textColor,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ChassisSurface)
                        .border(1.dp, if (latestThumbnail != null) ChampagneGold.copy(alpha = 0.8f) else SubtleStroke, CircleShape)
                        .clickable(enabled = !isRecording && !isProcessing) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            refreshGallery()
                            showInAppGallery = true
                        }
                ) {
                    if (latestThumbnail != null) {
                        Image(
                            bitmap = latestThumbnail!!.asImageBitmap(),
                            contentDescription = "Gallery",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = "LIB",
                            color = SlateSilver,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val isNightSightMode = currentMode == AppMode.NIGHT_SIGHT
                val isNightVideoMode = currentMode == AppMode.NIGHT_VIDEO
                val isLongExpMode = currentMode == AppMode.LONG_EXPOSURE
                val isDoubleExpMode = currentMode == AppMode.DOUBLE_EXPOSURE
                val isDocScanMode = currentMode == AppMode.DOC_SCAN
                val innerSize by animateDpAsState(
                    targetValue = if (isRecording) 26.dp else 58.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "ShutterInnerSize"
                )
                val innerCorner by animateDpAsState(
                    targetValue = if (isRecording) 7.dp else 29.dp,
                    label = "ShutterInnerCorner"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(76.dp)
                        .border(
                            width = 2.5.dp,
                            color = when {
                                isLongExpMode || isDoubleExpMode -> PeakingCyan
                                isNightSightMode || isNightVideoMode || isDocScanMode -> MoonlitAmber
                                isAnyVideoMode -> IvoryWhite.copy(alpha = 0.85f)
                                else -> ChampagneGold
                            },
                            shape = CircleShape
                        )
                        .pointerInput(isProcessing, countdownRemaining, isRecording) {
                            detectTapGestures(
                                onPress = {
                                    if (!isProcessing && countdownRemaining == 0) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        triggerPortraitFocusLock(previewView, cameraInstance, focusPointNormalized.x, focusPointNormalized.y, true)
                                        val released = tryAwaitRelease()
                                        if (released) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            executeCapturePipeline()
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(innerSize)
                            .clip(RoundedCornerShape(innerCorner))
                            .background(
                                when {
                                    isLongExpMode || isDoubleExpMode -> PeakingCyan
                                    isNightSightMode -> MoonlitAmber
                                    isAnyVideoMode -> LeicaRedDot
                                    else -> IvoryWhite
                                }
                            )
                    ) {
                        if (isNightSightMode || (isNightVideoMode && !isRecording)) {
                            Text(
                                text = "☾",
                                color = if (isNightSightMode) DarkroomBlack else MoonlitAmber,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (isLongExpMode) {
                            Text(
                                text = "∞",
                                color = DarkroomBlack,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (isDoubleExpMode) {
                            Text(
                                text = if (doubleExpFirstExposure == null) "1/2" else "2/2",
                                color = DarkroomBlack,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (isDocScanMode) {
                            Text(
                                text = "DOC",
                                color = DarkroomBlack,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ChassisSurface)
                        .border(0.75.dp, SubtleStroke, CircleShape)
                        .clickable(enabled = !isProcessing && !isRecording && currentMode != AppMode.DUAL_CAMERA) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        }
                ) {
                    Text(
                        text = if (lensFacing == CameraSelector.LENS_FACING_BACK) "32M\n↻" else "50M\n↻",
                        color = IvoryWhite,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 12.sp
                    )
                }
            }
        }
    }

    // =========================================================================
    // 5. FULL-SCREEN OVERLAYS
    // =========================================================================
    AnimatedVisibility(
        visible = isProcessing,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkroomBlack.copy(alpha = 0.86f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(32.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ChassisSurface)
                    .border(0.75.dp, ChampagneGold.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 28.dp, vertical = 26.dp)
            ) {
                CircularProgressIndicator(
                    progress = { progressVal },
                    color = ChampagneGold,
                    trackColor = Color.White.copy(alpha = 0.1f),
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = processingTitle,
                    color = IvoryWhite,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = processingSubBadge,
                    color = ChampagneGold,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = statusText,
                    color = SlateSilver,
                    fontSize = 11.sp
                )
            }
        }
    }

    if (showInAppGallery) {
        InAppMediaGalleryModal(
            items = galleryItems,
            onDismiss = { showInAppGallery = false },
            onGalleryUpdated = { refreshGallery() },
            onOpenCinematicRefocus = { videoUri ->
                coroutineScope.launch {
                    val frame = extractVideoFrame(context, videoUri, 500_000L)
                    if (frame != null) {
                        lastRecordedVideoUri = videoUri
                        extractedFrameBitmap = frame
                        showInAppGallery = false
                        showPostRefocusEditor = true
                    } else {
                        Toast.makeText(context, "無法讀取該影片影格", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    if (showPostRefocusEditor && extractedFrameBitmap != null) {
        CinematicPostRefocusModal(
            originalBitmap = extractedFrameBitmap!!,
            sourceVideoUri = lastRecordedVideoUri,
            initialFocus = focusPointNormalized,
            initialAperture = cinematicAperture,
            onDismiss = { showPostRefocusEditor = false },
            onSaveRefocused = { refocusedBmp ->
                val stamped = if (leicaWatermarkEnabled) {
                    applyLeicaOpticalWatermark(refocusedBmp, equivMm, proIsoValue, proShutterDenom, lensFacing == CameraSelector.LENS_FACING_FRONT)
                } else refocusedBmp
                saveBitmapToGallery(
                    context,
                    stamped,
                    activeZoomRatio,
                    lensFacing == CameraSelector.LENS_FACING_FRONT,
                    tagPrefix = "MOTO_G56_CINEMATIC_REFOCUS"
                )
                refreshGallery()
                Toast.makeText(context, "電影級重對焦靜態成片已儲存", Toast.LENGTH_SHORT).show()
                showPostRefocusEditor = false
            },
            onVideoExported = {
                refreshGallery()
                showPostRefocusEditor = false
            }
        )
    }
}
