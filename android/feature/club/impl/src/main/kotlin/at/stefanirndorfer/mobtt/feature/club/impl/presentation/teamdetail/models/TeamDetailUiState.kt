package at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models

import at.stefanirndorfer.mobtt.domain.club.TeamDetail

sealed interface TeamDetailUiState {
    data object Loading : TeamDetailUiState

    data object Error : TeamDetailUiState

    /** [shareEnabled] is whether sharing a Team is switched on; a loaded Team is then ready to share. */
    data class Content(val detail: TeamDetail, val isFavorite: Boolean = false, val shareEnabled: Boolean = false) : TeamDetailUiState {
        val canShare: Boolean get() = shareEnabled
    }
}
