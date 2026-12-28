package com.barbell.app

enum class Exercise(val label: String) {
    SQUAT("Squat"),
    BENCH_PRESS("Bench press"),
    ROW("Row"),
    DEADLIFT("Deadlift"),
    SHOULDER_PRESS("Shoulder press"),
}

enum class Training(val label: String, val exercises: List<Exercise>) {
    A("Training A", listOf(Exercise.SQUAT, Exercise.BENCH_PRESS, Exercise.ROW)),
    B("Training B", listOf(Exercise.SQUAT, Exercise.DEADLIFT, Exercise.SHOULDER_PRESS));

    fun other(): Training = if (this == A) B else A
}
