package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppSessionEntity
import com.example.data.WaifuRepository
import com.example.data.supabase.SupabaseSyncResult
import com.example.engine.Character
import com.example.engine.CharacterState
import com.example.engine.Recommendation
import com.example.engine.RecommendationMeta
import com.example.engine.UserProfile
import com.example.engine.buildStates
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
    RECO("reco"),
    CATALOG("catalog"),
    FAVORITES("favorites"),
    PROFILE("profile")
}

data class RecommendationUiItem(
    val recommendation: Recommendation,
    val character: Character,
    val state: CharacterState
)

data class WaifuUiState(
    val isInitialized: Boolean = false,
    val session: AppSessionEntity? = null,
    val activeTab: AppTab = AppTab.RECO,
    val isDarkTheme: Boolean = true,
    val characters: List<Character> = emptyList(),
    val states: Map<String, CharacterState> = emptyMap(),
    val searchQuery: String = "",
    val selectedArchetype: String? = null,
    val recommendations: List<RecommendationUiItem> = emptyList(),
    val recoMeta: RecommendationMeta? = null,
    val isLoadingReco: Boolean = false,
    val profile: UserProfile? = null,
    val history: List<RecommendationUiItem> = emptyList(),
    val detailCharacter: Character? = null,
    val detailRecommendation: Recommendation? = null,
    val ratingTarget: Character? = null,
    val showAddDialog: Boolean = false,
    val showHistorySheet: Boolean = false,
    val errorMessage: String? = null,
    val isSupabaseConfigured: Boolean = false,
    val supabaseUrl: String = "",
    val isSyncingSupabase: Boolean = false,
    val supabaseStatus: String? = null
)

class WaifuViewModel(private val repository: WaifuRepository) : ViewModel() {

    private val _activeTab = MutableStateFlow(AppTab.RECO)
    private val _isDarkTheme = MutableStateFlow(true)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedArchetype = MutableStateFlow<String?>(null)
    private val _recoItems = MutableStateFlow<List<Recommendation>>(emptyList())
    private val _recoMeta = MutableStateFlow<RecommendationMeta?>(null)
    private val _isLoadingReco = MutableStateFlow(false)
    private val _profile = MutableStateFlow<UserProfile?>(null)
    private val _historyRaw = MutableStateFlow<List<Recommendation>>(emptyList())
    private val _isInitialized = MutableStateFlow(false)

    private val _detailPair = MutableStateFlow<Pair<Character, Recommendation?>?>(null)
    private val _ratingTarget = MutableStateFlow<Character?>(null)
    private val _showAddDialog = MutableStateFlow(false)
    private val _showHistorySheet = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _isSyncingSupabase = MutableStateFlow(false)
    private val _supabaseStatus = MutableStateFlow<String?>(null)

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toasts: SharedFlow<String> = _toasts.asSharedFlow()

    private val sessionFlow = repository.sessionFlow
    private val charactersFlow = repository.observeCharacters()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val eventsFlow = sessionFlow.flatMapLatest { session ->
        val uid = session?.activeUserId
        if (uid != null) repository.observeEvents(uid) else flowOf(emptyList())
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val historyFlow = sessionFlow.flatMapLatest { session ->
        val uid = session?.activeUserId
        if (uid != null) repository.observeHistory(uid, 100) else flowOf(emptyList())
    }

    val uiState: StateFlow<WaifuUiState> = combine(
        combine(_isInitialized, sessionFlow, _activeTab, _isDarkTheme) { init, session, tab, dark ->
            Tuple4(init, session, tab, dark)
        },
        combine(charactersFlow, eventsFlow, _searchQuery, _selectedArchetype) { chars, events, q, arch ->
            Tuple4(chars, buildStates(events), q, arch)
        },
        combine(_recoItems, _recoMeta, _isLoadingReco, _profile) { recs, meta, loading, prof ->
            Tuple4(recs, meta, loading, prof)
        },
        combine(historyFlow, _detailPair, _ratingTarget, _showAddDialog) { hist, detail, rating, add ->
            Tuple4(hist, detail, rating, add)
        },
        combine(_showHistorySheet, _errorMessage, _isSyncingSupabase, _supabaseStatus) { histSheet, err, syncing, status ->
            Tuple4(histSheet, err, syncing, status)
        }
    ) { a, b, c, d, e ->
        val (init, session, tab, dark) = a
        val (chars, states, query, arch) = b
        val (recs, meta, loading, prof) = c
        val (hist, detail, rating, addDialog) = d
        val (histSheet, err, syncing, supaStatus) = e
        val byId = chars.associateBy { it.id }

        val recoUi = recs.mapNotNull { r ->
            byId[r.characterId]?.let { ch ->
                RecommendationUiItem(r, ch, states[ch.id] ?: CharacterState())
            }
        }
        val histUi = hist.mapNotNull { r ->
            byId[r.characterId]?.let { ch ->
                RecommendationUiItem(r, ch, states[ch.id] ?: CharacterState())
            }
        }

        WaifuUiState(
            isInitialized = init,
            session = session,
            activeTab = tab,
            isDarkTheme = dark,
            characters = chars,
            states = states,
            searchQuery = query,
            selectedArchetype = arch,
            recommendations = recoUi,
            recoMeta = meta,
            isLoadingReco = loading,
            profile = prof,
            history = histUi,
            detailCharacter = detail?.first?.let { byId[it.id] ?: it },
            detailRecommendation = detail?.second,
            ratingTarget = rating,
            showAddDialog = addDialog,
            showHistorySheet = histSheet,
            errorMessage = err,
            isSupabaseConfigured = repository.isSupabaseConfigured,
            supabaseUrl = repository.supabaseUrl,
            isSyncingSupabase = syncing,
            supabaseStatus = supaStatus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WaifuUiState()
    )

    private var lastLoadedUserId: String? = null

    init {
        viewModelScope.launch {
            repository.seedIfNeeded()
            _isInitialized.value = true
            if (repository.isSupabaseConfigured) {
                syncSupabase(silent = true)
            }
            sessionFlow.collect { session ->
                val uid = session?.activeUserId
                if (uid != null && uid != lastLoadedUserId) {
                    lastLoadedUserId = uid
                    refreshRecommendations(refresh = false)
                    refreshProfile()
                } else if (uid == null) {
                    lastLoadedUserId = null
                    _recoItems.value = emptyList()
                    _recoMeta.value = null
                    _profile.value = null
                }
            }
        }
    }

    fun signIn(username: String) {
        viewModelScope.launch {
            try {
                repository.signInLocal(username)
            } catch (e: Exception) {
                _toasts.tryEmit("Erreur : ${e.message ?: "inconnue"}")
            }
        }
    }

    fun notifyDiscordStub(message: String) {
        _toasts.tryEmit(message)
    }

    fun syncSupabase(silent: Boolean = false) {
        viewModelScope.launch {
            _isSyncingSupabase.value = true
            when (val res = repository.syncCatalogFromSupabase()) {
                is SupabaseSyncResult.NotConfigured -> {
                    _supabaseStatus.value = "Ajoute SUPABASE_ANON_KEY dans le panneau Secrets."
                    if (!silent) _toasts.tryEmit("Clé SUPABASE_ANON_KEY manquante dans Secrets.")
                }
                is SupabaseSyncResult.Success -> {
                    val msg = if (res.syncedCount > 0) {
                        "${res.syncedCount} personnages synchronisés depuis Supabase."
                    } else {
                        "Connecté à Supabase (table characters vide)."
                    }
                    _supabaseStatus.value = msg
                    if (!silent) _toasts.tryEmit(msg)
                    if (res.syncedCount > 0) refreshRecommendations(refresh = false)
                }
                is SupabaseSyncResult.Error -> {
                    _supabaseStatus.value = "Erreur : ${res.message}"
                    if (!silent) _toasts.tryEmit("Supabase : ${res.message}")
                }
            }
            _isSyncingSupabase.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _activeTab.value = AppTab.RECO
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
        if (tab == AppTab.RECO && _recoItems.value.isEmpty()) {
            refreshRecommendations(refresh = false)
        } else if (tab == AppTab.PROFILE) {
            refreshProfile()
        }
    }

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun selectArchetype(archetype: String?) {
        _selectedArchetype.value = if (_selectedArchetype.value == archetype) null else archetype
    }

    fun refreshRecommendations(refresh: Boolean) {
        val uid = uiState.value.session?.activeUserId ?: return
        viewModelScope.launch {
            _isLoadingReco.value = true
            _errorMessage.value = null
            try {
                val res = repository.recommendations(uid, limit = 20, refresh = refresh)
                _recoItems.value = res.items
                _recoMeta.value = res.meta
            } catch (e: Exception) {
                _errorMessage.value = e.message
                _toasts.tryEmit("Erreur : ${e.message ?: "calcul impossible"}")
            } finally {
                _isLoadingReco.value = false
            }
        }
    }

    fun refreshProfile() {
        val uid = uiState.value.session?.activeUserId ?: return
        viewModelScope.launch {
            try {
                _profile.value = repository.profile(uid)
            } catch (e: Exception) {
                _toasts.tryEmit("Erreur : ${e.message ?: "profil indisponible"}")
            }
        }
    }

    fun toggleFavorite(characterId: String, toastAdded: String, toastRemoved: String, refreshReco: Boolean = false) {
        val uid = uiState.value.session?.activeUserId ?: return
        viewModelScope.launch {
            val nowFav = repository.toggleFavorite(uid, characterId)
            _toasts.tryEmit(if (nowFav) toastAdded else toastRemoved)
            refreshProfile()
            if (refreshReco) refreshRecommendations(refresh = false)
        }
    }

    fun addFavorite(characterId: String, toastMsg: String, refreshReco: Boolean = false) {
        val uid = uiState.value.session?.activeUserId ?: return
        viewModelScope.launch {
            repository.addFavorite(uid, characterId)
            _toasts.tryEmit(toastMsg)
            refreshProfile()
            if (refreshReco) refreshRecommendations(refresh = false)
        }
    }

    fun removeFavorite(characterId: String, toastMsg: String) {
        val uid = uiState.value.session?.activeUserId ?: return
        viewModelScope.launch {
            repository.removeFavorite(uid, characterId)
            _toasts.tryEmit(toastMsg)
            refreshProfile()
        }
    }

    fun rateCharacter(characterId: String, score: Int, toastMsg: String) {
        val uid = uiState.value.session?.activeUserId ?: return
        viewModelScope.launch {
            repository.rate(uid, characterId, score)
            _ratingTarget.value = null
            _toasts.tryEmit(toastMsg)
            refreshProfile()
            refreshRecommendations(refresh = false)
        }
    }

    fun sendFeedback(characterId: String, value: String, toastMsg: String, refreshReco: Boolean = false) {
        val uid = uiState.value.session?.activeUserId ?: return
        viewModelScope.launch {
            repository.feedback(uid, characterId, value)
            _toasts.tryEmit(toastMsg)
            refreshProfile()
            if (refreshReco) refreshRecommendations(refresh = false)
        }
    }

    fun updateTraitWeight(traitKey: String, weight: Double?, toastMsg: String) {
        val uid = uiState.value.session?.activeUserId ?: return
        viewModelScope.launch {
            repository.updateWeight(uid, traitKey, weight)
            _toasts.tryEmit(toastMsg)
            refreshProfile()
            refreshRecommendations(refresh = true)
        }
    }

    fun createCharacter(name: String, desc: String, archetype: String?, imageUrl: String?, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val created = repository.createCharacter(name, desc, archetype, imageUrl)
                _showAddDialog.value = false
                onSuccess(created.name)
                refreshRecommendations(refresh = false)
            } catch (e: Exception) {
                _toasts.tryEmit("Erreur : ${e.message ?: "création impossible"}")
            }
        }
    }

    fun openDetail(character: Character, recommendation: Recommendation? = null) {
        _detailPair.value = character to recommendation
        val uid = uiState.value.session?.activeUserId
        if (uid != null && recommendation != null && recommendation.id.isNotBlank()) {
            viewModelScope.launch { repository.markOpened(uid, recommendation.id) }
        }
    }

    fun closeDetail() {
        _detailPair.value = null
    }

    fun openRating(character: Character) {
        _ratingTarget.value = character
    }

    fun closeRating() {
        _ratingTarget.value = null
    }

    fun setShowAddDialog(show: Boolean) {
        _showAddDialog.value = show
    }

    fun setShowHistorySheet(show: Boolean) {
        _showHistorySheet.value = show
    }

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    class Factory(private val repository: WaifuRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WaifuViewModel(repository) as T
        }
    }
}
