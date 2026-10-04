package com.example.combinerintro
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import android.content.pm.PackageManager
import android.Manifest
import android.content.Intent
import android.app.Activity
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideoCameraBack

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sectionIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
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
    val pickSongs = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { if (it.isNotEmpty()) songUris = (songUris + it).distinct() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Pilih video intro dan video utama",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Video Intro",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                introUri?.let { getFileDisplayName(context, it) }
                                    ?: "Belum ada video",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Button(
                                onClick = { pickIntro.launch(arrayOf("video/*")) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Text("Tambah")
                            }

                            OutlinedButton(
                                onClick = { introUri = null },
                                enabled = introUri != null,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null)
                                Text("Kosongkan")
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Video Utama",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                mainUri?.let { getFileDisplayName(context, it) }
                                    ?: "Belum ada video",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Button(
                                onClick = { pickMain.launch(arrayOf("video/*")) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Text("Tambah")
                            }

                            OutlinedButton(
                                onClick = { mainUri = null },
                                enabled = mainUri != null,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null)
                                Text("Kosongkan")
                            }
                        }
                    }
                
            }
            }
        }

        SectionCard("Audio pengganti") {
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
                            "Playlist Lagu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Lagu akan disambung sesuai urutan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (songUris.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { songUris = songUris.shuffled() },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null)
                            Text("Acak")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { pickSongs.launch(arrayOf("audio/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text("Tambah Lagu")
                    }

                    OutlinedButton(
                        onClick = { songUris = emptyList() },
                        enabled = songUris.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Text("Kosongkan")
                    }
                }

                if (songUris.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            "○  Belum ada file lagu",
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Perkiraan durasi output",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Total video + seluruh lagu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    formatDuration(estimatedDuration),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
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

        Button(
            onClick = onClick@{
                val intro = introUri
                val main = mainUri

                if (intro == null || main == null || songUris.isEmpty()) {
                    status = "Video Intro, Video Utama, dan minimal 1 Lagu wajib diisi"
                    return@onClick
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

        Text(
              status,
              style = MaterialTheme.typography.bodySmall
          )

          if (isProcessing) {
              Spacer(modifier = Modifier.height(10.dp))

              Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
              ) {
                  Text(
                      "Progress Export",
                      style = MaterialTheme.typography.labelMedium
                  )

                  Text(
                      "${(progress * 100).toInt()}%",
                      style = MaterialTheme.typography.labelMedium
                  )
              }

              Spacer(modifier = Modifier.height(6.dp))

              LinearProgressIndicator(
                  progress = { progress.coerceIn(0f, 1f) },
                  modifier = Modifier
                      .fillMaxWidth()
                      .height(8.dp)
                      .clip(RoundedCornerShape(50))
              )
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
