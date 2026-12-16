package com.kb2.stashtvapp.presentation.screens.performers

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kb2.stashtvapp.data.entities.PerformerDetails
import com.kb2.stashtvapp.data.repositories.SceneRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class PerformerDetailsScreenViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sceneRepository: SceneRepository
) : ViewModel() {

    private val performerId: String? = savedStateHandle[PerformerDetailsScreen.PerformerIdBundleKey]

    val uiState = flow {
        if (performerId != null) {
            val performerDetails = sceneRepository.getPerformerDetails(performerId)
            emit(PerformerDetailsScreenUiState.Done(performerDetails = performerDetails))
        } else {
            emit(PerformerDetailsScreenUiState.Error)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PerformerDetailsScreenUiState.Loading
    )
}

sealed interface PerformerDetailsScreenUiState {
    data object Loading : PerformerDetailsScreenUiState
    data object Error : PerformerDetailsScreenUiState
    data class Done(val performerDetails: PerformerDetails) : PerformerDetailsScreenUiState
}
