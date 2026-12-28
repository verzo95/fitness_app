package com.barbell.app

import com.barbell.app.ExerciseGroup.*
import com.barbell.app.Level.*
import com.barbell.app.AmountUnit.*

/** What you can filter the list by. */
enum class ExerciseType(val label: String) {
    STRENGTH("Strength"),
    BODY_WEIGHT("Body weight"),
    CORE("Core"),
    PLYO("Plyo"),
}

/** What the exercises in a group do for you. */
enum class ExerciseGroup(val label: String, val benefit: String, val type: ExerciseType = ExerciseType.PLYO) {
    BARBELL_LEGS("Legs and hips", "The heaviest lifts, for strong legs, glutes and back.", ExerciseType.STRENGTH),
    BARBELL_UPPER("Upper body", "Pushing and pulling, for your chest, shoulders, back and arms.", ExerciseType.STRENGTH),
    BARBELL_POWER("Whole body", "Fast lifts in which your legs help to move the bar up.", ExerciseType.STRENGTH),
    PULL("Pull-ups and rows", "A strong back and arms, from easier versions to the real thing.", ExerciseType.BODY_WEIGHT),
    PUSH("Push-ups and dips", "Chest, shoulders and triceps without a bench or bar.", ExerciseType.BODY_WEIGHT),
    LEGS("Legs", "Leg strength and balance, mostly on one leg at a time.", ExerciseType.BODY_WEIGHT),
    CORE("Core", "A steady trunk, for heavier lifts and a better running posture.", ExerciseType.CORE),
    ANKLES("Ankle spring", "Stiffer ankles and calves return more energy with every step."),
    SKIPS("Skips and drills", "Rhythm, knee drive and a quick foot strike under your hips."),
    JUMPS("Two-leg jumps", "General leg power, with the load shared by both legs."),
    BOUNDS("Bounds", "A longer, stronger stride. The closest to running itself."),
    HOPS("Single-leg hops", "Strength and balance on one leg, as in every running step."),
    SIDE("Side to side", "Stable hips, knees and ankles, useful for trails and corners."),
    BOX("Box and depth jumps", "Landing control first, then fast and powerful push-offs."),
}

enum class Level(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard"),
}

/** What the amount of a set is counted in. With [sides] it is done twice, once per side. */
enum class AmountUnit(
    val label: String,
    val suffix: String,
    val range: IntRange,
    val step: Int,
    val sides: Boolean = false,
) {
    REPS("Reps", "", 1..50, 1),
    PER_LEG("Reps per leg", " per leg", 1..50, 1, sides = true),
    PER_SIDE("Reps per side", " per side", 1..50, 1, sides = true),
    SECONDS("Seconds", " sec", 5..120, 5),
    SECONDS_PER_SIDE("Seconds per side", " sec per side", 5..120, 5, sides = true),
    METRES("Metres", " m", 5..100, 5),
}

/** The web version has the same list, in exercises.js. The names are used in saved files. */
enum class Exercise(
    val label: String,
    val group: ExerciseGroup,
    val level: Level,
    val defaultSets: Int,
    val defaultAmount: Int,
    val unit: AmountUnit,
    /** Rough time for one rep, metre or second of the amount. */
    val secondsEach: Double,
    val how: String,
    val needs: String? = null,
    /** Done with the barbell. The weight goes up and down by itself. */
    val weighted: Boolean = false,
) {
    SQUAT(
        "Squat", BARBELL_LEGS, MEDIUM, 5, 5, REPS, 4.0,
        "Rest the bar on your upper back. Sit down until your thighs are about level, then stand up. Keep your heels on the floor.",
        needs = "a barbell and a rack",
        weighted = true,
    ),
    FRONT_SQUAT(
        "Front squat", BARBELL_LEGS, HARD, 3, 5, REPS, 4.0,
        "Rest the bar on the front of your shoulders with your elbows high. Squat down with your chest up, then stand up.",
        needs = "a barbell and a rack",
        weighted = true,
    ),
    DEADLIFT(
        "Deadlift", BARBELL_LEGS, MEDIUM, 1, 5, REPS, 5.0,
        "Stand with the bar over the middle of your feet. Keep your back flat and stand up, with the bar close to your legs.",
        needs = "a barbell",
        weighted = true,
    ),
    ROMANIAN_DEADLIFT(
        "Romanian deadlift", BARBELL_LEGS, MEDIUM, 3, 8, REPS, 4.0,
        "Start standing. Push your hips back with a flat back and slightly bent knees until the bar is below your knees, then stand up.",
        needs = "a barbell",
        weighted = true,
    ),
    HIP_THRUST(
        "Hip thrust", BARBELL_LEGS, MEDIUM, 3, 8, REPS, 3.0,
        "Lean your upper back on a bench with the bar over your hips. Lift your hips until they are level with your shoulders.",
        needs = "a barbell and a bench",
        weighted = true,
    ),
    BARBELL_LUNGE(
        "Barbell lunge", BARBELL_LEGS, HARD, 3, 6, PER_LEG, 4.0,
        "Rest the bar on your upper back. Step forward, lower your back knee almost to the floor and push back. Switch legs.",
        needs = "a barbell and a rack",
        weighted = true,
    ),
    BENCH_PRESS(
        "Bench press", BARBELL_UPPER, MEDIUM, 5, 5, REPS, 4.0,
        "Lower the bar to your chest with control, then press it up until your arms are straight. Keep your feet on the floor.",
        needs = "a barbell and a bench with a rack",
        weighted = true,
    ),
    INCLINE_BENCH_PRESS(
        "Incline bench press", BARBELL_UPPER, MEDIUM, 3, 8, REPS, 4.0,
        "Lie on a sloping bench. Lower the bar to your upper chest, then press it straight up.",
        needs = "a barbell and a sloping bench with a rack",
        weighted = true,
    ),
    CLOSE_GRIP_BENCH_PRESS(
        "Close-grip bench press", BARBELL_UPPER, MEDIUM, 3, 8, REPS, 4.0,
        "A bench press with your hands about shoulder width apart. Keep your elbows close to your body.",
        needs = "a barbell and a bench with a rack",
        weighted = true,
    ),
    ROW(
        "Row", BARBELL_UPPER, MEDIUM, 5, 5, REPS, 3.0,
        "Bend forward with a flat back and pull the bar to your upper belly. Lower it with control.",
        needs = "a barbell",
        weighted = true,
    ),
    SHOULDER_PRESS(
        "Shoulder press", BARBELL_UPPER, MEDIUM, 5, 5, REPS, 4.0,
        "Press the bar from your shoulders to straight above your head. Squeeze your glutes and do not lean back.",
        needs = "a barbell",
        weighted = true,
    ),
    PUSH_PRESS(
        "Push press", BARBELL_POWER, MEDIUM, 3, 5, REPS, 3.0,
        "Dip a little at your knees, then push up hard with your legs and press the bar straight above your head.",
        needs = "a barbell",
        weighted = true,
    ),
    POWER_CLEAN(
        "Power clean", BARBELL_POWER, HARD, 5, 3, REPS, 5.0,
        "Lift the bar from the floor, jump up hard and catch it on your shoulders with bent knees. Learn it with a light bar first.",
        needs = "a barbell",
        weighted = true,
    ),
    INVERTED_ROW(
        "Inverted rows", PULL, EASY, 3, 8, REPS, 3.0,
        "Hang under a low bar with a straight body and your heels on the floor. Pull your chest to the bar. The more upright you are, the easier.",
        needs = "a low bar or rings",
    ),
    BAND_PULL_UP(
        "Band-assisted pull-ups", PULL, EASY, 3, 6, REPS, 3.0,
        "Loop a band over the bar and put your feet in it. It helps you up. Use a lighter band as you get stronger.",
        needs = "a pull-up bar and a long band",
    ),
    NEGATIVE_PULL_UP(
        "Slow lowering pull-ups", PULL, EASY, 3, 4, REPS, 8.0,
        "Start with your chin above the bar, using a step. Lower yourself as slowly as you can until your arms are straight.",
        needs = "a pull-up bar and a step",
    ),
    CHIN_UP(
        "Chin-ups", PULL, MEDIUM, 3, 5, REPS, 3.0,
        "Hang with your palms facing you and pull until your chin is above the bar. Your biceps help more than in a pull-up.",
        needs = "a pull-up bar",
    ),
    PULL_UP(
        "Pull-ups", PULL, HARD, 3, 5, REPS, 3.0,
        "Hang with your palms facing away. Pull until your chin is above the bar, then lower yourself until your arms are straight.",
        needs = "a pull-up bar",
    ),
    INCLINE_PUSH_UP(
        "Incline push-ups", PUSH, EASY, 3, 10, REPS, 3.0,
        "Push-ups with your hands on something stable. The higher your hands are, the easier it is.",
        needs = "a bench or table",
    ),
    PUSH_UP(
        "Push-ups", PUSH, MEDIUM, 3, 10, REPS, 3.0,
        "Lower your chest almost to the floor, then push up. Keep a straight line from your head to your heels.",
    ),
    PIKE_PUSH_UP(
        "Pike push-ups", PUSH, HARD, 3, 6, REPS, 3.0,
        "Make an upside-down V with your hips high. Lower your head towards the floor between your hands, then push up. Trains your shoulders.",
    ),
    DIP(
        "Dips", PUSH, HARD, 3, 6, REPS, 3.0,
        "Hold yourself up between two bars. Lower yourself until your upper arms are about level, then push up.",
        needs = "parallel bars",
    ),
    BODY_WEIGHT_SQUAT(
        "Body weight squats", LEGS, EASY, 3, 15, REPS, 3.0,
        "Sit down until your thighs are about level, with your arms in front of you for balance. Keep your heels on the floor.",
    ),
    REVERSE_LUNGE(
        "Reverse lunges", LEGS, EASY, 3, 8, PER_LEG, 3.0,
        "Step back and lower your back knee almost to the floor. Push through your front foot to stand up. Switch legs.",
    ),
    STEP_UP(
        "Step-ups", LEGS, EASY, 3, 8, PER_LEG, 3.0,
        "Put your whole foot on the box and stand up on it without pushing off with the other leg. Step down slowly.",
        needs = "a box or bench",
    ),
    WALL_SIT(
        "Wall sit", LEGS, EASY, 3, 30, SECONDS, 1.0,
        "Lean your back against a wall and slide down until your thighs are level. Hold it.",
        needs = "a wall",
    ),
    CALF_RAISE(
        "Single-leg calf raises", LEGS, MEDIUM, 3, 12, PER_LEG, 3.0,
        "Stand on the edge of a step on one foot. Rise as high as you can, then slowly lower your heel below the step.",
        needs = "a step and something to hold",
    ),
    BULGARIAN_SPLIT_SQUAT(
        "Bulgarian split squats", LEGS, MEDIUM, 3, 8, PER_LEG, 3.0,
        "Put your back foot on a bench. Lower yourself until your front thigh is about level, then push up through your front foot.",
        needs = "a bench",
    ),
    PISTOL_SQUAT(
        "Pistol squats", LEGS, HARD, 3, 4, PER_LEG, 4.0,
        "Squat all the way down on one leg with the other leg straight in front of you, then stand up. Hold on to something at first.",
    ),
    PLANK(
        "Plank", CORE, EASY, 3, 30, SECONDS, 1.0,
        "Rest on your forearms and toes. Make a straight line from your head to your heels, and do not let your hips sag.",
    ),
    DEAD_BUG(
        "Dead bug", CORE, EASY, 3, 8, PER_SIDE, 4.0,
        "Lie on your back with your arms up and your knees above your hips. Lower one arm and the opposite leg, and keep your lower back on the floor.",
    ),
    BIRD_DOG(
        "Bird dog", CORE, EASY, 3, 8, PER_SIDE, 4.0,
        "On hands and knees, reach one arm forward and the opposite leg back. Keep your hips level and your back still.",
    ),
    GLUTE_BRIDGE(
        "Glute bridge", CORE, EASY, 3, 12, REPS, 3.0,
        "Lie on your back with your knees bent. Lift your hips until your knees, hips and shoulders are in line, then lower them.",
    ),
    SIDE_PLANK(
        "Side plank", CORE, MEDIUM, 3, 20, SECONDS_PER_SIDE, 1.0,
        "Rest on one forearm and the side of your foot. Lift your hips until your body is a straight line.",
    ),
    HOLLOW_HOLD(
        "Hollow hold", CORE, MEDIUM, 3, 20, SECONDS, 1.0,
        "Lie on your back and lift your shoulders and straight legs a little. Keep your lower back pressed into the floor.",
    ),
    LEG_RAISE(
        "Lying leg raises", CORE, MEDIUM, 3, 8, REPS, 4.0,
        "Lie on your back and lift your straight legs until they point up. Lower them slowly, only as far as your lower back stays on the floor.",
    ),
    HANGING_KNEE_RAISE(
        "Hanging knee raises", CORE, HARD, 3, 8, REPS, 3.0,
        "Hang from a bar and lift your knees to hip height or higher. Lower them slowly, without swinging.",
        needs = "a pull-up bar",
    ),
    POGO_JUMPS(
        "Pogo jumps", ANKLES, EASY, 3, 20, REPS, 0.5,
        "Small, quick jumps from your ankles. Keep your knees almost straight and touch the ground as briefly as you can.",
    ),
    POGO_FORWARD(
        "Moving pogos", ANKLES, EASY, 3, 15, METRES, 0.6,
        "Pogo jumps while travelling forward a little each time. Stay tall and land on the balls of your feet.",
    ),
    POGO_SIDE(
        "Side-to-side pogos", ANKLES, EASY, 3, 20, REPS, 0.5,
        "Pogo jumps a few centimetres to the left and right, with your feet together.",
    ),
    POGO_ALTERNATING(
        "Alternating pogos", ANKLES, EASY, 3, 20, REPS, 0.5,
        "Pogo jumps in which your feet switch between front and back each time.",
    ),
    JUMP_ROPE(
        "Jump rope", ANKLES, EASY, 3, 45, SECONDS, 1.0,
        "Low, relaxed jumps with a quick rhythm. Let your ankles do the work.",
        needs = "a rope",
    ),
    LINE_HOPS(
        "Line hops", ANKLES, EASY, 3, 20, SECONDS, 1.0,
        "Hop forward and back over a line with both feet, low and as fast as you can control.",
    ),
    POGO_HIGH(
        "High pogos", ANKLES, MEDIUM, 3, 10, REPS, 0.8,
        "Pogo jumps as high as you can, still with stiff ankles and a short ground contact.",
    ),
    POGO_SINGLE_LEG(
        "Single-leg pogos", ANKLES, MEDIUM, 3, 12, PER_LEG, 0.5,
        "Pogo jumps on one leg. Keep your hips level and do not let your heel drop to the ground.",
    ),
    ANKLING(
        "Ankling", SKIPS, EASY, 3, 20, METRES, 1.0,
        "Tiny, fast steps. Pull your toes up and strike down under your hips.",
    ),
    A_SKIP(
        "A-skip", SKIPS, EASY, 3, 20, METRES, 0.6,
        "Skip with one knee to hip height. Push the other foot down hard and stay tall.",
    ),
    HIGH_KNEES(
        "Fast high knees", SKIPS, EASY, 3, 20, METRES, 0.7,
        "Run with knees to hip height and quick, light ground contacts. Move forward slowly.",
    ),
    B_SKIP(
        "B-skip", SKIPS, MEDIUM, 3, 20, METRES, 0.7,
        "An A-skip in which you extend your leg forward, then sweep it back to the ground under your hips.",
    ),
    POWER_SKIP_HIGH(
        "Power skips for height", SKIPS, MEDIUM, 3, 20, METRES, 0.6,
        "Skip as high as you can. Drive your knee and the opposite arm up.",
    ),
    POWER_SKIP_LONG(
        "Power skips for distance", SKIPS, MEDIUM, 3, 30, METRES, 0.4,
        "Skip as far as you can with each push. Extend your hip fully behind you.",
    ),
    STRAIGHT_LEG_BOUNDS(
        "Straight-leg bounds", SKIPS, MEDIUM, 3, 20, METRES, 0.4,
        "Run with almost straight legs and pull the ground back with your hamstrings and glutes.",
    ),
    COUNTERMOVEMENT_JUMP(
        "Vertical jumps", JUMPS, EASY, 3, 5, REPS, 4.0,
        "Dip quickly, swing your arms and jump as high as you can. Land softly and reset before the next one.",
    ),
    SQUAT_JUMP(
        "Squat jumps with pause", JUMPS, EASY, 3, 6, REPS, 5.0,
        "Hold a half squat for two seconds, then jump straight up without dipping first.",
    ),
    SPLIT_SQUAT_JUMP(
        "Split squat jumps", JUMPS, MEDIUM, 3, 6, PER_LEG, 2.5,
        "Jump up from a lunge and land in the same lunge. Do all reps on one side, then switch.",
    ),
    BROAD_JUMP(
        "Broad jump", JUMPS, MEDIUM, 3, 5, REPS, 5.0,
        "Jump forward as far as you can with both feet. Hold the landing, then reset.",
    ),
    STAIR_JUMPS(
        "Two-leg stair jumps", JUMPS, MEDIUM, 3, 8, REPS, 2.0,
        "Jump up the stairs with both feet, one or two steps at a time. Walk back down.",
        needs = "stairs",
    ),
    LUNGE_JUMPS(
        "Alternating lunge jumps", JUMPS, HARD, 3, 6, PER_LEG, 1.5,
        "Jump up from a lunge, switch legs in the air and land in a lunge on the other side.",
    ),
    BROAD_JUMP_REPEAT(
        "Repeated broad jumps", JUMPS, HARD, 3, 5, REPS, 1.5,
        "Broad jumps in a row. Use each landing to spring straight into the next jump.",
    ),
    TUCK_JUMP(
        "Tuck jumps", JUMPS, HARD, 3, 6, REPS, 1.2,
        "Jump up and bring your knees towards your chest. Leave the ground again right away.",
    ),
    HURDLE_JUMPS(
        "Hurdle jumps", JUMPS, HARD, 3, 5, REPS, 1.2,
        "Jump over a row of low hurdles with both feet, and one short ground contact between them.",
        needs = "low hurdles",
    ),
    EASY_BOUNDS(
        "Easy bounds", BOUNDS, MEDIUM, 3, 20, METRES, 0.35,
        "Run with long, floating strides at about 70% effort. Learn the rhythm before you go all out.",
    ),
    UPHILL_BOUNDS(
        "Uphill bounds", BOUNDS, MEDIUM, 4, 30, METRES, 0.4,
        "Bound up a gentle hill with a strong push and a high knee. The slope makes the landings softer.",
        needs = "a gentle hill",
    ),
    ALTERNATING_BOUNDS(
        "Power bounds", BOUNDS, HARD, 3, 30, METRES, 0.3,
        "Leap from one leg to the other for as much distance as you can with each stride.",
    ),
    SINGLE_LEG_BOUNDS(
        "Single-leg bounds", BOUNDS, HARD, 3, 5, PER_LEG, 0.8,
        "Bound forward on the same leg. Cycle it through under you and cover distance with each contact.",
    ),
    TRIPLE_JUMP(
        "Standing triple jump", BOUNDS, HARD, 3, 3, REPS, 8.0,
        "Push off with both feet, land on one leg, leap to the other, then land on both.",
    ),
    BOUNDS_TO_SPRINT(
        "Bounds into a sprint", BOUNDS, HARD, 3, 40, METRES, 0.25,
        "Bound for the first half, then go over into a fast, relaxed run for the rest.",
    ),
    HOP_AND_HOLD(
        "Hop and hold", HOPS, EASY, 3, 5, PER_LEG, 5.0,
        "Hop forward and hold the landing for three seconds. Keep your knee in line with your toes.",
    ),
    HOP_FORWARD(
        "Forward hops", HOPS, MEDIUM, 3, 6, PER_LEG, 0.8,
        "Hop forward on one leg without stopping. Aim for rhythm and control before distance.",
    ),
    HOP_LINE_FAST(
        "Fast single-leg line hops", HOPS, MEDIUM, 3, 10, PER_LEG, 0.5,
        "Hop forward and back over a line on one leg, low and quick.",
    ),
    STEP_UP_JUMP(
        "Step-up jumps", HOPS, MEDIUM, 3, 6, PER_LEG, 3.0,
        "Put one foot on the box, drive up into a jump and bring your other knee up. Land softly.",
        needs = "a low box or bench",
    ),
    HOP_UPHILL(
        "Uphill hops", HOPS, HARD, 3, 8, PER_LEG, 1.0,
        "Hop up a gentle hill on one leg with a full push. Walk back down.",
        needs = "a gentle hill",
    ),
    HOP_HURDLES(
        "Single-leg hurdle hops", HOPS, HARD, 3, 4, PER_LEG, 1.0,
        "Hop over a row of very low hurdles on one leg, with short ground contacts.",
        needs = "very low hurdles",
    ),
    SINGLE_LEG_JUMP(
        "Single-leg vertical jumps", HOPS, HARD, 3, 5, PER_LEG, 4.0,
        "Jump as high as you can from one leg and land on the same leg. Reset between jumps.",
    ),
    REAR_FOOT_JUMP(
        "Rear-foot-raised split jumps", HOPS, HARD, 3, 5, PER_LEG, 3.0,
        "Put your back foot on a bench, lower into a split squat and jump up from your front leg.",
        needs = "a bench",
    ),
    SKATER_HOLD(
        "Skater jumps with hold", SIDE, EASY, 3, 5, PER_LEG, 3.5,
        "Jump sideways from one leg to the other. Hold each landing for two seconds.",
    ),
    LATERAL_LINE_HOPS(
        "Sideways line hops", SIDE, EASY, 3, 20, SECONDS, 1.0,
        "Hop left and right over a line with both feet, low and fast.",
    ),
    SKATER_JUMPS(
        "Skater jumps", SIDE, MEDIUM, 3, 8, PER_LEG, 1.5,
        "Jump sideways from one leg to the other without stopping. Push off with the outer leg.",
    ),
    ZIGZAG_HOPS(
        "Zigzag hops", SIDE, MEDIUM, 3, 6, PER_LEG, 0.8,
        "Hop forward on one leg while you zigzag across a line.",
    ),
    LATERAL_HURDLE_JUMPS(
        "Sideways hurdle jumps", SIDE, HARD, 3, 8, REPS, 0.8,
        "Jump sideways back and forth over a low hurdle with both feet and short ground contacts.",
        needs = "a low hurdle",
    ),
    SNAP_DOWN(
        "Snap-downs", BOX, EASY, 3, 5, REPS, 4.0,
        "Stand tall on your toes, then drop quickly into a quarter squat and freeze. This teaches you to land.",
    ),
    FAST_STEP_TAPS(
        "Fast step taps", BOX, EASY, 3, 20, SECONDS, 1.0,
        "Tap the step with the balls of your feet, switching feet as fast as you can.",
        needs = "a low step",
    ),
    BOX_JUMP(
        "Box jumps", BOX, EASY, 3, 5, REPS, 6.0,
        "Jump onto the box, land softly and stand up. Step down instead of jumping down.",
        needs = "a box",
    ),
    DROP_LANDING(
        "Drop landings", BOX, MEDIUM, 3, 5, REPS, 6.0,
        "Step off the box, land on both feet and hold it. Your landing should be quiet.",
        needs = "a 20 to 30 cm box",
    ),
    SEATED_BOX_JUMP(
        "Seated box jumps", BOX, MEDIUM, 3, 5, REPS, 8.0,
        "Sit on a bench and jump onto a box from there, without rocking back first.",
        needs = "a bench and a box",
    ),
    SINGLE_LEG_BOX_JUMP(
        "Single-leg box jumps", BOX, HARD, 3, 4, PER_LEG, 6.0,
        "Jump onto a low box from one leg and land on both feet. Step down.",
        needs = "a low box",
    ),
    DEPTH_JUMP(
        "Depth jumps", BOX, HARD, 3, 5, REPS, 8.0,
        "Step off the box and jump up as high as you can the moment you land.",
        needs = "a 20 to 40 cm box",
    ),
    DEPTH_TO_BROAD_JUMP(
        "Depth jump to broad jump", BOX, HARD, 3, 4, REPS, 10.0,
        "Step off the box and jump forward as far as you can the moment you land.",
        needs = "a 20 to 30 cm box",
    ),
}
