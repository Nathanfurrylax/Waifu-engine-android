package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine.CharacterState
import com.example.ui.AppTab
import com.example.ui.WaifuViewModel
import com.example.ui.components.CharacterDetailSheet
import com.example.ui.components.RatingBottomSheet
import com.example.ui.screens.AddCharacterDialog
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HistoryBottomSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RecommendationsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.WaifuEngineTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as WaifuApp
        setContent {
            val vm: WaifuViewModel = viewModel(factory = WaifuViewModel.Factory(app.repository))
            val state by vm.uiState.collectAsStateWithLifecycle()
            WaifuEngineTheme(darkTheme = state.isDarkTheme) {
                WaifuRootApp(vm = vm, state = state)
            }
        }
    }
}

private data class NavEntry(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ENTRIES = listOf(
    NavEntry(AppTab.RECO, R.string.nav_reco, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavEntry(AppTab.CATALOG, R.string.nav_catalog, Icons.Filled.GridView, Icons.Outlined.GridView),
    NavEntry(AppTab.FAVORITES, R.string.nav_favorites, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    NavEntry(AppTab.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WaifuRootApp(
    vm: WaifuViewModel,
    state: com.example.ui.WaifuUiState
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.toasts.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!state.isInitialized) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val activeUser = state.session?.activeUserId
    if (activeUser == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            WelcomeScreen(
                onSignIn = { name -> vm.signIn(name) },
                onDiscordStub = {
                    vm.notifyDiscordStub(context.getString(R.string.toast_discord_stub))
                }
            )
        }
        return
    }

    // Back from secondary tabs returns to Recommendations home
    if (state.activeTab != AppTab.RECO) {
        BackHandler { vm.selectTab(AppTab.RECO) }
    }

    val favorites = remember(state.characters, state.states) {
        state.characters.filter { state.states[it.id]?.favorite == true }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { vm.toggleTheme() },
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (state.isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "Changer de thème"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        NAV_ENTRIES.forEach { entry ->
                            val selected = state.activeTab == entry.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(entry.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = stringResource(entry.labelRes)
                                    )
                                },
                                label = { Text(stringResource(entry.labelRes)) },
                                modifier = Modifier.testTag("nav_${entry.tab.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (state.activeTab == AppTab.CATALOG) {
                    FloatingActionButton(
                        onClick = { vm.setShowAddDialog(true) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("catalog_add_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.catalog_add_title)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NAV_ENTRIES.forEach { entry ->
                            val selected = state.activeTab == entry.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(entry.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = stringResource(entry.labelRes)
                                    )
                                },
                                label = { Text(stringResource(entry.labelRes)) },
                                modifier = Modifier.testTag("rail_${entry.tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Crossfade(targetState = state.activeTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            AppTab.RECO -> RecommendationsScreen(
                                items = state.recommendations,
                                meta = state.recoMeta,
                                isLoading = state.isLoadingReco,
                                onRefresh = { vm.refreshRecommendations(refresh = true) },
                                onOpenDetail = { vm.openDetail(it.character, it.recommendation) },
                                onFavorite = { id ->
                                    vm.addFavorite(id, context.getString(R.string.toast_fav_added), refreshReco = true)
                                },
                                onLike = { id ->
                                    vm.sendFeedback(id, "like", context.getString(R.string.toast_like), refreshReco = true)
                                },
                                onSkip = { id ->
                                    vm.sendFeedback(id, "not_interested", context.getString(R.string.toast_not_interested), refreshReco = true)
                                },
                                onGoCatalog = { vm.selectTab(AppTab.CATALOG) }
                            )

                            AppTab.CATALOG -> CatalogScreen(
                                characters = state.characters,
                                states = state.states,
                                searchQuery = state.searchQuery,
                                selectedArchetype = state.selectedArchetype,
                                onSearchChange = vm::updateSearch,
                                onSelectArchetype = vm::selectArchetype,
                                onOpenDetail = { vm.openDetail(it, null) },
                                onToggleFavorite = { id ->
                                    vm.toggleFavorite(
                                        id,
                                        context.getString(R.string.toast_fav_added),
                                        context.getString(R.string.toast_fav_removed),
                                        refreshReco = true
                                    )
                                },
                                onOpenRating = vm::openRating,
                                onDislike = { id ->
                                    vm.sendFeedback(id, "dislike", context.getString(R.string.toast_dislike), refreshReco = true)
                                }
                            )

                            AppTab.FAVORITES -> FavoritesScreen(
                                favorites = favorites,
                                states = state.states,
                                onOpenDetail = { vm.openDetail(it, null) },
                                onOpenRating = vm::openRating,
                                onRemoveFavorite = { id ->
                                    vm.removeFavorite(id, context.getString(R.string.toast_fav_removed))
                                },
                                onGoCatalog = { vm.selectTab(AppTab.CATALOG) }
                            )

                            AppTab.PROFILE -> ProfileScreen(
                                displayName = state.session.activeDisplayName ?: "Invité",
                                profile = state.profile,
                                historyCount = state.history.size,
                                isSupabaseConfigured = state.isSupabaseConfigured,
                                isSyncingSupabase = state.isSyncingSupabase,
                                supabaseStatus = state.supabaseStatus,
                                onSyncSupabase = { vm.syncSupabase(silent = false) },
                                onUpdateWeight = { key, weight ->
                                    val msg = if (weight == null) context.getString(R.string.toast_weight_reset)
                                    else context.getString(R.string.toast_weight_updated)
                                    vm.updateTraitWeight(key, weight, msg)
                                },
                                onOpenHistory = { vm.setShowHistorySheet(true) },
                                onSignOut = vm::signOut
                            )
                        }
                    }
                }
            }
        }
    }

    // Overlays / Sheets / Dialogs
    state.detailCharacter?.let { ch ->
        CharacterDetailSheet(
            character = ch,
            state = state.states[ch.id] ?: CharacterState(),
            recommendation = state.detailRecommendation,
            onToggleFavorite = {
                vm.toggleFavorite(
                    ch.id,
                    context.getString(R.string.toast_fav_added),
                    context.getString(R.string.toast_fav_removed),
                    refreshReco = true
                )
            },
            onOpenRating = { vm.openRating(ch) },
            onFeedback = { value ->
                val msg = when (value) {
                    "like" -> context.getString(R.string.toast_like)
                    "dislike" -> context.getString(R.string.toast_dislike)
                    "not_interested" -> context.getString(R.string.toast_not_interested)
                    else -> context.getString(R.string.toast_neutral)
                }
                vm.sendFeedback(ch.id, value, msg, refreshReco = true)
            },
            onDismiss = vm::closeDetail
        )
    }

    state.ratingTarget?.let { ch ->
        RatingBottomSheet(
            character = ch,
            currentRating = state.states[ch.id]?.rating,
            onSelect = { score ->
                vm.rateCharacter(ch.id, score, context.getString(R.string.toast_rated, score))
            },
            onDismiss = vm::closeRating
        )
    }

    if (state.showAddDialog) {
        AddCharacterDialog(
            onCreate = { name, desc, arch, url ->
                vm.createCharacter(name, desc, arch, url) { createdName ->
                    vm.notifyDiscordStub(context.getString(R.string.catalog_created, createdName))
                }
            },
            onDismiss = { vm.setShowAddDialog(false) }
        )
    }

    if (state.showHistorySheet) {
        HistoryBottomSheet(
            history = state.history,
            onOpenDetail = { item ->
                vm.setShowHistorySheet(false)
                vm.openDetail(item.character, item.recommendation)
            },
            onDismiss = { vm.setShowHistorySheet(false) }
        )
    }
}
