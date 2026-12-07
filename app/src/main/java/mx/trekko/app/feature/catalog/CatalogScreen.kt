package mx.trekko.app.feature.catalog

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.trekko.app.common.UiState
import mx.trekko.app.data.fake.DemoData
import mx.trekko.app.data.model.Poi

@Composable
fun CatalogScreen(
    onPoiClick: (String) -> Unit,
    onOpenMap: (() -> Unit)? = null,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CatalogScreenContent(
        uiState = uiState,
        onRetry = viewModel::loadCatalog,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onSelectMunicipality = viewModel::onSelectMunicipality,
        onSelectCategory = viewModel::onSelectCategory,
        onSelectBudget = viewModel::onSelectBudget,
        onSelectSort = viewModel::onSelectSort,
        onClearFilters = viewModel::clearFilters,
        onPoiClick = onPoiClick,
        onOpenMap = onOpenMap
    )
}

@Composable
fun CatalogScreenContent(
    uiState: UiState<CatalogContent>,
    onRetry: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectMunicipality: (String?) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectBudget: (CatalogBudgetFilter) -> Unit,
    onSelectSort: (CatalogSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onPoiClick: (String) -> Unit,
    onOpenMap: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (uiState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Cargando directorio de lugares...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UiState.Empty -> {
                CatalogMessageView(
                    title = "Directorio vacío",
                    description = "Aún no hay lugares publicados para explorar.",
                    actionLabel = "Recargar",
                    onAction = onRetry
                )
            }

            is UiState.Error -> {
                CatalogMessageView(
                    title = "No se pudo cargar el directorio",
                    description = uiState.message,
                    actionLabel = "Reintentar",
                    onAction = onRetry
                )
            }

            is UiState.Success -> {
                val content = uiState.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Directorio",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${content.pois.size} lugares encontrados",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (onOpenMap != null) {
                                OutlinedButton(
                                    onClick = onOpenMap,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Place,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Mapa")
                                }
                            }
                        }
                    }

                    item(key = "search") {
                        OutlinedTextField(
                            value = content.searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            placeholder = { Text("Buscar por nombre, pueblo o actividad...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Buscar"
                                )
                            },
                            trailingIcon = {
                                if (content.searchQuery.isNotBlank()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Limpiar búsqueda"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    if (content.municipalities.isNotEmpty()) {
                        item(key = "municipalities") {
                            FilterRowSection(title = "Municipio") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item(key = "mun_all") {
                                        FilterChip(
                                            selected = content.selectedMunicipalityId == null,
                                            onClick = { onSelectMunicipality(null) },
                                            label = { Text("Todos") }
                                        )
                                    }
                                    items(content.municipalities, key = { it.id }) { municipality ->
                                        FilterChip(
                                            selected = content.selectedMunicipalityId == municipality.id,
                                            onClick = { onSelectMunicipality(municipality.id) },
                                            label = { Text(municipality.nombre) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (content.categories.isNotEmpty()) {
                        item(key = "categories") {
                            FilterRowSection(title = "Categoría") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item(key = "cat_all") {
                                        FilterChip(
                                            selected = content.selectedCategoryId == null,
                                            onClick = { onSelectCategory(null) },
                                            label = { Text("Todas") }
                                        )
                                    }
                                    items(content.categories, key = { it.id }) { category ->
                                        FilterChip(
                                            selected = content.selectedCategoryId == category.id,
                                            onClick = { onSelectCategory(category.id) },
                                            label = { Text(category.nombre) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "budget") {
                        FilterRowSection(title = "Presupuesto") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(CatalogBudgetFilter.entries, key = { it.name }) { budget ->
                                    FilterChip(
                                        selected = content.budgetFilter == budget,
                                        onClick = { onSelectBudget(budget) },
                                        label = { Text(budget.label) }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "sort") {
                        FilterRowSection(title = "Ordenar por") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(CatalogSortOption.entries, key = { it.name }) { option ->
                                    FilterChip(
                                        selected = content.sortOption == option,
                                        onClick = { onSelectSort(option) },
                                        label = { Text(option.label) }
                                    )
                                }
                            }
                        }
                    }

                    if (content.pois.isEmpty()) {
                        item(key = "no_matches") {
                            CatalogMessageView(
                                title = "Sin coincidencias",
                                description = "Prueba cambiando el municipio, categoría o presupuesto máximo.",
                                actionLabel = "Limpiar filtros",
                                onAction = onClearFilters,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    } else {
                        items(content.pois, key = { it.id }) { poi ->
                            CatalogPoiCard(
                                poi = poi,
                                categoryLabel = content.categoryNames[poi.categoriaId]
                                    ?: poi.categoriaId,
                                municipalityLabel = content.municipalityNames[poi.municipioId]
                                    ?: poi.municipioId,
                                onClick = { onPoiClick(poi.id) },
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRowSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        content()
    }
}

@Composable
private fun CatalogPoiCard(
    poi: Poi,
    categoryLabel: String,
    municipalityLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (poi.calificacion > 0.0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Calificación",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = String.format("%.1f", poi.calificacion),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Text(
                text = poi.nombre,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = municipalityLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = poi.descripcion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = PoiContactHelper.formatPoiCost(poi.costo, poi.unidadCosto),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = PoiContactHelper.formatPoiDuration(poi),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CatalogMessageView(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onAction,
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(actionLabel)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CatalogScreenPreview() {
    MaterialTheme {
        CatalogScreenContent(
            uiState = UiState.Success(
                CatalogContent(
                    municipalities = DemoData.municipalities,
                    categories = DemoData.categories,
                    pois = DemoData.pois.take(4),
                    categoryNames = DemoData.categories.associate { it.id to it.nombre },
                    municipalityNames = DemoData.municipalities.associate { it.id to it.nombre }
                )
            ),
            onRetry = {},
            onSearchQueryChange = {},
            onSelectMunicipality = {},
            onSelectCategory = {},
            onSelectBudget = {},
            onSelectSort = {},
            onClearFilters = {},
            onPoiClick = {},
            onOpenMap = {}
        )
    }
}