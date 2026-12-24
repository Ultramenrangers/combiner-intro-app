package com.example.combinerintro
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import android.content.pm.PackageManager
import android.Manifest
import android.content.Intent
import android.app.Activity
import androidx.documentfile.provider.DocumentFile
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.VideoCameraBack

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.arthenica.ffmpegkit.StatisticsCallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resumeWithException
import android.content.ContentValues
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import android.provider.OpenableColumns
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.text.input.KeyboardType
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale

// Palet terpadu: Studio Obsidian & Amber Gold (tanpa warna ungu bawaan Material 3)
private val AppYellow = Color(0xFFFFC107)
private val AppYellowDim = Color(0xFF2E2610)
private val AppBackground = Color(0xFF0A0B0E)
private val AppSurface = Color(0xFF14151A)
private val AppSurfaceElevated = Color(0xFF1C1E24)
private val AppBorder = Color(0xFF272A34)
private val AppTextPrimary = Color(0xFFF4F5F7)
private val AppTextMuted = Color(0xFF9096A4)
private val AppNavBar = Color(0xFF0D0E12)
private val AppError = Color(0xFFFF5252)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AppYellow,
                    onPrimary = AppBackground,
                    primaryContainer = AppYellowDim,
                    onPrimaryContainer = AppYellow,
                    secondary = AppYellow,
                    onSecondary = AppBackground,
                    secondaryContainer = AppSurfaceElevated,
                    onSecondaryContainer = AppTextPrimary,
                    background = AppBackground,
                    onBackground = AppTextPrimary,
                    surface = AppSurface,
                    onSurface = AppTextPrimary,
                    surfaceVariant = AppSurfaceElevated,
                    onSurfaceVariant = AppTextMuted,
                    outline = Color(0xFF353946),
                    outlineVariant = AppBorder,
                    error = AppError,
                    onError = Color.White
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AppBackground
                ) {
                    MainAppScreen()
                }
            }
        }
    }
}

private fun getAudioDuration(context: Context, uri: Uri): String {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val durationMs = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_DURATION
        )?.toLongOrNull() ?: return "--:--"
        val seconds = durationMs / 1000
        "%02d:%02d".format(seconds / 60, seconds % 60)
    } catch (_: Exception) {
        "--:--"
    } finally {
        retriever.release()
    }
}

private fun getFileDisplayName(context: Context, uri: Uri): String {
    var name = "file"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) {
            name = cursor.getString(idx) ?: name
        }
    }
    return name
}

private fun copyUriToFile(context: Context, uri: Uri, targetName: String): File {
    val target = File(context.cacheDir, targetName)
    val input = context.contentResolver.openInputStream(uri)
        ?: throw java.io.IOException("Tidak bisa membuka file: $uri (izin akses mungkin hilang, coba pilih ulang filenya)")
    input.use { inp ->
        FileOutputStream(target).use { output -> inp.copyTo(output) }
    }
    if (target.exists().not() || target.length() == 0L) {
        throw java.io.IOException("Hasil copy file kosong: $targetName")
    }
    return target
}

private fun formatDuration(seconds: Double): String {
    val total = seconds.toLong()
    val h = total / 3600
    val m = (total % 3600) / 60
    val sec = total % 60
    return if (h > 0) "%02d:%02d:%02d".format(h, m, sec)
    else "%02d:%02d".format(m, sec)
}

private fun getDurationSeconds(file: File): Double {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        (ms?.toLongOrNull() ?: 0L) / 1000.0
    } finally {
        retriever.release()
    }
}

enum class Quality(val label: String, val crf: Int) {
    HIGH("High Quality", 18),
    BALANCED("Balanced", 23),
    SMALL("Small Size", 30),
    CBR_720P("CBR 720p", 23)
}

private fun videoEncodeArgs(
    quality: Quality,
    keyframeSec: Int = 2,
    fps: Int = 30,
    videoBitrateKbps: Int = 2500
): String {
    return if (quality == Quality.CBR_720P) {
        val gop = (fps * keyframeSec.coerceIn(1, 4))
        val vb = videoBitrateKbps.coerceIn(300, 20000)
        val buf = vb * 2
        "-c:v libx264 -r $fps -g $gop -keyint_min $gop -sc_threshold 0 " +
            "-b:v ${vb}k -minrate ${vb}k -maxrate ${vb}k -bufsize ${buf}k " +
            "-x264-params \"nal-hrd=cbr:force-cfr=1:keyint=$gop:min-keyint=$gop:scenecut=0\" " +
            "-preset veryfast -pix_fmt yuv420p"
    } else {
        "-c:v libx264 -crf ${quality.crf} -preset veryfast -pix_fmt yuv420p"
    }
}

private fun buildRecentDocumentIntent(mimeTypes: Array<String>): Intent {
    return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = if (mimeTypes.size == 1) mimeTypes[0] else "*/*"
        if (mimeTypes.size > 1) {
            putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
        }
        // Prioritaskan file lokal & arahkan DocumentsUI ke "Terbaru" agar tidak nyasar ke folder terakhir / Drive
        putExtra(Intent.EXTRA_LOCAL_ONLY, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            putExtra(
                DocumentsContract.EXTRA_INITIAL_URI,
                Uri.parse("content://com.android.documentsui.recents/root/recents")
            )
        }
    }
}

private val DOWNLOADS_INITIAL_URI: Uri =
    Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload")

private fun buildDownloadsDocumentIntent(mimeTypes: Array<String>): Intent {
    return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = if (mimeTypes.size == 1) mimeTypes[0] else "*/*"
        if (mimeTypes.size > 1) {
            putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
        }
        // Prioritaskan file lokal & buka langsung folder Download
        putExtra(Intent.EXTRA_LOCAL_ONLY, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            putExtra(DocumentsContract.EXTRA_INITIAL_URI, DOWNLOADS_INITIAL_URI)
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
    summaryText: String? = null,
    summaryHighlight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember(title, collapsible) {
        mutableStateOf(if (collapsible) initiallyExpanded else true)
    }
    val sectionIcon = when {
        title.contains("Video", ignoreCase = true) ->
            Icons.Default.VideoCameraBack
        title.contains("Audio", ignoreCase = true) ->
            Icons.Default.MusicNote
        title.contains("Export", ignoreCase = true) ->
            Icons.Default.Settings
        else ->
            Icons.Default.Timer
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        border = BorderStroke(1.dp, AppBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(if (expanded) 10.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (collapsible) Modifier.clickable { expanded = !expanded }
                        else Modifier
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(22.dp)
                        .background(AppYellow, RoundedCornerShape(2.dp))
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppYellowDim),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sectionIcon,
                        contentDescription = null,
                        tint = AppYellow,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppTextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                if (collapsible && !expanded && !summaryText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (summaryHighlight) AppYellowDim else AppSurfaceElevated)
                            .border(
                                1.dp,
                                if (summaryHighlight) AppYellow.copy(alpha = 0.5f) else AppBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (summaryHighlight) AppYellow else AppTextMuted,
                            maxLines = 1
                        )
                    }
                }
                if (collapsible) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Tutup" else "Buka",
                        tint = AppYellow,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (collapsible) {
                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        content()
                    }
                }
            } else {
                content()
            }
        }
    }
}

@Composable
fun FilePickRow(label: String, fileCount: Int, onTambah: () -> Unit, onKosongkan: () -> Unit, fileName: String? = null) {
    val isFilled = fileCount > 0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onTambah, shape = RoundedCornerShape(12.dp)) { Text("+ Tambah") }
            OutlinedButton(onClick = onKosongkan, shape = RoundedCornerShape(12.dp)) { Text("Kosongkan") }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    (if (isFilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        .copy(alpha = if (isFilled) 0.12f else 0.06f),
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (isFilled) "\u2713" else "\u25CB", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                when {
                    fileCount == 0 -> "Belum ada file"
                    fileName != null -> "Dipilih: $fileName"
                    else -> "$fileCount file dipilih"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

enum class MainTab(val label: String) {
    COMBINER("Combiner"),
    LOOP("Loop")
}

enum class SpectrumStyle(val label: String) {
    BAR_BASS("Bar Bass"),
    BAR_MIRROR("Bar Mirror"),
    WAVE_BASS("Wave Bass")
}

enum class SpectrumPosition(val label: String) {
    BOTTOM("Bawah"),
    CENTER("Tengah"),
    TOP("Atas")
}

enum class PreviewDragTarget(val label: String) {
    SPECTRUM("Spectrum"),
    WATERMARK("Watermark")
}

data class StudioPreset(
    val name: String,
    val songCount: String,
    val qualityName: String,
    val crossfadeSec: Int,
    val normalizeAudio: Boolean,
    val fadeInOutSec: Int,
    val enableSpectrum: Boolean,
    val spectrumStyleName: String,
    val spectrumColorName: String,
    val spectrumPosX: Float,
    val spectrumPosY: Float,
    val spectrumWidthRatio: Float,
    val spectrumHeightRatio: Float,
    val spectrumBassBoostDb: Float,
    val enableWatermark: Boolean,
    val overlayText: String,
    val watermarkScale: Float,
    val watermarkOpacity: Float,
    val watermarkPosX: Float,
    val watermarkPosY: Float
)

enum class SpectrumColor(val label: String, val ffmpegHex: String, val composeColor: Color) {
    YELLOW("Kuning", "0xFFC107", Color(0xFFFFC107)),
    WHITE("Putih", "0xFFFFFF", Color(0xFFFFFFFF)),
    CYAN("Cyan", "0x00E5FF", Color(0xFF00E5FF)),
    RED("Merah", "0xFF3D57", Color(0xFFFF3D57)),
    GREEN("Hijau", "0x00E676", Color(0xFF00E676))
}

enum class LoopTargetMode {
    DURATION,
    COUNT
}

class CombinerUiState {
    val mainUriState = mutableStateOf<Uri?>(null)
    val songUrisState = mutableStateOf<List<Uri>>(emptyList())
    val allSongUrisState = mutableStateOf<List<Uri>>(emptyList())
    val songFolderNameState = mutableStateOf("")
    val priorityAudioUriState = mutableStateOf<Uri?>(null)
    val songCountTextState = mutableStateOf("5")
    val muteMainAudioState = mutableStateOf(true)
    val qualityState = mutableStateOf(Quality.SMALL)
    val cbrVideoKbpsTextState = mutableStateOf("2500")
    val cbrKeyframeSecState = mutableStateOf(2)
    val cbrAudioKbpsState = mutableStateOf(160)
    val outputNameState = mutableStateOf("")
    val enableSpectrumState = mutableStateOf(false)
    val spectrumStyleState = mutableStateOf(SpectrumStyle.BAR_BASS)
    val spectrumColorState = mutableStateOf(SpectrumColor.YELLOW)
    val spectrumPositionState = mutableStateOf(SpectrumPosition.BOTTOM)
    val spectrumPosXState = mutableStateOf(0.5f)
    val spectrumPosYState = mutableStateOf(0.84f)
    val spectrumWidthRatioState = mutableStateOf(0.86f)
    val spectrumHeightRatioState = mutableStateOf(0.22f)
    val spectrumBassBoostDbState = mutableStateOf(10f)
    // Fitur Pro Audio & Finishing
    val crossfadeSecState = mutableStateOf(0)
    val normalizeAudioState = mutableStateOf(false)
    val fadeInOutSecState = mutableStateOf(0)
    // Fitur Watermark Logo PNG / Teks Channel
    val enableWatermarkState = mutableStateOf(false)
    val watermarkUriState = mutableStateOf<Uri?>(null)
    val overlayTextState = mutableStateOf("")
    val watermarkScaleState = mutableStateOf(0.20f)
    val watermarkOpacityState = mutableStateOf(0.85f)
    val watermarkPosXState = mutableStateOf(0.82f)
    val watermarkPosYState = mutableStateOf(0.14f)
    val previewDragTargetState = mutableStateOf(PreviewDragTarget.SPECTRUM)
}

class LoopUiState {
    var mediaUri by mutableStateOf<Uri?>(null)
    var mediaIsVideo by mutableStateOf(true)
    var mediaDurationSec by mutableStateOf(0.0)
    var targetMode by mutableStateOf(LoopTargetMode.COUNT)
    var repeatCountText by mutableStateOf("3")
    var targetHoursText by mutableStateOf("0")
    var targetMinutesText by mutableStateOf("10")
    var targetSecondsText by mutableStateOf("0")
    var outputName by mutableStateOf("")
}

@Composable
fun MainAppScreen() {
    var selectedTab by remember { mutableStateOf(MainTab.COMBINER) }
    val combinerState = remember { CombinerUiState() }
    val loopState = remember { LoopUiState() }

    Scaffold(
        containerColor = AppBackground,
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = AppBorder
                )
                NavigationBar(
                    containerColor = AppNavBar,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == MainTab.COMBINER,
                        onClick = { selectedTab = MainTab.COMBINER },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Movie,
                                contentDescription = "Combiner"
                            )
                        },
                        label = {
                            Text(
                                text = "Combiner",
                                fontWeight = if (selectedTab == MainTab.COMBINER) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = AppYellow,
                            indicatorColor = AppYellow,
                            unselectedIconColor = AppTextMuted,
                            unselectedTextColor = AppTextMuted
                        )
                    )

                    NavigationBarItem(
                        selected = selectedTab == MainTab.LOOP,
                        onClick = { selectedTab = MainTab.LOOP },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Loop,
                                contentDescription = "Loop"
                            )
                        },
                        label = {
                            Text(
                                text = "Loop",
                                fontWeight = if (selectedTab == MainTab.LOOP) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = AppYellow,
                            indicatorColor = AppYellow,
                            unselectedIconColor = AppTextMuted,
                            unselectedTextColor = AppTextMuted
                        )
                    )

                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, AppYellow.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.combiner_icon),
                            contentDescription = "Nasi Rames",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Nasi Rames",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = AppTextPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(AppYellowDim)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "BUILD 043",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppYellow,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Studio",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppTextMuted
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(AppSurfaceElevated)
                        .border(1.dp, AppBorder, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = selectedTab.label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AppYellow
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (selectedTab) {
                    MainTab.COMBINER -> CombinerScreen(state = combinerState)
                    MainTab.LOOP -> LoopScreen(state = loopState)
                }
            }
        }
    }
}

@Composable
fun CombinerScreen(state: CombinerUiState = remember { CombinerUiState() }) {
    val context = LocalContext.current
    var cacheSizeText by remember {
        mutableStateOf(
            formatCacheSize(context.cacheDir)
        )
    }

    var mainUri by state.mainUriState
    var songUris by state.songUrisState
    var allSongUris by state.allSongUrisState
    var songFolderName by state.songFolderNameState
    var priorityAudioUri by state.priorityAudioUriState
    var songCountText by state.songCountTextState
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var draggedSongUri by remember { mutableStateOf<Uri?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var estimatedDuration by remember { mutableStateOf(0.0) }

    LaunchedEffect(songUris, priorityAudioUri) {
        estimatedDuration = withContext(Dispatchers.IO) {
            var total = 0.0
            songUris.forEach { uri ->
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(context, uri)
                    total += (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000.0
                } finally { r.release() }
            }
            priorityAudioUri?.let { uri ->
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(context, uri)
                    total += (r.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION
                    )?.toLongOrNull() ?: 0L) / 1000.0
                } finally {
                    r.release()
                }
            }
            total
        }
    }

    var muteMainAudio by state.muteMainAudioState
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    var showConfirmExport by remember { mutableStateOf(false) }
    var dialogTitle by remember { mutableStateOf("") }
    var dialogMessage by remember { mutableStateOf("") }
    var quality by state.qualityState
    var cbrVideoKbpsText by state.cbrVideoKbpsTextState
    var cbrKeyframeSec by state.cbrKeyframeSecState
    var cbrAudioKbps by state.cbrAudioKbpsState
    var outputName by state.outputNameState
    var enableSpectrum by state.enableSpectrumState
    var spectrumStyle by state.spectrumStyleState
    var spectrumColor by state.spectrumColorState
    var spectrumPosition by state.spectrumPositionState
    var spectrumPosX by state.spectrumPosXState
    var spectrumPosY by state.spectrumPosYState
    var spectrumWidthRatio by state.spectrumWidthRatioState
    var spectrumHeightRatio by state.spectrumHeightRatioState
    var spectrumBassBoostDb by state.spectrumBassBoostDbState
    var crossfadeSec by state.crossfadeSecState
    var normalizeAudio by state.normalizeAudioState
    var fadeInOutSec by state.fadeInOutSecState
    var enableWatermark by state.enableWatermarkState
    var watermarkUri by state.watermarkUriState
    var overlayText by state.overlayTextState
    var watermarkScale by state.watermarkScaleState
    var watermarkOpacity by state.watermarkOpacityState
    var watermarkPosX by state.watermarkPosXState
    var watermarkPosY by state.watermarkPosYState
    var previewDragTarget by state.previewDragTargetState

    var presetNameInput by remember { mutableStateOf("") }
    var savedPresets by remember { mutableStateOf(loadStudioPresets(context)) }

    var status by remember { mutableStateOf("Isi semua bagian di atas lalu tekan Export") }
    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val scope = rememberCoroutineScope()

    val pickMain = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) {}
                mainUri = uri
            }
        }
    }
    val pickWatermark = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            watermarkUri = uri
            enableWatermark = true
            previewDragTarget = PreviewDragTarget.WATERMARK
        }
    }
    val pickPriorityAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}
                priorityAudioUri = uri
                songUris = songUris.filter {
                    it != uri && getFileDisplayName(context, it) !=
                        getFileDisplayName(context, uri)
                }
                status = "Lagu prioritas dipilih"
            }
        }
    }

    val pickSongFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }

            val root = DocumentFile.fromTreeUri(context, uri)
            val audioFiles = mutableListOf<Uri>()
            val audioExtensions = setOf(
                "mp3", "m4a", "aac", "wav", "flac",
                "ogg", "opus", "wma", "amr"
            )

            fun scanFolder(folder: DocumentFile) {
                folder.listFiles().forEach { file ->
                    when {
                        file.isDirectory -> scanFolder(file)
                        file.isFile -> {
                            val extension = file.name
                                ?.substringAfterLast('.', "")
                                ?.lowercase()
                                .orEmpty()

                            if (file.type.orEmpty().startsWith("audio/") ||
                                extension in audioExtensions
                            ) {
                                audioFiles.add(file.uri)
                            }
                        }
                    }
                }
            }

            if (root != null) {
                scanFolder(root)
            }

            allSongUris = audioFiles.distinct()
            songFolderName = root?.name ?: "Folder Lagu"

            val count = songCountText.toIntOrNull()?.coerceAtLeast(1) ?: 1
            songUris = allSongUris
                        .filter {
                            priorityAudioUri == null ||
                            (it != priorityAudioUri &&
                             getFileDisplayName(context, it) !=
                             getFileDisplayName(context, priorityAudioUri!!))
                        }
                        .shuffled()
                        .take(count)

            status = if (allSongUris.isEmpty()) {
                "Tidak ditemukan file audio di folder"
            } else {
                "Ditemukan ${allSongUris.size} file audio"
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sticky Live Preview Monitor (diam di atas seperti CapCut saat kontrol di-scroll)
        if (enableSpectrum || enableWatermark) {
            SpectrumPreviewCard(
                context = context,
                videoUri = mainUri,
                enableSpectrum = enableSpectrum,
                style = spectrumStyle,
                color = spectrumColor,
                posX = spectrumPosX,
                posY = spectrumPosY,
                onPositionChange = { newX, newY ->
                    spectrumPosX = newX
                    spectrumPosY = newY
                },
                widthRatio = spectrumWidthRatio,
                heightRatio = spectrumHeightRatio,
                bassBoostDb = spectrumBassBoostDb,
                enableWatermark = enableWatermark,
                watermarkUri = watermarkUri,
                overlayText = overlayText,
                watermarkScale = watermarkScale,
                watermarkOpacity = watermarkOpacity,
                watermarkPosX = watermarkPosX,
                watermarkPosY = watermarkPosY,
                onWatermarkPositionChange = { newX, newY ->
                    watermarkPosX = newX
                    watermarkPosY = newY
                },
                dragTarget = previewDragTarget,
                onDragTargetChange = { previewDragTarget = it }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionCard("Video") {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Pilih video utama yang akan di-loop mengikuti durasi lagu",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // VIDEO UTAMA
        Text(
            text = "Video Utama",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { pickMain.launch(buildRecentDocumentIntent(arrayOf("video/*"))) },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.VideoCameraBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tambah")
            }

            OutlinedButton(
                onClick = { if (!isProcessing) mainUri = null },
                enabled = mainUri != null && !isProcessing,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Kosongkan")
            }
        }

        Text(
            text = mainUri?.let { getFileDisplayName(context, it) } ?: "Belum ada video",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

SectionCard("Audio pengganti") {
        Text(
            "PRIORITAS AUDIO",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            "Lagu ini selalu menjadi lagu pertama dan tidak ikut diacak.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { pickPriorityAudio.launch(buildDownloadsDocumentIntent(arrayOf("audio/*"))) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Pilih dari Dokumen")
            }
            if (priorityAudioUri != null) {
                OutlinedButton(
                    onClick = { priorityAudioUri = null },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Hapus")
                }
            }
        }
        priorityAudioUri?.let { uri ->
            Text(
                text = "★ " + getFileDisplayName(context, uri),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Pilih folder lagu. Semua file audio di dalam folder dan subfolder akan dipindai.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = { pickSongFolder.launch(DOWNLOADS_INITIAL_URI) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("📁 Pilih Folder Lagu")
        }

        if (songFolderName.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = songFolderName,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${allSongUris.size} file audio ditemukan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Jumlah lagu yang digunakan",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val count = songCountText.toIntOrNull() ?: 1
                            if (count > 1) songCountText = (count - 1).toString()
                        }
                    ) { Text("−") }

                    Text(
                        text = songCountText,
                        modifier = Modifier.padding(horizontal = 24.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedButton(
                        onClick = {
                            val count = songCountText.toIntOrNull() ?: 1
                            val maxCount = allSongUris.size.coerceAtLeast(1)
                            if (count < maxCount) songCountText = (count + 1).toString()
                        }
                    ) { Text("+") }
                }
            }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val count = songCountText.toIntOrNull() ?: 1
                    songUris = allSongUris
                        .filter {
                            priorityAudioUri == null ||
                            (it != priorityAudioUri &&
                             getFileDisplayName(context, it) !=
                             getFileDisplayName(context, priorityAudioUri!!))
                        }
                        .shuffled()
                        .take(count)
                },
                enabled = allSongUris.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text("🎲 Acak")
            }

            OutlinedButton(
                onClick = {
                    songUris = emptyList()
                    allSongUris = emptyList()
                    songFolderName = ""
                },
                enabled = allSongUris.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Kosongkan")
            }
        }

        if (songUris.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    text = "Belum ada lagu terpilih",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text(
                text = "${songUris.size} lagu · tahan ☰ lalu geser untuk mengatur urutan",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val itemCenters = remember(songUris) {
                    mutableMapOf<Uri, Float>()
                }

                songUris.forEachIndexed { index, uri ->

                val isDragging = draggedSongUri == uri

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                                val position =
                                    coordinates.positionInParent()
                                itemCenters[uri] =
                                    position.y +
                                    coordinates.size.height / 2f
                            }
                            .graphicsLayer {
                            scaleX = if (isDragging) 1.015f else 1f
                            scaleY = if (isDragging) 1.015f else 1f
                            shadowElevation = if (isDragging) 12f else 0f
                        translationY = if (isDragging) {
                                    val currentCenter = itemCenters[uri]
                                    val firstCenter = songUris.firstOrNull()?.let {
                                        itemCenters[it]
                                    }
                                    val lastCenter = songUris.lastOrNull()?.let {
                                        itemCenters[it]
                                    }

                                    if (
                                        currentCenter != null &&
                                        firstCenter != null &&
                                        lastCenter != null
                                    ) {
                                        run {
                                            val minOffset = minOf(
                                                firstCenter - currentCenter,
                                                lastCenter - currentCenter
                                            )
                                            val maxOffset = maxOf(
                                                firstCenter - currentCenter,
                                                lastCenter - currentCenter
                                            )

                                            dragOffsetY.coerceIn(
                                                minOffset,
                                                maxOffset
                                            )
                                        }
                                    } else {
                                        dragOffsetY
                                    }
                                } else 0f
                        }
                        .border(
                            width = if (isDragging) 2.dp else 1.dp,
                            color = if (isDragging)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(16.dp)
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 12.dp,
                                vertical = 14.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                                .pointerInput(uri) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            draggedSongUri = uri
                            draggedIndex = index
                            dragOffsetY = 0f
                        },
                        onDragCancel = {
                            draggedSongUri = null
                            draggedIndex = -1
                            dragOffsetY = 0f
                        },
                        onDragEnd = {
                            val startIndex = draggedIndex

                            if (draggedSongUri == uri && startIndex >= 0) {
                                val originalCenter = itemCenters[uri]

                                if (originalCenter != null) {
                                    val draggedCenter =
                                        originalCenter + dragOffsetY

                                    val targetIndex =
                                        songUris.indices
                                            .count { candidate ->
                                                candidate != startIndex &&
                                                    (itemCenters[songUris[candidate]]
                                                        ?: Float.MAX_VALUE) <= draggedCenter
                                            }
                                            .coerceIn(0, songUris.lastIndex)

                                    if (targetIndex != startIndex) {
                                        val newList = songUris.toMutableList()
                                        val item = newList.removeAt(startIndex)

                                        val finalIndex =
                                            targetIndex.coerceIn(0, newList.size)

                                        newList.add(finalIndex, item)
                                        songUris = newList
                                    }
                                }
                            }

                            draggedSongUri = null
                            draggedIndex = -1
                            dragOffsetY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()

                            if (draggedSongUri != uri || draggedIndex < 0) {
                                return@detectDragGesturesAfterLongPress
                            }

                            dragOffsetY += dragAmount.y
                        }
                    )
                },
                contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "☰",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(
                                        alpha = 0.15f
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = getFileDisplayName(context, uri),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )

                            Text(
                text = getAudioDuration(context, uri),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
                        }

                        IconButton(
                            onClick = {
                                songUris =
                                    songUris.toMutableList().also {
                                        it.removeAt(index)
                                    }
                            }
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Hapus lagu"
                            )
                        }
                    }
                }
            }

            Text(
                text = "Urutan playlist ini akan digunakan saat Export.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "Perkiraan durasi: ${
                if (estimatedDuration > 0.0) {
                    formatDuration(estimatedDuration)
                } else {
                    "--:--"
                }
            }",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    SectionCard(
        title = "Spectrum Bass & Preview",
        collapsible = true,
        initiallyExpanded = false,
        summaryText = if (enableSpectrum) "Aktif" else "Off",
        summaryHighlight = enableSpectrum
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tambahkan Spectrum Bass",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTextPrimary
                    )
                    Text(
                        text = "Render visual spectrum reaktif bass langsung saat Export",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTextMuted
                    )
                }
                Switch(
                    checked = enableSpectrum,
                    onCheckedChange = { enableSpectrum = it },
                    enabled = !isProcessing,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AppBackground,
                        checkedTrackColor = AppYellow,
                        uncheckedThumbColor = AppTextMuted,
                        uncheckedTrackColor = AppSurfaceElevated
                    )
                )
            }

            if (enableSpectrum) {
                Text(
                    text = "Gaya Visualisasi",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpectrumStyle.entries.forEach { s ->
                        val isSelected = spectrumStyle == s
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) AppYellow else AppSurfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) AppYellow else AppBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = !isProcessing) { spectrumStyle = s }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) AppBackground else AppTextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = "Warna Spectrum",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpectrumColor.entries.forEach { c ->
                        val isSelected = spectrumColor == c
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) Color(0xFF262932) else AppSurfaceElevated)
                                .border(
                                    if (isSelected) 1.5.dp else 1.dp,
                                    if (isSelected) c.composeColor else AppBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = !isProcessing) { spectrumColor = c }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(c.composeColor)
                            )
                            Text(
                                text = c.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) AppTextPrimary else AppTextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = "Posisi Cepat (atau geser langsung pakai jari di Preview)",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpectrumPosition.entries.forEach { pos ->
                        val targetY = when (pos) {
                            SpectrumPosition.BOTTOM -> 0.84f
                            SpectrumPosition.CENTER -> 0.50f
                            SpectrumPosition.TOP -> 0.16f
                        }
                        val isSelected = kotlin.math.abs(spectrumPosX - 0.5f) < 0.04f &&
                            kotlin.math.abs(spectrumPosY - targetY) < 0.04f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) AppYellow else AppSurfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) AppYellow else AppBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = !isProcessing) {
                                    spectrumPosition = pos
                                    spectrumPosX = 0.5f
                                    spectrumPosY = targetY
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pos.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) AppBackground else AppTextPrimary
                            )
                        }
                    }
                }

                Text(
                    text = "Lebar Spectrum (Scale X): ${(spectrumWidthRatio * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTextPrimary
                )
                Slider(
                    value = spectrumWidthRatio,
                    onValueChange = { spectrumWidthRatio = it },
                    valueRange = 0.25f..0.96f,
                    enabled = !isProcessing
                )

                Text(
                    text = "Tinggi Spectrum (Scale Y): ${(spectrumHeightRatio * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTextPrimary
                )
                Slider(
                    value = spectrumHeightRatio,
                    onValueChange = { spectrumHeightRatio = it },
                    valueRange = 0.06f..0.50f,
                    enabled = !isProcessing
                )

                Text(
                    text = "Sensitivitas Ketukan Bass: +${spectrumBassBoostDb.toInt()} dB (khusus visual, suara asli tetap bersih)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTextPrimary
                )
                Slider(
                    value = spectrumBassBoostDb,
                    onValueChange = { spectrumBassBoostDb = it },
                    valueRange = 0f..18f,
                    enabled = !isProcessing
                )
            }
        }
    }

    SectionCard(
        title = "Watermark Logo & Teks",
        collapsible = true,
        initiallyExpanded = false,
        summaryText = if (enableWatermark) "Aktif" else "Off",
        summaryHighlight = enableWatermark
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aktifkan Watermark",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTextPrimary
                    )
                    Text(
                        text = "Tempel logo PNG atau nama channel (bisa digeser di Preview)",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTextMuted
                    )
                }
                Switch(
                    checked = enableWatermark,
                    onCheckedChange = { checked ->
                        enableWatermark = checked
                        if (checked) previewDragTarget = PreviewDragTarget.WATERMARK
                        else if (enableSpectrum) previewDragTarget = PreviewDragTarget.SPECTRUM
                    },
                    enabled = !isProcessing,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AppBackground,
                        checkedTrackColor = AppYellow,
                        uncheckedThumbColor = AppTextMuted,
                        uncheckedTrackColor = AppSurfaceElevated
                    )
                )
            }

            if (enableWatermark) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { pickWatermark.launch(arrayOf("image/*")) },
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppYellow,
                            contentColor = AppBackground
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pilih Logo PNG", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { watermarkUri = null },
                        enabled = watermarkUri != null && !isProcessing,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Hapus Logo")
                    }
                }
                watermarkUri?.let { uri ->
                    Text(
                        text = "Logo: ${getFileDisplayName(context, uri)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppYellow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedTextField(
                    value = overlayText,
                    onValueChange = { overlayText = it },
                    enabled = !isProcessing,
                    label = { Text("Teks / Nama Channel (opsional)") },
                    placeholder = { Text("Misal: Desert Motel Radio") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Jika logo PNG dipilih, logo diprioritaskan. Kosongkan logo untuk menampilkan teks.",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppTextMuted
                )

                Text(
                    text = "Ukuran Watermark: ${(watermarkScale * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTextPrimary
                )
                Slider(
                    value = watermarkScale,
                    onValueChange = { watermarkScale = it },
                    valueRange = 0.08f..0.45f,
                    enabled = !isProcessing
                )

                Text(
                    text = "Transparansi (Opacity): ${(watermarkOpacity * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTextPrimary
                )
                Slider(
                    value = watermarkOpacity,
                    onValueChange = { watermarkOpacity = it },
                    valueRange = 0.20f..1.0f,
                    enabled = !isProcessing
                )
            }
        }
    }

    SectionCard(
        title = "Preset Favorit",
        collapsible = true,
        initiallyExpanded = false,
        summaryText = "${savedPresets.size} tersimpan",
        summaryHighlight = savedPresets.isNotEmpty()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Simpan kombinasi setting spectrum, watermark, audio & kualitas dalam 1 klik",
                style = MaterialTheme.typography.bodySmall,
                color = AppTextMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    enabled = !isProcessing,
                    placeholder = { Text("Nama preset...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val trimmed = presetNameInput.trim()
                        if (trimmed.isNotEmpty()) {
                            val newPreset = StudioPreset(
                                name = trimmed,
                                songCount = songCountText,
                                qualityName = quality.name,
                                crossfadeSec = crossfadeSec,
                                normalizeAudio = normalizeAudio,
                                fadeInOutSec = fadeInOutSec,
                                enableSpectrum = enableSpectrum,
                                spectrumStyleName = spectrumStyle.name,
                                spectrumColorName = spectrumColor.name,
                                spectrumPosX = spectrumPosX,
                                spectrumPosY = spectrumPosY,
                                spectrumWidthRatio = spectrumWidthRatio,
                                spectrumHeightRatio = spectrumHeightRatio,
                                spectrumBassBoostDb = spectrumBassBoostDb,
                                enableWatermark = enableWatermark,
                                overlayText = overlayText,
                                watermarkScale = watermarkScale,
                                watermarkOpacity = watermarkOpacity,
                                watermarkPosX = watermarkPosX,
                                watermarkPosY = watermarkPosY
                            )
                            val updated = savedPresets.filterNot { it.name.equals(trimmed, ignoreCase = true) } + newPreset
                            savedPresets = updated
                            saveStudioPresets(context, updated)
                            presetNameInput = ""
                            status = "Preset '$trimmed' tersimpan"
                        }
                    },
                    enabled = presetNameInput.isNotBlank() && !isProcessing,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppYellow,
                        contentColor = AppBackground
                    )
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            }

            if (savedPresets.isEmpty()) {
                Text(
                    text = "Belum ada preset tersimpan",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppTextMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    savedPresets.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppSurfaceElevated)
                                .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                                .clickable(enabled = !isProcessing) {
                                    songCountText = preset.songCount
                                    quality = Quality.entries.firstOrNull { it.name == preset.qualityName } ?: quality
                                    crossfadeSec = preset.crossfadeSec
                                    normalizeAudio = preset.normalizeAudio
                                    fadeInOutSec = preset.fadeInOutSec
                                    enableSpectrum = preset.enableSpectrum
                                    spectrumStyle = SpectrumStyle.entries.firstOrNull { it.name == preset.spectrumStyleName } ?: spectrumStyle
                                    spectrumColor = SpectrumColor.entries.firstOrNull { it.name == preset.spectrumColorName } ?: spectrumColor
                                    spectrumPosX = preset.spectrumPosX
                                    spectrumPosY = preset.spectrumPosY
                                    spectrumWidthRatio = preset.spectrumWidthRatio
                                    spectrumHeightRatio = preset.spectrumHeightRatio
                                    spectrumBassBoostDb = preset.spectrumBassBoostDb
                                    enableWatermark = preset.enableWatermark
                                    overlayText = preset.overlayText
                                    watermarkScale = preset.watermarkScale
                                    watermarkOpacity = preset.watermarkOpacity
                                    watermarkPosX = preset.watermarkPosX
                                    watermarkPosY = preset.watermarkPosY
                                    status = "Preset '${preset.name}' diterapkan"
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AppYellow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${preset.songCount} lagu · CF ${preset.crossfadeSec}d · Fade ${preset.fadeInOutSec}d · ${if (preset.enableSpectrum) "Spectrum ON" else "No Spectrum"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val updated = savedPresets.filterNot { it.name == preset.name }
                                    savedPresets = updated
                                    saveStudioPresets(context, updated)
                                },
                                enabled = !isProcessing
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Hapus preset",
                                    tint = AppTextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val exportSummaryText = if (quality == Quality.CBR_720P) {
        val k = cbrVideoKbpsText.toIntOrNull()?.coerceIn(300, 20000) ?: 2500
        "CBR 720p · ${k}k"
    } else {
        quality.label
    }
    SectionCard(
        title = "Pengaturan Export",
        collapsible = true,
        initiallyExpanded = false,
        summaryText = exportSummaryText,
        summaryHighlight = quality == Quality.CBR_720P
    ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Atur audio dan kualitas hasil video",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Mute audio asli Video Utama",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Hilangkan suara asli video utama",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Checkbox(
                        checked = muteMainAudio,
                        onCheckedChange = { muteMainAudio = it }
                    )
                }

                Text(
                    text = "Crossfade Antar Lagu",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "Off", 2 to "2 dtk", 3 to "3 dtk", 4 to "4 dtk").forEach { (sec, label) ->
                        val selected = crossfadeSec == sec
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) AppYellow else AppSurfaceElevated)
                                .border(1.dp, if (selected) AppYellow else AppBorder, RoundedCornerShape(10.dp))
                                .clickable(enabled = !isProcessing) { crossfadeSec = sec }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) AppBackground else AppTextPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Normalize Volume (-14 LUFS)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Ratakan volume semua lagu standar YouTube",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTextMuted
                        )
                    }
                    Switch(
                        checked = normalizeAudio,
                        onCheckedChange = { normalizeAudio = it },
                        enabled = !isProcessing,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AppBackground,
                            checkedTrackColor = AppYellow,
                            uncheckedThumbColor = AppTextMuted,
                            uncheckedTrackColor = AppSurfaceElevated
                        )
                    )
                }

                Text(
                    text = "Fade In & Fade Out (Video + Audio)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "Off", 2 to "2 dtk", 3 to "3 dtk", 5 to "5 dtk").forEach { (sec, label) ->
                        val selected = fadeInOutSec == sec
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) AppYellow else AppSurfaceElevated)
                                .border(1.dp, if (selected) AppYellow else AppBorder, RoundedCornerShape(10.dp))
                                .clickable(enabled = !isProcessing) { fadeInOutSec = sec }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) AppBackground else AppTextPrimary
                            )
                        }
                    }
                }

                Text(
                    "Kualitas Export",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Quality.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { q ->
                                val selected = quality == q
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) AppYellow else AppSurfaceElevated)
                                        .border(
                                            1.dp,
                                            if (selected) AppYellow else AppBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable(enabled = !isProcessing) { quality = q }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = q.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) AppBackground else AppTextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (quality == Quality.CBR_720P) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppSurfaceElevated)
                                .border(1.dp, AppYellow.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val parsedCbrKbps = cbrVideoKbpsText.toIntOrNull()?.coerceIn(300, 20000) ?: 2500
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Target CBR · 720p · $parsedCbrKbps kbps",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AppYellow
                                )
                                Text(
                                    text = "Encoder software libx264 (CBR konstan 30 fps) · YouTube spec",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppTextMuted
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Bitrate Video (kbps)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppTextPrimary
                                )
                                OutlinedTextField(
                                    value = cbrVideoKbpsText,
                                    onValueChange = { raw ->
                                        cbrVideoKbpsText = raw.filter { it.isDigit() }.take(5)
                                    },
                                    singleLine = true,
                                    placeholder = { Text("2500", color = AppTextMuted) },
                                    suffix = { Text("kbps", color = AppTextMuted, style = MaterialTheme.typography.labelSmall) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AppYellow,
                                        unfocusedBorderColor = AppBorder,
                                        focusedTextColor = AppTextPrimary,
                                        unfocusedTextColor = AppTextPrimary,
                                        cursorColor = AppYellow,
                                        focusedContainerColor = AppSurface,
                                        unfocusedContainerColor = AppSurface
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(1500, 2500, 3500, 4500).forEach { presetKbps ->
                                        val isSel = parsedCbrKbps == presetKbps
                                        val lbl = if (presetKbps == 2500) "2500 ★" else "$presetKbps"
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) AppYellow else AppSurface)
                                                .border(
                                                    1.dp,
                                                    if (isSel) AppYellow else AppBorder,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable { cbrVideoKbpsText = presetKbps.toString() }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) AppBackground else AppTextPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Rentang aman: 300–20000 kbps (kosong = default 2500)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppTextMuted
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Keyframe (GOP)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppTextPrimary
                                )
                                Text(
                                    text = "YouTube: maks 4 dtk · disarankan 2 dtk",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppTextMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(1, 2, 3, 4).forEach { sec ->
                                        val isSel = cbrKeyframeSec == sec
                                        val lbl = if (sec == 2) "2 dtk ★" else "$sec dtk"
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) AppYellow else AppSurface)
                                                .border(
                                                    1.dp,
                                                    if (isSel) AppYellow else AppBorder,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable { cbrKeyframeSec = sec }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) AppBackground else AppTextPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Audio AAC",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AppTextPrimary
                                    )
                                    Text(
                                        text = "$cbrAudioKbps kbps",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AppYellow
                                    )
                                }
                                Slider(
                                    value = cbrAudioKbps.toFloat(),
                                    onValueChange = { raw ->
                                        val snapped = ((raw / 32f).let { kotlin.math.round(it) } * 32f).toInt().coerceIn(96, 320)
                                        cbrAudioKbps = snapped
                                    },
                                    valueRange = 96f..320f,
                                    steps = 6,
                                    colors = SliderDefaults.colors(
                                        thumbColor = AppYellow,
                                        activeTrackColor = AppYellow,
                                        inactiveTrackColor = AppBorder
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        val startExport = export@{

                val main = mainUri
                val hasSongs = priorityAudioUri != null ||
                    (songUris.isNotEmpty() && (songCountText.toIntOrNull() ?: 0) > 0)

                if (main == null || !hasSongs) {
                    status = "Video Utama dan minimal 1 Lagu wajib diisi"
                    return@export
                }

                isProcessing = true
                progress = 0f
                status = "Memproses..."

                ContextCompat.startForegroundService(
    context,
    Intent(context, ExportKeepAliveService::class.java)
)

if (Build.VERSION.SDK_INT >= 33 &&
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
    ) != PackageManager.PERMISSION_GRANTED
) {
    (context as? Activity)?.let {
        ActivityCompat.requestPermissions(
            it,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            1001
        )
    }
}

exportJob = scope.launch {
                    try {
                        val timestamp = java.text.SimpleDateFormat(
                            "yyyyMMdd_HHmmss",
                            java.util.Locale.getDefault()
                        ).format(java.util.Date())

                        val finalOutputName =
                            if (outputName.isBlank()) {
                                "CombinerIntro_$timestamp"
                            } else {
                                "${outputName}_$timestamp"
                            }

                        val selectedSongUris = buildList {
                        priorityAudioUri?.let { add(it) }
                        addAll(songUris.filter {
                            priorityAudioUri == null ||
                            (it != priorityAudioUri &&
                             getFileDisplayName(context, it) !=
                             getFileDisplayName(context, priorityAudioUri!!))
                        })
                    }

                        val result = withContext(Dispatchers.IO) {
                            processVideos(
                                context = context,
                                mainUri = main,
                                songUriList = selectedSongUris,
                                muteMainAudio = muteMainAudio,
                                quality = quality,
                                outputName = finalOutputName,
                                enableSpectrum = enableSpectrum,
                                spectrumStyle = spectrumStyle,
                                spectrumColor = spectrumColor,
                                spectrumPosition = spectrumPosition,
                                spectrumPosX = spectrumPosX,
                                spectrumPosY = spectrumPosY,
                                spectrumWidthRatio = spectrumWidthRatio,
                                spectrumHeightRatio = spectrumHeightRatio,
                                spectrumBassBoostDb = spectrumBassBoostDb,
                                crossfadeSec = crossfadeSec,
                                normalizeAudio = normalizeAudio,
                                fadeInOutSec = fadeInOutSec,
                                enableWatermark = enableWatermark,
                                watermarkUri = watermarkUri,
                                overlayText = overlayText,
                                watermarkScale = watermarkScale,
                                watermarkOpacity = watermarkOpacity,
                                watermarkPosX = watermarkPosX,
                                watermarkPosY = watermarkPosY,
                                cbrVideoKbps = cbrVideoKbpsText.toIntOrNull()?.coerceIn(300, 20000) ?: 2500,
                                cbrKeyframeSec = cbrKeyframeSec,
                                cbrAudioKbps = cbrAudioKbps,
                  onStatus = { statusUpdate ->
                      status = statusUpdate
                  },
                  onProgress = { value ->
                      progress = value
                  }
              )
                        }

                        isProcessing = false
        context.stopService(Intent(context, ExportKeepAliveService::class.java))

                        if (result != null) {
                            status = "Selesai! Tersimpan di: $result"
                            dialogTitle = "Berhasil!"
                            dialogMessage = "Video sudah tersimpan di Galeri, album CombinerIntro."
                        } else {
                            status = "GAGAL pada tahap: $status"
                            dialogTitle = "Gagal"
                            dialogMessage = status
                        }

                        showResultDialog = true

                    } catch (e: kotlinx.coroutines.CancellationException) {
                        isProcessing = false
        context.stopService(Intent(context, ExportKeepAliveService::class.java))
                        status = "Export dibatalkan"
                        throw e
                    } catch (e: Throwable) {
                        isProcessing = false
        context.stopService(Intent(context, ExportKeepAliveService::class.java))
                        status = "ERROR: ${e.javaClass.simpleName}: ${e.message}\n\n${e.stackTraceToString().take(1000)}"
                        dialogTitle = "Terjadi Error"
                        dialogMessage = "${e.javaClass.simpleName}: ${e.message}"
                        showResultDialog = true
                    }
                }
            
    }

    Button(
        onClick = { showConfirmExport = true },
        enabled = !isProcessing,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppYellow,
            contentColor = AppBackground,
            disabledContainerColor = AppSurfaceElevated,
            disabledContentColor = AppTextMuted
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isProcessing) "Memproses..." else "Export Video",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }

        

        

          if (isProcessing) {
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(20.dp)
                ),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Export Video",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Memproses video...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = {
                            exportJob?.cancel()
                            com.arthenica.ffmpegkit.FFmpegKit.cancel()
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(
                            horizontal = 14.dp,
                            vertical = 6.dp
                        )
                    ) {
                        Text("Batal")
                    }
                }
            }
        }
    }

        Spacer(modifier = Modifier.height(12.dp))

        SectionCard(
            title = "Penyimpanan",
            content = {
                Text(
                    text = "Cache sementara: $cacheSizeText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        if (!isProcessing) {
                            context.cacheDir.deleteRecursively()
                            context.cacheDir.mkdirs()
                            cacheSizeText = formatCacheSize(context.cacheDir)
                            status = "Cache berhasil dibersihkan"
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Hapus Cache")
                }
            }
        )

        if (showConfirmExport) {
        AlertDialog(
            onDismissRequest = { showConfirmExport = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    "Siap Export?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Video akan diproses dan disimpan ke Galeri. Lanjutkan export?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmExport = false
                        startExport()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Export")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmExport = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Batal")
                }
            }
        )
    }

    if (showResultDialog) {
        val isSuccess = dialogTitle == "Berhasil!"

        AlertDialog(
            onDismissRequest = { showResultDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = if (isSuccess)
                        Icons.Default.CheckCircle
                    else
                        Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = if (isSuccess)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    dialogTitle,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    dialogMessage,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { showResultDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("OK")
                }
            }
        )
    }
    }
        }

}

/**
 * Alur:
 * - Semua Lagu digabung jadi satu track audio penuh
 * - Video Utama di-loop sepanjang durasi Lagu
 * - Video Utama (looped) ditempel dengan audio final, di-export sesuai kualitas pilihan
 */
private fun formatCacheSize(dir: File): String {
    val bytes = if (dir.exists()) {
        dir.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
    } else {
        0L
    }

    return when {
        bytes >= 1024L * 1024L ->
            String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L ->
            String.format("%.1f KB", bytes / 1024.0)
        else ->
            "$bytes B"
    }
}

private suspend fun processVideos(
    context: Context,
    mainUri: Uri,
    songUriList: List<Uri>,
    muteMainAudio: Boolean,
    quality: Quality,
    outputName: String,
    enableSpectrum: Boolean = false,
    spectrumStyle: SpectrumStyle = SpectrumStyle.BAR_BASS,
    spectrumColor: SpectrumColor = SpectrumColor.YELLOW,
    spectrumPosition: SpectrumPosition = SpectrumPosition.BOTTOM,
    spectrumPosX: Float = 0.5f,
    spectrumPosY: Float = 0.84f,
    spectrumWidthRatio: Float = 0.86f,
    spectrumHeightRatio: Float = 0.22f,
    spectrumBassBoostDb: Float = 10f,
    crossfadeSec: Int = 0,
    normalizeAudio: Boolean = false,
    fadeInOutSec: Int = 0,
    enableWatermark: Boolean = false,
    watermarkUri: Uri? = null,
    overlayText: String = "",
    watermarkScale: Float = 0.20f,
    watermarkOpacity: Float = 0.85f,
    watermarkPosX: Float = 0.82f,
    watermarkPosY: Float = 0.14f,
    cbrVideoKbps: Int = 2500,
    cbrKeyframeSec: Int = 2,
    cbrAudioKbps: Int = 160,
    onStatus: (String) -> Unit,
    onProgress: (Float) -> Unit = {}
): String? {
    val cacheDir = context.cacheDir
    val mainFile = copyUriToFile(context, mainUri, "main_src.mp4")
    val songFiles = songUriList.mapIndexed { i, uri -> copyUriToFile(context, uri, "song_src_$i.mp3") }

    // Hitung durasi semua lagu agar progress bar selalu hidup (tidak terkunci di 0%)
    val songDurations = songFiles.map { getDurationSeconds(it) }
    val minSongDurSec = songDurations.minOrNull() ?: 0.0
    val totalSongDurSec = songDurations.sum().coerceAtLeast(0.5)
    val totalSongDurMs = (totalSongDurSec * 1000.0).toLong().coerceAtLeast(1L)
    val useCrossfade = songFiles.size > 1 && crossfadeSec > 0 && minSongDurSec > (crossfadeSec * 2 + 1.0)
    val canStreamCopyAudio = !useCrossfade && !normalizeAudio

    // Cek ekstensi asli semua file lagu agar container stream copy selalu cocok (hindari .mka yang sering kepotong!)
    val songExts = songUriList.map { uri ->
        getFileDisplayName(context, uri).substringAfterLast('.', "").lowercase(Locale.US)
    }
    val allMp3 = songExts.isNotEmpty() && songExts.all { it == "mp3" }
    val allM4a = songExts.isNotEmpty() && songExts.all { it == "m4a" || it == "aac" }
    val copyExt = when {
        allMp3 -> "mp3"
        allM4a -> "m4a"
        else -> null
    }

    val songGabungan: File = if (canStreamCopyAudio && songFiles.size == 1) {
        onStatus("Menyiapkan 1 lagu (${formatDuration(totalSongDurSec)})...")
        onProgress(0.22f)
        songFiles.first()
    } else {
        val fastCopyTarget = if (copyExt != null) File(cacheDir, "lagu_gabungan_copy.$copyExt") else null
        var copiedFast = false
        if (canStreamCopyAudio && fastCopyTarget != null) {
            if (fastCopyTarget.exists()) fastCopyTarget.delete()
            onStatus("Menggabungkan ${songFiles.size} lagu (${formatDuration(totalSongDurSec)}, stream copy)...")
            val songListFile = File(cacheDir, "song_concat_list.txt")
            songListFile.writeText(
                songFiles.joinToString("\n") { "file '${it.absolutePath.replace("'", "'\\''")}'" }
            )
            val copyOk = try {
                runFFmpeg(
                    "-f concat -safe 0 -i \"${songListFile.absolutePath}\" -vn -c:a copy -fflags +genpts -avoid_negative_ts make_zero \"${fastCopyTarget.absolutePath}\" -y",
                    progressStart = 0f,
                    progressEnd = 0.22f,
                    totalDurationMs = totalSongDurMs,
                    onProgress = onProgress
                )
            } catch (_: Exception) {
                false
            }
            if (copyOk && fastCopyTarget.exists() && fastCopyTarget.length() > 1024L) {
                val actualCopyDur = getDurationSeconds(fastCopyTarget)
                // WAJIB: hanya pakai hasil stream copy jika durasi aslinya >= 92% dari total semua lagu!
                copiedFast = actualCopyDur >= totalSongDurSec * 0.92
            }
        }
        if (copiedFast && fastCopyTarget != null) {
            fastCopyTarget
        } else {
            val encodeAudioBitrate = if (quality == Quality.CBR_720P) "${cbrAudioKbps}k" else "192k"
            onStatus(
                when {
                    useCrossfade -> "Menggabungkan ${songFiles.size} lagu (${formatDuration(totalSongDurSec)}, crossfade ${crossfadeSec}d)..."
                    canStreamCopyAudio -> "Menggabungkan ulang ${songFiles.size} lagu (${formatDuration(totalSongDurSec)})..."
                    else -> "Menggabungkan ${songFiles.size} lagu (${formatDuration(totalSongDurSec)})..."
                }
            )
            val reencodedAudio = File(cacheDir, "lagu_gabungan.m4a")
            if (reencodedAudio.exists()) reencodedAudio.delete()
            val songInputsArgs = songFiles.joinToString(" ") { "-i \"${it.absolutePath}\"" }
            val audioChain = if (useCrossfade) {
                val sb = StringBuilder()
                var prev = "[0:a]"
                for (idx in 1 until songFiles.size) {
                    val outLabel = if (idx == songFiles.lastIndex) "[cat]" else "[a$idx]"
                    sb.append("${prev}[$idx:a]acrossfade=d=$crossfadeSec:c1=tri:c2=tri$outLabel;")
                    prev = outLabel
                }
                sb.toString().removeSuffix(";")
            } else {
                songFiles.indices.joinToString("") { "[$it:a]" } + "concat=n=${songFiles.size}:v=0:a=1[cat]"
            }
            val normSuffix = if (normalizeAudio) ",loudnorm=I=-14:TP=-1.5:LRA=11" else ""
            val fullAudioFilter = "$audioChain;[cat]anull$normSuffix[out]"
            if (!runFFmpeg(
                    "$songInputsArgs -filter_complex \"$fullAudioFilter\" -map \"[out]\" -c:a aac -b:a $encodeAudioBitrate \"${reencodedAudio.absolutePath}\" -y",
                    progressStart = 0f,
                    progressEnd = 0.22f,
                    totalDurationMs = totalSongDurMs,
                    onProgress = onProgress
                )
            ) return null
            reencodedAudio
        }
    }

    val expectedSongDurSec = if (useCrossfade) {
        (totalSongDurSec - (crossfadeSec * (songFiles.size - 1))).coerceAtLeast(0.5)
    } else {
        totalSongDurSec
    }
    val detectedDurLagu = getDurationSeconds(songGabungan)
    val durLagu = if (detectedDurLagu >= expectedSongDurSec * 0.90) {
        detectedDurLagu
    } else {
        expectedSongDurSec
    }.coerceAtLeast(0.5)
    val useFade = fadeInOutSec > 0 && durLagu > (fadeInOutSec * 2 + 1.0)
    val fadeOutStart = (durLagu - fadeInOutSec).coerceAtLeast(0.1)

    // Terapkan Audio Fade In/Out jika aktif
    val audioFinal = if (useFade) {
        onStatus("Menerapkan fade in/out audio (${fadeInOutSec}d)...")
        val fadedAudio = File(cacheDir, "lagu_faded.m4a")
        val fadeOutStr = String.format(Locale.US, "%.2f", fadeOutStart)
        val afCmd = "-i \"${songGabungan.absolutePath}\" -af \"afade=t=in:st=0:d=$fadeInOutSec,afade=t=out:st=$fadeOutStr:d=$fadeInOutSec\" -c:a aac -b:a 192k \"${fadedAudio.absolutePath}\" -y"
        if (!runFFmpeg(
                afCmd,
                progressStart = 0.22f,
                progressEnd = 0.28f,
                totalDurationMs = (durLagu * 1000).toLong(),
                onProgress = onProgress
            )
        ) return null
        fadedAudio
    } else {
        songGabungan
    }

    val (srcVidW, srcVidH) = getVideoResolution(mainFile)
    val isCbr720p = quality == Quality.CBR_720P
    val outVidW = if (isCbr720p) { if (srcVidW >= srcVidH) 1280 else 720 } else srcVidW
    val outVidH = if (isCbr720p) { if (srcVidW >= srcVidH) 720 else 1280 } else srcVidH
    val scaleArg = if (isCbr720p) {
        "-vf \"scale=$outVidW:$outVidH:force_original_aspect_ratio=decrease,pad=$outVidW:$outVidH:(ow-iw)/2:(oh-ih)/2,setsar=1\" "
    } else ""
    val encodeArgs = videoEncodeArgs(quality, keyframeSec = cbrKeyframeSec, videoBitrateKbps = cbrVideoKbps)
    val audioBitrateArg = if (isCbr720p) "${cbrAudioKbps}k" else "192k"

    onStatus(
        if (isCbr720p) "Meloop Video Utama 720p CBR ${cbrVideoKbps}k · GOP ${cbrKeyframeSec}d (${"%.1f".format(durLagu)} dtk)..."
        else "Meloop Video Utama (${"%.1f".format(durLagu)} detik)..."
    )
    val mainSourceDuration = getDurationSeconds(mainFile).coerceAtLeast(0.1)
    val mainNormalized = File(cacheDir, "main_normalized.mp4")
    if (!runFFmpeg(
            "-i \"${mainFile.absolutePath}\" -an $scaleArg$encodeArgs -movflags +faststart \"${mainNormalized.absolutePath}\" -y",
            progressStart = 0.28f,
            progressEnd = 0.50f,
            totalDurationMs = (mainSourceDuration * 1000).toLong(),
            onProgress = onProgress
        )
    ) return null

    val mainLooped = File(cacheDir, "utama_looped.mp4")
    val repeatCount = kotlin.math.ceil(durLagu / mainSourceDuration).toInt().coerceAtLeast(1)
    val mainLoopList = File(cacheDir, "main_loop_list.txt")
    mainLoopList.writeText(
        (0 until repeatCount).joinToString("\n") {
            "file '${mainNormalized.absolutePath}'"
        }
    )

    if (!runFFmpeg(
            "-f concat -safe 0 -i \"${mainLoopList.absolutePath}\" -c copy -fflags +genpts -avoid_negative_ts make_zero \"${mainLooped.absolutePath}\" -y",
            progressStart = 0.50f,
            progressEnd = 0.72f,
            totalDurationMs = (durLagu * 1000).toLong(),
            onProgress = onProgress
        )
    ) return null

    // Siapkan file watermark PNG (logo pilihan user atau render teks channel ke PNG transparan via Android Canvas)
    val watermarkFile: File? = if (enableWatermark) {
        when {
            watermarkUri != null -> {
                val ext = getFileDisplayName(context, watermarkUri).substringAfterLast('.', "png").lowercase(Locale.US)
                copyUriToFile(context, watermarkUri, "watermark_src.$ext")
            }
            overlayText.isNotBlank() -> {
                renderTextToPng(context, overlayText.trim(), "watermark_text.png")
            }
            else -> null
        }
    } else null

    val tempOutput = File(cacheDir, "$outputName.mp4")
    val needsVideoFilter = enableSpectrum || watermarkFile != null || useFade

    if (needsVideoFilter) {
        onStatus("Merender video final + efek visual...")
        val vidW = outVidW
        val vidH = outVidH
        val filterParts = mutableListOf<String>()
        var currentVideoLabel = "[0:v]"

        val inputs = StringBuilder("-i \"${mainLooped.absolutePath}\" -i \"${audioFinal.absolutePath}\" ")
        if (watermarkFile != null) {
            inputs.append("-i \"${watermarkFile.absolutePath}\" ")
        }

        if (enableSpectrum) {
            val specW = (((vidW * spectrumWidthRatio).toInt().coerceAtLeast(120)) / 2) * 2
            val specH = (((vidH * spectrumHeightRatio).toInt().coerceAtLeast(64)) / 2) * 2
            val halfH = ((specH / 2).coerceAtLeast(32) / 2) * 2
            val maxOverlayX = (vidW - specW).coerceAtLeast(0)
            val maxOverlayY = (vidH - specH).coerceAtLeast(0)
            val overlayX = ((vidW * spectrumPosX) - (specW / 2f)).toInt().coerceIn(0, maxOverlayX)
            val overlayY = ((vidH * spectrumPosY) - (specH / 2f)).toInt().coerceIn(0, maxOverlayY)
            val bassDb = spectrumBassBoostDb.toInt().coerceIn(0, 18)
            val colorHex = spectrumColor.ffmpegHex

            val specGen = when (spectrumStyle) {
                SpectrumStyle.BAR_BASS ->
                    "[1:a]bass=g=${bassDb}:f=100:w=0.6,showfreqs=s=${specW}x${specH}:mode=bar:fscale=log:ascale=cbrt:win_size=2048:colors=${colorHex}:cmode=combined,format=rgba,colorkey=0x000000:0.12:0.10[sp]"
                SpectrumStyle.BAR_MIRROR ->
                    "[1:a]bass=g=${bassDb}:f=100:w=0.6,showfreqs=s=${specW}x${halfH}:mode=bar:fscale=log:ascale=cbrt:win_size=2048:colors=${colorHex}:cmode=combined,split[s1][s2];[s2]vflip[s2f];[s1][s2f]vstack,format=rgba,colorkey=0x000000:0.12:0.10[sp]"
                SpectrumStyle.WAVE_BASS ->
                    "[1:a]bass=g=${bassDb}:f=100:w=0.6,lowpass=f=280,showwaves=s=${specW}x${specH}:mode=cline:colors=${colorHex}:scale=cbrt:draw=full,format=rgba,colorkey=0x000000:0.12:0.10[sp]"
            }
            filterParts.add(specGen)
            filterParts.add("${currentVideoLabel}[sp]overlay=x=${overlayX}:y=${overlayY}:shortest=1[v_sp]")
            currentVideoLabel = "[v_sp]"
        }

        if (watermarkFile != null) {
            val wmW = (((vidW * watermarkScale).toInt().coerceAtLeast(48)) / 2) * 2
            val wmAlpha = String.format(Locale.US, "%.2f", watermarkOpacity.coerceIn(0.15f, 1.0f))
            val wmX = ((vidW * watermarkPosX) - (wmW / 2f)).toInt().coerceIn(0, (vidW - wmW).coerceAtLeast(0))
            val wmY = ((vidH * watermarkPosY) - (wmW * 0.25f)).toInt().coerceIn(0, (vidH - 40).coerceAtLeast(0))
            filterParts.add("[2:v]scale=${wmW}:-1,format=rgba,colorchannelmixer=aa=${wmAlpha}[wm]")
            filterParts.add("${currentVideoLabel}[wm]overlay=x=${wmX}:y=${wmY}:shortest=1[v_wm]")
            currentVideoLabel = "[v_wm]"
        }

        if (useFade) {
            val fadeOutStr = String.format(Locale.US, "%.2f", fadeOutStart)
            filterParts.add("${currentVideoLabel}fade=t=in:st=0:d=$fadeInOutSec,fade=t=out:st=$fadeOutStr:d=$fadeInOutSec[vout]")
            currentVideoLabel = "[vout]"
        } else {
            filterParts.add("${currentVideoLabel}null[vout]")
            currentVideoLabel = "[vout]"
        }

        val filterComplex = filterParts.joinToString(";")
        val cmd = "$inputs-filter_complex \"$filterComplex\" -map \"[vout]\" -map 1:a:0 -shortest " +
            "$encodeArgs -c:a aac -b:a $audioBitrateArg -movflags +faststart \"${tempOutput.absolutePath}\" -y"
        if (!runFFmpeg(
                  cmd,
                  progressStart = 0.72f,
                  progressEnd = 1f,
                  totalDurationMs = (durLagu * 1000).toLong(),
                  onProgress = onProgress
              )) return null
    } else {
        onStatus("Menempel audio final ke video (stream copy cepat)...")
        val copyCmd = "-i \"${mainLooped.absolutePath}\" -i \"${audioFinal.absolutePath}\" " +
            "-map 0:v:0 -map 1:a:0 -c:v copy -c:a copy -movflags +faststart -shortest \"${tempOutput.absolutePath}\" -y"
        val copiedFinal = try {
            runFFmpeg(
                copyCmd,
                progressStart = 0.72f,
                progressEnd = 1f,
                totalDurationMs = (durLagu * 1000).toLong(),
                onProgress = onProgress
            ) && tempOutput.exists() && tempOutput.length() > 1024L
        } catch (_: Exception) {
            false
        }
        if (!copiedFinal) {
            onStatus("Menempel audio final ke video (AAC $audioBitrateArg)...")
            val cmd = "-i \"${mainLooped.absolutePath}\" -i \"${audioFinal.absolutePath}\" " +
                "-map 0:v:0 -map 1:a:0 -c:v copy -c:a aac -b:a $audioBitrateArg -movflags +faststart -shortest \"${tempOutput.absolutePath}\" -y"
            if (!runFFmpeg(
                    cmd,
                    progressStart = 0.72f,
                    progressEnd = 1f,
                    totalDurationMs = (durLagu * 1000).toLong(),
                    onProgress = onProgress
                )
            ) return null
        }
    }

    onStatus("Menyimpan ke galeri...")
    saveVideoToGallery(context, tempOutput, "$outputName.mp4")
        ?: throw java.io.IOException("Gagal menyimpan video ke galeri (Movies/CombinerIntro)")

    return "Movies/CombinerIntro/$outputName.mp4 (cek juga di Galeri/Gallery app)"
}

private fun saveVideoToGallery(context: Context, sourceFile: File, displayName: String): Uri? {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/CombinerIntro")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
    }
    val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val uri = resolver.insert(collection, values) ?: return null
    resolver.openOutputStream(uri)?.use { out ->
        sourceFile.inputStream().use { input -> input.copyTo(out) }
    } ?: return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        values.clear()
        values.put(MediaStore.Video.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }
    return uri
}

private fun hasAudioTrack(context: android.content.Context, file: java.io.File): Boolean {
    return try {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(file.absolutePath)
        val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
        retriever.release()
        hasAudio == "yes"
    } catch (e: Exception) { false }
}

private suspend fun runFFmpeg(
    command: String,
    progressStart: Float = 0f,
    progressEnd: Float = 1f,
    totalDurationMs: Long = 0L,
    onProgress: ((Float) -> Unit)? = null
): Boolean {
    return suspendCancellableCoroutine { cont ->
        FFmpegKit.executeAsync(
            command,
            { session ->
                when {
                    ReturnCode.isSuccess(session.returnCode) -> {
                        onProgress?.invoke(progressEnd)
                        if (cont.isActive) cont.resumeWith(Result.success(true))
                    }

                    ReturnCode.isCancel(session.returnCode) -> {
                        if (cont.isActive) cont.resumeWith(Result.success(false))
                    }

                    else -> {
                        val logs = session.allLogsAsString.takeLast(1500)
                        if (cont.isActive) {
                            cont.resumeWithException(
                                java.io.IOException(
                                    "FFmpeg gagal (kode ${session.returnCode}).\n$logs"
                                )
                            )
                        }
                    }
                }
            },
            { },
            { statistics ->
                if (totalDurationMs > 0L) {
                    val fraction =
                        (statistics.time.toFloat() / totalDurationMs.toFloat())
                            .coerceIn(0f, 1f)

                    val progress =
                        progressStart + (progressEnd - progressStart) * fraction

                    onProgress?.invoke(progress)
                }
            }
        )

        cont.invokeOnCancellation {
            FFmpegKit.cancel()
        }
    }
}


@Composable
fun LoopScreen(state: LoopUiState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("") }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    var dialogTitle by remember { mutableStateOf("") }
    var dialogMessage by remember { mutableStateOf("") }

    val pickLoopMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}
                state.mediaUri = uri
                state.mediaIsVideo = isVideoUri(context, uri)
            }
        }
    }

    LaunchedEffect(state.mediaUri) {
        val uri = state.mediaUri
        if (uri == null) {
            state.mediaDurationSec = 0.0
        } else {
            state.mediaDurationSec = withContext(Dispatchers.IO) {
                getUriDurationSeconds(context, uri)
            }
        }
    }

    val parsedRepeatCount = state.repeatCountText.toIntOrNull() ?: 0
    val parsedTargetDurationSec = remember(
        state.targetHoursText,
        state.targetMinutesText,
        state.targetSecondsText
    ) {
        val h = state.targetHoursText.toLongOrNull() ?: 0L
        val m = state.targetMinutesText.toLongOrNull() ?: 0L
        val s = state.targetSecondsText.toLongOrNull() ?: 0L
        (h * 3600L + m * 60L + s).toDouble()
    }

    val isTargetValid = when (state.targetMode) {
        LoopTargetMode.COUNT -> parsedRepeatCount >= 1
        LoopTargetMode.DURATION -> parsedTargetDurationSec >= 1.0
    }

    val canExport = state.mediaUri != null && state.mediaDurationSec > 0.0 && isTargetValid && !isProcessing

    val summaryText = when {
        state.mediaUri == null -> "Tambah media dulu untuk hitung total durasi"
        state.mediaDurationSec <= 0.0 -> "Membaca durasi media..."
        state.targetMode == LoopTargetMode.COUNT -> {
            if (parsedRepeatCount >= 1) {
                val totalSec = state.mediaDurationSec * parsedRepeatCount
                "Total durasi output: ${formatDuration(totalSec)} (${parsedRepeatCount}×)"
            } else {
                "Masukkan jumlah pengulangan minimal 1"
            }
        }
        else -> {
            if (parsedTargetDurationSec >= 1.0) {
                val estLoops = ceil(parsedTargetDurationSec / state.mediaDurationSec.coerceAtLeast(0.1))
                    .toInt()
                    .coerceAtLeast(1)
                "Total durasi output: ${formatDuration(parsedTargetDurationSec)} (≈ ${estLoops}× pengulangan)"
            } else {
                "Masukkan target durasi minimal 1 detik"
            }
        }
    }

    val startLoopExport = export@{
        val media = state.mediaUri ?: return@export
        if (!isTargetValid) return@export

        isProcessing = true
        progress = 0f
        status = "Menyiapkan media..."

        ContextCompat.startForegroundService(
            context,
            Intent(context, ExportKeepAliveService::class.java)
        )

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            (context as? Activity)?.let {
                ActivityCompat.requestPermissions(
                    it,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        exportJob = scope.launch {
            try {
                val timestamp = java.text.SimpleDateFormat(
                    "yyyyMMdd_HHmmss",
                    Locale.getDefault()
                ).format(java.util.Date())

                val cleanedInput = state.outputName
                    .trim()
                    .removeSuffix(".mp4")
                    .removeSuffix(".MP4")
                    .removeSuffix(".mp3")
                    .removeSuffix(".MP3")
                    .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                    .trim()

                val finalOutputName = if (cleanedInput.isBlank()) {
                    "Loop_$timestamp"
                } else {
                    cleanedInput
                }

                val result = withContext(Dispatchers.IO) {
                    processLoopMedia(
                        context = context,
                        mediaUri = media,
                        isVideo = state.mediaIsVideo,
                        targetMode = state.targetMode,
                        repeatCount = parsedRepeatCount.coerceAtLeast(1),
                        targetDurationSec = parsedTargetDurationSec.coerceAtLeast(1.0),
                        outputName = finalOutputName,
                        onStatus = { statusUpdate ->
                            status = statusUpdate
                            ExportKeepAliveService.updateNotification(context, progress, statusUpdate)
                        },
                        onProgress = { value ->
                            progress = value
                            ExportKeepAliveService.updateNotification(context, value, status)
                        }
                    )
                }

                isProcessing = false
                context.stopService(Intent(context, ExportKeepAliveService::class.java))

                if (result != null) {
                    status = "Selesai! Tersimpan di: $result"
                    dialogTitle = "Berhasil!"
                    dialogMessage = if (state.mediaIsVideo) {
                        "Video loop sudah tersimpan di Galeri (Movies/CombinerIntro)."
                    } else {
                        "Audio loop sudah tersimpan di Musik (Music/CombinerIntro)."
                    }
                } else {
                    status = "Export dibatalkan"
                    dialogTitle = "Dibatalkan"
                    dialogMessage = "Proses export loop dibatalkan."
                }
                showResultDialog = true
            } catch (e: CancellationException) {
                isProcessing = false
                context.stopService(Intent(context, ExportKeepAliveService::class.java))
                status = "Export dibatalkan"
                throw e
            } catch (e: Throwable) {
                isProcessing = false
                context.stopService(Intent(context, ExportKeepAliveService::class.java))
                status = "ERROR: ${e.javaClass.simpleName}: ${e.message}"
                dialogTitle = "Terjadi Error"
                dialogMessage = "${e.javaClass.simpleName}: ${e.message}"
                showResultDialog = true
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card 1: Media Loop
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AppSurface),
                border = BorderStroke(1.5.dp, AppYellow.copy(alpha = 0.75f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .background(AppYellow, RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = "Media Loop",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppYellow
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                pickLoopMedia.launch(buildRecentDocumentIntent(arrayOf("video/*", "audio/*")))
                            },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppYellow,
                                contentColor = Color.Black
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Loop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                state.mediaUri = null
                                state.mediaDurationSec = 0.0
                            },
                            enabled = state.mediaUri != null && !isProcessing,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                if (state.mediaUri != null && !isProcessing)
                                    AppYellow.copy(alpha = 0.65f)
                                else
                                    Color(0xFF44444A)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text("Kosongkan", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Text(
                        text = "Semua format video/audio (output: MP4 / MP3)",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTextMuted
                    )

                    state.mediaUri?.let { uri ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF111215), RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFF2B2C30), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (state.mediaIsVideo)
                                    Icons.Default.VideoCameraBack
                                else
                                    Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = AppYellow,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = getFileDisplayName(context, uri),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (state.mediaIsVideo) "Video · MP4" else "Audio · MP3"} · Durasi asli: ${
                                        if (state.mediaDurationSec > 0.0) formatDuration(state.mediaDurationSec) else "--:--"
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppTextMuted
                                )
                            }
                        }
                    }
                }
            }

            // Card 2: Target Loop
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AppSurface),
                border = BorderStroke(1.dp, AppBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .background(AppYellow, RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = "Target Loop",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Text(
                        text = "Cara tentukan panjang",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTextMuted
                    )

                    // Segmented Toggle: Durasi | Jumlah Kali
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF111215), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFF2B2C30), RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val isDurationMode = state.targetMode == LoopTargetMode.DURATION
                        val isCountMode = state.targetMode == LoopTargetMode.COUNT

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDurationMode) AppYellow else Color.Transparent)
                                .clickable(enabled = !isProcessing) {
                                    state.targetMode = LoopTargetMode.DURATION
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Durasi",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isDurationMode) FontWeight.Bold else FontWeight.Medium,
                                color = if (isDurationMode) Color.Black else AppTextMuted
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isCountMode) AppYellow else Color.Transparent)
                                .clickable(enabled = !isProcessing) {
                                    state.targetMode = LoopTargetMode.COUNT
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Jumlah Kali",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isCountMode) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCountMode) Color.Black else AppTextMuted
                            )
                        }
                    }

                    if (state.targetMode == LoopTargetMode.COUNT) {
                        Text(
                            text = "Ulangi berapa kali",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTextMuted
                        )

                        val presets = listOf(2, 3, 4, 5, 10)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { preset ->
                                val isSelected = parsedRepeatCount == preset
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) AppYellow else AppSurfaceElevated)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) AppYellow else Color(0xFF323338),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable(enabled = !isProcessing) {
                                            state.repeatCountText = preset.toString()
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "×$preset",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.Black else Color(0xFFD0D0D5)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.repeatCountText,
                            onValueChange = { input ->
                                state.repeatCountText = input.filter { it.isDigit() }.take(4)
                            },
                            enabled = !isProcessing,
                            label = { Text("Isi manual (kali)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Preset cepat durasi",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTextMuted
                        )

                        val durationPresets = listOf(
                            "5m" to Triple("0", "5", "0"),
                            "10m" to Triple("0", "10", "0"),
                            "30m" to Triple("0", "30", "0"),
                            "1j" to Triple("1", "0", "0"),
                            "2j" to Triple("2", "0", "0")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            durationPresets.forEach { (label, hms) ->
                                val isSelected = state.targetHoursText == hms.first &&
                                    state.targetMinutesText == hms.second &&
                                    state.targetSecondsText == hms.third
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) AppYellow else AppSurfaceElevated)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) AppYellow else Color(0xFF323338),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable(enabled = !isProcessing) {
                                            state.targetHoursText = hms.first
                                            state.targetMinutesText = hms.second
                                            state.targetSecondsText = hms.third
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.Black else Color(0xFFD0D0D5)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.targetHoursText,
                                onValueChange = { input ->
                                    state.targetHoursText = input.filter { it.isDigit() }.take(2)
                                },
                                enabled = !isProcessing,
                                label = { Text("Jam") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.targetMinutesText,
                                onValueChange = { input ->
                                    state.targetMinutesText = input.filter { it.isDigit() }.take(3)
                                },
                                enabled = !isProcessing,
                                label = { Text("Menit") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.targetSecondsText,
                                onValueChange = { input ->
                                    state.targetSecondsText = input.filter { it.isDigit() }.take(2)
                                },
                                enabled = !isProcessing,
                                label = { Text("Detik") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AppYellow
                    )
                }
            }

            if (isProcessing) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AppSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Export Loop",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AppYellow
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = AppYellow,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Memproses media...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    exportJob?.cancel()
                                    FFmpegKit.cancel()
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Batal")
                            }
                        }
                    }
                }
            }
        }

        // Bottom output name & Export Loop button (sticky above NavigationBar)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { startLoopExport() },
                enabled = canExport,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppYellow,
                    contentColor = Color.Black,
                    disabledContainerColor = Color(0xFF26262A),
                    disabledContentColor = Color(0xFF7A7A80)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isProcessing) "Memproses..." else "Export Loop",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showResultDialog) {
        val isSuccess = dialogTitle == "Berhasil!"
        AlertDialog(
            onDismissRequest = { showResultDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = if (isSuccess) AppYellow else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(dialogTitle, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(dialogMessage, style = MaterialTheme.typography.bodyMedium)
            },
            confirmButton = {
                Button(
                    onClick = { showResultDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("OK")
                }
            }
        )
    }
}

private fun isVideoUri(context: Context, uri: Uri): Boolean {
    val mime = context.contentResolver.getType(uri).orEmpty()
    if (mime.startsWith("video/")) return true
    if (mime.startsWith("audio/")) return false

    val ext = getFileDisplayName(context, uri)
        .substringAfterLast('.', "")
        .lowercase(Locale.US)
    val videoExts = setOf("mp4", "mkv", "mov", "webm", "avi", "3gp", "m4v", "ts", "flv")
    val audioExts = setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "wma", "amr")
    if (ext in videoExts) return true
    if (ext in audioExts) return false

    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
    } catch (_: Exception) {
        true
    } finally {
        retriever.release()
    }
}

private fun getUriDurationSeconds(context: Context, uri: Uri): Double {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        (ms?.toLongOrNull() ?: 0L) / 1000.0
    } catch (_: Exception) {
        0.0
    } finally {
        retriever.release()
    }
}

private suspend fun processLoopMedia(
    context: Context,
    mediaUri: Uri,
    isVideo: Boolean,
    targetMode: LoopTargetMode,
    repeatCount: Int,
    targetDurationSec: Double,
    outputName: String,
    onStatus: (String) -> Unit,
    onProgress: (Float) -> Unit = {}
): String? {
    val cacheDir = context.cacheDir
    val origExt = getFileDisplayName(context, mediaUri)
        .substringAfterLast('.', if (isVideo) "mp4" else "mp3")
        .lowercase(Locale.US)
        .ifBlank { if (isVideo) "mp4" else "mp3" }

    onStatus("Menyalin file sumber...")
    val srcFile = copyUriToFile(context, mediaUri, "loop_src.$origExt")
    val srcDurationSec = getDurationSeconds(srcFile).coerceAtLeast(0.1)

    val actualRepeatCount = when (targetMode) {
        LoopTargetMode.COUNT -> repeatCount.coerceAtLeast(1)
        LoopTargetMode.DURATION -> ceil(targetDurationSec / srcDurationSec).toInt().coerceAtLeast(1)
    }
    val expectedTotalMs = when (targetMode) {
        LoopTargetMode.COUNT -> (srcDurationSec * actualRepeatCount * 1000.0).toLong()
        LoopTargetMode.DURATION -> (targetDurationSec * 1000.0).toLong()
    }
    val trimArg = if (targetMode == LoopTargetMode.DURATION) {
        "-t ${String.format(Locale.US, "%.3f", targetDurationSec)} "
    } else {
        ""
    }

    if (isVideo) {
        val tempOutput = File(cacheDir, "$outputName.mp4")
        val listFile = File(cacheDir, "loop_video_list.txt")
        listFile.writeText(
            (0 until actualRepeatCount).joinToString("\n") {
                "file '${srcFile.absolutePath}'"
            }
        )

        onStatus("Menggabungkan loop cepat (${actualRepeatCount}×)...")
        val fastConcatCmd = "-f concat -safe 0 -i \"${listFile.absolutePath}\" $trimArg-c copy -fflags +genpts -avoid_negative_ts make_zero -movflags +faststart \"${tempOutput.absolutePath}\" -y"
        val fastOk = try {
            runFFmpeg(
                fastConcatCmd,
                progressStart = 0.05f,
                progressEnd = 0.95f,
                totalDurationMs = expectedTotalMs,
                onProgress = onProgress
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            false
        }

        if (!fastOk) {
            onStatus("Format berbeda, mengonversi video...")
            val normVideo = File(cacheDir, "loop_norm.mp4")
            val videoHasAudio = hasAudioTrack(context, srcFile)
            val normCmd = if (videoHasAudio) {
                "-i \"${srcFile.absolutePath}\" -c:v libx264 -crf 23 -preset veryfast -pix_fmt yuv420p -c:a aac -b:a 192k -movflags +faststart \"${normVideo.absolutePath}\" -y"
            } else {
                "-i \"${srcFile.absolutePath}\" -an -c:v libx264 -crf 23 -preset veryfast -pix_fmt yuv420p -movflags +faststart \"${normVideo.absolutePath}\" -y"
            }
            if (!runFFmpeg(
                    normCmd,
                    progressStart = 0f,
                    progressEnd = 0.45f,
                    totalDurationMs = (srcDurationSec * 1000.0).toLong(),
                    onProgress = onProgress
                )
            ) return null

            onStatus("Menggabungkan loop (${actualRepeatCount}×)...")
            listFile.writeText(
                (0 until actualRepeatCount).joinToString("\n") {
                    "file '${normVideo.absolutePath}'"
                }
            )
            val fallbackConcatCmd = "-f concat -safe 0 -i \"${listFile.absolutePath}\" $trimArg-c copy -fflags +genpts -avoid_negative_ts make_zero -movflags +faststart \"${tempOutput.absolutePath}\" -y"
            if (!runFFmpeg(
                    fallbackConcatCmd,
                    progressStart = 0.45f,
                    progressEnd = 0.95f,
                    totalDurationMs = expectedTotalMs,
                    onProgress = onProgress
                )
            ) return null
        }

        onStatus("Menyimpan video ke Galeri...")
        saveVideoToGallery(context, tempOutput, "$outputName.mp4")
            ?: throw java.io.IOException("Gagal menyimpan video ke galeri (Movies/CombinerIntro)")
        onProgress(1f)
        return "Movies/CombinerIntro/$outputName.mp4"
    } else {
        val tempOutput = File(cacheDir, "$outputName.mp3")
        val listFile = File(cacheDir, "loop_audio_list.txt")
        listFile.writeText(
            (0 until actualRepeatCount).joinToString("\n") {
                "file '${srcFile.absolutePath}'"
            }
        )

        onStatus("Menggabungkan loop audio cepat (${actualRepeatCount}×)...")
        val fastConcatCmd = "-f concat -safe 0 -i \"${listFile.absolutePath}\" $trimArg-c copy \"${tempOutput.absolutePath}\" -y"
        val fastOk = try {
            runFFmpeg(
                fastConcatCmd,
                progressStart = 0.05f,
                progressEnd = 0.95f,
                totalDurationMs = expectedTotalMs,
                onProgress = onProgress
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            false
        }

        if (!fastOk) {
            onStatus("Format berbeda, mengonversi audio...")
            val normAudio = File(cacheDir, "loop_norm.mp3")
            val normCmd = "-i \"${srcFile.absolutePath}\" -vn -c:a libmp3lame -b:a 192k \"${normAudio.absolutePath}\" -y"
            if (!runFFmpeg(
                    normCmd,
                    progressStart = 0f,
                    progressEnd = 0.45f,
                    totalDurationMs = (srcDurationSec * 1000.0).toLong(),
                    onProgress = onProgress
                )
            ) return null

            onStatus("Menggabungkan loop audio (${actualRepeatCount}×)...")
            listFile.writeText(
                (0 until actualRepeatCount).joinToString("\n") {
                    "file '${normAudio.absolutePath}'"
                }
            )
            val fallbackConcatCmd = "-f concat -safe 0 -i \"${listFile.absolutePath}\" $trimArg-c copy \"${tempOutput.absolutePath}\" -y"
            if (!runFFmpeg(
                    fallbackConcatCmd,
                    progressStart = 0.45f,
                    progressEnd = 0.95f,
                    totalDurationMs = expectedTotalMs,
                    onProgress = onProgress
                )
            ) return null
        }

        onStatus("Menyimpan audio ke Musik...")
        saveAudioToMediaStore(context, tempOutput, "$outputName.mp3")
            ?: throw java.io.IOException("Gagal menyimpan audio ke folder Musik (Music/CombinerIntro)")
        onProgress(1f)
        return "Music/CombinerIntro/$outputName.mp3"
    }
}

private fun saveAudioToMediaStore(context: Context, sourceFile: File, displayName: String): Uri? {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/CombinerIntro")
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
    }
    val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val uri = resolver.insert(collection, values) ?: return null
    resolver.openOutputStream(uri)?.use { out ->
        sourceFile.inputStream().use { input -> input.copyTo(out) }
    } ?: return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        values.clear()
        values.put(MediaStore.Audio.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }
    return uri
}


private fun getVideoResolution(file: File): Pair<Int, Int> {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
        val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
        val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rot == 90 || rot == 270) Pair(h, w) else Pair(w, h)
    } catch (_: Exception) {
        Pair(1280, 720)
    } finally {
        retriever.release()
    }
}

@Composable
private fun SpectrumPreviewCard(
    context: Context,
    videoUri: Uri?,
    enableSpectrum: Boolean,
    style: SpectrumStyle,
    color: SpectrumColor,
    posX: Float,
    posY: Float,
    onPositionChange: (Float, Float) -> Unit,
    widthRatio: Float,
    heightRatio: Float,
    bassBoostDb: Float,
    enableWatermark: Boolean,
    watermarkUri: Uri?,
    overlayText: String,
    watermarkScale: Float,
    watermarkOpacity: Float,
    watermarkPosX: Float,
    watermarkPosY: Float,
    onWatermarkPositionChange: (Float, Float) -> Unit,
    dragTarget: PreviewDragTarget,
    onDragTargetChange: (PreviewDragTarget) -> Unit
) {
    var thumbnail by remember { mutableStateOf<ImageBitmap?>(null) }
    var wmBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var aspectRatio by remember { mutableStateOf(16f / 9f) }
    var ratioLabel by remember { mutableStateOf("16:9") }
    var isDragging by remember { mutableStateOf(false) }

    val latestPosX by rememberUpdatedState(posX)
    val latestPosY by rememberUpdatedState(posY)
    val latestWidthRatio by rememberUpdatedState(widthRatio)
    val latestHeightRatio by rememberUpdatedState(heightRatio)
    val latestOnPositionChange by rememberUpdatedState(onPositionChange)
    val latestWmPosX by rememberUpdatedState(watermarkPosX)
    val latestWmPosY by rememberUpdatedState(watermarkPosY)
    val latestWmScale by rememberUpdatedState(watermarkScale)
    val latestOnWmPosChange by rememberUpdatedState(onWatermarkPositionChange)
    val latestDragTarget by rememberUpdatedState(dragTarget)

    LaunchedEffect(videoUri) {
        if (videoUri == null) {
            thumbnail = null
            aspectRatio = 16f / 9f
            ratioLabel = "16:9"
        } else {
            val result = withContext(Dispatchers.IO) {
                loadVideoPreviewFrame(context, videoUri)
            }
            thumbnail = result.first
            aspectRatio = result.second.coerceIn(0.45f, 2.4f)
            ratioLabel = result.third
        }
    }

    LaunchedEffect(watermarkUri) {
        wmBitmap = if (watermarkUri == null) null else withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(watermarkUri)?.use { inp ->
                    BitmapFactory.decodeStream(inp)?.asImageBitmap()
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "spectrum_preview")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val kickPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kick"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0B0E)),
        border = BorderStroke(1.dp, AppBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 165.dp, max = 250.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .aspectRatio(aspectRatio)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF14161B))
                        .border(1.dp, Color(0xFF2D2F36), RoundedCornerShape(12.dp))
                ) {
                    val bmp = thumbnail
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Preview video",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.14f))
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Preview Monitor\n(Pilih video untuk latar asli)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B6E77),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Dual-layer interactive Canvas (Spectrum + Watermark)
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(enableSpectrum, enableWatermark) {
                                detectDragGestures(
                                    onDragStart = { isDragging = true },
                                    onDragEnd = { isDragging = false },
                                    onDragCancel = { isDragging = false },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val moveWatermark = enableWatermark && (latestDragTarget == PreviewDragTarget.WATERMARK || !enableSpectrum)
                                        if (moveWatermark) {
                                            val halfWm = (latestWmScale / 2f).coerceIn(0.04f, 0.45f)
                                            var nextX = (latestWmPosX + dragAmount.x / w).coerceIn(halfWm, 1f - halfWm)
                                            var nextY = (latestWmPosY + dragAmount.y / h).coerceIn(0.06f, 0.94f)
                                            if (abs(nextX - 0.5f) < 0.025f) nextX = 0.5f
                                            if (abs(nextY - 0.5f) < 0.025f) nextY = 0.5f
                                            latestOnWmPosChange(nextX, nextY)
                                        } else if (enableSpectrum) {
                                            val halfW = (latestWidthRatio / 2f).coerceIn(0.05f, 0.5f)
                                            val halfH = (latestHeightRatio / 2f).coerceIn(0.03f, 0.5f)
                                            var nextX = (latestPosX + dragAmount.x / w).coerceIn(halfW, 1f - halfW)
                                            var nextY = (latestPosY + dragAmount.y / h).coerceIn(halfH, 1f - halfH)
                                            if (abs(nextX - 0.5f) < 0.025f) nextX = 0.5f
                                            if (abs(nextY - 0.5f) < 0.025f) nextY = 0.5f
                                            latestOnPositionChange(nextX, nextY)
                                        }
                                    }
                                )
                            }
                    ) {
                        val vidW = size.width
                        val vidH = size.height

                        // Center snap guide lines
                        if (isDragging) {
                            val activeX = if (dragTarget == PreviewDragTarget.WATERMARK && enableWatermark) watermarkPosX else posX
                            val activeY = if (dragTarget == PreviewDragTarget.WATERMARK && enableWatermark) watermarkPosY else posY
                            if (abs(activeX - 0.5f) < 0.01f) {
                                drawLine(
                                    color = AppYellow.copy(alpha = 0.7f),
                                    start = Offset(vidW / 2f, 0f),
                                    end = Offset(vidW / 2f, vidH),
                                    strokeWidth = 1.5f
                                )
                            }
                            if (abs(activeY - 0.5f) < 0.01f) {
                                drawLine(
                                    color = AppYellow.copy(alpha = 0.7f),
                                    start = Offset(0f, vidH / 2f),
                                    end = Offset(vidW, vidH / 2f),
                                    strokeWidth = 1.5f
                                )
                            }
                        }

                        if (enableSpectrum) {
                            val specW = vidW * widthRatio
                            val specH = (vidH * heightRatio).coerceAtLeast(18f)
                            val startX = ((vidW * posX) - (specW / 2f)).coerceIn(0f, (vidW - specW).coerceAtLeast(0f))
                            val topY = ((vidH * posY) - (specH / 2f)).coerceIn(0f, (vidH - specH).coerceAtLeast(0f))
                            val activeSpec = isDragging && dragTarget == PreviewDragTarget.SPECTRUM

                            drawRoundRect(
                                color = if (activeSpec) AppYellow.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.22f),
                                topLeft = Offset(startX - 2f, topY - 2f),
                                size = Size(specW + 4f, specH + 4f),
                                cornerRadius = CornerRadius(4f, 4f),
                                style = Stroke(width = if (activeSpec) 2f else 1f)
                            )

                            val sensitivity = 0.45f + (bassBoostDb / 18f) * 0.55f
                            val specColor = color.composeColor

                            when (style) {
                                SpectrumStyle.BAR_BASS -> {
                                    val barCount = 28
                                    val step = specW / barCount
                                    val barW = (step * 0.62f).coerceAtLeast(2f)
                                    for (i in 0 until barCount) {
                                        val freqWeight = 1f - (i.toFloat() / barCount) * 0.35f
                                        val wave = abs(sin(phase + i * 0.55f)).toFloat()
                                        val beat = (0.35f + 0.65f * kickPulse) * (0.35f + 0.65f * wave)
                                        val barH = (specH * beat * sensitivity * freqWeight).coerceIn(specH * 0.08f, specH)
                                        val x = startX + i * step + (step - barW) / 2f
                                        val y = topY + (specH - barH)
                                        drawRoundRect(
                                            color = specColor.copy(alpha = 0.92f),
                                            topLeft = Offset(x, y),
                                            size = Size(barW, barH),
                                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                        )
                                    }
                                }
                                SpectrumStyle.BAR_MIRROR -> {
                                    val barCount = 28
                                    val step = specW / barCount
                                    val barW = (step * 0.62f).coerceAtLeast(2f)
                                    val centerY = topY + specH / 2f
                                    val halfMax = specH / 2f
                                    for (i in 0 until barCount) {
                                        val freqWeight = 1f - (i.toFloat() / barCount) * 0.35f
                                        val wave = abs(sin(phase + i * 0.6f)).toFloat()
                                        val beat = (0.3f + 0.7f * kickPulse) * (0.3f + 0.7f * wave)
                                        val halfBarH = (halfMax * beat * sensitivity * freqWeight).coerceIn(halfMax * 0.08f, halfMax)
                                        val x = startX + i * step + (step - barW) / 2f
                                        drawRoundRect(
                                            color = specColor.copy(alpha = 0.92f),
                                            topLeft = Offset(x, centerY - halfBarH),
                                            size = Size(barW, halfBarH * 2f),
                                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                        )
                                    }
                                }
                                SpectrumStyle.WAVE_BASS -> {
                                    val centerY = topY + specH / 2f
                                    val samples = 64
                                    val stepX = specW / (samples - 1)
                                    val upperPath = Path()
                                    val lowerPath = Path()
                                    for (i in 0 until samples) {
                                        val t = i.toFloat() / (samples - 1)
                                        val env = sin(t * PI).toFloat()
                                        val osc = sin(phase * 2f + t * 14f).toFloat()
                                        val amp = (specH * 0.46f) * env * (0.35f + 0.65f * kickPulse) * sensitivity * (0.4f + 0.6f * abs(osc))
                                        val x = startX + i * stepX
                                        if (i == 0) {
                                            upperPath.moveTo(x, centerY - amp)
                                            lowerPath.moveTo(x, centerY + amp)
                                        } else {
                                            upperPath.lineTo(x, centerY - amp)
                                            lowerPath.lineTo(x, centerY + amp)
                                        }
                                    }
                                    drawPath(path = upperPath, color = specColor.copy(alpha = 0.95f), style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                    drawPath(path = lowerPath, color = specColor.copy(alpha = 0.72f), style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                    drawLine(color = specColor.copy(alpha = 0.35f), start = Offset(startX, centerY), end = Offset(startX + specW, centerY), strokeWidth = 1.5f)
                                }
                            }
                        }

                        // Watermark preview outline / placeholder inside Canvas
                        if (enableWatermark) {
                            val wmW = vidW * watermarkScale
                            val wmH = (wmBitmap?.let { wmW * (it.height.toFloat() / it.width.toFloat().coerceAtLeast(1f)) } ?: (wmW * 0.30f)).coerceAtLeast(16f)
                            val wmLeft = ((vidW * watermarkPosX) - wmW / 2f).coerceIn(0f, (vidW - wmW).coerceAtLeast(0f))
                            val wmTop = ((vidH * watermarkPosY) - wmH / 2f).coerceIn(0f, (vidH - wmH).coerceAtLeast(0f))
                            val activeWm = isDragging && dragTarget == PreviewDragTarget.WATERMARK
                            drawRoundRect(
                                color = if (activeWm) AppYellow else AppYellow.copy(alpha = 0.45f),
                                topLeft = Offset(wmLeft - 2f, wmTop - 2f),
                                size = Size(wmW + 4f, wmH + 4f),
                                cornerRadius = CornerRadius(4f, 4f),
                                style = Stroke(width = if (activeWm) 2f else 1f)
                            )
                        }
                    }

                    // Render actual Watermark Logo Bitmap or Text chip on top of Canvas
                    if (enableWatermark && (wmBitmap != null || overlayText.isNotBlank())) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val cw = maxWidth
                            val ch = maxHeight
                            val wmWidthDp = cw * watermarkScale
                            val offX = (cw * watermarkPosX - wmWidthDp / 2f).coerceIn(0.dp, (cw - wmWidthDp).coerceAtLeast(0.dp))
                            val offY = (ch * watermarkPosY - 14.dp).coerceIn(0.dp, (ch - 28.dp).coerceAtLeast(0.dp))
                            Box(
                                modifier = Modifier
                                    .offset(x = offX, y = offY)
                                    .width(wmWidthDp)
                                    .graphicsLayer { alpha = watermarkOpacity },
                                contentAlignment = Alignment.Center
                            ) {
                                val logo = wmBitmap
                                if (logo != null) {
                                    Image(
                                        bitmap = logo,
                                        contentDescription = "Watermark",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(
                                        text = overlayText.trim(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFF3D57).copy(alpha = 0.55f + 0.45f * kickPulse))
                        )
                        Text(
                            text = "LIVE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = ratioLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = AppYellow,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Switch which layer gets dragged when both Spectrum & Watermark are enabled
            if (enableSpectrum && enableWatermark) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Geser:",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppTextMuted
                    )
                    PreviewDragTarget.entries.forEach { target ->
                        val active = dragTarget == target
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) AppYellow else AppSurfaceElevated)
                                .border(1.dp, if (active) AppYellow else AppBorder, RoundedCornerShape(50))
                                .clickable { onDragTargetChange(target) }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = target.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) AppBackground else AppTextPrimary
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (enableSpectrum)
                            "${style.label} · ${color.label} · X ${(posX * 100).toInt()}% Y ${(posY * 100).toInt()}%"
                        else
                            "Watermark · X ${(watermarkPosX * 100).toInt()}% Y ${(watermarkPosY * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB5B7BF),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (enableSpectrum)
                            "Ukuran ${(widthRatio * 100).toInt()}% × ${(heightRatio * 100).toInt()}%"
                        else
                            "Logo ${(watermarkScale * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppYellow,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun loadVideoPreviewFrame(context: Context, uri: Uri): Triple<ImageBitmap?, Float, String> {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
        val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
        val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val w = if (rot == 90 || rot == 270) rawH else rawW
        val h = if (rot == 90 || rot == 270) rawW else rawH
        val ratio = if (h > 0) w.toFloat() / h.toFloat() else 16f / 9f
        val label = when {
            ratio >= 1.55f -> "16:9"
            ratio <= 0.72f -> "9:16"
            ratio in 0.90f..1.12f -> "1:1"
            else -> String.format(Locale.US, "%.2f:1", ratio)
        }
        val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(0L)
        Triple(frame?.asImageBitmap(), ratio, label)
    } catch (_: Exception) {
        Triple(null, 16f / 9f, "16:9")
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {}
    }
}


private fun renderTextToPng(context: Context, text: String, filename: String): File {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 72f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(8f, 0f, 3f, AndroidColor.argb(180, 0, 0, 0))
    }
    val textW = paint.measureText(text).toInt().coerceAtLeast(100)
    val fm = paint.fontMetrics
    val textH = (fm.descent - fm.ascent).toInt().coerceAtLeast(60)
    val padX = 28
    val padY = 18
    val bmp = Bitmap.createBitmap(textW + padX * 2, textH + padY * 2, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawText(text, padX.toFloat(), padY - fm.ascent, paint)
    val outFile = File(context.cacheDir, filename)
    FileOutputStream(outFile).use { fos ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
    }
    bmp.recycle()
    return outFile
}

private const val PRESET_PREFS = "nasi_rames_presets"
private const val PRESET_KEY = "presets_json"

private fun saveStudioPresets(context: Context, presets: List<StudioPreset>) {
    val arr = JSONArray()
    presets.forEach { p ->
        arr.put(JSONObject().apply {
            put("name", p.name)
            put("songCount", p.songCount)
            put("qualityName", p.qualityName)
            put("crossfadeSec", p.crossfadeSec)
            put("normalizeAudio", p.normalizeAudio)
            put("fadeInOutSec", p.fadeInOutSec)
            put("enableSpectrum", p.enableSpectrum)
            put("spectrumStyleName", p.spectrumStyleName)
            put("spectrumColorName", p.spectrumColorName)
            put("spectrumPosX", p.spectrumPosX.toDouble())
            put("spectrumPosY", p.spectrumPosY.toDouble())
            put("spectrumWidthRatio", p.spectrumWidthRatio.toDouble())
            put("spectrumHeightRatio", p.spectrumHeightRatio.toDouble())
            put("spectrumBassBoostDb", p.spectrumBassBoostDb.toDouble())
            put("enableWatermark", p.enableWatermark)
            put("overlayText", p.overlayText)
            put("watermarkScale", p.watermarkScale.toDouble())
            put("watermarkOpacity", p.watermarkOpacity.toDouble())
            put("watermarkPosX", p.watermarkPosX.toDouble())
            put("watermarkPosY", p.watermarkPosY.toDouble())
        })
    }
    context.getSharedPreferences(PRESET_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(PRESET_KEY, arr.toString())
        .apply()
}

private fun loadStudioPresets(context: Context): List<StudioPreset> {
    val raw = context.getSharedPreferences(PRESET_PREFS, Context.MODE_PRIVATE)
        .getString(PRESET_KEY, null) ?: return emptyList()
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            StudioPreset(
                name = o.optString("name", "Preset ${i + 1}"),
                songCount = o.optString("songCount", "5"),
                qualityName = o.optString("qualityName", Quality.SMALL.name),
                crossfadeSec = o.optInt("crossfadeSec", 0),
                normalizeAudio = o.optBoolean("normalizeAudio", false),
                fadeInOutSec = o.optInt("fadeInOutSec", 0),
                enableSpectrum = o.optBoolean("enableSpectrum", false),
                spectrumStyleName = o.optString("spectrumStyleName", SpectrumStyle.BAR_BASS.name),
                spectrumColorName = o.optString("spectrumColorName", SpectrumColor.YELLOW.name),
                spectrumPosX = o.optDouble("spectrumPosX", 0.5).toFloat(),
                spectrumPosY = o.optDouble("spectrumPosY", 0.84).toFloat(),
                spectrumWidthRatio = o.optDouble("spectrumWidthRatio", 0.86).toFloat(),
                spectrumHeightRatio = o.optDouble("spectrumHeightRatio", 0.22).toFloat(),
                spectrumBassBoostDb = o.optDouble("spectrumBassBoostDb", 10.0).toFloat(),
                enableWatermark = o.optBoolean("enableWatermark", false),
                overlayText = o.optString("overlayText", ""),
                watermarkScale = o.optDouble("watermarkScale", 0.20).toFloat(),
                watermarkOpacity = o.optDouble("watermarkOpacity", 0.85).toFloat(),
                watermarkPosX = o.optDouble("watermarkPosX", 0.82).toFloat(),
                watermarkPosY = o.optDouble("watermarkPosY", 0.14).toFloat()
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}