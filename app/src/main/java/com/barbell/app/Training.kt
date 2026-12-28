package com.barbell.app

/** As many trainings as there can be. [AppState.count] says how many are used. */
enum class Training {
    A,
    B,
    C,
    D;

    val label: String get() = "Training $name"
}