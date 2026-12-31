package com.example.cmu_8230289_8230125_8230178.presentation.collection

import com.example.cmu_8230289_8230125_8230178.domain.model.BirdSpecies
import java.text.Normalizer
private fun String.normalizeText(): String {
    val normalized = Normalizer.normalize(this, Normalizer.Form.NFD)
    return "\\p{InCombiningDiacriticalMarks}+".toRegex().replace(normalized, "").lowercase()
}

data class CollectionUiState(
    val birdsList: List<BirdSpecies> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val selectedRegion: String? = null,
    val selectedType: String? = null,
    val selectedFilterTab: String = "Todas",
    val showRegionTypeFilterSheet: Boolean = false,
    val selectedBird: BirdSpecies? = null
) {
    val discoveredCount: Int
        get() = birdsList.count { it.isDiscovered }

    val totalCount: Int
        get() = birdsList.size

    val availableRegions: List<String>
        get() = listOf("Todas as Regiões") + birdsList.map { it.region }.filter { it.isNotBlank() }.distinct()

    val availableTypes: List<String>
        get() = listOf("Todos os Tipos") + birdsList.map { it.type }.filter { it.isNotBlank() }.distinct()

    val currentSelectedBird: BirdSpecies?
        get() = selectedBird?.let { selected ->
            birdsList.find { it.id == selected.id } ?: selected
        }

    val filteredBirds: List<BirdSpecies>
        get() {
            val normalizedQuery = searchQuery.normalizeText()
            return birdsList.filter { bird ->
                val matchesSearch = normalizedQuery.isBlank() ||
                        bird.name.normalizeText().contains(normalizedQuery) ||
                        bird.scientificName.normalizeText().contains(normalizedQuery)
                val matchesRegion = selectedRegion == null || bird.region == selectedRegion
                val matchesType = selectedType == null || bird.type == selectedType
                val matchesTab = when (selectedFilterTab) {
                    "Encontradas" -> bird.isDiscovered
                    "Não Encontradas" -> !bird.isDiscovered
                    "Favoritos" -> bird.isFavorite
                    else -> true
                }
                matchesSearch && matchesRegion && matchesType && matchesTab
            }
        }
}