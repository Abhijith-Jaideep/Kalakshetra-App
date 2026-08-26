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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.kalakshetra.data.model.GalleryAlbum
import com.example.kalakshetra.data.model.GalleryImage
import com.example.kalakshetra.data.repository.GalleryRepository
import com.example.kalakshetra.data.source.DriveImageSource
import com.example.kalakshetra.ui.components.LoadingRow
import com.example.kalakshetra.data.repository.userMessage
import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R
import androidx.compose.ui.text.style.TextOverflow
import com.example.kalakshetra.ui.theme.localised

/**
 * Photo albums, each backed by a Google Drive folder.
 */
@Composable
fun GalleryScreen(modifier: Modifier = Modifier) {
    val galleryRepository = remember { GalleryRepository() }

    var albums by remember { mutableStateOf<List<GalleryAlbum>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var selectedAlbum by remember { mutableStateOf<GalleryAlbum?>(null) }

    LaunchedEffect(Unit) {
        galleryRepository.getAlbums(
            onSuccess = {
                albums = it
                isLoading = false
            },
            onError = {
                errorMessage = it
                isLoading = false
            }
        )
    }

    // Closes the open album rather than leaving the Gallery tab entirely.
    BackHandler(enabled = selectedAlbum != null) { selectedAlbum = null }

    val album = selectedAlbum

    if (album != null) {
        AlbumPhotos(
            album = album,
            onBackClick = { selectedAlbum = null },
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(R.string.gallery),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 28.sp,
            lineHeight = 39.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.gallery_subtitle),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )

        Spacer(modifier = Modifier.height(20.dp))

        when {
            isLoading -> LoadingRow(stringResource(R.string.loading_albums))

            errorMessage.isNotEmpty() -> StatusText(errorMessage, isError = true)

            albums.isEmpty() -> StatusText(stringResource(R.string.no_albums_yet))

            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(albums) { item ->
                    AlbumCard(
                        album = item,
                        onClick = { selectedAlbum = item }
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumCard(
    album: GalleryAlbum,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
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
        // A Column, not a Box. In a Box the icon and the text are separate layers that
        // happily draw on top of each other, which is exactly what they did once the
        // card stopped having a fixed height. Stacked in a Column they cannot overlap
        // however long the title runs, and SpaceBetween still keeps the icon at the
        // top and the text at the bottom.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // One fixed height for every album, so the grid lines up whatever the
                // titles are. Items in a LazyVerticalGrid are measured independently,
                // so a minimum height would leave a longer title's card taller than
                // the one beside it.
                //
                // 160dp is the worst case: 28 padding + 38 icon + 12 gap + 44 title
                // (two lines at 22sp) + 34 description (two lines at 17sp) = 156.
                .height(160.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(38.dp)
            )

            Column(
                // The minimum gap under the icon; SpaceBetween alone leaves none once
                // the text has grown to fill the card.
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text(
                    text = localised(album.title, album.titleMl),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (album.description.isNotEmpty()) {
                    Text(
                        text = localised(album.description, album.descriptionMl),
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumPhotos(
    album: GalleryAlbum,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var images by remember { mutableStateOf<List<GalleryImage>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var viewerImage by remember { mutableStateOf<GalleryImage?>(null) }

    // A full-screen photo is the innermost layer: Back should close the photo, not
    // the album it came from. Declared here so it takes precedence over the album
    // handler above, which Compose resolves by proximity to the current composition.
    BackHandler(enabled = viewerImage != null) { viewerImage = null }

    LaunchedEffect(album.id) {
        isLoading = true
        errorMessage = ""

        try {
            images = DriveImageSource.listImages(album.driveFolderId)
        } catch (exception: Exception) {
            errorMessage = exception.userMessage()
        }

        isLoading = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(R.string.back),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable { onBackClick() }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = localised(album.title, album.titleMl),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        when {
            isLoading -> LoadingRow(stringResource(R.string.loading_photos))

            errorMessage.isNotEmpty() -> StatusText(errorMessage, isError = true)

            images.isEmpty() -> StatusText(stringResource(R.string.no_photos_yet))

            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(images) { image ->
                    AsyncImage(
                        model = image.thumbnailUrl,
                        contentDescription = image.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { viewerImage = image }
                    )
                }
            }
        }
    }

    viewerImage?.let { image ->
        PhotoViewer(
            image = image,
            onDismiss = { viewerImage = null }
        )
    }
}

@Composable
private fun PhotoViewer(
    image: GalleryImage,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black, RoundedCornerShape(16.dp))
        ) {
            AsyncImage(
                model = image.fullUrl,
                contentDescription = image.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clickable { onDismiss() }
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusText(
    text: String,
    isError: Boolean = false
) {
    Text(
        text = text,
        color = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.secondary
        },
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )
}
