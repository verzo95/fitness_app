package com.barbell.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class AppViewModel(
    private val store: StateStore,
    private val onRestChange: (endsAt: Long?) -> Unit,
) : ViewModel() {
    var state by mutableStateOf(store.load())
        private set

    /** Saves after every change, so nothing is lost if the app closes during a training. */
    fun update(change: (AppState) -> AppState) {
        val previousRest = state.restEndsAt
        state = change(state)
        store.save(state)
        if (state.restEndsAt != previousRest) onRestChange(state.restEndsAt)
    }
}
