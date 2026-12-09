package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.model.SceneCategory
import com.example.ui.model.VisualizerScene
import com.example.ui.model.VisualizerScenes
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StardustMuted
import com.example.ui.theme.SupernovaRose
import com.example.ui.visualizer.SceneThumbnailArtwork

@Composable
fun ScenesScreen(
    activeSceneId: String,
    autoCycleEnabled: Boolean,
    favoriteSceneIds: Set<String>,
    onSelectScene: (VisualizerScene) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleAutoCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All Scenes",
                            style = MaterialTheme.typography.headlineMedium,
                            color = StarWhite
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "12 reactive visualizers: classic, cosmic, synth & elemental",
                            style = MaterialTheme.typography.bodySmall,
                            color = StardustMuted
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onToggleAutoCycle)
                            .testTag("scenes_auto_toggle"),
                        shape = CircleShape,
                        color = if (autoCycleEnabled) {
                            AuroraEmerald.copy(alpha = 0.2f)
                        } else {
                            NebulaSurfaceElevated
                        },
                        border = BorderStroke(
                            1.dp,
                            if (autoCycleEnabled) AuroraEmerald else CosmicBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (autoCycleEnabled) AuroraEmerald else StardustMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (autoCycleEnabled) "AUTO ON" else "AUTO OFF",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (autoCycleEnabled) AuroraEmerald else StarWhite,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            SceneCategory.entries.forEach { category ->
                val scenesInCategory = VisualizerScenes.all.filter { it.category == category }
                item(key = category.name) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = category.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = StardustMuted
                        )

                        val rows = scenesInCategory.chunked(columns)
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { scene ->
                                        SceneCard(
                                            scene = scene,
                                            isActive = scene.id == activeSceneId,
                                            isFavorite = scene.id in favoriteSceneIds,
                                            onSelect = { onSelectScene(scene) },
                                            onToggleFavorite = { onToggleFavorite(scene.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SceneCard(
    scene: VisualizerScene,
    isActive: Boolean,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onSelect)
            .testTag("scene_card_${scene.id}"),
        shape = RoundedCornerShape(18.dp),
        color = NebulaSurfaceElevated.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) scene.primaryColor else CosmicBorder
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (scene.previewRes != null) {
                    Image(
                        painter = painterResource(id = scene.previewRes),
                        contentDescription = scene.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    SceneThumbnailArtwork(
                        scene = scene,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    scene.primaryColor.copy(alpha = 0.22f),
                                    SpaceVoid.copy(alpha = 0.45f)
                                )
                            )
                        )
                )

                if (isActive) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = CircleShape,
                        color = SpaceVoid.copy(alpha = 0.75f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active scene",
                                tint = scene.primaryColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = StarWhite
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(SpaceVoid.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite scene",
                            tint = if (isFavorite) SupernovaRose else Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = scene.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (isActive) scene.primaryColor else StarWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = scene.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = StardustMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
