package com.example.cmu_8230289_8230125_8230178.presentation.collection

import com.example.cmu_8230289_8230125_8230178.domain.model.BirdSpecies
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Testes unitários puros (sem mocks) à lógica do CollectionUiState:
 * contagens, listas de filtros e filtragem insensível a acentos/maiúsculas.
 */
class CollectionUiStateTest {

    private val aguia = BirdSpecies(
        id = "1", name = "Águia-real", scientificName = "Aquila chrysaetos",
        region = "Norte", type = "Rapina", isDiscovered = true, isFavorite = true
    )
    private val pardal = BirdSpecies(
        id = "2", name = "Pardal", scientificName = "Passer domesticus",
        region = "Sul", type = "Passeriforme", isDiscovered = false
    )
    private val melro = BirdSpecies(
        id = "3", name = "Melro-preto", scientificName = "Turdus merula",
        region = "Norte", type = "Passeriforme", isDiscovered = true
    )
    private val macarico = BirdSpecies(
        id = "4", name = "Maçarico-real", scientificName = "Numenius arquata",
        region = "", type = "", isDiscovered = false, isFavorite = true
    )

    private val birds = listOf(aguia, pardal, melro, macarico)

    private fun state(
        query: String = "",
        region: String? = null,
        type: String? = null,
        tab: String = "Todas"
    ) = CollectionUiState(
        birdsList = birds,
        isLoading = false,
        searchQuery = query,
        selectedRegion = region,
        selectedType = type,
        selectedFilterTab = tab
    )

    private fun CollectionUiState.ids() = filteredBirds.map { it.id }

    @Test
    fun defaultState_IsLoadingWithNoBirds() {
        val state = CollectionUiState()
        assertThat(state.isLoading).isTrue()
        assertThat(state.birdsList).isEmpty()
        assertThat(state.filteredBirds).isEmpty()
        assertThat(state.selectedFilterTab).isEqualTo("Todas")
    }

    @Test
    fun counts_DiscoveredAndTotal() {
        val state = state()
        assertThat(state.discoveredCount).isEqualTo(2)
        assertThat(state.totalCount).isEqualTo(4)
    }

    @Test
    fun counts_EmptyList_AreZero() {
        val state = CollectionUiState(birdsList = emptyList(), isLoading = false)
        assertThat(state.discoveredCount).isEqualTo(0)
        assertThat(state.totalCount).isEqualTo(0)
    }

    @Test
    fun availableRegions_StartsWithAllOption_IsDistinctAndSkipsBlank() {
        assertThat(state().availableRegions)
            .containsExactly("Todas as Regiões", "Norte", "Sul").inOrder()
    }

    @Test
    fun availableTypes_StartsWithAllOption_IsDistinctAndSkipsBlank() {
        assertThat(state().availableTypes)
            .containsExactly("Todos os Tipos", "Rapina", "Passeriforme").inOrder()
    }

    @Test
    fun availableFilters_EmptyList_OnlyContainAllOption() {
        val empty = CollectionUiState(birdsList = emptyList())
        assertThat(empty.availableRegions).containsExactly("Todas as Regiões")
        assertThat(empty.availableTypes).containsExactly("Todos os Tipos")
    }

    @Test
    fun search_BlankQuery_ReturnsAllBirds() {
        assertThat(state(query = "").ids()).containsExactly("1", "2", "3", "4").inOrder()
        assertThat(state(query = "   ").ids()).hasSize(4)
    }

    @Test
    fun search_IgnoresAccents() {
        assertThat(state(query = "aguia").ids()).containsExactly("1")
    }

    @Test
    fun search_IgnoresCedilla() {
        assertThat(state(query = "macarico").ids()).containsExactly("4")
    }

    @Test
    fun search_IgnoresUpperCase() {
        assertThat(state(query = "PARDAL").ids()).containsExactly("2")
    }

    @Test
    fun search_QueryWithAccents_MatchesNameWithoutAccents() {
        assertThat(state(query = "Águia").ids()).containsExactly("1")
    }

    @Test
    fun search_MatchesScientificName() {
        assertThat(state(query = "turdus").ids()).containsExactly("3")
    }

    @Test
    fun search_MatchesPartOfName() {
        assertThat(state(query = "real").ids()).containsExactly("1", "4").inOrder()
    }

    @Test
    fun search_NoMatch_ReturnsEmptyList() {
        assertThat(state(query = "dinossauro").ids()).isEmpty()
    }

    @Test
    fun tab_Todas_ReturnsEverything() {
        assertThat(state(tab = "Todas").ids()).hasSize(4)
    }

    @Test
    fun tab_Encontradas_ReturnsOnlyDiscovered() {
        assertThat(state(tab = "Encontradas").ids()).containsExactly("1", "3")
    }

    @Test
    fun tab_NaoEncontradas_ReturnsOnlyUndiscovered() {
        assertThat(state(tab = "Não Encontradas").ids()).containsExactly("2", "4")
    }

    @Test
    fun tab_Favoritos_ReturnsOnlyFavorites() {
        assertThat(state(tab = "Favoritos").ids()).containsExactly("1", "4")
    }

    @Test
    fun tab_Unknown_BehavesLikeTodas() {
        assertThat(state(tab = "qualquer coisa").ids()).hasSize(4)
    }

    @Test
    fun region_FiltersByExactRegion() {
        assertThat(state(region = "Norte").ids()).containsExactly("1", "3")
    }

    @Test
    fun type_FiltersByExactType() {
        assertThat(state(type = "Passeriforme").ids()).containsExactly("2", "3")
    }

    @Test
    fun regionAndType_AreCombinedWithAnd() {
        assertThat(state(region = "Norte", type = "Passeriforme").ids()).containsExactly("3")
    }

    @Test
    fun regionThatDoesNotExist_ReturnsEmptyList() {
        assertThat(state(region = "Atlântida").ids()).isEmpty()
    }

    @Test
    fun searchRegionAndTab_AreAllApplied() {
        val result = state(query = "real", region = "Norte", tab = "Favoritos").ids()
        assertThat(result).containsExactly("1")
    }

    @Test
    fun searchAndTab_CanProduceEmptyResult() {
        assertThat(state(query = "pardal", tab = "Encontradas").ids()).isEmpty()
    }

    @Test
    fun currentSelectedBird_NoSelection_IsNull() {
        assertThat(state().currentSelectedBird).isNull()
    }

    @Test
    fun currentSelectedBird_ReturnsFreshCopyFromList() {
        val staleSelection = aguia.copy(isFavorite = false, sightingsCount = 0)
        val fresh = aguia.copy(isFavorite = true, sightingsCount = 7)
        val state = CollectionUiState(birdsList = listOf(fresh, pardal), selectedBird = staleSelection)

        assertThat(state.currentSelectedBird).isEqualTo(fresh)
    }

    @Test
    fun currentSelectedBird_NotInList_FallsBackToSelectedBird() {
        val orphan = aguia.copy(id = "999")
        val state = CollectionUiState(birdsList = listOf(pardal), selectedBird = orphan)

        assertThat(state.currentSelectedBird).isEqualTo(orphan)
    }
}