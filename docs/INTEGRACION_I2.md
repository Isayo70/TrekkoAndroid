# Catálogo, Ficha de Lugar y Mapa — Integrante 2

**Rama:** `feature/i2-catalogo-mapa`  
**Fecha:** 2026-12-07

---

## 1. Alcance implementado

- **Directorio (`feature/catalog/`):**
    - `CatalogScreen.kt`, `CatalogViewModel.kt`, `CatalogUiState.kt`.
    - Búsqueda por texto (nombre, descripción, dirección, municipio y categoría), filtros por municipio, categoría y presupuesto máximo (`Gratis`, `$100`, `$200`, `$500`), además de ordenamiento (calificación, costo y alfabético).
- **Ficha de lugar y contacto (`feature/catalog/`):**
    - `PoiDetailScreen.kt`, `PoiDetailViewModel.kt`, `PoiContactHelper.kt`.
    - Muestra descripción, horario, dirección, coordenadas, costo, duración y lugares relacionados del mismo municipio.
    - Acciones directas con intents seguros: **Llamar** (`tel:`), **WhatsApp** (`https://wa.me/52...` con mensaje precargado), **Cómo llegar** (`geo:` con fallback a Google Maps web) y **Compartir**.
- **Mapa (`feature/map/`):**
    - `MapScreen.kt`, `MapViewModel.kt`, `MapUiState.kt`.
    - Respeta `BuildConfig.MAP_ENABLED`, proyecta las coordenadas reales de los POIs en un mapa interactivo local filtrable por municipio/categoría, permite seleccionar pines, abrir su ficha y lanzar Google Maps.

---

## 2. Notas de integración para Integrante 1 (`MainNavHost.kt`)

No se modificaron archivos compartidos (`MainNavHost.kt`, `build.gradle.kts`, `AndroidManifest.xml`). Al integrar el PR, solo reemplazar los placeholders en `MainNavHost.kt`:

1. **En `entry<CatalogRoute>`:**
   ```kotlin
   CatalogScreen(
       onPoiClick = { poiId -> backStack.add(PoiDetailRoute(poiId)) },
       onOpenMap = { backStack.add(MapRoute) }
   )
   ```
2. **En `entry<PoiDetailRoute>`:**
   ```kotlin
   PoiDetailScreen(
       poiId = route.poiId,
       onBack = { backStack.removeLastOrNull() },
       onPoiClick = { nextPoiId -> backStack.add(PoiDetailRoute(nextPoiId)) },
       onOpenMap = { backStack.add(MapRoute) }
   )
   ```
3. **En `entry<MapRoute>`:**
   ```kotlin
   MapScreen(
       onBack = { backStack.removeLastOrNull() },
       onPoiClick = { poiId -> backStack.add(PoiDetailRoute(poiId)) }
   )
   ```

---

## 3. Pruebas unitarias agregadas

- `CatalogViewModelTest` (3 pruebas): carga ordenada por calificación, combinación/limpieza de filtros y ordenamiento por costo/nombre.
- `PoiDetailViewModelTest` (3 pruebas): carga de ficha y relacionados, manejo de POI inexistente y validación de URIs de teléfono, WhatsApp, `geo:` y formato de costos.
- `MapViewModelTest` (3 pruebas): proyección normalizada de pines, filtros/selección de marcador y centrado de un único POI.