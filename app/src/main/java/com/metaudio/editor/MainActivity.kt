
package com.metaudio.editor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.metaudio.editor.ui.theme.*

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

data class MetaFeature(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
fun MetaudioApp() {

    var selectedTab by remember {
        mutableIntStateOf(0)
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
                        colors = NavigationBarItemDefaults.colors(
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
                modifier = Modifier.padding(padding)
            )

            1 -> PlaceholderScreen(
                "Music Library",
                "Your audio collection will appear here.",
                Modifier.padding(padding)
            )

            2 -> PlaceholderScreen(
                "Metadata Editor",
                "Select a music file to start editing.",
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

@Composable
fun HomeScreen(
    features: List<MetaFeature>,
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
                    fontSize = 13.sp,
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
                    fontSize = 13.sp,
                    color = TextWhite
                )

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        // Library integration: Phase 2
                    },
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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

        Spacer(Modifier.height(15.dp))

        Text(
            "METAUDIO V1.0.0 • OFFLINE AUDIO TOOLS",
            color = TextGray,
            fontSize = 10.sp
        )
    }
}

@Composable
fun FeatureCard(
    feature: MetaFeature,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier
            .height(125.dp)
            .clickable {
                // Feature integration: next phases
            },
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = DarkSurface
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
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
