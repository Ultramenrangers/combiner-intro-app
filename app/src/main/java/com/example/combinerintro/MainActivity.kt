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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.text.input.KeyboardType
import java.util.Locale
import kotlin.math.ceil

// Warna senada tema kuning-gelap (gaya Combiner Pro), tapi identitas visual sendiri
private val AppYellow = Color(0xFFFFC107)
private val AppBackground = Color(0xFF0F1012)
private val AppSurface = Color(0xFF181818)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AppYellow,
                    onPrimary = Color.Black,
                    background = AppBackground,
                    surface = AppSurface
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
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

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(13.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sectionIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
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
    LOOP("Loop")
}

enum class LoopTargetMode {
    DURATION,
    COUNT
}

class CombinerUiState {
    val introUriState = mutableStateOf<Uri?>(null)
    val mainUriState = mutableStateOf<Uri?>(null)
    val songUrisState = mutableStateOf<List<Uri>>(emptyList())
    val allSongUrisState = mutableStateOf<List<Uri>>(emptyList())
    val songFolderNameState = mutableStateOf("")
    val priorityAudioUriState = mutableStateOf<Uri?>(null)
    val songCountTextState = mutableStateOf("5")
    val muteMainAudioState = mutableStateOf(true)
    val keepIntroAudioState = mutableStateOf(false)
    val introVolumeState = mutableStateOf(1f)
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

    Scaffold(
        containerColor = AppBackground,
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = Color(0xFF242428)
                )
                NavigationBar(
                    containerColor = Color(0xFF121316),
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
                            unselectedIconColor = Color(0xFF9E9E9E),
                            unselectedTextColor = Color(0xFF9E9E9E)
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
                            unselectedIconColor = Color(0xFF9E9E9E),
                            unselectedTextColor = Color(0xFF9E9E9E)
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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.combiner_icon),
                    contentDescription = "Nasi Rames",
                    modifier = Modifier.size(40.dp)
                )
                Column {
                    Text(
                        "Nasi Rames",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "BUILD 023",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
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

    var introUri by state.introUriState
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

    LaunchedEffect(introUri, songUris, priorityAudioUri) {
        estimatedDuration = withContext(Dispatchers.IO) {
            var total = 0.0
            introUri?.let {
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(context, it)
                    total += (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000.0
                } finally { r.release() }
            }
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
    var keepIntroAudio by state.keepIntroAudioState
    var introVolume by state.introVolumeState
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

    val pickIntro = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { introUri = it } }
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
            text = "Pilih video intro dan video utama",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // VIDEO INTRO
        Text(
            text = "Video Intro",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { pickIntro.launch(arrayOf("video/*")) },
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
                onClick = { if (!isProcessing) introUri = null },
                enabled = introUri != null && !isProcessing,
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
            text = introUri?.let { getFileDisplayName(context, it) } ?: "Belum ada video",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Pertahankan audio asli Video Intro",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Gunakan suara asli video intro",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Checkbox(
                        checked = keepIntroAudio,
                        onCheckedChange = { keepIntroAudio = it }
                    )
                }

                if (keepIntroAudio) {
                    Text(
                        "Volume Audio Intro: ${(introVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    Slider(
                        value = introVolume,
                        onValueChange = { introVolume = it },
                        valueRange = 0f..1f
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

                val intro = introUri
                val main = mainUri

                if (
                        intro == null ||
                        main == null ||
                        allSongUris.isEmpty() ||
                        (songCountText.toIntOrNull() ?: 0) <= 0
                    ) {
                    status = "Video Intro, Video Utama, dan minimal 1 Lagu wajib diisi"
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
                                introUri = intro,
                                mainUri = main,
                                songUriList = selectedSongUris,
                                muteMainAudio = muteMainAudio,
                                keepIntroAudio = keepIntroAudio,
                                introVolume = introVolume,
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
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(if (isProcessing) "Memproses..." else "Export", style = MaterialTheme.typography.titleMedium)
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
 * - (opsional) Audio asli Intro dipertahankan lalu disambung di depan track Lagu
 * - Video Utama di-loop sepanjang durasi Lagu, (opsional) di-mute
 * - Video Intro + Video Utama (looped) disambung
 * - Video gabungan ditempel dengan audio final, di-export sesuai kualitas pilihan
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
    introUri: Uri,
    mainUri: Uri,
    songUriList: List<Uri>,
    muteMainAudio: Boolean,
    keepIntroAudio: Boolean,
    introVolume: Float,
    quality: Quality,
    outputName: String,
    onStatus: (String) -> Unit,
    onProgress: (Float) -> Unit = {}
): String? {
    val cacheDir = context.cacheDir
    val introFile = copyUriToFile(context, introUri, "intro_src.mp4")
    val mainFile = copyUriToFile(context, mainUri, "main_src.mp4")
    val songFiles = songUriList.mapIndexed { i, uri -> copyUriToFile(context, uri, "song_src_$i.mp3") }

    onStatus("Menggabungkan ${songFiles.size} lagu...")
    val songGabungan = File(cacheDir, "lagu_gabungan.m4a")
    val songInputsArgs = songFiles.joinToString(" ") { "-i \"${it.absolutePath}\"" }
    val songFilter = songFiles.indices.joinToString("") { "[$it:a]" } + "concat=n=${songFiles.size}:v=0:a=1[out]"
    if (!runFFmpeg(
              "$songInputsArgs -filter_complex \"$songFilter\" -map \"[out]\" -c:a aac \"${songGabungan.absolutePath}\" -y",
              progressStart = 0f,
              progressEnd = 0.10f,
              totalDurationMs = 0L,
              onProgress = onProgress
          )) return null

    val durLagu = getDurationSeconds(songGabungan)

    val audioFinal = File(cacheDir, "audio_final.m4a")
    if (keepIntroAudio && hasAudioTrack(context, introFile)) {
        onStatus("Menyiapkan audio Intro (dipertahankan)...")
        val introAudio = File(cacheDir, "intro_audio.m4a")
        if (!runFFmpeg(
              "-i \"${introFile.absolutePath}\" -vn -filter:a \"volume=${introVolume}\" -c:a aac \"${introAudio.absolutePath}\" -y",
              progressStart = 0.10f,
              progressEnd = 0.20f,
              totalDurationMs = 0L,
              onProgress = onProgress
          )) return null

        onStatus("Menggabungkan audio Intro + semua Lagu...")
        val cmd = "-i \"${introAudio.absolutePath}\" -i \"${songGabungan.absolutePath}\" " +
            "-filter_complex \"[0:a][1:a]concat=n=2:v=0:a=1[out]\" -map \"[out]\" \"${audioFinal.absolutePath}\" -y"
        if (!runFFmpeg(
              cmd,
              progressStart = 0.20f,
              progressEnd = 0.35f,
              totalDurationMs = (durLagu * 1000).toLong(),
              onProgress = onProgress
          )) return null
    } else {
        songGabungan.copyTo(audioFinal, overwrite = true)
    }

    onStatus("Menyiapkan video Intro...")
    val introVideo = File(cacheDir, "intro_video.mp4")
    if (!runFFmpeg(
              "-i \"${introFile.absolutePath}\" -an -c:v libx264 -crf ${quality.crf} -preset veryfast \"${introVideo.absolutePath}\" -y",
              progressStart = 0.35f,
              progressEnd = 0.50f,
              totalDurationMs = (durLagu * 1000).toLong(),
              onProgress = onProgress
          )) return null

    onStatus("Meloop Video Utama (${"%.1f".format(durLagu)} detik)...")
    val mainNormalized = File(cacheDir, "main_normalized.mp4")
        if (!runFFmpeg(
                "-i \"${mainFile.absolutePath}\" -an -c:v libx264 -crf ${quality.crf} -preset veryfast -pix_fmt yuv420p -movflags +faststart \"${mainNormalized.absolutePath}\" -y",
                progressStart = 0.50f,
                progressEnd = 0.57f,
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
                progressStart = 0.57f,
                progressEnd = 0.70f,
                totalDurationMs = (durLagu * 1000).toLong(),
                onProgress = onProgress
            )
        ) return null

        onStatus("Menyambung video Intro + Video Utama...")
    val concatList = File(cacheDir, "concat_list.txt")
    concatList.writeText("file '${introVideo.absolutePath}'\nfile '${mainLooped.absolutePath}'\n")
    val videoGabungan = File(cacheDir, "video_gabungan.mp4")
    if (!runFFmpeg(
              "-f concat -safe 0 -i \"${concatList.absolutePath}\" -c copy \"${videoGabungan.absolutePath}\" -y",
              progressStart = 0.70f,
              progressEnd = 0.85f,
              totalDurationMs = (durLagu * 1000).toLong(),
              onProgress = onProgress
          )) return null

    onStatus("Menempel audio final ke video...")
    val tempOutput = File(cacheDir, "$outputName.mp4")
    val cmd = "-i \"${videoGabungan.absolutePath}\" -i \"${audioFinal.absolutePath}\" " +
        "-map 0:v:0 -map 1:a:0 -c:v copy -c:a aac -shortest \"${tempOutput.absolutePath}\" -y"
    if (!runFFmpeg(
              cmd,
              progressStart = 0.85f,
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
                        color = Color(0xFF9E9E9E)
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
                                    color = Color(0xFF9E9E9E)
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
                border = BorderStroke(1.dp, Color(0xFF2A2A2E))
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
                        color = Color(0xFF9E9E9E)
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
                                color = if (isDurationMode) Color.Black else Color(0xFF9E9E9E)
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
                                color = if (isCountMode) Color.Black else Color(0xFF9E9E9E)
                            )
                        }
                    }

                    if (state.targetMode == LoopTargetMode.COUNT) {
                        Text(
                            text = "Ulangi berapa kali",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9E9E9E)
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
                                        .background(if (isSelected) AppYellow else Color(0xFF1F2024))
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
                            color = Color(0xFF9E9E9E)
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
                                        .background(if (isSelected) AppYellow else Color(0xFF1F2024))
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
                color = Color(0xFF9E9E9E)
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