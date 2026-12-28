// All exercises to choose from. The Android app has the same list, in Exercises.kt.
// The keys are used in saved files.

/** What you can filter the list by. */
export const TYPES = { STRENGTH: 'Strength', BODY_WEIGHT: 'Body weight', CORE: 'Core', PLYO: 'Plyo' };

/** What the exercises in a group do for you. */
export const GROUPS = {
  BARBELL_LEGS: { type: 'STRENGTH', label: 'Legs and hips', benefit: 'The heaviest lifts, for strong legs, glutes and back.' },
  BARBELL_UPPER: { type: 'STRENGTH', label: 'Upper body', benefit: 'Pushing and pulling, for your chest, shoulders, back and arms.' },
  BARBELL_POWER: { type: 'STRENGTH', label: 'Whole body', benefit: 'Fast lifts in which your legs help to move the bar up.' },
  PULL: { type: 'BODY_WEIGHT', label: 'Pull-ups and rows', benefit: 'A strong back and arms, from easier versions to the real thing.' },
  PUSH: { type: 'BODY_WEIGHT', label: 'Push-ups and dips', benefit: 'Chest, shoulders and triceps without a bench or bar.' },
  LEGS: { type: 'BODY_WEIGHT', label: 'Legs', benefit: 'Leg strength and balance, mostly on one leg at a time.' },
  CORE: { type: 'CORE', label: 'Core', benefit: 'A steady trunk, for heavier lifts and a better running posture.' },
  ANKLES: { type: 'PLYO', label: 'Ankle spring', benefit: 'Stiffer ankles and calves return more energy with every step.' },
  SKIPS: { type: 'PLYO', label: 'Skips and drills', benefit: 'Rhythm, knee drive and a quick foot strike under your hips.' },
  JUMPS: { type: 'PLYO', label: 'Two-leg jumps', benefit: 'General leg power, with the load shared by both legs.' },
  BOUNDS: { type: 'PLYO', label: 'Bounds', benefit: 'A longer, stronger stride. The closest to running itself.' },
  HOPS: { type: 'PLYO', label: 'Single-leg hops', benefit: 'Strength and balance on one leg, as in every running step.' },
  SIDE: { type: 'PLYO', label: 'Side to side', benefit: 'Stable hips, knees and ankles, useful for trails and corners.' },
  BOX: { type: 'PLYO', label: 'Box and depth jumps', benefit: 'Landing control first, then fast and powerful push-offs.' },
};

export const LEVELS = { EASY: 'Easy', MEDIUM: 'Medium', HARD: 'Hard' };

/** What the amount of a set is counted in. With `sides` it is done twice, once per side. */
export const UNITS = {
  REPS: { label: 'Reps', suffix: '', range: [1, 50], step: 1 },
  PER_LEG: { label: 'Reps per leg', suffix: ' per leg', range: [1, 50], step: 1, sides: true },
  PER_SIDE: { label: 'Reps per side', suffix: ' per side', range: [1, 50], step: 1, sides: true },
  SECONDS: { label: 'Seconds', suffix: ' sec', range: [5, 120], step: 5 },
  SECONDS_PER_SIDE: { label: 'Seconds per side', suffix: ' sec per side', range: [5, 120], step: 5, sides: true },
  METRES: { label: 'Metres', suffix: ' m', range: [5, 100], step: 5 },
};

/**
 * `seconds` is a rough time for one rep, metre or second of the amount.
 * Exercises with `weighted` are done with the barbell, and their weight goes up and down by itself.
 */
export const EXERCISES = {
  SQUAT: {
    label: 'Squat', group: 'BARBELL_LEGS', level: 'MEDIUM', sets: 5, amount: 5, unit: 'REPS', seconds: 4, weighted: true,
    needs: 'a barbell and a rack',
    how: 'Rest the bar on your upper back. Sit down until your thighs are about level, then stand up. Keep your heels on the floor.',
  },
  FRONT_SQUAT: {
    label: 'Front squat', group: 'BARBELL_LEGS', level: 'HARD', sets: 3, amount: 5, unit: 'REPS', seconds: 4, weighted: true,
    needs: 'a barbell and a rack',
    how: 'Rest the bar on the front of your shoulders with your elbows high. Squat down with your chest up, then stand up.',
  },
  DEADLIFT: {
    label: 'Deadlift', group: 'BARBELL_LEGS', level: 'MEDIUM', sets: 1, amount: 5, unit: 'REPS', seconds: 5, weighted: true,
    needs: 'a barbell',
    how: 'Stand with the bar over the middle of your feet. Keep your back flat and stand up, with the bar close to your legs.',
  },
  ROMANIAN_DEADLIFT: {
    label: 'Romanian deadlift', group: 'BARBELL_LEGS', level: 'MEDIUM', sets: 3, amount: 8, unit: 'REPS', seconds: 4, weighted: true,
    needs: 'a barbell',
    how: 'Start standing. Push your hips back with a flat back and slightly bent knees until the bar is below your knees, then stand up.',
  },
  HIP_THRUST: {
    label: 'Hip thrust', group: 'BARBELL_LEGS', level: 'MEDIUM', sets: 3, amount: 8, unit: 'REPS', seconds: 3, weighted: true,
    needs: 'a barbell and a bench',
    how: 'Lean your upper back on a bench with the bar over your hips. Lift your hips until they are level with your shoulders.',
  },
  BARBELL_LUNGE: {
    label: 'Barbell lunge', group: 'BARBELL_LEGS', level: 'HARD', sets: 3, amount: 6, unit: 'PER_LEG', seconds: 4, weighted: true,
    needs: 'a barbell and a rack',
    how: 'Rest the bar on your upper back. Step forward, lower your back knee almost to the floor and push back. Switch legs.',
  },
  BENCH_PRESS: {
    label: 'Bench press', group: 'BARBELL_UPPER', level: 'MEDIUM', sets: 5, amount: 5, unit: 'REPS', seconds: 4, weighted: true,
    needs: 'a barbell and a bench with a rack',
    how: 'Lower the bar to your chest with control, then press it up until your arms are straight. Keep your feet on the floor.',
  },
  INCLINE_BENCH_PRESS: {
    label: 'Incline bench press', group: 'BARBELL_UPPER', level: 'MEDIUM', sets: 3, amount: 8, unit: 'REPS', seconds: 4, weighted: true,
    needs: 'a barbell and a sloping bench with a rack',
    how: 'Lie on a sloping bench. Lower the bar to your upper chest, then press it straight up.',
  },
  CLOSE_GRIP_BENCH_PRESS: {
    label: 'Close-grip bench press', group: 'BARBELL_UPPER', level: 'MEDIUM', sets: 3, amount: 8, unit: 'REPS', seconds: 4, weighted: true,
    needs: 'a barbell and a bench with a rack',
    how: 'A bench press with your hands about shoulder width apart. Keep your elbows close to your body.',
  },
  ROW: {
    label: 'Row', group: 'BARBELL_UPPER', level: 'MEDIUM', sets: 5, amount: 5, unit: 'REPS', seconds: 3, weighted: true,
    needs: 'a barbell',
    how: 'Bend forward with a flat back and pull the bar to your upper belly. Lower it with control.',
  },
  SHOULDER_PRESS: {
    label: 'Shoulder press', group: 'BARBELL_UPPER', level: 'MEDIUM', sets: 5, amount: 5, unit: 'REPS', seconds: 4, weighted: true,
    needs: 'a barbell',
    how: 'Press the bar from your shoulders to straight above your head. Squeeze your glutes and do not lean back.',
  },
  PUSH_PRESS: {
    label: 'Push press', group: 'BARBELL_POWER', level: 'MEDIUM', sets: 3, amount: 5, unit: 'REPS', seconds: 3, weighted: true,
    needs: 'a barbell',
    how: 'Dip a little at your knees, then push up hard with your legs and press the bar straight above your head.',
  },
  POWER_CLEAN: {
    label: 'Power clean', group: 'BARBELL_POWER', level: 'HARD', sets: 5, amount: 3, unit: 'REPS', seconds: 5, weighted: true,
    needs: 'a barbell',
    how: 'Lift the bar from the floor, jump up hard and catch it on your shoulders with bent knees. Learn it with a light bar first.',
  },
  INVERTED_ROW: {
    label: 'Inverted rows', group: 'PULL', level: 'EASY', sets: 3, amount: 8, unit: 'REPS', seconds: 3,
    needs: 'a low bar or rings',
    how: 'Hang under a low bar with a straight body and your heels on the floor. Pull your chest to the bar. The more upright you are, the easier.',
  },
  BAND_PULL_UP: {
    label: 'Band-assisted pull-ups', group: 'PULL', level: 'EASY', sets: 3, amount: 6, unit: 'REPS', seconds: 3,
    needs: 'a pull-up bar and a long band',
    how: 'Loop a band over the bar and put your feet in it. It helps you up. Use a lighter band as you get stronger.',
  },
  NEGATIVE_PULL_UP: {
    label: 'Slow lowering pull-ups', group: 'PULL', level: 'EASY', sets: 3, amount: 4, unit: 'REPS', seconds: 8,
    needs: 'a pull-up bar and a step',
    how: 'Start with your chin above the bar, using a step. Lower yourself as slowly as you can until your arms are straight.',
  },
  CHIN_UP: {
    label: 'Chin-ups', group: 'PULL', level: 'MEDIUM', sets: 3, amount: 5, unit: 'REPS', seconds: 3,
    needs: 'a pull-up bar',
    how: 'Hang with your palms facing you and pull until your chin is above the bar. Your biceps help more than in a pull-up.',
  },
  PULL_UP: {
    label: 'Pull-ups', group: 'PULL', level: 'HARD', sets: 3, amount: 5, unit: 'REPS', seconds: 3,
    needs: 'a pull-up bar',
    how: 'Hang with your palms facing away. Pull until your chin is above the bar, then lower yourself until your arms are straight.',
  },
  INCLINE_PUSH_UP: {
    label: 'Incline push-ups', group: 'PUSH', level: 'EASY', sets: 3, amount: 10, unit: 'REPS', seconds: 3,
    needs: 'a bench or table',
    how: 'Push-ups with your hands on something stable. The higher your hands are, the easier it is.',
  },
  PUSH_UP: {
    label: 'Push-ups', group: 'PUSH', level: 'MEDIUM', sets: 3, amount: 10, unit: 'REPS', seconds: 3,
    how: 'Lower your chest almost to the floor, then push up. Keep a straight line from your head to your heels.',
  },
  PIKE_PUSH_UP: {
    label: 'Pike push-ups', group: 'PUSH', level: 'HARD', sets: 3, amount: 6, unit: 'REPS', seconds: 3,
    how: 'Make an upside-down V with your hips high. Lower your head towards the floor between your hands, then push up. Trains your shoulders.',
  },
  DIP: {
    label: 'Dips', group: 'PUSH', level: 'HARD', sets: 3, amount: 6, unit: 'REPS', seconds: 3,
    needs: 'parallel bars',
    how: 'Hold yourself up between two bars. Lower yourself until your upper arms are about level, then push up.',
  },
  BODY_WEIGHT_SQUAT: {
    label: 'Body weight squats', group: 'LEGS', level: 'EASY', sets: 3, amount: 15, unit: 'REPS', seconds: 3,
    how: 'Sit down until your thighs are about level, with your arms in front of you for balance. Keep your heels on the floor.',
  },
  REVERSE_LUNGE: {
    label: 'Reverse lunges', group: 'LEGS', level: 'EASY', sets: 3, amount: 8, unit: 'PER_LEG', seconds: 3,
    how: 'Step back and lower your back knee almost to the floor. Push through your front foot to stand up. Switch legs.',
  },
  STEP_UP: {
    label: 'Step-ups', group: 'LEGS', level: 'EASY', sets: 3, amount: 8, unit: 'PER_LEG', seconds: 3,
    needs: 'a box or bench',
    how: 'Put your whole foot on the box and stand up on it without pushing off with the other leg. Step down slowly.',
  },
  WALL_SIT: {
    label: 'Wall sit', group: 'LEGS', level: 'EASY', sets: 3, amount: 30, unit: 'SECONDS', seconds: 1,
    needs: 'a wall',
    how: 'Lean your back against a wall and slide down until your thighs are level. Hold it.',
  },
  CALF_RAISE: {
    label: 'Single-leg calf raises', group: 'LEGS', level: 'MEDIUM', sets: 3, amount: 12, unit: 'PER_LEG', seconds: 3,
    needs: 'a step and something to hold',
    how: 'Stand on the edge of a step on one foot. Rise as high as you can, then slowly lower your heel below the step.',
  },
  BULGARIAN_SPLIT_SQUAT: {
    label: 'Bulgarian split squats', group: 'LEGS', level: 'MEDIUM', sets: 3, amount: 8, unit: 'PER_LEG', seconds: 3,
    needs: 'a bench',
    how: 'Put your back foot on a bench. Lower yourself until your front thigh is about level, then push up through your front foot.',
  },
  PISTOL_SQUAT: {
    label: 'Pistol squats', group: 'LEGS', level: 'HARD', sets: 3, amount: 4, unit: 'PER_LEG', seconds: 4,
    how: 'Squat all the way down on one leg with the other leg straight in front of you, then stand up. Hold on to something at first.',
  },
  PLANK: {
    label: 'Plank', group: 'CORE', level: 'EASY', sets: 3, amount: 30, unit: 'SECONDS', seconds: 1,
    how: 'Rest on your forearms and toes. Make a straight line from your head to your heels, and do not let your hips sag.',
  },
  DEAD_BUG: {
    label: 'Dead bug', group: 'CORE', level: 'EASY', sets: 3, amount: 8, unit: 'PER_SIDE', seconds: 4,
    how: 'Lie on your back with your arms up and your knees above your hips. Lower one arm and the opposite leg, and keep your lower back on the floor.',
  },
  BIRD_DOG: {
    label: 'Bird dog', group: 'CORE', level: 'EASY', sets: 3, amount: 8, unit: 'PER_SIDE', seconds: 4,
    how: 'On hands and knees, reach one arm forward and the opposite leg back. Keep your hips level and your back still.',
  },
  GLUTE_BRIDGE: {
    label: 'Glute bridge', group: 'CORE', level: 'EASY', sets: 3, amount: 12, unit: 'REPS', seconds: 3,
    how: 'Lie on your back with your knees bent. Lift your hips until your knees, hips and shoulders are in line, then lower them.',
  },
  SIDE_PLANK: {
    label: 'Side plank', group: 'CORE', level: 'MEDIUM', sets: 3, amount: 20, unit: 'SECONDS_PER_SIDE', seconds: 1,
    how: 'Rest on one forearm and the side of your foot. Lift your hips until your body is a straight line.',
  },
  HOLLOW_HOLD: {
    label: 'Hollow hold', group: 'CORE', level: 'MEDIUM', sets: 3, amount: 20, unit: 'SECONDS', seconds: 1,
    how: 'Lie on your back and lift your shoulders and straight legs a little. Keep your lower back pressed into the floor.',
  },
  LEG_RAISE: {
    label: 'Lying leg raises', group: 'CORE', level: 'MEDIUM', sets: 3, amount: 8, unit: 'REPS', seconds: 4,
    how: 'Lie on your back and lift your straight legs until they point up. Lower them slowly, only as far as your lower back stays on the floor.',
  },
  HANGING_KNEE_RAISE: {
    label: 'Hanging knee raises', group: 'CORE', level: 'HARD', sets: 3, amount: 8, unit: 'REPS', seconds: 3,
    needs: 'a pull-up bar',
    how: 'Hang from a bar and lift your knees to hip height or higher. Lower them slowly, without swinging.',
  },
  POGO_JUMPS: {
    label: 'Pogo jumps', group: 'ANKLES', level: 'EASY', sets: 3, amount: 20, unit: 'REPS', seconds: 0.5,
    how: 'Small, quick jumps from your ankles. Keep your knees almost straight and touch the ground as briefly as you can.',
  },
  POGO_FORWARD: {
    label: 'Moving pogos', group: 'ANKLES', level: 'EASY', sets: 3, amount: 15, unit: 'METRES', seconds: 0.6,
    how: 'Pogo jumps while travelling forward a little each time. Stay tall and land on the balls of your feet.',
  },
  POGO_SIDE: {
    label: 'Side-to-side pogos', group: 'ANKLES', level: 'EASY', sets: 3, amount: 20, unit: 'REPS', seconds: 0.5,
    how: 'Pogo jumps a few centimetres to the left and right, with your feet together.',
  },
  POGO_ALTERNATING: {
    label: 'Alternating pogos', group: 'ANKLES', level: 'EASY', sets: 3, amount: 20, unit: 'REPS', seconds: 0.5,
    how: 'Pogo jumps in which your feet switch between front and back each time.',
  },
  JUMP_ROPE: {
    label: 'Jump rope', group: 'ANKLES', level: 'EASY', sets: 3, amount: 45, unit: 'SECONDS', seconds: 1,
    needs: 'a rope',
    how: 'Low, relaxed jumps with a quick rhythm. Let your ankles do the work.',
  },
  LINE_HOPS: {
    label: 'Line hops', group: 'ANKLES', level: 'EASY', sets: 3, amount: 20, unit: 'SECONDS', seconds: 1,
    how: 'Hop forward and back over a line with both feet, low and as fast as you can control.',
  },
  POGO_HIGH: {
    label: 'High pogos', group: 'ANKLES', level: 'MEDIUM', sets: 3, amount: 10, unit: 'REPS', seconds: 0.8,
    how: 'Pogo jumps as high as you can, still with stiff ankles and a short ground contact.',
  },
  POGO_SINGLE_LEG: {
    label: 'Single-leg pogos', group: 'ANKLES', level: 'MEDIUM', sets: 3, amount: 12, unit: 'PER_LEG', seconds: 0.5,
    how: 'Pogo jumps on one leg. Keep your hips level and do not let your heel drop to the ground.',
  },
  ANKLING: {
    label: 'Ankling', group: 'SKIPS', level: 'EASY', sets: 3, amount: 20, unit: 'METRES', seconds: 1,
    how: 'Tiny, fast steps. Pull your toes up and strike down under your hips.',
  },
  A_SKIP: {
    label: 'A-skip', group: 'SKIPS', level: 'EASY', sets: 3, amount: 20, unit: 'METRES', seconds: 0.6,
    how: 'Skip with one knee to hip height. Push the other foot down hard and stay tall.',
  },
  HIGH_KNEES: {
    label: 'Fast high knees', group: 'SKIPS', level: 'EASY', sets: 3, amount: 20, unit: 'METRES', seconds: 0.7,
    how: 'Run with knees to hip height and quick, light ground contacts. Move forward slowly.',
  },
  B_SKIP: {
    label: 'B-skip', group: 'SKIPS', level: 'MEDIUM', sets: 3, amount: 20, unit: 'METRES', seconds: 0.7,
    how: 'An A-skip in which you extend your leg forward, then sweep it back to the ground under your hips.',
  },
  POWER_SKIP_HIGH: {
    label: 'Power skips for height', group: 'SKIPS', level: 'MEDIUM', sets: 3, amount: 20, unit: 'METRES', seconds: 0.6,
    how: 'Skip as high as you can. Drive your knee and the opposite arm up.',
  },
  POWER_SKIP_LONG: {
    label: 'Power skips for distance', group: 'SKIPS', level: 'MEDIUM', sets: 3, amount: 30, unit: 'METRES', seconds: 0.4,
    how: 'Skip as far as you can with each push. Extend your hip fully behind you.',
  },
  STRAIGHT_LEG_BOUNDS: {
    label: 'Straight-leg bounds', group: 'SKIPS', level: 'MEDIUM', sets: 3, amount: 20, unit: 'METRES', seconds: 0.4,
    how: 'Run with almost straight legs and pull the ground back with your hamstrings and glutes.',
  },
  COUNTERMOVEMENT_JUMP: {
    label: 'Vertical jumps', group: 'JUMPS', level: 'EASY', sets: 3, amount: 5, unit: 'REPS', seconds: 4,
    how: 'Dip quickly, swing your arms and jump as high as you can. Land softly and reset before the next one.',
  },
  SQUAT_JUMP: {
    label: 'Squat jumps with pause', group: 'JUMPS', level: 'EASY', sets: 3, amount: 6, unit: 'REPS', seconds: 5,
    how: 'Hold a half squat for two seconds, then jump straight up without dipping first.',
  },
  SPLIT_SQUAT_JUMP: {
    label: 'Split squat jumps', group: 'JUMPS', level: 'MEDIUM', sets: 3, amount: 6, unit: 'PER_LEG', seconds: 2.5,
    how: 'Jump up from a lunge and land in the same lunge. Do all reps on one side, then switch.',
  },
  BROAD_JUMP: {
    label: 'Broad jump', group: 'JUMPS', level: 'MEDIUM', sets: 3, amount: 5, unit: 'REPS', seconds: 5,
    how: 'Jump forward as far as you can with both feet. Hold the landing, then reset.',
  },
  STAIR_JUMPS: {
    label: 'Two-leg stair jumps', group: 'JUMPS', level: 'MEDIUM', sets: 3, amount: 8, unit: 'REPS', seconds: 2,
    needs: 'stairs',
    how: 'Jump up the stairs with both feet, one or two steps at a time. Walk back down.',
  },
  LUNGE_JUMPS: {
    label: 'Alternating lunge jumps', group: 'JUMPS', level: 'HARD', sets: 3, amount: 6, unit: 'PER_LEG', seconds: 1.5,
    how: 'Jump up from a lunge, switch legs in the air and land in a lunge on the other side.',
  },
  BROAD_JUMP_REPEAT: {
    label: 'Repeated broad jumps', group: 'JUMPS', level: 'HARD', sets: 3, amount: 5, unit: 'REPS', seconds: 1.5,
    how: 'Broad jumps in a row. Use each landing to spring straight into the next jump.',
  },
  TUCK_JUMP: {
    label: 'Tuck jumps', group: 'JUMPS', level: 'HARD', sets: 3, amount: 6, unit: 'REPS', seconds: 1.2,
    how: 'Jump up and bring your knees towards your chest. Leave the ground again right away.',
  },
  HURDLE_JUMPS: {
    label: 'Hurdle jumps', group: 'JUMPS', level: 'HARD', sets: 3, amount: 5, unit: 'REPS', seconds: 1.2,
    needs: 'low hurdles',
    how: 'Jump over a row of low hurdles with both feet, and one short ground contact between them.',
  },
  EASY_BOUNDS: {
    label: 'Easy bounds', group: 'BOUNDS', level: 'MEDIUM', sets: 3, amount: 20, unit: 'METRES', seconds: 0.35,
    how: 'Run with long, floating strides at about 70% effort. Learn the rhythm before you go all out.',
  },
  UPHILL_BOUNDS: {
    label: 'Uphill bounds', group: 'BOUNDS', level: 'MEDIUM', sets: 4, amount: 30, unit: 'METRES', seconds: 0.4,
    needs: 'a gentle hill',
    how: 'Bound up a gentle hill with a strong push and a high knee. The slope makes the landings softer.',
  },
  ALTERNATING_BOUNDS: {
    label: 'Power bounds', group: 'BOUNDS', level: 'HARD', sets: 3, amount: 30, unit: 'METRES', seconds: 0.3,
    how: 'Leap from one leg to the other for as much distance as you can with each stride.',
  },
  SINGLE_LEG_BOUNDS: {
    label: 'Single-leg bounds', group: 'BOUNDS', level: 'HARD', sets: 3, amount: 5, unit: 'PER_LEG', seconds: 0.8,
    how: 'Bound forward on the same leg. Cycle it through under you and cover distance with each contact.',
  },
  TRIPLE_JUMP: {
    label: 'Standing triple jump', group: 'BOUNDS', level: 'HARD', sets: 3, amount: 3, unit: 'REPS', seconds: 8,
    how: 'Push off with both feet, land on one leg, leap to the other, then land on both.',
  },
  BOUNDS_TO_SPRINT: {
    label: 'Bounds into a sprint', group: 'BOUNDS', level: 'HARD', sets: 3, amount: 40, unit: 'METRES', seconds: 0.25,
    how: 'Bound for the first half, then go over into a fast, relaxed run for the rest.',
  },
  HOP_AND_HOLD: {
    label: 'Hop and hold', group: 'HOPS', level: 'EASY', sets: 3, amount: 5, unit: 'PER_LEG', seconds: 5,
    how: 'Hop forward and hold the landing for three seconds. Keep your knee in line with your toes.',
  },
  HOP_FORWARD: {
    label: 'Forward hops', group: 'HOPS', level: 'MEDIUM', sets: 3, amount: 6, unit: 'PER_LEG', seconds: 0.8,
    how: 'Hop forward on one leg without stopping. Aim for rhythm and control before distance.',
  },
  HOP_LINE_FAST: {
    label: 'Fast single-leg line hops', group: 'HOPS', level: 'MEDIUM', sets: 3, amount: 10, unit: 'PER_LEG', seconds: 0.5,
    how: 'Hop forward and back over a line on one leg, low and quick.',
  },
  STEP_UP_JUMP: {
    label: 'Step-up jumps', group: 'HOPS', level: 'MEDIUM', sets: 3, amount: 6, unit: 'PER_LEG', seconds: 3,
    needs: 'a low box or bench',
    how: 'Put one foot on the box, drive up into a jump and bring your other knee up. Land softly.',
  },
  HOP_UPHILL: {
    label: 'Uphill hops', group: 'HOPS', level: 'HARD', sets: 3, amount: 8, unit: 'PER_LEG', seconds: 1,
    needs: 'a gentle hill',
    how: 'Hop up a gentle hill on one leg with a full push. Walk back down.',
  },
  HOP_HURDLES: {
    label: 'Single-leg hurdle hops', group: 'HOPS', level: 'HARD', sets: 3, amount: 4, unit: 'PER_LEG', seconds: 1,
    needs: 'very low hurdles',
    how: 'Hop over a row of very low hurdles on one leg, with short ground contacts.',
  },
  SINGLE_LEG_JUMP: {
    label: 'Single-leg vertical jumps', group: 'HOPS', level: 'HARD', sets: 3, amount: 5, unit: 'PER_LEG', seconds: 4,
    how: 'Jump as high as you can from one leg and land on the same leg. Reset between jumps.',
  },
  REAR_FOOT_JUMP: {
    label: 'Rear-foot-raised split jumps', group: 'HOPS', level: 'HARD', sets: 3, amount: 5, unit: 'PER_LEG', seconds: 3,
    needs: 'a bench',
    how: 'Put your back foot on a bench, lower into a split squat and jump up from your front leg.',
  },
  SKATER_HOLD: {
    label: 'Skater jumps with hold', group: 'SIDE', level: 'EASY', sets: 3, amount: 5, unit: 'PER_LEG', seconds: 3.5,
    how: 'Jump sideways from one leg to the other. Hold each landing for two seconds.',
  },
  LATERAL_LINE_HOPS: {
    label: 'Sideways line hops', group: 'SIDE', level: 'EASY', sets: 3, amount: 20, unit: 'SECONDS', seconds: 1,
    how: 'Hop left and right over a line with both feet, low and fast.',
  },
  SKATER_JUMPS: {
    label: 'Skater jumps', group: 'SIDE', level: 'MEDIUM', sets: 3, amount: 8, unit: 'PER_LEG', seconds: 1.5,
    how: 'Jump sideways from one leg to the other without stopping. Push off with the outer leg.',
  },
  ZIGZAG_HOPS: {
    label: 'Zigzag hops', group: 'SIDE', level: 'MEDIUM', sets: 3, amount: 6, unit: 'PER_LEG', seconds: 0.8,
    how: 'Hop forward on one leg while you zigzag across a line.',
  },
  LATERAL_HURDLE_JUMPS: {
    label: 'Sideways hurdle jumps', group: 'SIDE', level: 'HARD', sets: 3, amount: 8, unit: 'REPS', seconds: 0.8,
    needs: 'a low hurdle',
    how: 'Jump sideways back and forth over a low hurdle with both feet and short ground contacts.',
  },
  SNAP_DOWN: {
    label: 'Snap-downs', group: 'BOX', level: 'EASY', sets: 3, amount: 5, unit: 'REPS', seconds: 4,
    how: 'Stand tall on your toes, then drop quickly into a quarter squat and freeze. This teaches you to land.',
  },
  FAST_STEP_TAPS: {
    label: 'Fast step taps', group: 'BOX', level: 'EASY', sets: 3, amount: 20, unit: 'SECONDS', seconds: 1,
    needs: 'a low step',
    how: 'Tap the step with the balls of your feet, switching feet as fast as you can.',
  },
  BOX_JUMP: {
    label: 'Box jumps', group: 'BOX', level: 'EASY', sets: 3, amount: 5, unit: 'REPS', seconds: 6,
    needs: 'a box',
    how: 'Jump onto the box, land softly and stand up. Step down instead of jumping down.',
  },
  DROP_LANDING: {
    label: 'Drop landings', group: 'BOX', level: 'MEDIUM', sets: 3, amount: 5, unit: 'REPS', seconds: 6,
    needs: 'a 20 to 30 cm box',
    how: 'Step off the box, land on both feet and hold it. Your landing should be quiet.',
  },
  SEATED_BOX_JUMP: {
    label: 'Seated box jumps', group: 'BOX', level: 'MEDIUM', sets: 3, amount: 5, unit: 'REPS', seconds: 8,
    needs: 'a bench and a box',
    how: 'Sit on a bench and jump onto a box from there, without rocking back first.',
  },
  SINGLE_LEG_BOX_JUMP: {
    label: 'Single-leg box jumps', group: 'BOX', level: 'HARD', sets: 3, amount: 4, unit: 'PER_LEG', seconds: 6,
    needs: 'a low box',
    how: 'Jump onto a low box from one leg and land on both feet. Step down.',
  },
  DEPTH_JUMP: {
    label: 'Depth jumps', group: 'BOX', level: 'HARD', sets: 3, amount: 5, unit: 'REPS', seconds: 8,
    needs: 'a 20 to 40 cm box',
    how: 'Step off the box and jump up as high as you can the moment you land.',
  },
  DEPTH_TO_BROAD_JUMP: {
    label: 'Depth jump to broad jump', group: 'BOX', level: 'HARD', sets: 3, amount: 4, unit: 'REPS', seconds: 10,
    needs: 'a 20 to 30 cm box',
    how: 'Step off the box and jump forward as far as you can the moment you land.',
  },
};
