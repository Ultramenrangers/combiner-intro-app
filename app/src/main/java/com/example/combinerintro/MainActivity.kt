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
import androidx.compose.foundation.shape.RoundedCornerShape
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
    SMALL("Small Size", 30)
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    color = AppTextPrimary
                )
            }

            content()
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
    LOOP("Loop"),
    SPECTRUM("Spectrum")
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

enum class SpectrumColor(val label: String, val ffmpegHex: String, val composeColor: Color) {
    YELLOW("Kuning", "0xFFFFC107", Color(0xFFFFC107)),
    WHITE("Putih", "0xFFFFFFFF", Color(0xFFFFFFFF)),
    CYAN("Cyan", "0xFF00E5FF", Color(0xFF00E5FF)),
    RED("Merah", "0xFFFF3D57", Color(0xFFFF3D57)),
    GREEN("Hijau", "0xFF00E676", Color(0xFF00E676))
}

class SpectrumUiState {
    var videoUri by mutableStateOf<Uri?>(null)
    var audioUri by mutableStateOf<Uri?>(null)
    var videoDurationSec by mutableStateOf(0.0)
    var audioDurationSec by mutableStateOf(0.0)
    var style by mutableStateOf(SpectrumStyle.BAR_BASS)
    var color by mutableStateOf(SpectrumColor.YELLOW)
    var position by mutableStateOf(SpectrumPosition.BOTTOM)
    var heightRatio by mutableStateOf(0.22f)
    var bassBoostDb by mutableStateOf(10f)
    var loopVideoToAudio by mutableStateOf(true)
    var outputName by mutableStateOf("")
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
    val outputNameState = mutableStateOf("")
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
    val spectrumState = remember { SpectrumUiState() }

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

                    NavigationBarItem(
                        selected = selectedTab == MainTab.SPECTRUM,
                        onClick = { selectedTab = MainTab.SPECTRUM },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Spectrum"
                            )
                        },
                        label = {
                            Text(
                                text = "Spectrum",
                                fontWeight = if (selectedTab == MainTab.SPECTRUM) FontWeight.Bold else FontWeight.Normal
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
                                    text = "BUILD 027",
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
                    MainTab.SPECTRUM -> SpectrumScreen(state = spectrumState)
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
    var outputName by state.outputNameState

    var status by remember { mutableStateOf("Isi semua bagian di atas lalu tekan Export") }
    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val scope = rememberCoroutineScope()

    val pickMain = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { mainUri = it } }
    val pickPriorityAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
                onClick = { pickMain.launch(arrayOf("video/*")) },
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
                onClick = { pickPriorityAudio.launch(arrayOf("audio/*")) },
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
            onClick = { pickSongFolder.launch(null) },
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

    SectionCard("Pengaturan Export") {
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
                    "Kualitas Export",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Quality.entries.forEach { q ->
                        FilterChip(
                            selected = quality == q,
                            onClick = { quality = q },
                            label = { Text(q.label) },
                            modifier = Modifier.weight(1f)
                        )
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
    onStatus: (String) -> Unit,
    onProgress: (Float) -> Unit = {}
): String? {
    val cacheDir = context.cacheDir
    val mainFile = copyUriToFile(context, mainUri, "main_src.mp4")
    val songFiles = songUriList.mapIndexed { i, uri -> copyUriToFile(context, uri, "song_src_$i.mp3") }

    onStatus("Menggabungkan ${songFiles.size} lagu...")
    val songGabungan = File(cacheDir, "lagu_gabungan.m4a")
    val songInputsArgs = songFiles.joinToString(" ") { "-i \"${it.absolutePath}\"" }
    val songFilter = songFiles.indices.joinToString("") { "[$it:a]" } + "concat=n=${songFiles.size}:v=0:a=1[out]"
    if (!runFFmpeg(
              "$songInputsArgs -filter_complex \"$songFilter\" -map \"[out]\" -c:a aac \"${songGabungan.absolutePath}\" -y",
              progressStart = 0f,
              progressEnd = 0.20f,
              totalDurationMs = 0L,
              onProgress = onProgress
          )) return null

    val durLagu = getDurationSeconds(songGabungan)

    onStatus("Meloop Video Utama (${"%.1f".format(durLagu)} detik)...")
    val mainNormalized = File(cacheDir, "main_normalized.mp4")
    if (!runFFmpeg(
            "-i \"${mainFile.absolutePath}\" -an -c:v libx264 -crf ${quality.crf} -preset veryfast -pix_fmt yuv420p -movflags +faststart \"${mainNormalized.absolutePath}\" -y",
            progressStart = 0.20f,
            progressEnd = 0.45f,
            totalDurationMs = (durLagu * 1000).toLong(),
            onProgress = onProgress
        )
    ) return null

    val mainLooped = File(cacheDir, "utama_looped.mp4")
    val mainSourceDuration = getDurationSeconds(mainFile).coerceAtLeast(0.1)
    val repeatCount = kotlin.math.ceil(durLagu / mainSourceDuration).toInt().coerceAtLeast(1)
    val mainLoopList = File(cacheDir, "main_loop_list.txt")

    mainLoopList.writeText(
        (0 until repeatCount).joinToString("\n") {
            "file '${mainNormalized.absolutePath}'"
        }
    )

    if (!runFFmpeg(
            "-f concat -safe 0 -i \"${mainLoopList.absolutePath}\" -c copy -fflags +genpts -avoid_negative_ts make_zero \"${mainLooped.absolutePath}\" -y",
            progressStart = 0.45f,
            progressEnd = 0.75f,
            totalDurationMs = (durLagu * 1000).toLong(),
            onProgress = onProgress
        )
    ) return null

    onStatus("Menempel audio final ke video...")
    val tempOutput = File(cacheDir, "$outputName.mp4")
    val cmd = "-i \"${mainLooped.absolutePath}\" -i \"${songGabungan.absolutePath}\" " +
        "-map 0:v:0 -map 1:a:0 -c:v copy -c:a aac -shortest \"${tempOutput.absolutePath}\" -y"
    if (!runFFmpeg(
              cmd,
              progressStart = 0.75f,
              progressEnd = 1f,
              totalDurationMs = (durLagu * 1000).toLong(),
              onProgress = onProgress
          )) return null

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
        ActivityResultContracts.OpenDocument()
    ) { uri ->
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
                                pickLoopMedia.launch(arrayOf("video/*", "audio/*"))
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
            Text(
                text = "Nama file output",
                style = MaterialTheme.typography.bodySmall,
                color = AppTextMuted
            )
            OutlinedTextField(
                value = state.outputName,
                onValueChange = { state.outputName = it },
                enabled = !isProcessing,
                placeholder = { Text("otomatis jika kosong") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Kosong = otomatis · .mp4 / .mp3",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF8A8A8E)
            )
            Spacer(modifier = Modifier.height(2.dp))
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


@Composable
fun SpectrumScreen(state: SpectrumUiState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("") }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    var dialogTitle by remember { mutableStateOf("") }
    var dialogMessage by remember { mutableStateOf("") }

    val pickVideo = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            state.videoUri = uri
        }
    }

    val pickAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            state.audioUri = uri
        }
    }

    LaunchedEffect(state.videoUri) {
        val uri = state.videoUri
        state.videoDurationSec = if (uri == null) 0.0 else withContext(Dispatchers.IO) {
            getUriDurationSeconds(context, uri)
        }
    }

    LaunchedEffect(state.audioUri) {
        val uri = state.audioUri
        state.audioDurationSec = if (uri == null) 0.0 else withContext(Dispatchers.IO) {
            getUriDurationSeconds(context, uri)
        }
    }

    val canExport = state.videoUri != null && state.audioUri != null && !isProcessing

    val startSpectrumExport = export@{
        val video = state.videoUri ?: return@export
        val audio = state.audioUri ?: return@export

        isProcessing = true
        progress = 0f
        status = "Menyiapkan video & audio..."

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
                    .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                    .trim()

                val finalOutputName = if (cleanedInput.isBlank()) {
                    "Spectrum_$timestamp"
                } else {
                    cleanedInput
                }

                val result = withContext(Dispatchers.IO) {
                    processSpectrumVideo(
                        context = context,
                        videoUri = video,
                        audioUri = audio,
                        style = state.style,
                        color = state.color,
                        position = state.position,
                        heightRatio = state.heightRatio,
                        bassBoostDb = state.bassBoostDb,
                        loopVideoToAudio = state.loopVideoToAudio,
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
                    dialogMessage = "Video spectrum sudah tersimpan di Galeri (Movies/CombinerIntro)."
                } else {
                    status = "Export dibatalkan"
                    dialogTitle = "Dibatalkan"
                    dialogMessage = "Proses export spectrum dibatalkan."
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
            // Live Preview Canvas (gaya monitor CapCut)
            SpectrumPreviewCard(
                context = context,
                videoUri = state.videoUri,
                style = state.style,
                color = state.color,
                position = state.position,
                heightRatio = state.heightRatio,
                bassBoostDb = state.bassBoostDb
            )

            // Card 1: Media Spectrum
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            text = "Simple Spectrum (Bass)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppYellow
                        )
                    }

                    Text(
                        text = "Video Latar",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { pickVideo.launch(arrayOf("video/*")) },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppYellow,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoCameraBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pilih Video", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { state.videoUri = null },
                            enabled = state.videoUri != null && !isProcessing,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Kosongkan")
                        }
                    }
                    Text(
                        text = state.videoUri?.let {
                            "${getFileDisplayName(context, it)} · ${
                                if (state.videoDurationSec > 0.0) formatDuration(state.videoDurationSec) else "--:--"
                            }"
                        } ?: "Belum ada video latar",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "Audio Musik",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { pickAudio.launch(arrayOf("audio/*")) },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppYellow,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pilih Audio", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { state.audioUri = null },
                            enabled = state.audioUri != null && !isProcessing,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Kosongkan")
                        }
                    }
                    Text(
                        text = state.audioUri?.let {
                            "${getFileDisplayName(context, it)} · ${
                                if (state.audioDurationSec > 0.0) formatDuration(state.audioDurationSec) else "--:--"
                            }"
                        } ?: "Belum ada audio musik",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Loop video mengikuti durasi musik",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Audio asli video latar otomatis di-mute",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppTextMuted
                            )
                        }
                        Checkbox(
                            checked = state.loopVideoToAudio,
                            onCheckedChange = { state.loopVideoToAudio = it },
                            enabled = !isProcessing
                        )
                    }
                }
            }

            // Card 2: Pengaturan Spectrum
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
                            text = "Pengaturan Spectrum",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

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
                            val isSelected = state.style == s
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) AppYellow else AppSurfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isSelected) AppYellow else Color(0xFF323338),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(enabled = !isProcessing) { state.style = s }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.Black else Color(0xFFD0D0D5),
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
                            val isSelected = state.color == c
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Color(0xFF2B2C32) else Color(0xFF16171A))
                                    .border(
                                        if (isSelected) 1.5.dp else 1.dp,
                                        if (isSelected) c.composeColor else Color(0xFF2E2F34),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(enabled = !isProcessing) { state.color = c }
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
                                    color = if (isSelected) Color.White else AppTextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Text(
                        text = "Posisi di Layar",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpectrumPosition.entries.forEach { pos ->
                            val isSelected = state.position == pos
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) AppYellow else AppSurfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isSelected) AppYellow else Color(0xFF323338),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(enabled = !isProcessing) { state.position = pos }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pos.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.Black else Color(0xFFD0D0D5)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Tinggi Spectrum: ${(state.heightRatio * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = state.heightRatio,
                        onValueChange = { state.heightRatio = it },
                        valueRange = 0.12f..0.40f,
                        enabled = !isProcessing
                    )

                    Text(
                        text = "Sensitivitas Ketukan Bass: +${state.bassBoostDb.toInt()} dB (khusus visual, suara asli tetap bersih)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = state.bassBoostDb,
                        onValueChange = { state.bassBoostDb = it },
                        valueRange = 0f..18f,
                        enabled = !isProcessing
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
                                    text = "Export Spectrum",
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
                                text = "Merender spectrum bass...",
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

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Nama file output",
                style = MaterialTheme.typography.bodySmall,
                color = AppTextMuted
            )
            OutlinedTextField(
                value = state.outputName,
                onValueChange = { state.outputName = it },
                enabled = !isProcessing,
                placeholder = { Text("otomatis jika kosong") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = { startSpectrumExport() },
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
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isProcessing) "Memproses..." else "Export Spectrum",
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

private suspend fun processSpectrumVideo(
    context: Context,
    videoUri: Uri,
    audioUri: Uri,
    style: SpectrumStyle,
    color: SpectrumColor,
    position: SpectrumPosition,
    heightRatio: Float,
    bassBoostDb: Float,
    loopVideoToAudio: Boolean,
    outputName: String,
    onStatus: (String) -> Unit,
    onProgress: (Float) -> Unit = {}
): String? {
    val cacheDir = context.cacheDir
    val vExt = getFileDisplayName(context, videoUri)
        .substringAfterLast('.', "mp4")
        .lowercase(Locale.US)
        .ifBlank { "mp4" }
    val aExt = getFileDisplayName(context, audioUri)
        .substringAfterLast('.', "mp3")
        .lowercase(Locale.US)
        .ifBlank { "mp3" }

    onStatus("Menyalin file video & audio...")
    val videoFile = copyUriToFile(context, videoUri, "spectrum_src.$vExt")
    val audioFile = copyUriToFile(context, audioUri, "spectrum_audio.$aExt")

    val (vidW, vidH) = getVideoResolution(videoFile)
    val specW = (((vidW * 0.86f).toInt().coerceAtLeast(160)) / 2) * 2
    val specH = (((vidH * heightRatio).toInt().coerceAtLeast(64)) / 2) * 2
    val halfH = ((specH / 2).coerceAtLeast(32) / 2) * 2
    val marginY = (vidH * 0.08f).toInt()
    val overlayY = when (position) {
        SpectrumPosition.BOTTOM -> "(H-h-$marginY)"
        SpectrumPosition.CENTER -> "(H-h)/2"
        SpectrumPosition.TOP -> "$marginY"
    }

    val audioDurSec = getDurationSeconds(audioFile).coerceAtLeast(0.1)
    val totalMs = (audioDurSec * 1000.0).toLong()
    val bassDb = bassBoostDb.toInt().coerceIn(0, 18)
    val colorHex = color.ffmpegHex

    // Audio asli (1:a:0) tetap bersih tanpa distorsi; bass boost hanya dipakai memicu visual spectrum
    val filterComplex = when (style) {
        SpectrumStyle.BAR_BASS ->
            "[1:a]bass=g=${bassDb}:f=100:w=0.6,lowpass=f=450,showfreqs=s=${specW}x${specH}:mode=bar:fscale=log:ascale=cbrt:win_size=2048:colors=${colorHex}:cmode=combined,format=rgba,colorkey=0x000000:0.12:0.10[sp];[0:v][sp]overlay=x=(W-w)/2:y=${overlayY}:shortest=1[vout]"
        SpectrumStyle.BAR_MIRROR ->
            "[1:a]bass=g=${bassDb}:f=100:w=0.6,lowpass=f=450,showfreqs=s=${specW}x${halfH}:mode=bar:fscale=log:ascale=cbrt:win_size=2048:colors=${colorHex}:cmode=combined,split[s1][s2];[s2]vflip[s2f];[s1][s2f]vstack,format=rgba,colorkey=0x000000:0.12:0.10[sp];[0:v][sp]overlay=x=(W-w)/2:y=${overlayY}:shortest=1[vout]"
        SpectrumStyle.WAVE_BASS ->
            "[1:a]bass=g=${bassDb}:f=100:w=0.6,lowpass=f=280,showwaves=s=${specW}x${specH}:mode=cline:colors=${colorHex}:scale=cbrt:draw=full,format=rgba,colorkey=0x000000:0.12:0.10[sp];[0:v][sp]overlay=x=(W-w)/2:y=${overlayY}:shortest=1[vout]"
    }

    onStatus("Merender spectrum bass (${style.label})...")
    val tempOutput = File(cacheDir, "$outputName.mp4")
    val loopArg = if (loopVideoToAudio) "-stream_loop -1 " else ""
    val durArg = String.format(Locale.US, "%.3f", audioDurSec)
    val cmd = "$loopArg-i \"${videoFile.absolutePath}\" -i \"${audioFile.absolutePath}\" " +
        "-filter_complex \"$filterComplex\" -map \"[vout]\" -map 1:a:0 -t $durArg " +
        "-c:v libx264 -crf 23 -preset veryfast -pix_fmt yuv420p -c:a aac -b:a 192k -movflags +faststart \"${tempOutput.absolutePath}\" -y"

    if (!runFFmpeg(
            cmd,
            progressStart = 0.05f,
            progressEnd = 0.95f,
            totalDurationMs = totalMs,
            onProgress = onProgress
        )
    ) return null

    onStatus("Menyimpan video ke Galeri...")
    saveVideoToGallery(context, tempOutput, "$outputName.mp4")
        ?: throw java.io.IOException("Gagal menyimpan video ke galeri (Movies/CombinerIntro)")
    onProgress(1f)
    return "Movies/CombinerIntro/$outputName.mp4"
}


@Composable
private fun SpectrumPreviewCard(
    context: Context,
    videoUri: Uri?,
    style: SpectrumStyle,
    color: SpectrumColor,
    position: SpectrumPosition,
    heightRatio: Float,
    bassBoostDb: Float
) {
    var thumbnail by remember { mutableStateOf<ImageBitmap?>(null) }
    var aspectRatio by remember { mutableStateOf(16f / 9f) }
    var ratioLabel by remember { mutableStateOf("16:9") }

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
        border = BorderStroke(1.dp, Color(0xFF2B2C32))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Preview viewport box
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
                        // Subtle dim so spectrum stays crisp in preview
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.14f))
                        )
                    } else {
                        // Subtle placeholder grid / message when no video picked yet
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

                    // Live animated spectrum overlay matching exact FFmpeg geometry
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val vidW = size.width
                        val vidH = size.height
                        val specW = vidW * 0.86f
                        val specH = (vidH * heightRatio).coerceAtLeast(18f)
                        val startX = (vidW - specW) / 2f
                        val marginY = vidH * 0.08f
                        val topY = when (position) {
                            SpectrumPosition.BOTTOM -> vidH - specH - marginY
                            SpectrumPosition.CENTER -> (vidH - specH) / 2f
                            SpectrumPosition.TOP -> marginY
                        }

                        // Dashed/subtle safe-frame box around spectrum area like editor viewport
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.18f),
                            topLeft = Offset(startX - 2f, topY - 2f),
                            size = Size(specW + 4f, specH + 4f),
                            cornerRadius = CornerRadius(4f, 4f),
                            style = Stroke(width = 1f)
                        )

                        val sensitivity = 0.45f + (bassBoostDb / 18f) * 0.55f
                        val specColor = color.composeColor

                        when (style) {
                            SpectrumStyle.BAR_BASS -> {
                                val barCount = 28
                                val step = specW / barCount
                                val barW = (step * 0.62f).coerceAtLeast(2f)
                                for (i in 0 until barCount) {
                                    // Emphasize left/center-left bass bars just like fscale=log + lowpass
                                    val freqWeight = 1f - (i.toFloat() / barCount) * 0.35f
                                    val wave = abs(sin(phase + i * 0.55f)).toFloat()
                                    val beat = (0.35f + 0.65f * kickPulse) * (0.35f + 0.65f * wave)
                                    val barH = (specH * beat * sensitivity * freqWeight)
                                        .coerceIn(specH * 0.08f, specH)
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
                                    val halfBarH = (halfMax * beat * sensitivity * freqWeight)
                                        .coerceIn(halfMax * 0.08f, halfMax)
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
                                drawPath(
                                    path = upperPath,
                                    color = specColor.copy(alpha = 0.95f),
                                    style = Stroke(
                                        width = 3f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                                drawPath(
                                    path = lowerPath,
                                    color = specColor.copy(alpha = 0.72f),
                                    style = Stroke(
                                        width = 2.5f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                                drawLine(
                                    color = specColor.copy(alpha = 0.35f),
                                    start = Offset(startX, centerY),
                                    end = Offset(startX + specW, centerY),
                                    strokeWidth = 1.5f
                                )
                            }
                        }
                    }

                    // Top-left LIVE PREVIEW pill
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

                    // Top-right aspect ratio badge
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

            // Compact editor status strip below preview monitor
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${style.label} · ${color.label} · ${position.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB5B7BF),
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Tinggi ${(heightRatio * 100).toInt()}% · Bass +${bassBoostDb.toInt()}dB",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppYellow,
                    fontWeight = FontWeight.SemiBold
                )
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
