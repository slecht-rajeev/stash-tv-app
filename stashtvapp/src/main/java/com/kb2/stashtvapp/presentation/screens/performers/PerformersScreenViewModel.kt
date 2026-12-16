package com.kb2.stashtvapp.presentation.screens.performers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kb2.stashtvapp.data.entities.Performer
import com.kb2.stashtvapp.data.repositories.SceneRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class PerformersScreenViewModel @Inject constructor(
    sceneRepository: SceneRepository
) : ViewModel() {

    val uiState = sceneRepository.getPerformers().map {
        PerformersScreenUiState.Ready(performerList = it)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PerformersScreenUiState.Loading
    )
}

sealed interface PerformersScreenUiState {
    data object Loading : PerformersScreenUiState
    data class Ready(val performerList: List<Performer>) : PerformersScreenUiState
}
