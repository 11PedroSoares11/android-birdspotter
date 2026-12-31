package com.example.cmu_8230289_8230125_8230178.presentation.collection

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.domain.model.BirdSpecies
import com.example.cmu_8230289_8230125_8230178.presentation.collection.birdCard.BirdDetailsScreen
import com.example.cmu_8230289_8230125_8230178.ui.adaptive.isTabletDevice

@Composable
fun CollectionScreen(
    viewModel: CollectionViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentSelectedBird = remember(uiState.selectedBird, uiState.birdsList) {
        uiState.selectedBird?.let { selected ->
            uiState.birdsList.find { it.id == selected.id } ?: selected
        }
    }

    if (currentSelectedBird != null) {
        BirdDetailsScreen(
            bird = currentSelectedBird,
            onBackClick = {
                viewModel.onEvent(CollectionEvent.BirdSelected(null))
            },
            onToggleFavorite = {
                viewModel.onEvent(
                    CollectionEvent.ToggleFavorite(
                        currentSelectedBird.id,
                        currentSelectedBird.isFavorite
                    )
                )
            }
        )
        return
    }

    CollectionContent(
        uiState = uiState,
        onSearchQueryChanged = {
            viewModel.onEvent(CollectionEvent.SearchQueryChanged(it))
        },
        onSetFilterSheetVisible = {
            viewModel.onEvent(CollectionEvent.SetFilterSheetVisible(it))
        },
        onFilterTabSelected = {
            viewModel.onEvent(CollectionEvent.FilterTabSelected(it))
        },
        onBirdClick = {
            viewModel.onEvent(CollectionEvent.BirdSelected(it))
        },
        onToggleFavorite = { id, isFav ->
            viewModel.onEvent(CollectionEvent.ToggleFavorite(id, isFav))
        },
        onFiltersUpdated = { reg, type ->
            viewModel.onEvent(CollectionEvent.FiltersUpdated(reg, type))
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionContent(
    uiState: CollectionUiState,
    onSearchQueryChanged: (String) -> Unit,
    onSetFilterSheetVisible: (Boolean) -> Unit,
    onFilterTabSelected: (String) -> Unit,
    onBirdClick: (BirdSpecies) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onFiltersUpdated: (String?, String?) -> Unit
) {
    val isTablet = isTabletDevice()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isTablet) 24.dp else 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.collection_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "${uiState.discoveredCount}/${uiState.totalCount}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    label = {
                        Text(stringResource(R.string.collection_search_placeholder))
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSetFilterSheetVisible(true)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filtros de Região e Tipo",
                                tint = if (
                                    uiState.selectedRegion != null ||
                                    uiState.selectedType != null
                                ) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedFilterTab == "Encontradas",
                        onClick = {
                            onFilterTabSelected("Encontradas")
                        },
                        label = {
                            Text(stringResource(R.string.collection_discovered))
                        }
                    )

                    FilterChip(
                        selected = uiState.selectedFilterTab == "Não Encontradas",
                        onClick = {
                            onFilterTabSelected("Não Encontradas")
                        },
                        label = {
                            Text(stringResource(R.string.collection_not_discovered))
                        }
                    )

                    FilterChip(
                        selected = uiState.selectedFilterTab == "Favoritos",
                        onClick = {
                            onFilterTabSelected("Favoritos")
                        },
                        label = {
                            Text("${stringResource(R.string.collection_favorites)} ⭐")
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isTablet) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 260.dp),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        gridItems(
                            items = uiState.filteredBirds,
                            key = { it.id }
                        ) { bird ->
                            BirdItemCard(
                                bird = bird,
                                onBirdClick = {
                                    onBirdClick(bird)
                                },
                                onToggleFavorite = {
                                    onToggleFavorite(bird.id, bird.isFavorite)
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = uiState.filteredBirds,
                            key = { it.id }
                        ) { bird ->
                            BirdItemCard(
                                bird = bird,
                                onBirdClick = {
                                    onBirdClick(bird)
                                },
                                onToggleFavorite = {
                                    onToggleFavorite(bird.id, bird.isFavorite)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (uiState.showRegionTypeFilterSheet) {
            val allRegionsText = stringResource(R.string.filter_all_regions)
            val allTypesText = stringResource(R.string.filter_all_types)

            ModalBottomSheet(
                onDismissRequest = {
                    onSetFilterSheetVisible(false)
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.filter_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        stringResource(R.string.filter_region_label),
                        fontWeight = FontWeight.SemiBold
                    )

                    var regExpanded by remember {
                        mutableStateOf(false)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                regExpanded = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(uiState.selectedRegion ?: allRegionsText)
                        }

                        DropdownMenu(
                            expanded = regExpanded,
                            onDismissRequest = {
                                regExpanded = false
                            }
                        ) {
                            uiState.availableRegions.forEach { region ->
                                val displayRegion =
                                    if (region == "Todas as Regiões") {
                                        allRegionsText
                                    } else {
                                        region
                                    }

                                DropdownMenuItem(
                                    text = {
                                        Text(displayRegion)
                                    },
                                    onClick = {
                                        val newReg =
                                            if (
                                                region == "Todas as Regiões" ||
                                                region == allRegionsText
                                            ) {
                                                null
                                            } else {
                                                region
                                            }

                                        onFiltersUpdated(
                                            newReg,
                                            uiState.selectedType
                                        )

                                        regExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        stringResource(R.string.filter_type_label),
                        fontWeight = FontWeight.SemiBold
                    )

                    var typeExpanded by remember {
                        mutableStateOf(false)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                typeExpanded = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(uiState.selectedType ?: allTypesText)
                        }

                        DropdownMenu(
                            expanded = typeExpanded,
                            onDismissRequest = {
                                typeExpanded = false
                            }
                        ) {
                            uiState.availableTypes.forEach { type ->
                                val displayType =
                                    if (type == "Todos os Tipos") {
                                        allTypesText
                                    } else {
                                        type
                                    }

                                DropdownMenuItem(
                                    text = {
                                        Text(displayType)
                                    },
                                    onClick = {
                                        val newType =
                                            if (
                                                type == "Todos os Tipos" ||
                                                type == allTypesText
                                            ) {
                                                null
                                            } else {
                                                type
                                            }

                                        onFiltersUpdated(
                                            uiState.selectedRegion,
                                            newType
                                        )

                                        typeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            onSetFilterSheetVisible(false)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.btn_apply_filters))
                    }
                }
            }
        }
    }
}

@Composable
fun BirdItemCard(
    bird: BirdSpecies,
    onBirdClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onBirdClick()
            }
            .alpha(if (bird.isDiscovered) 1f else 0.6f),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (bird.isDiscovered) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Descoberta",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = bird.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = bird.scientificName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite
            ) {
                Icon(
                    imageVector = if (bird.isFavorite) {
                        Icons.Default.Star
                    } else {
                        Icons.Outlined.StarBorder
                    },
                    contentDescription = "Favorito",
                    tint = if (bird.isFavorite) {
                        Color(0xFFFFC107)
                    } else {
                        Color.Gray
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Coleção - Modo Claro")
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Coleção - Modo Escuro"
)
@Composable
fun CollectionScreenPreview() {
    val mockBirds = listOf(
        BirdSpecies(
            id = "1",
            name = "Poupa",
            scientificName = "Upupa epops",
            isDiscovered = true,
            isFavorite = true
        ),
        BirdSpecies(
            id = "2",
            name = "Melro-preto",
            scientificName = "Turdus merula",
            isDiscovered = true,
            isFavorite = false
        ),
        BirdSpecies(
            id = "3",
            name = "Águia-real",
            scientificName = "Aquila chrysaetos",
            isDiscovered = false,
            isFavorite = false
        )
    )

    MaterialTheme {
        CollectionContent(
            uiState = CollectionUiState(
                birdsList = mockBirds,
                isLoading = false,
                selectedFilterTab = "Encontradas"
            ),
            onSearchQueryChanged = {},
            onSetFilterSheetVisible = {},
            onFilterTabSelected = {},
            onBirdClick = {},
            onToggleFavorite = { _, _ -> },
            onFiltersUpdated = { _, _ -> }
        )
    }
}