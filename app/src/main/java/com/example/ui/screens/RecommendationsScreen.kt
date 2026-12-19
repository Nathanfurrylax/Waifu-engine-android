package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.FAMILY_DIRECT
import com.example.engine.FAMILY_FREE
import com.example.engine.FAMILY_NEIGHBOR
import com.example.engine.RecommendationMeta
import com.example.ui.RecommendationUiItem
import com.example.ui.components.AnimatedMetricBar
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CharacterArtworkHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.CategoryDirectColor
import com.example.ui.theme.CategoryFreeColor
import com.example.ui.theme.CategoryNeighborColor
import com.example.ui.theme.FavoriteRose
import kotlin.math.roundToInt

@Composable
fun RecommendationsScreen(
    items: List<RecommendationUiItem>,
    meta: RecommendationMeta?,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenDetail: (RecommendationUiItem) -> Unit,
    onFavorite: (String) -> Unit,
    onLike: (String) -> Unit,
    onSkip: (String) -> Unit,
    onGoCatalog: () -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 280.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Hero summary banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            HeroMetaBanner(
                meta = meta,
                isLoading = isLoading,
                onRefresh = onRefresh
            )
        }

        if (isLoading && items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyStateCard(
                    title = stringResource(R.string.reco_empty_title),
                    body = stringResource(R.string.reco_empty_body),
                    actionLabel = stringResource(R.string.reco_go_catalog),
                    onAction = onGoCatalog
                )
            }
        } else {
            items(
                items = items,
                key = { it.recommendation.id.ifBlank { it.character.id } }
            ) { item ->
                RecommendationCard(
                    item = item,
                    onClick = { onOpenDetail(item) },
                    onFavorite = { onFavorite(item.character.id) },
                    onLike = { onLike(item.character.id) },
                    onSkip = { onSkip(item.character.id) }
                )
            }
        }
    }
}

@Composable
private fun HeroMetaBanner(
    meta: RecommendationMeta?,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.img_hero_constellation),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xCC14141A),
                                Color(0xA614141A),
                                Color(0xCC14141A)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (meta != null) {
                                stringResource(R.string.reco_threshold, meta.threshold.toString())
                            } else {
                                "Moteur hybride prêt"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        if (meta != null) {
                            Text(
                                text = "${stringResource(R.string.reco_maturity, (meta.maturity * 100).roundToInt())} · ${meta.nSelected} suggestions",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = onRefresh,
                        enabled = !isLoading,
                        modifier = Modifier.testTag("reco_refresh_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.reco_refresh), maxLines = 1)
                    }
                }

                if (meta != null) {
                    AnimatedMetricBar(
                        progress = meta.maturity.toFloat(),
                        color = MaterialTheme.colorScheme.primary,
                        height = 6.dp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MixLegendDot(CategoryDirectColor, "${meta.mix[FAMILY_DIRECT] ?: 0} proches")
                        MixLegendDot(CategoryNeighborColor, "${meta.mix[FAMILY_NEIGHBOR] ?: 0} voisines")
                        MixLegendDot(CategoryFreeColor, "${meta.mix[FAMILY_FREE] ?: 0} explore")
                    }
                }
            }
        }
    }
}

@Composable
private fun MixLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecommendationCard(
    item: RecommendationUiItem,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onLike: () -> Unit,
    onSkip: () -> Unit
) {
    val rec = item.recommendation
    val ch = item.character
    val st = item.state

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("reco_card_${ch.id}"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CharacterArtworkHeader(
                character = ch,
                height = 152.dp,
                badgeContent = { CategoryBadge(rec.category) }
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.reco_compatibility, rec.compatibility.roundToInt()),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.reco_confidence, rec.confidence.roundToInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                if (ch.description.isNotBlank()) {
                    Text(
                        text = ch.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (rec.text.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            rec.text.take(3).forEach { reason ->
                                Text(
                                    text = "• $reason",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    FilledTonalButton(
                        onClick = onFavorite,
                        modifier = Modifier.testTag("reco_fav_${ch.id}")
                    ) {
                        Icon(
                            imageVector = if (st.favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = if (st.favorite) FavoriteRose else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.action_favorite))
                    }
                    IconButton(
                        onClick = onLike,
                        modifier = Modifier.testTag("reco_like_${ch.id}")
                    ) {
                        Icon(
                            imageVector = if (st.feedback == "like") Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = stringResource(R.string.action_like),
                            tint = if (st.feedback == "like") CategoryNeighborColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.testTag("reco_skip_${ch.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_not_interested),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
