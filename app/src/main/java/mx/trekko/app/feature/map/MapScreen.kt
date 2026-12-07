package mx.trekko.app.feature.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import kotlinx.coroutines.launch
import mx.trekko.app.common.UiState
import mx.trekko.app.data.fake.DemoData
import mx.trekko.app.data.model.Poi
import mx.trekko.app.feature.catalog.PoiContactHelper

@Composable
fun MapScreen(
    onBack: () -> Unit,
    onPoiClick: (String) -> Unit = {},
    viewModel: MapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    MapScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRetry = viewModel::loadMap,
        onSelectMunicipality = viewModel::onSelectMunicipality,
        onSelectCategory = viewModel::onSelectCategory,
        onClearFilters = viewModel::clearFilters,
        onSelectPin = viewModel::onSelectPin,
        onOpenPoiDetail = onPoiClick,
        onOpenExternalMaps = { poi ->
            val opened = PoiContactHelper.openInMaps(context, poi)
            if (!opened) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("No hay una app de mapas disponible en este dispositivo.")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreenContent(
    uiState: UiState<MapContent>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectMunicipality: (String?) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onSelectPin: (String) -> Unit,
    onOpenPoiDetail: (String) -> Unit,
    onOpenExternalMaps: (Poi) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Mapa de destinos") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        when (uiState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Empty, is UiState.Error -> {
                val message = (uiState as? UiState.Error)?.message
                    ?: "No hay ubicaciones publicadas para mostrar en el mapa."
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Sin puntos en el mapa",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onRetry, shape = RoundedCornerShape(12.dp)) {
                        Text("Reintentar")
                    }
                }
            }

            is UiState.Success -> {
                val content = uiState.data
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!content.isNativeMapEnabled) {
                        item(key = "local_mode_banner") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Vista de coordenadas locales activa (MAP_ENABLED = false). Puedes abrir cualquier punto en Google Maps.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (content.municipalities.isNotEmpty()) {
                        item(key = "map_municipalities") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "mun_all") {
                                    FilterChip(
                                        selected = content.selectedMunicipalityId == null,
                                        onClick = { onSelectMunicipality(null) },
                                        label = { Text("Todos los municipios") }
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

                    if (content.categories.isNotEmpty()) {
                        item(key = "map_categories") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "cat_all") {
                                    FilterChip(
                                        selected = content.selectedCategoryId == null,
                                        onClick = { onSelectCategory(null) },
                                        label = { Text("Todas las categorías") }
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

                    if (content.pins.isEmpty()) {
                        item(key = "empty_map_filters") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Sin destinos en esta zona",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Limpia los filtros para ver todos los lugares de Aguascalientes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = onClearFilters, shape = RoundedCornerShape(12.dp)) {
                                    Text("Limpiar filtros")
                                }
                            }
                        }
                    } else {
                        item(key = "map_canvas") {
                            InteractiveCoordinateMap(
                                pins = content.pins,
                                selectedPinId = content.selectedPin?.poi?.id,
                                onSelectPin = onSelectPin,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                            )
                        }

                        content.selectedPin?.let { pin ->
                            item(key = "selected_pin_card") {
                                SelectedPinCard(
                                    pin = pin,
                                    onOpenDetail = { onOpenPoiDetail(pin.poi.id) },
                                    onOpenExternalMaps = { onOpenExternalMaps(pin.poi) },
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }

                        item(key = "pins_list_header") {
                            Text(
                                text = "Puntos visibles (${content.pins.size})",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }

                        items(content.pins, key = { it.poi.id }) { pin ->
                            val isSelected = pin.poi.id == content.selectedPin?.poi?.id
                            Card(
                                onClick = { onSelectPin(pin.poi.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pin.poi.nombre,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${pin.municipalityName} · ${pin.categoryName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = PoiContactHelper.formatPoiCost(
                                            pin.poi.costo,
                                            pin.poi.unidadCosto
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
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
private fun InteractiveCoordinateMap(
    pins: List<MapPinUi>,
    selectedPinId: String?,
    onSelectPin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = modifier.height(270.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = maxWidth
            val canvasHeight = maxHeight

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = 5
                val rows = 4
                for (i in 1 until cols) {
                    val x = size.width * (i / cols.toFloat())
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.5f
                    )
                }
                for (j in 1 until rows) {
                    val y = size.height * (j / rows.toFloat())
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            ) {
                Text(
                    text = "N",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            pins.forEach { pin ->
                val isSelected = pin.poi.id == selectedPinId
                val pinSize = if (isSelected) 38.dp else 30.dp
                val xOffset = (canvasWidth * pin.normalizedX) - (pinSize / 2)
                val yOffset = (canvasHeight * pin.normalizedY) - (pinSize / 2)

                Surface(
                    modifier = Modifier
                        .offset(x = xOffset, y = yOffset)
                        .size(pinSize)
                        .clickable { onSelectPin(pin.poi.id) },
                    shape = CircleShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    shadowElevation = if (isSelected) 6.dp else 2.dp,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = pin.poi.nombre,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(if (isSelected) 22.dp else 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedPinCard(
    pin: MapPinUi,
    onOpenDetail: () -> Unit,
    onOpenExternalMaps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val poi = pin.poi
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pin.categoryName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (poi.calificacion > 0.0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f", poi.calificacion),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Text(
                text = poi.nombre,
                style = MaterialTheme.typography.titleMedium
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
                    text = "${pin.municipalityName} · " +
                            String.format(Locale.US, "%.4f, %.4f", poi.latitud, poi.longitud),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenDetail,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Ver ficha")
                }
                OutlinedButton(
                    onClick = onOpenExternalMaps,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cómo llegar")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MapScreenPreview() {
    val pins = MapViewModel.projectPins(
        pois = DemoData.pois.take(6),
        categoryNames = DemoData.categories.associate { it.id to it.nombre },
        municipalityNames = DemoData.municipalities.associate { it.id to it.nombre }
    )
    MaterialTheme {
        MapScreenContent(
            uiState = UiState.Success(
                MapContent(
                    isNativeMapEnabled = false,
                    municipalities = DemoData.municipalities,
                    categories = DemoData.categories,
                    pins = pins,
                    selectedPinId = pins.firstOrNull()?.poi?.id
                )
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onRetry = {},
            onSelectMunicipality = {},
            onSelectCategory = {},
            onClearFilters = {},
            onSelectPin = {},
            onOpenPoiDetail = {},
            onOpenExternalMaps = {}
        )
    }
}