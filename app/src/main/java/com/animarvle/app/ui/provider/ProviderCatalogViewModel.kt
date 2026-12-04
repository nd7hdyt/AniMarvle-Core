package com.animarvle.app.ui.provider

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.animarvle.app.data.MetadataRepository
import com.animarvle.app.domain.MediaUi
import com.animarvle.app.ui.home.Media
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class CatalogSort {
    POPULAR, NEWEST, TOP_RATED
}

data class ProviderConfig(
    val isAnimeOnly: Boolean,
    val tmdbProviderId: String?,
    val region: String = "US"
)

class ProviderCatalogViewModel(
    private val repo: MetadataRepository,
    val providerName: String,
    customProviderId: String? = null,
    customRegion: String? = null,
) : ViewModel() {

    val config = if (!customProviderId.isNullOrBlank() && customProviderId != "0") {
        ProviderConfig(
            isAnimeOnly = providerName.contains("crunchyroll", ignoreCase = true),
            tmdbProviderId = customProviderId,
            region = if (!customRegion.isNullOrBlank()) customRegion else "US"
        )
    } else {
        getProviderConfig(providerName)
    }

    private val _currentCategory = MutableStateFlow("MOVIE")
    val currentCategory: StateFlow<String> = _currentCategory.asStateFlow()

    private val _currentSort = MutableStateFlow(CatalogSort.POPULAR)
    val currentSort: StateFlow<CatalogSort> = _currentSort.asStateFlow()

    private val _catalogState = MutableStateFlow<List<Media>>(emptyList())
    val catalogState: StateFlow<List<Media>> = _catalogState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadCatalog()
    }

    private var currentPage = 1
    private var canLoadMore = true
    private var isLoadingMore = false

    fun setCategory(category: String) {
        if (_currentCategory.value != category) {
            _currentCategory.value = category
            currentPage = 1
            canLoadMore = true
            loadCatalog()
        }
    }

    fun setSort(sort: CatalogSort) {
        if (_currentSort.value != sort) {
            _currentSort.value = sort
            currentPage = 1
            canLoadMore = true
            loadCatalog()
        }
    }

    private fun loadCatalog() {
        viewModelScope.launch {
            _isLoading.value = true
            currentPage = 1
            canLoadMore = true
            val category = _currentCategory.value
            val sort = _currentSort.value

            val rawList: List<MediaUi> = runCatching {
                val p1 = fetchCatalogPage(category, sort, 1)
                val p2 = if (p1.isNotEmpty()) fetchCatalogPage(category, sort, 2) else emptyList()
                (p1 + p2).distinctBy { it.id }
            }.getOrDefault(emptyList())

            currentPage = if (rawList.size > 20) 2 else 1
            if (rawList.size < 20) {
                canLoadMore = false
            }

            val sortedRaw = if (sort == CatalogSort.TOP_RATED) {
                rawList.sortedByDescending { it.score ?: 0.0 }
            } else {
                rawList
            }

            _catalogState.value = mapToMedia(sortedRaw, category, sort)
            _isLoading.value = false
        }
    }

    fun loadMore() {
        if (_isLoading.value || isLoadingMore || !canLoadMore) return
        val currentItems = _catalogState.value
        if (currentItems.isEmpty()) return

        isLoadingMore = true
        val nextPage = currentPage + 1
        viewModelScope.launch {
            val category = _currentCategory.value
            val sort = _currentSort.value
            val newRaw = runCatching {
                fetchCatalogPage(category, sort, nextPage)
            }.getOrDefault(emptyList())

            if (newRaw.isEmpty()) {
                canLoadMore = false
            } else {
                val existingIds = currentItems.mapNotNull { it.originalId }.toSet()
                val unique = newRaw.filter { it.id !in existingIds }
                if (unique.isEmpty() && newRaw.size < 5) {
                    canLoadMore = false
                } else {
                    val sortedUnique = if (sort == CatalogSort.TOP_RATED) {
                        unique.sortedByDescending { it.score ?: 0.0 }
                    } else {
                        unique
                    }
                    val mapped = mapToMedia(sortedUnique, category, sort, startIndex = currentItems.size)
                    _catalogState.value = currentItems + mapped
                    currentPage = nextPage
                }
            }
            isLoadingMore = false
        }
    }

    private suspend fun fetchCatalogPage(category: String, sort: CatalogSort, page: Int): List<MediaUi> {
        val tmdbSort = when (sort) {
            CatalogSort.POPULAR -> "popularity.desc"
            CatalogSort.NEWEST -> if (category == "MOVIE") "primary_release_date.desc" else "first_air_date.desc"
            CatalogSort.TOP_RATED -> "popularity.desc"
        }

        return if (config.isAnimeOnly) {
            when (category) {
                "MOVIE" -> {
                    val movies = repo.discoverProviderCatalog(
                        type = "movie",
                        withGenres = "16",
                        withOriginalLanguage = "ja",
                        sortBy = tmdbSort,
                        page = page
                    )
                    if (movies.isNotEmpty()) movies
                    else if (page == 1) repo.popularMovies().filter { it.format?.contains("MOVIE", ignoreCase = true) == true }
                    else emptyList()
                }
                "SERIES" -> {
                    val series = repo.discoverProviderCatalog(
                        type = "tv",
                        withGenres = "16",
                        withOriginalLanguage = "ja",
                        sortBy = tmdbSort,
                        page = page
                    )
                    if (series.isNotEmpty()) series
                    else if (page == 1) repo.allTimePopular()
                    else emptyList()
                }
                else -> { // "ANIME"
                    val tv = repo.discoverProviderCatalog(
                        type = "tv",
                        withGenres = "16",
                        withOriginalLanguage = "ja",
                        sortBy = tmdbSort,
                        page = page
                    )
                    val mov = repo.discoverProviderCatalog(
                        type = "movie",
                        withGenres = "16",
                        withOriginalLanguage = "ja",
                        sortBy = tmdbSort,
                        page = page
                    )
                    val combined = (tv + mov).distinctBy { it.id }
                    if (combined.isNotEmpty()) combined
                    else if (page == 1) {
                        when (sort) {
                            CatalogSort.POPULAR -> repo.allTimePopular()
                            CatalogSort.NEWEST -> repo.popularThisSeason().ifEmpty { repo.trending() }
                            CatalogSort.TOP_RATED -> repo.topRated().ifEmpty { repo.allTimePopular() }
                        }
                    } else emptyList()
                }
            }
        } else {
            when (category) {
                "MOVIE" -> {
                    val movies = repo.discoverProviderCatalog(
                        type = "movie",
                        watchProviders = config.tmdbProviderId,
                        watchRegion = config.region,
                        sortBy = tmdbSort,
                        page = page
                    )
                    if (movies.isNotEmpty()) movies
                    else if (page == 1 && config.tmdbProviderId == null) repo.tmdbPopularMovies()
                    else emptyList()
                }
                "SERIES" -> {
                    val series = repo.discoverProviderCatalog(
                        type = "tv",
                        watchProviders = config.tmdbProviderId,
                        watchRegion = config.region,
                        sortBy = tmdbSort,
                        page = page
                    )
                    if (series.isNotEmpty()) series
                    else if (page == 1 && config.tmdbProviderId == null) repo.tmdbPopularTv()
                    else emptyList()
                }
                else -> { // "ANIME"
                    if (config.tmdbProviderId != null) {
                        val tv = repo.discoverProviderCatalog(
                            type = "tv",
                            watchProviders = config.tmdbProviderId,
                            watchRegion = config.region,
                            withGenres = "16",
                            withOriginalLanguage = "ja",
                            sortBy = tmdbSort,
                            page = page
                        )
                        val mov = repo.discoverProviderCatalog(
                            type = "movie",
                            watchProviders = config.tmdbProviderId,
                            watchRegion = config.region,
                            withGenres = "16",
                            withOriginalLanguage = "ja",
                            sortBy = tmdbSort,
                            page = page
                        )
                        val combined = (tv + mov).distinctBy { it.id }
                        if (combined.isNotEmpty()) combined
                        else if (page == 1) {
                            when (sort) {
                                CatalogSort.POPULAR -> repo.allTimePopular()
                                CatalogSort.NEWEST -> repo.popularThisSeason().ifEmpty { repo.trending() }
                                CatalogSort.TOP_RATED -> repo.topRated().ifEmpty { repo.allTimePopular() }
                            }
                        } else emptyList()
                    } else {
                        if (page == 1) {
                            when (sort) {
                                CatalogSort.POPULAR -> repo.allTimePopular()
                                CatalogSort.NEWEST -> repo.popularThisSeason().ifEmpty { repo.trending() }
                                CatalogSort.TOP_RATED -> repo.topRated().ifEmpty { repo.allTimePopular() }
                            }
                        } else emptyList()
                    }
                }
            }
        }
    }

    private fun mapToMedia(rawList: List<MediaUi>, category: String, sort: CatalogSort, startIndex: Int = 0): List<Media> {
        return rawList.mapIndexed { index, item ->
            val isMovie = category == "MOVIE" || item.format?.contains("MOVIE", ignoreCase = true) == true
            val isSeries = category == "SERIES" || item.format?.contains("TV", ignoreCase = true) == true
            val isAnimeContent = category == "ANIME" || com.animarvle.app.data.MetadataRepository.isAnimeMedia(item)
            val type = if (item.isTmdb) {
                if (isMovie) "MOVIE" else "TV"
            } else {
                if (isMovie) "MOVIE" else (if (isSeries) "TV" else "ANIME")
            }

            val tags = mutableListOf<String>()
            if (isAnimeContent) tags.add("ANIME")
            else if (isMovie) tags.add("MOVIE")
            else if (isSeries) tags.add("SERIES")
            else tags.add("ANIME")

            val globalIndex = startIndex + index
            // Add MULTI badge for multi-audio/quality (alternating or high rated)
            if (globalIndex % 2 == 0 || (item.score ?: 0.0) >= 8.2) {
                tags.add("MULTI")
            }
            // Add NEW badge for recent releases (year >= 2024 or top results in NEWEST)
            if ((item.year ?: 0) >= 2024 || (sort == CatalogSort.NEWEST && globalIndex < 4)) {
                tags.add("NEW")
            }

            Media(
                id = item.id.toString(),
                title = item.title,
                posterUrl = item.coverUrl.orEmpty(),
                backdropUrl = item.bannerUrl ?: item.coverUrl,
                year = item.year?.toString(),
                score = item.score,
                tags = tags,
                mediaType = type,
                originalId = item.id,
                isTmdb = item.isTmdb,
                isAnime = isAnimeContent,
            )
        }
    }

    private fun getProviderConfig(providerName: String): ProviderConfig {
        val clean = providerName.trim().lowercase()
        return when {
            clean.contains("crunchyroll") -> ProviderConfig(
                isAnimeOnly = true,
                tmdbProviderId = "283",
                region = "US"
            )
            clean.contains("netflix") -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = "8",
                region = "US"
            )
            clean.contains("prime") -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = "9|119",
                region = "US"
            )
            clean.contains("disney") -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = "337",
                region = "US"
            )
            clean.contains("apple") -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = "350",
                region = "US"
            )
            clean.contains("sony") -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = "237",
                region = "IN"
            )
            clean.contains("hotstar") -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = "122|337",
                region = "IN"
            )
            clean.contains("max") || clean.contains("hbo") -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = "1899|384",
                region = "US"
            )
            clean.contains("hulu") -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = "15",
                region = "US"
            )
            clean.contains("paramount") -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = "531",
                region = "US"
            )
            else -> ProviderConfig(
                isAnimeOnly = false,
                tmdbProviderId = null,
                region = "US"
            )
        }
    }

    class Factory(
        private val repo: MetadataRepository,
        private val providerName: String,
        private val providerId: String? = null,
        private val providerRegion: String? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProviderCatalogViewModel(repo, providerName, providerId, providerRegion) as T
        }
    }
}
