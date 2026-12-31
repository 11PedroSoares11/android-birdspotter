package com.example.cmu_8230289_8230125_8230178.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cmu_8230289_8230125_8230178.data.repository.IUserRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: IUserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        observeLocalProfile()
        onEvent(ProfileEvent.LoadProfile)
        onEvent(ProfileEvent.LoadSightings)
    }

    private fun observeLocalProfile() {
        val currentUser = FirebaseAuth.getInstance().currentUser ?: return
        viewModelScope.launch {
            repository.getLocalUserProfileFlow(currentUser.uid).collect { user ->
                if (user != null) {
                    _uiState.update { it.copy(userProfile = user, isLoading = false) }
                }
            }
        }
    }

    fun onEvent(event: ProfileEvent) {
        when (event) {
            is ProfileEvent.LoadProfile -> loadUserProfile()
            is ProfileEvent.LoadSightings -> loadUserSightings()
            is ProfileEvent.ClearError -> _uiState.update { it.copy(errorMessage = null) }
            is ProfileEvent.UpdateProfile -> updateProfile(event.newName, event.newPhotoUrl, event.onSuccess)
            is ProfileEvent.UpdatePassword -> updatePassword(event.newPass, event.onSuccess)
            is ProfileEvent.ChangeLanguage -> changeLanguage(event.languageCode, event.onSuccess)
            is ProfileEvent.DeleteAccount -> deleteAccount(event.onSuccess)
        }
    }

    private fun loadUserProfile() {
        if (_uiState.value.userProfile.name.isBlank()) {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        }

        repository.getUserProfile(
            onSuccess = { user ->
                _uiState.update { it.copy(userProfile = user, isLoading = false) }
            },
            onFailure = { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Erro ao carregar perfil.", isLoading = false) }
            }
        )
    }

    private fun loadUserSightings() {
        repository.getMySightings(
            onSuccess = { sightings ->
                _uiState.update { it.copy(userSightings = sightings) }
            },
            onFailure = { e ->
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Erro ao carregar avistamentos do mapa.") }
            }
        )
    }

    private fun updateProfile(
        newName: String,
        newPhotoUrl: String?,
        onSuccess: () -> Unit
    ) {
        if (newName.isBlank()) return

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        repository.updateProfile(
            newName = newName,
            newPhotoUrl = newPhotoUrl,
            onSuccess = {
                _uiState.update { state ->
                    state.copy(
                        isSaving = false,
                        userProfile = state.userProfile.copy(
                            name = newName.trim(),
                            photoUrl = newPhotoUrl
                        )
                    )
                }
                onSuccess()
            },
            onError = { errorMsg ->
                _uiState.update { it.copy(isSaving = false, errorMessage = errorMsg) }
            }
        )
    }

    private fun updatePassword(
        newPass: String,
        onSuccess: () -> Unit
    ) {
        if (newPass.length < 6) return

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        repository.updatePassword(
            newPass = newPass,
            onSuccess = {
                _uiState.update { it.copy(isSaving = false) }
                onSuccess()
            },
            onError = { errorMsg ->
                _uiState.update { it.copy(isSaving = false, errorMessage = errorMsg) }
            }
        )
    }

    private fun changeLanguage(
        languageCode: String,
        onSuccess: () -> Unit
    ) {
        _uiState.update { state ->
            state.copy(userProfile = state.userProfile.copy(languageChoice = languageCode))
        }
        repository.updateLanguage(
            newLanguage = languageCode,
            onSuccess = {
                onSuccess()
            }
        )
    }

    private fun deleteAccount(onSuccess: () -> Unit) {
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        repository.deleteAccount(
            onSuccess = {
                _uiState.update { it.copy(isSaving = false) }
                onSuccess()
            },
            onError = { errorMsg ->
                _uiState.update { it.copy(isSaving = false, errorMessage = errorMsg) }
            }
        )
    }
}