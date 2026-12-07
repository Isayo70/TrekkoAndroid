package mx.trekko.app.feature.itineraries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.trekko.app.data.fake.DemoData
import mx.trekko.app.data.local.LocalItineraryRepository
import mx.trekko.app.data.model.Itinerary
import mx.trekko.app.data.repository.ItineraryRepository
import mx.trekko.app.data.repository.ItineraryRequest

data class GenerateUiState(
    val selectedMunicipalityId: String = DemoData.municipalities.first().id,
    val budgetText: String = "800",
    val selectedInterests: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val error: String? = null
)

data class DetailUiState(
    val itinerary: Itinerary? = null,
    val isLoading: Boolean = true,
    val savedMessage: String? = null
)

@HiltViewModel
class ItinerariesViewModel @Inject constructor(
    private val itineraryRepository: ItineraryRepository,
    private val localItineraryRepository: LocalItineraryRepository
) : ViewModel() {

    val savedItineraries: StateFlow<List<Itinerary>> = itineraryRepository.observeSaved()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _generateState = MutableStateFlow(GenerateUiState())
    val generateState: StateFlow<GenerateUiState> = _generateState.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    fun onMunicipalitySelect(id: String) {
        _generateState.update { it.copy(selectedMunicipalityId = id, error = null) }
    }

    fun onBudgetChange(value: String) {
        if (value.all { it.isDigit() || it == '.' }) {
            _generateState.update { it.copy(budgetText = value, error = null) }
        }
    }

    fun onToggleInterest(categoryId: String) {
        _generateState.update { state ->
            val updated = if (categoryId in state.selectedInterests) {
                state.selectedInterests - categoryId
            } else {
                state.selectedInterests + categoryId
            }
            state.copy(selectedInterests = updated, error = null)
        }
    }

    fun generateItinerary(userId: String, onGenerated: (String) -> Unit) {
        val current = _generateState.value
        if (current.isLoading) return

        val budget = current.budgetText.toDoubleOrNull() ?: 0.0
        _generateState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            val request = ItineraryRequest(
                userId = userId,
                municipioId = current.selectedMunicipalityId,
                fecha = System.currentTimeMillis(),
                presupuesto = budget,
                intereses = current.selectedInterests.toList()
            )
            val result = itineraryRepository.generate(request)
            result.onSuccess { itinerary ->
                _generateState.update { it.copy(isLoading = false) }
                onGenerated(itinerary.id)
            }.onFailure { err ->
                _generateState.update {
                    it.copy(
                        isLoading = false,
                        error = err.message ?: "No se pudo generar el itinerario."
                    )
                }
            }
        }
    }

    fun loadItinerary(id: String) {
        viewModelScope.launch {
            _detailState.update { it.copy(isLoading = true, savedMessage = null) }
            val found = itineraryRepository.getById(id)
            _detailState.update {
                it.copy(itinerary = found, isLoading = false)
            }
        }
    }

    fun saveOffline(itinerary: Itinerary) {
        viewModelScope.launch {
            itineraryRepository.save(itinerary)
            _detailState.update {
                it.copy(savedMessage = "Guardado para consultar sin conexión")
            }
        }
    }

    fun deleteItinerary(id: String) {
        viewModelScope.launch {
            localItineraryRepository.delete(id)
        }
    }
}