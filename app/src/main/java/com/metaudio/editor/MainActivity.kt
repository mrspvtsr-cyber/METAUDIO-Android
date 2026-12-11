
package com.metaudio.editor

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.metaudio.editor.ui.theme.*
import kotlinx.coroutines.delay

data class AudioItem(
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MetaudioTheme {
                MetaudioApp()
            }
        }
    }
}

@Composable
fun MetaudioApp() {

    val context = androidx.compose.ui.platform.LocalContext.current

    val audioList = remember {
        mutableStateListOf<AudioItem>()
    }

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var currentAudio by remember {
        mutableStateOf<AudioItem?>(null)
    }

    var isPlaying by remember {
        mutableStateOf(false)
    }

    var currentPosition by remember {
        mutableLongStateOf(0L)
    }

    var totalDuration by remember {
        mutableLongStateOf(0L)
    }

    val player = remember {
        ExoPlayer.Builder(context).build()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {

            override fun onIsPlayingChanged(
                playing: Boolean
            ) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(
                state: Int
            ) {
                totalDuration = player.duration
                    .takeIf { it > 0 } ?: 0L
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player) {
        while (true) {
            currentPosition = player.currentPosition
                .coerceAtLeast(0L)

            delay(500)
        }
    }

    fun playAudio(audio: AudioItem) {
        currentAudio = audio

        player.setMediaItem(
            MediaItem.fromUri(audio.uri)
        )

        player.prepare()
        player.play()
    }

    val musicPicker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->

            uris.forEach { uri ->

                try {
                    context.contentResolver
                        .takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                } catch (_: Exception) {
                    // Some providers may not support persistence.
                }

                val retriever =
                    MediaMetadataRetriever()

                try {
                    retriever.setDataSource(context, uri)

                    val title =
                        retriever.extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_TITLE
                        ) ?: getFileName(context, uri)

                    val artist =
                        retriever.extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_ARTIST
                        ) ?: "Unknown Artist"

                    val album =
                        retriever.extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_ALBUM
                        ) ?: "Unknown Album"

                    val duration =
                        retriever.extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_DURATION
                        )?.toLongOrNull() ?: 0L

                    if (audioList.none { it.uri == uri }) {
                        audioList.add(
                            AudioItem(
                                uri = uri,
                                title = title,
                                artist = artist,
                                album = album,
                                duration = duration
                            )
                        )
                    }

                } catch (_: Exception) {
                    // Skip unreadable audio files.
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Exception) {
                    }
                }
            }
        }

    Scaffold(
        containerColor = DarkBackground,

        bottomBar = {

            NavigationBar(
                containerColor = DarkSurface
            ) {

                val labels = listOf(
                    "Home",
                    "Library",
                    "Editor",
                    "Settings"
                )

                val icons = listOf(
                    Icons.Default.Home,
                    Icons.Default.LibraryMusic,
                    Icons.Default.Edit,
                    Icons.Default.Settings
                )

                labels.forEachIndexed { index, label ->

                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                        },
                        icon = {
                            Icon(
                                icons[index],
                                contentDescription = label
                            )
                        },
                        label = {
                            Text(label)
                        },
                        colors =
                            NavigationBarItemDefaults.colors(
                                selectedIconColor = Orange,
                                selectedTextColor = Orange,
                                indicatorColor = Color(0xFF393027),
                                unselectedIconColor = TextGray,
                                unselectedTextColor = TextGray
                            )
                    )
                }
            }
        }

    ) { padding ->

        when (selectedTab) {

            0 -> HomeLibraryScreen(
                count = audioList.size,
                onOpen = {
                    musicPicker.launch(
                        arrayOf("audio/*")
                    )
                },
                modifier = Modifier.padding(padding)
            )

            1 -> LibraryScreen(
                audioList = audioList,
                currentAudio = currentAudio,
                onSelect = { audio ->
                    playAudio(audio)
                },
                modifier = Modifier.padding(padding)
            )

            2 -> EditorScreen(
                currentAudio = currentAudio,
                modifier = Modifier.padding(padding)
            )

            3 -> PlaceholderScreen(
                "Settings",
                "METAUDIO application settings.",
                Modifier.padding(padding)
            )
        }
    }
}

fun getFileName(
    context: android.content.Context,
    uri: Uri
): String {

    var name = "Unknown Audio"

    context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )?.use { cursor ->

        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(
                OpenableColumns.DISPLAY_NAME
            )

            if (index >= 0) {
                name = cursor.getString(index)
                    ?: name
            }
        }
    }

    return name
}

@Composable
fun HomeLibraryScreen(
    count: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Text(
            "METAUDIO",
            color = Orange,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            "Professional Audio Metadata Editor",
            color = TextGray,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(25.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = DarkCard
            ),
            shape = RoundedCornerShape(22.dp)
        ) {

            Column(
                Modifier.padding(22.dp)
            ) {

                Text(
                    "YOUR MUSIC.",
                    color = TextGray
                )

                Text(
                    "YOUR METADATA.",
                    color = Orange,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Manage your music library with precision.",
                    color = TextWhite
                )

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange,
                        contentColor = Color.Black
                    )
                ) {

                    Icon(
                        Icons.Default.FolderOpen,
                        contentDescription = null
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        "OPEN MUSIC LIBRARY",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(25.dp))

        Text(
            "MUSIC LIBRARY",
            color = TextWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = DarkSurface
            )
        ) {

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement =
                    Arrangement.SpaceBetween
            ) {

                Text(
                    "Imported Audio",
                    color = TextWhite
                )

                Text(
                    "$count Songs",
                    color = Orange,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "AUDIO TOOLS",
            color = TextWhite,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        val tools = listOf(
            "Metadata Editor",
            "Cover Art Editor",
            "Batch Editor",
            "Lyrics Editor",
            "Filename Editor",
            "Metadata Cleaner",
            "Backup & Restore"
        )

        tools.forEach {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = DarkSurface
                )
            ) {
                Text(
                    it,
                    color = Orange,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
fun LibraryScreen(
    audioList: List<AudioItem>,
    currentAudio: AudioItem?,
    onSelect: (AudioItem) -> Unit,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            "MUSIC LIBRARY",
            color = Orange,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "${audioList.size} audio files",
            color = TextGray
        )

        Spacer(Modifier.height(15.dp))

        if (audioList.isEmpty()) {

            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    "No music imported yet.\nOpen Music Library from Home.",
                    color = TextGray
                )
            }

        } else {

            LazyColumn(
                verticalArrangement =
                    Arrangement.spacedBy(10.dp)
            ) {

                items(
                    audioList,
                    key = { it.uri.toString() }
                ) { audio ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(audio)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor =
                                if (currentAudio?.uri == audio.uri)
                                    Color(0xFF393027)
                                else
                                    DarkSurface
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {

                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            Icon(
                                Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = Orange,
                                modifier = Modifier.size(35.dp)
                            )

                            Spacer(Modifier.width(12.dp))

                            Column(
                                Modifier.weight(1f)
                            ) {

                                Text(
                                    audio.title,
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    audio.artist,
                                    color = TextGray,
                                    fontSize = 12.sp
                                )

                                Text(
                                    audio.album,
                                    color = TextGray,
                                    fontSize = 10.sp
                                )
                            }

                            Text(
                                formatDuration(audio.duration),
                                color = Orange,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditorScreen(
    currentAudio: AudioItem?,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Icon(
            Icons.Default.Edit,
            contentDescription = null,
            tint = Orange,
            modifier = Modifier.size(50.dp)
        )

        Spacer(Modifier.height(16.dp))

        Text(
            "METADATA EDITOR",
            color = Orange,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            currentAudio?.title
                ?: "Select a song from Library first.",
            color = TextWhite
        )

        Text(
            "Full metadata editing will be implemented in the next stage.",
            color = TextGray,
            fontSize = 12.sp
        )
    }
}

@Composable
fun PlaceholderScreen(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Icon(
            Icons.Default.Settings,
            contentDescription = null,
            tint = Orange,
            modifier = Modifier.size(50.dp)
        )

        Text(
            title,
            color = TextWhite,
            fontSize = 22.sp
        )

        Text(
            description,
            color = TextGray
        )
    }
}

fun formatDuration(
    milliseconds: Long
): String {

    val seconds = milliseconds / 1000
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60

    return "%02d:%02d".format(
        minutes,
        remainingSeconds
    )
}
