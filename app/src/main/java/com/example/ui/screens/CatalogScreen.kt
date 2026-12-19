package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.Character
import com.example.engine.CharacterState
import com.example.ui.components.CharacterArtworkHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.formatTraitLabel
import com.example.ui.theme.FavoriteRose
import com.example.ui.theme.StarAmber
import java.util.Locale

private val ARCHETYPE_FILTERS = listOf("kuudere", "tsundere", "dandere", "yandere", "deredere", "genki")

@Composable
fun CatalogScreen(
    characters: List<Character>,
    states: Map<String, CharacterState>,
    searchQuery: String,
    selectedArchetype: String?,
    onSearchChange: (String) -> Unit,
    onSelectArchetype: (String?) -> Unit,
    onOpenDetail: (Character) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenRating: (Character) -> Unit,
    onDislike: (String) -> Unit
) {
    val filtered = remember(characters, searchQuery, selectedArchetype) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        characters.filter { c ->
            val archMatch = selectedArchetype == null ||
                c.primaryArchetype?.equals(selectedArchetype, ignoreCase = true) == true
            val textMatch = q.isEmpty() ||
                c.name.lowercase(Locale.ROOT).contains(q) ||
                c.description.lowercase(Locale.ROOT).contains(q) ||
                c.traits.any { it.value.replace('_', ' ').lowercase(Locale.ROOT).contains(q) }
            archMatch && textMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(stringResource(R.string.catalog_search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("catalog_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedArchetype == null,
                    onClick = { onSelectArchetype(null) },
                    label = { Text(stringResource(R.string.catalog_all)) },
                    modifier = Modifier.testTag("catalog_filter_all")
                )
            }
            items(ARCHETYPE_FILTERS) { arch ->
                FilterChip(
                    selected = selectedArchetype == arch,
                    onClick = { onSelectArchetype(arch) },
                    label = { Text(formatTraitLabel(arch)) },
                    modifier = Modifier.testTag("catalog_filter_$arch")
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                EmptyStateCard(
                    title = stringResource(R.string.catalog_empty),
                    body = "Essaie un autre mot-clé ou réinitialise le filtre d'archétype."
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 260.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { ch ->
                    CatalogCharacterCard(
                        character = ch,
                        state = states[ch.id] ?: CharacterState(),
                        onClick = { onOpenDetail(ch) },
                        onToggleFavorite = { onToggleFavorite(ch.id) },
                        onOpenRating = { onOpenRating(ch) },
                        onDislike = { onDislike(ch.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogCharacterCard(
    character: Character,
    state: CharacterState,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenRating: () -> Unit,
    onDislike: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("catalog_card_${character.id}"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            CharacterArtworkHeader(
                character = character,
                height = 140.dp,
                badgeContent = {
                    if (state.rating != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = StarAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${state.rating}/10",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            )
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = character.description.ifBlank { "Aucune description." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("catalog_fav_${character.id}")
                    ) {
                        Icon(
                            imageVector = if (state.favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.action_favorite),
                            tint = if (state.favorite) FavoriteRose else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenRating,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("catalog_rate_${character.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (state.rating != null) StarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (state.rating != null) stringResource(R.string.action_rate_value, state.rating)
                            else stringResource(R.string.action_rate),
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onDislike,
                        modifier = Modifier.testTag("catalog_dislike_${character.id}")
                    ) {
                        Icon(
                            imageVector = if (state.feedback == "dislike") Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                            contentDescription = stringResource(R.string.action_dislike),
                            tint = if (state.feedback == "dislike") FavoriteRose else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddCharacterDialog(
    onCreate: (name: String, desc: String, archetype: String?, imageUrl: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var archetype by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.catalog_add_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text(stringResource(R.string.catalog_name_label)) },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text(stringResource(R.string.catalog_name_required)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_char_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.catalog_desc_label)) },
                    supportingText = { Text(stringResource(R.string.catalog_desc_helper)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_char_desc_input")
                )
                OutlinedTextField(
                    value = archetype,
                    onValueChange = { archetype = it },
                    label = { Text(stringResource(R.string.catalog_archetype_label)) },
                    placeholder = { Text("kuudere, tsundere, dandere…") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_char_archetype_input")
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text(stringResource(R.string.catalog_image_url_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_char_image_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        nameError = true
                    } else {
                        onCreate(name, description, archetype.ifBlank { null }, imageUrl.ifBlank { null })
                    }
                },
                modifier = Modifier.testTag("add_char_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
