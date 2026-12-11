
package com.metaudio.editor

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.media.MediaMetadataRetriever

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

import com.metaudio.editor.ui.theme.*

import kotlinx.coroutines.delay

// AUDIO DATA

data class AudioTrack(
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long
)

// MAIN ACTIVITY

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

// FEATURE DATA

data class MetaFeature(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

// METADATA READER

fun readAudioMetadata(
    context: Context,
    uri: Uri
): AudioTrack {

    var title = "Unknown Title"
    var artist = "Unknown Artist"
    var album = "Unknown Album"
    var duration = 0L

    val retriever = MediaMetadataRetriever()

    try {
        retriever.setDataSource(context, uri)

        title = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_TITLE
        ) ?: getFileName(context, uri)

        artist = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_ARTIST
        ) ?: "Unknown Artist"

        album = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_ALBUM
        ) ?: "Unknown Album"

        duration = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_DURATION
        )?.toLongOrNull() ?: 0L

    } catch (e: Exception) {

        title = getFileName(context, uri)

    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }

    return AudioTrack(
        uri = uri,
        title = title,
        artist = artist,
        album = album,
        duration = duration
    )
}

fun getFileName(
    context: Context,
    uri: Uri
): String {

    var name = "Unknown Audio"

    try {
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
    } catch (_: Exception) {
    }

    return name.substringBeforeLast(".")
}

fun formatDuration(duration: Long): String {

    val seconds = duration / 1000
    val minutes = seconds / 60
    val remaining = seconds % 60

    return "%02d:%02d".format(minutes, remaining)
}

// MAIN APP

@Composable
fun MetaudioApp() {

    val context = androidx.compose.ui.platform.LocalContext.current

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    val tracks = remember {
        mutableStateListOf<AudioTrack>()
    }

    var currentIndex by remember {
        mutableIntStateOf(-1)
    }

    var isPlaying by remember {
        mutableStateOf(false)
    }

    var currentPosition by remember {
        mutableFloatStateOf(0f)
    }

    val player = remember {
        ExoPlayer.Builder(context).build()
    }

    // PLAYER LISTENER

    DisposableEffect(player) {

        val listener = object : Player.Listener {

            override fun onIsPlayingChanged(
                playing: Boolean
            ) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int
            ) {
                currentIndex = player.currentMediaItemIndex
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // PROGRESS TRACKER

    LaunchedEffect(player, currentIndex) {

        while (true) {

            currentPosition =
                player.currentPosition.toFloat()

            delay(500)
        }
    }

    // AUDIO FILE PICKER

    val audioPicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->

            uris.forEach { uri ->

                try {
                    context.contentResolver
                        .takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                } catch (_: Exception) {
                }

                if (tracks.none { it.uri == uri }) {

                    tracks.add(
                        readAudioMetadata(context, uri)
                    )
                }
            }
        }

    fun openLibrary() {
        audioPicker.launch(
            arrayOf("audio/*")
        )
    }

    fun playTrack(index: Int) {

        if (index !in tracks.indices) return

        currentIndex = index

        player.setMediaItems(
            tracks.map {
                MediaItem.fromUri(it.uri)
            },
            index,
            0L
        )

        player.prepare()
        player.play()
    }

    fun togglePlayback() {

        if (currentIndex < 0 && tracks.isNotEmpty()) {
            playTrack(0)
        } else if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    val features = listOf(
        MetaFeature(
            "Metadata Editor",
            "Edit song information",
            Icons.Default.Edit
        ),
        MetaFeature(
            "Cover Art Editor",
            "Change album artwork",
            Icons.Default.Image
        ),
        MetaFeature(
            "Batch Editor",
            "Edit multiple songs",
            Icons.Default.Layers
        ),
        MetaFeature(
            "Lyrics Editor",
            "Manage song lyrics",
            Icons.Default.MusicNote
        ),
        MetaFeature(
            "Filename Editor",
            "Rename audio files",
            Icons.Default.Edit
        ),
        MetaFeature(
            "Metadata Cleaner",
            "Clean unwanted tags",
            Icons.Default.DeleteSweep
        ),
        MetaFeature(
            "Backup & Restore",
            "Protect your metadata",
            Icons.Default.Backup
        )
    )

    Scaffold(
        containerColor = DarkBackground,

        bottomBar = {

            NavigationBar(
                containerColor = DarkSurface
            ) {

                val items = listOf(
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

                items.forEachIndexed { index, item ->

                    NavigationBarItem(
                        selected = selectedTab == index,

                        onClick = {
                            selectedTab = index
                        },

                        icon = {
                            Icon(
                                icons[index],
                                contentDescription = item
                            )
                        },

                        label = {
                            Text(item)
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

            0 -> HomeScreen(
                features = features,
                onOpenLibrary = {
                    selectedTab = 1
                    openLibrary()
                },
                modifier = Modifier.padding(padding)
            )

            1 -> LibraryScreen(
                tracks = tracks,
                currentIndex = currentIndex,
                isPlaying = isPlaying,
                onOpen = { openLibrary() },
                onPlay = { playTrack(it) },
                onToggle = { togglePlayback() },
                onNext = {
                    if (tracks.isNotEmpty()) {
                        val next =
                            (currentIndex + 1) % tracks.size
                        playTrack(next)
                    }
                },
                onPrevious = {
                    if (tracks.isNotEmpty()) {
                        val previous =
                            if (currentIndex <= 0)
                                tracks.lastIndex
                            else currentIndex - 1

                        playTrack(previous)
                    }
                },
                currentPosition = currentPosition,
                onSeek = {
                    player.seekTo(it.toLong())
                },
                modifier = Modifier.padding(padding)
            )

            2 -> PlaceholderScreen(
                "Metadata Editor",
                "Select a music file from Library.",
                Modifier.padding(padding)
            )

            3 -> PlaceholderScreen(
                "Settings",
                "METAUDIO application settings.",
                Modifier.padding(padding)
            )
        }
    }
}

// HOME SCREEN

@Composable
fun HomeScreen(
    features: List<MetaFeature>,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column {

                Text(
                    "METAUDIO",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Orange
                )

                Text(
                    "Professional Audio Metadata Editor",
                    fontSize = 11.sp,
                    color = TextGray
                )
            }

            Icon(
                Icons.Default.GraphicEq,
                contentDescription = null,
                tint = Orange,
                modifier = Modifier.size(35.dp)
            )
        }

        Spacer(Modifier.height(26.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = DarkCard
            )
        ) {

            Column(
                modifier = Modifier.padding(20.dp)
            ) {

                Text(
                    "YOUR MUSIC.",
                    color = TextGray
                )

                Text(
                    "YOUR METADATA.",
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = Orange
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "Manage your music library with precision.",
                    color = TextWhite
                )

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onOpenLibrary,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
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

        Spacer(Modifier.height(28.dp))

        Text(
            "TOOLS & FEATURES",
            color = TextWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(14.dp))

        features.chunked(2).forEach { rowFeatures ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                rowFeatures.forEach { feature ->

                    FeatureCard(
                        feature = feature,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (rowFeatures.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        Text(
            "METAUDIO V1.1.0 • AUDIO LIBRARY",
            color = TextGray,
            fontSize = 10.sp
        )
    }
}

// LIBRARY SCREEN

@Composable
fun LibraryScreen(
    tracks: List<AudioTrack>,
    currentIndex: Int,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onPlay: (Int) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    currentPosition: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {

    val currentTrack = tracks.getOrNull(currentIndex)

    var seekPosition by remember(currentIndex) {
        mutableFloatStateOf(currentPosition)
    }

    LaunchedEffect(currentPosition) {
        seekPosition = currentPosition
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {

        Text(
            "MUSIC LIBRARY",
            fontSize = 23.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Orange
        )

        Text(
            "${tracks.size} audio files",
            color = TextGray,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onOpen,
            modifier = Modifier.fillMaxWidth(),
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

            Text("ADD MUSIC FILES")
        }

        Spacer(Modifier.height(15.dp))

        if (tracks.isEmpty()) {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {

                Column(
                    horizontalAlignment =
                        Alignment.CenterHorizontally
                ) {

                    Icon(
                        Icons.Default.AudioFile,
                        contentDescription = null,
                        tint = Orange,
                        modifier = Modifier.size(55.dp)
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "Your library is empty",
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Add music to get started.",
                        color = TextGray
                    )
                }
            }

        } else {

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(9.dp)
            ) {

                itemsIndexed(tracks) { index, track ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onPlay(index)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor =
                                if (index == currentIndex)
                                    Color(0xFF393027)
                                else DarkSurface
                        ),
                        shape = RoundedCornerShape(13.dp)
                    ) {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(13.dp),
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            Icon(
                                if (index == currentIndex && isPlaying)
                                    Icons.Default.GraphicEq
                                else Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = Orange,
                                modifier = Modifier.size(29.dp)
                            )

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {

                                Text(
                                    track.title,
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    track.artist,
                                    color = TextGray,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }

                            Text(
                                formatDuration(track.duration),
                                color = TextGray,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // MINI PLAYER

        if (currentTrack != null) {

            Spacer(Modifier.height(12.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = DarkCard
                ),
                shape = RoundedCornerShape(16.dp)
            ) {

                Column(
                    modifier = Modifier.padding(15.dp)
                ) {

                    Text(
                        currentTrack.title,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )

                    Text(
                        currentTrack.artist,
                        color = TextGray,
                        fontSize = 11.sp
                    )

                    val duration =
                        currentTrack.duration.toFloat()
                            .coerceAtLeast(1f)

                    Slider(
                        value = seekPosition.coerceIn(
                            0f,
                            duration
                        ),
                        onValueChange = {
                            seekPosition = it
                        },
                        onValueChangeFinished = {
                            onSeek(seekPosition)
                        },
                        valueRange = 0f..duration,
                        colors = SliderDefaults.colors(
                            thumbColor = Orange,
                            activeTrackColor = Orange
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement =
                            Arrangement.SpaceEvenly,
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {

                        IconButton(
                            onClick = onPrevious
                        ) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "Previous",
                                tint = TextWhite
                            )
                        }

                        IconButton(
                            onClick = onToggle
                        ) {
                            Icon(
                                if (isPlaying)
                                    Icons.Default.Pause
                                else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Orange,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        IconButton(
                            onClick = onNext
                        ) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = TextWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

// FEATURE CARD

@Composable
fun FeatureCard(
    feature: MetaFeature,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier
            .height(125.dp)
            .clickable {},
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = DarkSurface
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement =
                Arrangement.SpaceBetween
        ) {

            Icon(
                feature.icon,
                contentDescription = null,
                tint = Orange,
                modifier = Modifier.size(27.dp)
            )

            Column {

                Text(
                    feature.title,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                Text(
                    feature.subtitle,
                    color = TextGray,
                    fontSize = 10.sp
                )
            }
        }
    }
}

// PLACEHOLDER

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
        verticalArrangement =
            Arrangement.Center,
        horizontalAlignment =
            Alignment.CenterHorizontally
    ) {

        Icon(
            Icons.Default.AudioFile,
            contentDescription = null,
            tint = Orange,
            modifier = Modifier.size(55.dp)
        )

        Spacer(Modifier.height(16.dp))

        Text(
            title,
            color = TextWhite,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            description,
            color = TextGray
        )
    }
}
