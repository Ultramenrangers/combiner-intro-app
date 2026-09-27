package com.example.combinerintro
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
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

// Warna senada tema kuning-gelap (gaya Combiner Pro), tapi identitas visual sendiri
private val AppYellow = Color(0xFFFFC107)
private val AppBackground = Color(0xFF121212)
private val AppSurface = Color(0xFF1E1E1E)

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
                    CombinerScreen()
                }
            }
        }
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
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(20.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
fun CombinerScreen() {
    val context = LocalContext.current

    var introUri by remember { mutableStateOf<Uri?>(null) }
    var mainUri by remember { mutableStateOf<Uri?>(null) }
    var songUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var estimatedDuration by remember { mutableStateOf(0.0) }

    LaunchedEffect(introUri, songUris) {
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
            total
        }
    }

    var muteMainAudio by remember { mutableStateOf(true) }
    var keepIntroAudio by remember { mutableStateOf(true) }
    var introVolume by remember { mutableStateOf(1f) }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    var dialogTitle by remember { mutableStateOf("") }
    var dialogMessage by remember { mutableStateOf("") }
    var quality by remember { mutableStateOf(Quality.BALANCED) }
    var outputName by remember { mutableStateOf("") }

    var status by remember { mutableStateOf("Isi semua bagian di atas lalu tekan Export") }
    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val scope = rememberCoroutineScope()

    val pickIntro = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { introUri = it } }
    val pickMain = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { mainUri = it } }
    val pickSongs = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { if (it.isNotEmpty()) songUris = it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
) {
    Image(
        painter = painterResource(id = R.drawable.combiner_icon),
        contentDescription = "Nasi Rames",
        modifier = Modifier.size(58.dp)
    )
    Text(
        "Nasi Rames",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
}

SectionCard("Video") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Video Intro",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = introUri?.let { getFileDisplayName(context, it) }
                        ?: "Belum ada video intro",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { pickIntro.launch(arrayOf("video/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ Tambah")
                    }

                    OutlinedButton(
                        onClick = { introUri = null },
                        enabled = introUri != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Kosongkan")
                    }
                }

                Divider()

                Text(
                    text = "Video Utama",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = mainUri?.let { getFileDisplayName(context, it) }
                        ?: "Belum ada video utama",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { pickMain.launch(arrayOf("video/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ Tambah")
                    }

                    OutlinedButton(
                        onClick = { mainUri = null },
                        enabled = mainUri != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Kosongkan")
                    }
                }
            }
        }

        SectionCard("Audio pengganti") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Lagu",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Bisa pilih beberapa lagu, urutan akan disambung",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { pickSongs.launch(arrayOf("audio/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ Tambah")
                    }

                    OutlinedButton(
                        onClick = { songUris = emptyList() },
                        enabled = songUris.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Kosongkan")
                    }
                }

                if (songUris.isEmpty()) {
                    Text(
                        text = "○  Belum ada file",
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (songUris.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    songUris.forEachIndexed { index, uri ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${index + 1}",
                                modifier = Modifier.width(28.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                getFileDisplayName(context, uri),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val newList = songUris.toMutableList()
                                        val tmp = newList[index]
                                        newList[index] = newList[index - 1]
                                        newList[index - 1] = tmp
                                        songUris = newList
                                    }
                                },
                                enabled = index > 0
                            ) {
                                Text("▲")
                            }

                            IconButton(
                                onClick = {
                                    if (index < songUris.size - 1) {
                                        val newList = songUris.toMutableList()
                                        val tmp = newList[index]
                                        newList[index] = newList[index + 1]
                                        newList[index + 1] = tmp
                                        songUris = newList
                                    }
                                },
                                enabled = index < songUris.size - 1
                            ) {
                                Text("▼")
                            }

                            IconButton(
                                onClick = {
                                    songUris = songUris.toMutableList().also {
                                        it.removeAt(index)
                                    }
                                }
                            ) {
                                Text("×")
                            }
                        }
                    }

                    TextButton(
                        onClick = { songUris = songUris.shuffled() },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("🔀 Acak Urutan")
                    }
                }
            }
        }

        Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Perkiraan durasi output",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        formatDuration(estimatedDuration),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

    SectionCard("Pengaturan Export") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mute audio asli Video Utama")
                Checkbox(checked = muteMainAudio, onCheckedChange = { muteMainAudio = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pertahankan audio asli Video Intro")
                Checkbox(checked = keepIntroAudio, onCheckedChange = { keepIntroAudio = it })
            }
                if (keepIntroAudio) {
                    Text("Volume Audio Intro: ${(introVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(value = introVolume, onValueChange = { introVolume = it }, valueRange = 0f..2f)
                }

            Text("Kualitas Export", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Quality.entries.forEach { q ->
                    FilterChip(selected = quality == q, onClick = { quality = q }, label = { Text(q.label) })
                }
            }

            
        }

        Button(
            onClick = onClick@{
                val intro = introUri
                val main = mainUri

                if (intro == null || main == null || songUris.isEmpty()) {
                    status = "Video Intro, Video Utama, dan minimal 1 Lagu wajib diisi"
                    return@onClick
                }

                isProcessing = true
                status = "Memproses..."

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

                        val result = withContext(Dispatchers.IO) {
                            processVideos(
                                context = context,
                                introUri = intro,
                                mainUri = main,
                                songUriList = songUris,
                                muteMainAudio = muteMainAudio,
                                keepIntroAudio = keepIntroAudio,
                                introVolume = introVolume,
                                quality = quality,
                                outputName = finalOutputName
                            ) { statusUpdate ->
                                status = statusUpdate
                            }
                        }

                        isProcessing = false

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
                        status = "Export dibatalkan"
                        throw e
                    } catch (e: Throwable) {
                        isProcessing = false
                        status = "ERROR: ${e.javaClass.simpleName}: ${e.message}\n\n${e.stackTraceToString().take(1000)}"
                        dialogTitle = "Terjadi Error"
                        dialogMessage = "${e.javaClass.simpleName}: ${e.message}"
                        showResultDialog = true
                    }
                }
            },
        enabled = !isProcessing,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(if (isProcessing) "Memproses..." else "Export", style = MaterialTheme.typography.titleMedium)
        }

        if (isProcessing) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = {
                exportJob?.cancel()
                com.arthenica.ffmpegkit.FFmpegKit.cancel()
            }) { Text("Batalkan Export") }
        }

        Text(status, style = MaterialTheme.typography.bodySmall)

        if (showResultDialog) {
            AlertDialog(
                onDismissRequest = { showResultDialog = false },
                title = { Text(dialogTitle) },
                text = { Text(dialogMessage) },
                confirmButton = {
                    TextButton(onClick = { showResultDialog = false }) {
                        Text("OK")
                    }
                }
            )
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
    onStatus: (String) -> Unit
): String? {
    val cacheDir = context.cacheDir
    val introFile = copyUriToFile(context, introUri, "intro_src.mp4")
    val mainFile = copyUriToFile(context, mainUri, "main_src.mp4")
    val songFiles = songUriList.mapIndexed { i, uri -> copyUriToFile(context, uri, "song_src_$i.mp3") }

    onStatus("Menggabungkan ${songFiles.size} lagu...")
    val songGabungan = File(cacheDir, "lagu_gabungan.m4a")
    val songInputsArgs = songFiles.joinToString(" ") { "-i \"${it.absolutePath}\"" }
    val songFilter = songFiles.indices.joinToString("") { "[$it:a]" } + "concat=n=${songFiles.size}:v=0:a=1[out]"
    if (!runFFmpeg("$songInputsArgs -filter_complex \"$songFilter\" -map \"[out]\" -c:a aac \"${songGabungan.absolutePath}\" -y")) return null

    val durLagu = getDurationSeconds(songGabungan)

    val audioFinal = File(cacheDir, "audio_final.m4a")
    if (keepIntroAudio && hasAudioTrack(context, introFile)) {
        onStatus("Menyiapkan audio Intro (dipertahankan)...")
        val introAudio = File(cacheDir, "intro_audio.m4a")
        if (!runFFmpeg("-i \"${introFile.absolutePath}\" -vn -filter:a \"volume=${introVolume}\" -c:a aac \"${introAudio.absolutePath}\" -y")) return null

        onStatus("Menggabungkan audio Intro + semua Lagu...")
        val cmd = "-i \"${introAudio.absolutePath}\" -i \"${songGabungan.absolutePath}\" " +
            "-filter_complex \"[0:a][1:a]concat=n=2:v=0:a=1[out]\" -map \"[out]\" \"${audioFinal.absolutePath}\" -y"
        if (!runFFmpeg(cmd)) return null
    } else {
        songGabungan.copyTo(audioFinal, overwrite = true)
    }

    onStatus("Menyiapkan video Intro...")
    val introVideo = File(cacheDir, "intro_video.mp4")
    if (!runFFmpeg("-i \"${introFile.absolutePath}\" -an -c:v libx264 -crf ${quality.crf} -preset veryfast \"${introVideo.absolutePath}\" -y")) return null

    onStatus("Meloop Video Utama (${"%.1f".format(durLagu)} detik)...")
    val mainLooped = File(cacheDir, "utama_looped.mp4")
    val audioFlag = if (muteMainAudio) "-an" else "-c:a aac"
    if (!runFFmpeg("-stream_loop -1 -i \"${mainFile.absolutePath}\" -t $durLagu $audioFlag -c:v libx264 -crf ${quality.crf} -preset veryfast \"${mainLooped.absolutePath}\" -y")) return null

    onStatus("Menyambung video Intro + Video Utama...")
    val concatList = File(cacheDir, "concat_list.txt")
    concatList.writeText("file '${introVideo.absolutePath}'\nfile '${mainLooped.absolutePath}'\n")
    val videoGabungan = File(cacheDir, "video_gabungan.mp4")
    if (!runFFmpeg("-f concat -safe 0 -i \"${concatList.absolutePath}\" -c copy \"${videoGabungan.absolutePath}\" -y")) return null

    onStatus("Menempel audio final ke video...")
    val tempOutput = File(cacheDir, "$outputName.mp4")
    val cmd = "-i \"${videoGabungan.absolutePath}\" -i \"${audioFinal.absolutePath}\" " +
        "-map 0:v:0 -map 1:a:0 -c:v copy -c:a aac -shortest \"${tempOutput.absolutePath}\" -y"
    if (!runFFmpeg(cmd)) return null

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

private suspend fun runFFmpeg(command: String): Boolean {
    return suspendCancellableCoroutine { cont ->
        FFmpegKit.executeAsync(command) { session ->
            val success = ReturnCode.isSuccess(session.returnCode)
            if (!success) {
                val logs = session.allLogsAsString.takeLast(1500)
                if (cont.isActive) {
                    cont.resumeWithException(java.io.IOException("FFmpeg gagal (kode ${session.returnCode}).\n\nCommand: $command\n\nLog:\n$logs"))
                }
                return@executeAsync
            }
            if (cont.isActive) cont.resume(success) {}
        }
    }
}
