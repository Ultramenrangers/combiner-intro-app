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
                    MainTabsScreen()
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

private fun getUriDurationSeconds(context: Context, uri: Uri): Double {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull() ?: 0L
        durationMs / 1000.0
    } catch (_: Exception) {
        0.0
    } finally {
        try { retriever.release() } catch (_: Exception) {}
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


@Composable
private fun MainTabsScreen() {
    var selectedTab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(AppBackground)) {
        TabRow(selectedTabIndex = selectedTab, containerColor = AppSurface) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Combiner") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Loop") })
        }
        if (selectedTab == 0) CombinerScreen() else LoopScreen()
    }
}

@Composable
private fun LoopScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var mode by remember { mutableIntStateOf(0) }
    var durationHours by remember { mutableStateOf("1") }
    var durationMinutes by remember { mutableStateOf("0") }
    var repeatCount by remember { mutableStateOf("10") }
    var outputName by remember { mutableStateOf("NasiRames_Loop") }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("Pilih file video atau audio") }
    var result by remember { mutableStateOf<String?>(null) }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked ->
        if (picked.isNotEmpty()) {
            picked.forEach { uri -> try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {} }
            files = (files + picked).distinct()
            status = "${files.size} file dipilih"
        }
    }
    val names = files.map { getFileDisplayName(context, it) }
    val isVideo = files.firstOrNull()?.let { uri ->
        context.contentResolver.getType(uri)?.startsWith("video/") == true ||
            getFileDisplayName(context, uri).substringAfterLast('.', "").lowercase() in setOf("mp4", "mkv", "mov", "webm", "avi", "3gp")
    } ?: false
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Nasi Rames – Loop", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AppYellow)
        Text("Ulangi kumpulan video atau audio hingga durasi atau jumlah yang ditentukan.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionCard("Pilih Media") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { picker.launch(arrayOf("video/*", "audio/*")) }, enabled = !busy) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("Tambah File") }
                OutlinedButton(onClick = { files = emptyList(); status = "Daftar dikosongkan" }, enabled = files.isNotEmpty() && !busy) { Text("Kosongkan") }
            }
            Text("${files.size} file dipilih", fontWeight = FontWeight.SemiBold)
            files.forEachIndexed { index, uri ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}. ${names[index]}", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { files = files.filterIndexed { i, _ -> i != index } }, enabled = !busy) { Icon(Icons.Default.Delete, "Hapus") }
                }
            }
            if (files.isNotEmpty()) Text(if (isVideo) "Jenis output: Video MP4" else "Jenis output: Audio", color = AppYellow)
        }
        SectionCard("Pengaturan Loop") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("Durasi") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Jumlah Kali") })
            }
            if (mode == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(durationHours, { durationHours = it.filter(Char::isDigit) }, label = { Text("Jam") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(durationMinutes, { durationMinutes = it.filter(Char::isDigit) }, label = { Text("Menit") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Text("Media diulang sampai durasi target tercapai.", style = MaterialTheme.typography.bodySmall)
            } else {
                OutlinedTextField(repeatCount, { repeatCount = it.filter(Char::isDigit).take(4) }, label = { Text("Jumlah pengulangan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                val selectedCount = repeatCount.toIntOrNull() ?: 0
                val oneCycleSeconds = remember(files) {
                    files.sumOf { uri -> getUriDurationSeconds(context, uri) }
                }
                val estimatedSeconds = oneCycleSeconds * selectedCount.coerceAtLeast(0)
                if (files.isNotEmpty() && oneCycleSeconds > 0.0 && selectedCount > 0) {
                    Text(
                        "Perkiraan durasi hasil: ${formatDuration(estimatedSeconds)}",
                        color = AppYellow,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Durasi satu putaran: ${formatDuration(oneCycleSeconds)} × $selectedCount kali",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (files.isNotEmpty()) {
                    Text(
                        "Perkiraan durasi belum tersedia untuk file yang dipilih.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedTextField(outputName, { outputName = it }, label = { Text("Nama output") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        SectionCard("Export") {
            if (busy) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(status, style = MaterialTheme.typography.bodySmall)
                    Text("${(progress * 100).toInt()}%", fontWeight = FontWeight.Bold, color = AppYellow)
                }
                LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            } else {
                Text(status)
            }
            Button(onClick = {
                if (files.isEmpty()) { status = "Pilih minimal satu file"; return@Button }
                val targetSeconds = (durationHours.toLongOrNull() ?: 0L) * 3600 + (durationMinutes.toLongOrNull() ?: 0L) * 60
                val count = repeatCount.toIntOrNull() ?: 0
                if (mode == 0 && targetSeconds <= 0) { status = "Durasi harus lebih dari 0"; return@Button }
                if (mode == 1 && count !in 1..9999) { status = "Jumlah kali harus antara 1–9999"; return@Button }
                val types = files.map { context.contentResolver.getType(it)?.substringBefore('/') ?: "" }.filter { it == "audio" || it == "video" }.distinct()
                if (types.size > 1) { status = "Pisahkan video dan audio. Satu export hanya boleh satu jenis media."; return@Button }
                busy = true; progress = 0f; status = "Menyiapkan media..."
                exportJob = scope.launch {
                    try {
                        val output = withContext(Dispatchers.IO) {
                            val cache = context.cacheDir
                            status = "Menyalin media..."
                            val copied = files.mapIndexed { i, uri -> copyUriToFile(context, uri, "loop_input_$i") }
                            val sourceDurationMs = copied.sumOf { (getDurationSeconds(it) * 1000.0).toLong() }.coerceAtLeast(1L)
                            val expectedDurationMs = if (mode == 0) targetSeconds * 1000L else sourceDurationMs * count
                            val listFile = File(cache, "loop_concat_list.txt")
                            listFile.writeText(copied.joinToString("\n") { "file '${it.absolutePath.replace("'", "'\\''")}'" })
                            val sourceExt = copied.first().extension.lowercase().ifBlank { if (isVideo) "mp4" else "m4a" }
                            val outputExt = if (isVideo) "mp4" else sourceExt
                            val outputFile = File(cache, "loop_output.$outputExt")
                            val repeatedList = File(cache, "loop_repeated_list.txt")
                            if (mode == 1) {
                                repeatedList.writeText(buildString { repeat(count) { append(listFile.readText()).append("\n") } })
                                val cmd = if (isVideo) "-f concat -safe 0 -i \"${repeatedList.absolutePath}\" -map 0 -c copy -movflags +faststart \"${outputFile.absolutePath}\" -y" else "-f concat -safe 0 -i \"${repeatedList.absolutePath}\" -map 0:a:0 -c copy \"${outputFile.absolutePath}\" -y"
                                status = "Mengulang media..."
                                if (!runFFmpeg(cmd, totalDurationMs = expectedDurationMs, onProgress = { progress = it })) throw CancellationException("Export dibatalkan")
                            } else {
                                val seconds = targetSeconds
                                val cmd = if (isVideo) "-stream_loop -1 -f concat -safe 0 -i \"${listFile.absolutePath}\" -t $seconds -map 0 -c copy -movflags +faststart \"${outputFile.absolutePath}\" -y" else "-stream_loop -1 -f concat -safe 0 -i \"${listFile.absolutePath}\" -t $seconds -map 0:a:0 -c copy \"${outputFile.absolutePath}\" -y"
                                status = "Memproses hingga ${targetSeconds / 3600} jam ${(targetSeconds % 3600) / 60} menit..."
                                if (!runFFmpeg(cmd, totalDurationMs = expectedDurationMs, onProgress = { progress = it })) throw CancellationException("Export dibatalkan")
                            }
                            outputFile
                        }
                        status = "Menyimpan hasil..."
                        withContext(Dispatchers.IO) { saveLoopMedia(context, output, outputName.ifBlank { "NasiRames_Loop" }, isVideo) }
                        progress = 1f
                        status = "Export selesai. File tersimpan di Galeri."; result = status
                    } catch (e: CancellationException) {
                        status = "Export dibatalkan oleh pengguna"
                        result = status
                        throw e
                    } catch (e: Exception) { status = "Gagal: ${e.message}"; result = status }
                    finally { busy = false; exportJob = null }
                }
            }, enabled = !busy && files.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Memproses..." else "Export Loop") }
            if (busy) OutlinedButton(onClick = { status = "Membatalkan export..."; exportJob?.cancel() }, modifier = Modifier.fillMaxWidth()) { Text("Batalkan Export") }
        }
    }
    result?.let { message -> AlertDialog(onDismissRequest = { result = null }, title = { Text("Hasil Export") }, text = { Text(message) }, confirmButton = { TextButton(onClick = { result = null }) { Text("OK") } }) }
}

private fun saveLoopMedia(context: Context, source: File, name: String, video: Boolean) {
    val resolver = context.contentResolver
    val safeName = name.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "NasiRames_Loop" }
    val ext = source.extension.lowercase().ifBlank { if (video) "mp4" else "m4a" }
    val mime = when (ext) { "mp3" -> "audio/mpeg"; "aac" -> "audio/aac"; "wav" -> "audio/wav"; "ogg" -> "audio/ogg"; "flac" -> "audio/flac"; else -> if (video) "video/mp4" else "audio/mp4" }
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "$safeName.$ext")
        put(MediaStore.MediaColumns.MIME_TYPE, mime)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, if (video) "Movies/NasiRames" else "Music/NasiRames")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }
    val collection = if (video) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) else MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val uri = resolver.insert(collection, values) ?: throw java.io.IOException("Tidak bisa membuat file output")
    resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } } ?: throw java.io.IOException("Tidak bisa menulis file output")
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { values.clear(); values.put(MediaStore.MediaColumns.IS_PENDING, 0); resolver.update(uri, values, null, null) }
}

@Composable
fun CombinerScreen() {
    val context = LocalContext.current
    var cacheSizeText by remember {
        mutableStateOf(
            formatCacheSize(context.cacheDir)
        )
    }

    var introUri by remember { mutableStateOf<Uri?>(null) }
    var mainUri by remember { mutableStateOf<Uri?>(null) }
    var songUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var allSongUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var songFolderName by remember { mutableStateOf("") }
    var priorityAudioUri by remember { mutableStateOf<Uri?>(null) }
    var backsoundUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var songCountText by remember { mutableStateOf("5") }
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

    var muteMainAudio by remember { mutableStateOf(true) }
    var keepIntroAudio by remember { mutableStateOf(false) }
    var introVolume by remember { mutableStateOf(1f) }
    var replacementVolume by remember { mutableStateOf(1f) }
    var backsoundVolume by remember { mutableStateOf(0.30f) }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    var showConfirmExport by remember { mutableStateOf(false) }
    var dialogTitle by remember { mutableStateOf("") }
    var dialogMessage by remember { mutableStateOf("") }
    var quality by remember { mutableStateOf(Quality.SMALL) }
    var outputName by remember { mutableStateOf("") }

    var status by remember { mutableStateOf("Isi semua bagian di atas lalu tekan Export") }
    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val scope = rememberCoroutineScope()

    val pickIntro = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { introUri = it } }
    val pickMain = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { mainUri = it } }
    val pickBacksound = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            }
            backsoundUris = (backsoundUris + uris).distinct()
        }
    }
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
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    "BUILD 022",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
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
            text = "Video Intro opsional. Jika dikosongkan, Video Utama langsung digunakan.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // VIDEO INTRO
        Text(
            text = "Video Intro (Opsional)",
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

    SectionCard("Backsound") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Pilih satu atau beberapa MP3. Backsound akan di-loop otomatis mengikuti durasi audio hasil.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { pickBacksound.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f),
                    enabled = !isProcessing
                ) { Text("Tambah Backsound") }
                OutlinedButton(
                    onClick = { backsoundUris = emptyList() },
                    enabled = backsoundUris.isNotEmpty() && !isProcessing
                ) { Text("Kosongkan") }
            }
            if (backsoundUris.isEmpty()) {
                Text("Belum ada backsound", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                backsoundUris.forEachIndexed { index, uri ->
                    Text(
                        "${index + 1}. ${getFileDisplayName(context, uri)}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text("Volume Backsound: ${(backsoundVolume * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Slider(value = backsoundVolume, onValueChange = { backsoundVolume = it },
                valueRange = 0f..1f, enabled = backsoundUris.isNotEmpty() && !isProcessing)
        }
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

                Text(
                    "Volume Audio Pengganti: ${(replacementVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = replacementVolume,
                    onValueChange = { replacementVolume = it },
                    valueRange = 0f..1f,
                    enabled = !isProcessing
                )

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
                        main == null ||
                        allSongUris.isEmpty() ||
                        (songCountText.toIntOrNull() ?: 0) <= 0
                    ) {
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
                                introUri = intro,
                                mainUri = main,
                                songUriList = selectedSongUris,
                                muteMainAudio = muteMainAudio,
                                keepIntroAudio = keepIntroAudio,
                                introVolume = introVolume,
                                replacementVolume = replacementVolume,
                                backsoundUris = backsoundUris,
                                backsoundVolume = backsoundVolume,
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
    introUri: Uri?,
    mainUri: Uri,
    songUriList: List<Uri>,
    muteMainAudio: Boolean,
    keepIntroAudio: Boolean,
    introVolume: Float,
    replacementVolume: Float,
    backsoundUris: List<Uri>,
    backsoundVolume: Float,
    quality: Quality,
    outputName: String,
    onStatus: (String) -> Unit,
    onProgress: (Float) -> Unit = {}
): String? {
    val cacheDir = context.cacheDir
    val introFile = introUri?.let { copyUriToFile(context, it, "intro_src.mp4") }
    val mainFile = copyUriToFile(context, mainUri, "main_src.mp4")
    val songFiles = songUriList.mapIndexed { i, uri -> copyUriToFile(context, uri, "song_src_$i.mp3") }
    require(songFiles.isNotEmpty()) { "Minimal satu audio pengganti harus dipilih." }

    onStatus("Menggabungkan ${songFiles.size} lagu...")
    val songGabungan = File(cacheDir, "lagu_gabungan.m4a")
    val songInputsArgs = songFiles.mapIndexed { i, file -> "-i \"${file.absolutePath}\"" }.joinToString(" ")
    val songFilter = songFiles.indices.joinToString("") { "[$it:a]" } +
        "concat=n=${songFiles.size}:v=0:a=1,volume=${replacementVolume}[out]"
    if (!runFFmpeg(
        "$songInputsArgs -filter_complex \"$songFilter\" -map \"[out]\" -c:a aac \"${songGabungan.absolutePath}\" -y",
        progressStart = 0f, progressEnd = 0.10f, totalDurationMs = 0L, onProgress = onProgress
    )) return null

    val durLagu = getDurationSeconds(songGabungan).coerceAtLeast(0.1)
    val introDuration = introFile?.let { getDurationSeconds(it) } ?: 0.0
    val totalDuration = durLagu + if (introFile != null) introDuration else 0.0

    // Siapkan timeline audio: audio intro (jika dipertahankan) atau silence sepanjang intro,
    // lalu audio pengganti. Jika Intro kosong, audio pengganti dimulai dari detik 0.
    val audioFinal = File(cacheDir, "audio_final.m4a")
    if (introFile != null) {
        val introSegment = File(cacheDir, "intro_segment.m4a")
        if (keepIntroAudio && hasAudioTrack(context, introFile)) {
            onStatus("Menyiapkan audio asli Intro...")
            if (!runFFmpeg(
                "-i \"${introFile.absolutePath}\" -vn -af \"volume=${introVolume}\" -t ${introDuration} -c:a aac \"${introSegment.absolutePath}\" -y",
                progressStart = 0.10f, progressEnd = 0.18f, totalDurationMs = 0L, onProgress = onProgress
            )) return null
        } else {
            onStatus("Menyiapkan jeda audio untuk Intro...")
            if (!runFFmpeg(
                "-f lavfi -i anullsrc=r=48000:cl=stereo -t ${introDuration} -c:a aac \"${introSegment.absolutePath}\" -y",
                progressStart = 0.10f, progressEnd = 0.18f, totalDurationMs = 0L, onProgress = onProgress
            )) return null
        }
        onStatus("Menggabungkan audio Intro dan audio pengganti...")
        val concatAudioList = File(cacheDir, "audio_concat_list.txt")
        concatAudioList.writeText(
            "file '${introSegment.absolutePath}'\nfile '${songGabungan.absolutePath}'\n"
        )
        if (!runFFmpeg(
            "-f concat -safe 0 -i \"${concatAudioList.absolutePath}\" -c:a aac \"${audioFinal.absolutePath}\" -y",
            progressStart = 0.18f, progressEnd = 0.30f,
            totalDurationMs = (totalDuration * 1000).toLong(), onProgress = onProgress
        )) return null
    } else {
        songGabungan.copyTo(audioFinal, overwrite = true)
    }

    // Audio asli Video Utama hanya dipertahankan jika opsi mute dimatikan.
    // Audio mulai tepat setelah Intro (jika ada), mengikuti loop video utama.
    var audioWithMainOriginal = audioFinal
    if (!muteMainAudio && hasAudioTrack(context, mainFile)) {
        onStatus("Menyiapkan audio asli Video Utama...")
        val mainOriginalAudio = File(cacheDir, "main_original_audio.m4a")
        val mainAudioDelayMs = (introDuration * 1000.0).toLong()
        if (!runFFmpeg(
            "-stream_loop -1 -i \"${mainFile.absolutePath}\" -map 0:a:0 -vn -t ${durLagu} " +
                "-af \"aresample=48000,adelay=${mainAudioDelayMs}|${mainAudioDelayMs}\" " +
                "-c:a aac \"${mainOriginalAudio.absolutePath}\" -y",
            progressStart = 0.30f, progressEnd = 0.34f,
            totalDurationMs = (durLagu * 1000).toLong(), onProgress = onProgress
        )) return null

        val audioWithOriginal = File(cacheDir, "audio_with_main_original.m4a")
        val mixOriginalCmd = "-i \"${mainOriginalAudio.absolutePath}\" -i \"${audioFinal.absolutePath}\" " +
            "-filter_complex \"[0:a]volume=1[original];[1:a]volume=1[replacement];" +
            "[original][replacement]amix=inputs=2:duration=longest:normalize=0,alimiter=limit=0.95[aout]\" " +
            "-map \"[aout]\" -t ${totalDuration} -c:a aac \"${audioWithOriginal.absolutePath}\" -y"
        if (!runFFmpeg(
            mixOriginalCmd, progressStart = 0.34f, progressEnd = 0.38f,
            totalDurationMs = (totalDuration * 1000).toLong(), onProgress = onProgress
        )) return null
        audioWithMainOriginal = audioWithOriginal
    }

    // Backsound: gabungkan pilihan (jika lebih dari satu), lalu loop sampai seluruh timeline audio selesai.
    var finalAudioForMux = audioWithMainOriginal
    if (backsoundUris.isNotEmpty()) {
        onStatus("Menyiapkan backsound...")
        val bgFiles = backsoundUris.mapIndexed { i, uri ->
            copyUriToFile(context, uri, "backsound_src_$i.mp3")
        }
        val bgCombined = File(cacheDir, "backsound_combined.m4a")
        if (bgFiles.size == 1) {
            bgFiles.first().copyTo(bgCombined, overwrite = true)
        } else {
            val bgArgs = bgFiles.joinToString(" ") { "-i \"${it.absolutePath}\"" }
            val bgFilter = bgFiles.indices.joinToString("") { "[$it:a]" } +
                "concat=n=${bgFiles.size}:v=0:a=1[out]"
            if (!runFFmpeg(
                "$bgArgs -filter_complex \"$bgFilter\" -map \"[out]\" -c:a aac \"${bgCombined.absolutePath}\" -y",
                progressStart = 0.30f, progressEnd = 0.34f, totalDurationMs = 0L, onProgress = onProgress
            )) return null
        }
        val mixedAudio = File(cacheDir, "audio_mixed.m4a")
        val mixCmd = "-stream_loop -1 -i \"${bgCombined.absolutePath}\" -i \"${audioWithMainOriginal.absolutePath}\" " +
            "-filter_complex \"[0:a]volume=${backsoundVolume}[bg];[1:a]volume=1[main];" +
            "[main][bg]amix=inputs=2:duration=first:normalize=0,alimiter=limit=0.95[aout]\" " +
            "-map \"[aout]\" -t ${totalDuration} -c:a aac \"${mixedAudio.absolutePath}\" -y"
        if (!runFFmpeg(
            mixCmd, progressStart = 0.34f, progressEnd = 0.42f,
            totalDurationMs = (totalDuration * 1000).toLong(), onProgress = onProgress
        )) return null
        finalAudioForMux = mixedAudio
    }

    onStatus("Menyiapkan Video Utama...")
    val mainNormalized = File(cacheDir, "main_normalized.mp4")
    if (!runFFmpeg(
        "-i \"${mainFile.absolutePath}\" -an -c:v libx264 -crf ${quality.crf} -preset veryfast -pix_fmt yuv420p -movflags +faststart \"${mainNormalized.absolutePath}\" -y",
        progressStart = 0.42f, progressEnd = 0.55f,
        totalDurationMs = (durLagu * 1000).toLong(), onProgress = onProgress
    )) return null

    onStatus("Meloop Video Utama (${ "%.1f".format(durLagu) } detik)...")
    val mainLooped = File(cacheDir, "utama_looped.mp4")
    val mainSourceDuration = getDurationSeconds(mainFile).coerceAtLeast(0.1)
    val repeatCount = kotlin.math.ceil(durLagu / mainSourceDuration).toInt().coerceAtLeast(1)
    val mainLoopList = File(cacheDir, "main_loop_list.txt")
    mainLoopList.writeText((0 until repeatCount).joinToString("\n") {
        "file '${mainNormalized.absolutePath}'"
    })
    if (!runFFmpeg(
        "-f concat -safe 0 -i \"${mainLoopList.absolutePath}\" -c copy -fflags +genpts -avoid_negative_ts make_zero \"${mainLooped.absolutePath}\" -y",
        progressStart = 0.55f, progressEnd = 0.70f,
        totalDurationMs = (durLagu * 1000).toLong(), onProgress = onProgress
    )) return null

    val videoGabungan = if (introFile != null) {
        onStatus("Menyambung Intro dan Video Utama...")
        val introVideo = File(cacheDir, "intro_video.mp4")
        if (!runFFmpeg(
            "-i \"${introFile.absolutePath}\" -an -c:v libx264 -crf ${quality.crf} -preset veryfast -pix_fmt yuv420p \"${introVideo.absolutePath}\" -y",
            progressStart = 0.70f, progressEnd = 0.78f,
            totalDurationMs = (introDuration * 1000).toLong(), onProgress = onProgress
        )) return null
        val concatList = File(cacheDir, "concat_list.txt")
        concatList.writeText("file '${introVideo.absolutePath}'\nfile '${mainLooped.absolutePath}'\n")
        val joined = File(cacheDir, "video_gabungan.mp4")
        if (!runFFmpeg(
            "-f concat -safe 0 -i \"${concatList.absolutePath}\" -c copy \"${joined.absolutePath}\" -y",
            progressStart = 0.78f, progressEnd = 0.86f,
            totalDurationMs = (totalDuration * 1000).toLong(), onProgress = onProgress
        )) return null
        joined
    } else {
        mainLooped
    }

    onStatus("Menempel audio final ke video...")
    val tempOutput = File(cacheDir, "$outputName.mp4")
    val cmd = "-i \"${videoGabungan.absolutePath}\" -i \"${finalAudioForMux.absolutePath}\" " +
        "-map 0:v:0 -map 1:a:0 -c:v copy -c:a aac -shortest \"${tempOutput.absolutePath}\" -y"
    if (!runFFmpeg(
        cmd, progressStart = 0.86f, progressEnd = 1f,
        totalDurationMs = (totalDuration * 1000).toLong(), onProgress = onProgress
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
