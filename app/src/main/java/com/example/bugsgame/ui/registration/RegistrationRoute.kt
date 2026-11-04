package com.example.bugsgame.ui.registration

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel

@Composable
fun RegistrationRoute(
    modifier: Modifier = Modifier,
    viewModel: RegistrationViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    RegistrationScreen(
        state = state,
        onFioChanged = viewModel::onFioChanged,
        onGenderChanged = viewModel::onGenderChanged,
        onCourseChanged = viewModel::onCourseChanged,
        onBirthDateChanged = viewModel::onBirthDateChanged,
        onSave = viewModel::savePlayer,
        onSelectPlayer = viewModel::selectPlayer,
        onDeletePlayer = viewModel::deletePlayer,
        modifier = modifier,
    )
}
