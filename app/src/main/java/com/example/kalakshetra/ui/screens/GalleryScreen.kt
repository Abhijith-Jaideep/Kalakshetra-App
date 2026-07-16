package com.example.kalakshetra.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.data.model.GalleryFolder
import com.example.kalakshetra.data.model.GalleryType

data class GalleryMediaItem(
    val title: String,
    val icon: ImageVector,
    val type: GalleryType
)

@Composable
fun GalleryScreen(modifier: Modifier = Modifier) {
    var selectedTab by remember { mutableStateOf("Photos") }
    var selectedFolder by remember { mutableStateOf<GalleryFolder?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Text(
            text = "Gallery",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (selectedFolder == null) {
            GalleryTabs(
                selectedTab = selectedTab,
                onTabSelected = {
                    selectedTab = it
                    selectedFolder = null
                }
            )

            Spacer(modifier = Modifier.height(32.dp))

            if (selectedTab == "Photos") {
                PhotosSection(
                    onFolderClick = { folder ->
                        selectedFolder = folder
                    }
                )
            } else {
                VideosSection(
                    onFolderClick = { folder ->
                        selectedFolder = folder
                    }
                )
            }
        } else {
            FolderMediaSection(
                folder = selectedFolder!!,
                onBackClick = {
                    selectedFolder = null
                }
            )
        }
    }
}

@Composable
fun GalleryTabs(
    selectedTab: String,
    onTabSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp)
            )
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp)
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GalleryTabItem(
            title = "Photos",
            selected = selectedTab == "Photos",
            onClick = { onTabSelected("Photos") },
            modifier = Modifier.weight(1f)
        )

        GalleryTabItem(
            title = "Videos",
            selected = selectedTab == "Videos",
            onClick = { onTabSelected("Videos") },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun GalleryTabItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondary
            },
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PhotosSection(
    onFolderClick: (GalleryFolder) -> Unit
) {
    val photoFolders = listOf(
        GalleryFolder("Aarkum Paadam", 12, GalleryType.PHOTO),
        GalleryFolder("Karaoke Classes", 8, GalleryType.PHOTO),
        GalleryFolder("Karaoke Practice", 15, GalleryType.PHOTO),
        GalleryFolder("Inauguration Photos", 20, GalleryType.PHOTO)
    )

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = "Photo Albums",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(photoFolders) { folder ->
                GalleryFolderCard(
                    folder = folder,
                    onClick = { onFolderClick(folder) }
                )
            }
        }
    }
}

@Composable
fun VideosSection(
    onFolderClick: (GalleryFolder) -> Unit
) {
    val videoFolders = listOf(
        GalleryFolder("Aarkum Paadam Live", 6, GalleryType.VIDEO),
        GalleryFolder("Karaoke Classes", 4, GalleryType.VIDEO),
        GalleryFolder("Karaoke Practice", 10, GalleryType.VIDEO),
        GalleryFolder("Event Highlights", 7, GalleryType.VIDEO)
    )

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = "Live Stream",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        LiveStreamPlaceholderCard()

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Video Albums",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(videoFolders) { folder ->
                GalleryFolderCard(
                    folder = folder,
                    onClick = { onFolderClick(folder) }
                )
            }
        }
    }
}

@Composable
fun GalleryFolderCard(
    folder: GalleryFolder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = if (folder.type == GalleryType.PHOTO) {
        Icons.Default.Folder
    } else {
        Icons.Default.VideoLibrary
    }

    val label = if (folder.type == GalleryType.PHOTO) {
        "${folder.itemCount} photos"
    } else {
        "${folder.itemCount} videos"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(galleryPlaceholderGradient())
                .padding(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = folder.title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .height(42.dp)
            )

            Column(
                modifier = Modifier.align(Alignment.BottomStart)
            ) {
                Text(
                    text = folder.title,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = label,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun FolderMediaSection(
    folder: GalleryFolder,
    onBackClick: () -> Unit
) {
    val mediaItems = getPlaceholderMediaItems(folder)

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .clickable { onBackClick() }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.height(22.dp)
            )

            Spacer(modifier = Modifier.padding(horizontal = 4.dp))

            Text(
                text = "Back",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = folder.title,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (folder.type == GalleryType.PHOTO) {
                "Photos from this program"
            } else {
                "Videos from this program"
            },
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(mediaItems) { item ->
                GalleryMediaPlaceholderCard(item = item)
            }
        }
    }
}

@Composable
fun GalleryMediaPlaceholderCard(
    item: GalleryMediaItem,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(galleryPlaceholderGradient())
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .height(52.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    .padding(12.dp)
            ) {
                Text(
                    text = item.title,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun LiveStreamPlaceholderCard(
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(galleryPlaceholderGradient()),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = "Live stream placeholder",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.height(64.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "YouTube Live Stream",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Live stream preview will appear here",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

fun getPlaceholderMediaItems(folder: GalleryFolder): List<GalleryMediaItem> {
    return if (folder.type == GalleryType.PHOTO) {
        listOf(
            GalleryMediaItem("${folder.title} Photo 1", Icons.Default.Image, GalleryType.PHOTO),
            GalleryMediaItem("${folder.title} Photo 2", Icons.Default.Image, GalleryType.PHOTO),
            GalleryMediaItem("${folder.title} Photo 3", Icons.Default.Image, GalleryType.PHOTO),
            GalleryMediaItem("${folder.title} Photo 4", Icons.Default.Image, GalleryType.PHOTO),
            GalleryMediaItem("${folder.title} Photo 5", Icons.Default.Image, GalleryType.PHOTO),
            GalleryMediaItem("${folder.title} Photo 6", Icons.Default.Image, GalleryType.PHOTO)
        )
    } else {
        listOf(
            GalleryMediaItem("${folder.title} Video 1", Icons.Default.PlayCircle, GalleryType.VIDEO),
            GalleryMediaItem("${folder.title} Video 2", Icons.Default.PlayCircle, GalleryType.VIDEO),
            GalleryMediaItem("${folder.title} Video 3", Icons.Default.PlayCircle, GalleryType.VIDEO),
            GalleryMediaItem("${folder.title} Video 4", Icons.Default.PlayCircle, GalleryType.VIDEO)
        )
    }
}

@Composable
fun galleryPlaceholderGradient(): Brush {
    return Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.background
        )
    )
}