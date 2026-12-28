// The training rules, without anything that touches the screen or storage.
// Saved data has the same format as the Android app's state.json.

import { PLYO_EXERCISES, PLYO_UNITS } from './plyo-exercises.js';

export const EXERCISES = {
  SQUAT: 'Squat',
  BENCH_PRESS: 'Bench press',
  ROW: 'Row',
  DEADLIFT: 'Deadlift',
  SHOULDER_PRESS: 'Shoulder press',
};

export const TRAININGS = {
  A: { label: 'Training A', exercises: ['SQUAT', 'BENCH_PRESS', 'ROW'] },
  B: { label: 'Training B', exercises: ['SQUAT', 'DEADLIFT', 'SHOULDER_PRESS'] },
};

export const SETS_RANGE = [1, 10];
export const REPS_RANGE = [1, 30];
export const REST_RANGE = [0, 600]; // Seconds. Zero means the rest timer is off.
export const REST_STEP = 30;
export const MAX_WEIGHT_KG = 500;
export const WEIGHT_STEP_KG = 2.5;
export const FAILURES_BEFORE_DECREASE = 3;
export const PLATE_SIZES_KG = [25, 20, 15, 10, 5, 2.5, 1.25];
const PLATE_UNIT_KG = 1.25;

const RESULTS = ['PENDING', 'DONE', 'FAILED'];

export function defaultState() {
  const settings = {};
  for (const exercise of Object.keys(EXERCISES)) {
    settings[exercise] = { weightKg: 20, sets: exercise === 'DEADLIFT' ? 1 : 5, reps: 5 };
  }
  return {
    version: 1,
    nextTraining: 'A',
    settings,
    active: null,
    history: [],
    restSeconds: 180,
    restEndsAt: null,
    barKg: 20,
    plates: [...PLATE_SIZES_KG],
    plyo: defaultPlyo(),
  };
}

/** Plyometrics are separate from the barbell trainings, except for the running rest. */
function defaultPlyo() {
  return {
    plans: { A: [], B: [] },
    doses: {}, // Only the exercises the user changed. The others use their own defaults.
    next: 'A',
    active: null,
    history: [],
    restSeconds: 90,
  };
}

export function withSettings(state, exercise, change) {
  const settings = { ...state.settings, [exercise]: { ...state.settings[exercise], ...change } };
  return { ...state, settings };
}

/** Starts the next training, or keeps the one already in progress. */
export function startWorkout(state) {
  if (state.active) return state;
  const exercises = TRAININGS[state.nextTraining].exercises.map((exercise) => {
    const { weightKg, sets, reps } = state.settings[exercise];
    return { exercise, weightKg, reps, sets: Array(sets).fill('PENDING') };
  });
  return { ...state, active: { training: state.nextTraining, finishedAt: null, exercises } };
}

export function pendingSets(workout) {
  return workout.exercises.flatMap((log) => log.sets).filter((r) => r === 'PENDING').length;
}

/** Changes the result of a set. Marking it as done starts the rest, unless it was the last set. */
export function tapSet(state, exercise, setIndex, now) {
  if (!state.active) return state;
  return { ...state, ...tap(state.active, exercise, setIndex, now, state.restSeconds, state.restEndsAt) };
}

function tap(workout, exercise, setIndex, now, restSeconds, currentRest) {
  let result = null;
  const exercises = workout.exercises.map((log) => {
    if (log.exercise !== exercise) return log;
    const sets = log.sets.map((r, i) => {
      if (i !== setIndex) return r;
      result = RESULTS[(RESULTS.indexOf(r) + 1) % RESULTS.length];
      return result;
    });
    return { ...log, sets };
  });
  const active = { ...workout, exercises };

  // The second tap (failed) corrects the first one, so then the rest keeps running.
  let restEndsAt = currentRest;
  if (result === 'DONE') restEndsAt = restSeconds > 0 ? now + restSeconds * 1000 : null;
  if (result === 'PENDING' || pendingSets(active) === 0) restEndsAt = null;
  return { active, restEndsAt };
}

export function stopRest(state) {
  return { ...state, restEndsAt: null };
}

/** Saves the training, sets the next weight of each exercise in it and moves on to the other training. */
export function finishWorkout(state, now) {
  const workout = state.active;
  if (!workout) return state;
  const settings = { ...state.settings };
  for (const log of workout.exercises) {
    const current = settings[log.exercise];
    // A weight changed in Settings during the training is the user's choice, so it stays.
    if (current.weightKg === log.weightKg) {
      settings[log.exercise] = { ...current, weightKg: nextWeight(log, state.history) };
    }
  }
  return {
    ...state,
    settings,
    nextTraining: workout.training === 'A' ? 'B' : 'A',
    active: null,
    history: [...state.history, { ...workout, finishedAt: now }],
    restEndsAt: null,
  };
}

export function discardWorkout(state) {
  return { ...state, active: null, restEndsAt: null };
}

// ---------- Plyometrics ----------

/** The training to do next. Skips one without exercises, and is null if both have none. */
export function nextPlyoDay({ plyo }) {
  return [plyo.next, otherDay(plyo.next)].find((day) => plyo.plans[day].length > 0) ?? null;
}

export function plyoDose({ plyo }, exercise) {
  const { sets, amount } = plyo.doses[exercise] ?? PLYO_EXERCISES[exercise];
  return { sets, amount };
}

/** Getting into position and marking the set, for every set. */
const SET_UP_SECONDS = 10;

/** The estimated time to do one set, without rest. */
export function plyoSetSeconds(exercise, amount) {
  const { unit, seconds } = PLYO_EXERCISES[exercise];
  return Math.round(amount * (unit === 'PER_LEG' ? 2 : 1) * seconds);
}

/** The estimated time for one exercise, with a rest after every set. */
export function plyoExerciseSeconds(state, exercise) {
  const { sets, amount } = plyoDose(state, exercise);
  return sets * (plyoSetSeconds(exercise, amount) + SET_UP_SECONDS + state.plyo.restSeconds);
}

/** The estimated time for a whole training. There is no rest after the last set. */
export function plyoDaySeconds(state, day) {
  const plan = state.plyo.plans[day];
  if (plan.length === 0) return 0;
  return plan.reduce((sum, exercise) => sum + plyoExerciseSeconds(state, exercise), -state.plyo.restSeconds);
}

/** For example "about 5.5 min". Rounded to half minutes, and to whole ones from 10 minutes. */
export function aboutText(seconds) {
  const halves = Math.max(1, Math.floor((seconds + 15) / 30));
  return `about ${halves < 20 ? halves / 2 : Math.floor((seconds + 30) / 60)} min`;
}

/** For example "3 × 8 per leg" or "3 × 20 m". */
export function doseText(exercise, sets, amount) {
  return `${sets} × ${amount}${PLYO_UNITS[PLYO_EXERCISES[exercise].unit].suffix}`;
}

export function withPlyo(state, change) {
  return { ...state, plyo: { ...state.plyo, ...change } };
}

export function withPlyoDose(state, exercise, change) {
  const dose = { ...plyoDose(state, exercise), ...change };
  return withPlyo(state, { doses: { ...state.plyo.doses, [exercise]: dose } });
}

/** Adds the exercise at the end of the training, or takes it out. */
export function togglePlyo(state, day, exercise) {
  const plan = state.plyo.plans[day];
  const changed = plan.includes(exercise) ? plan.filter((e) => e !== exercise) : [...plan, exercise];
  return withPlyo(state, { plans: { ...state.plyo.plans, [day]: changed } });
}

/** Starts the next plyometric training, or keeps the one already in progress. */
export function startPlyo(state) {
  const day = nextPlyoDay(state);
  if (state.plyo.active || !day) return state;
  const exercises = state.plyo.plans[day].map((exercise) => {
    const { sets, amount } = plyoDose(state, exercise);
    return { exercise, amount, sets: Array(sets).fill('PENDING') };
  });
  return withPlyo(state, { active: { day, finishedAt: null, exercises } });
}

export function tapPlyoSet(state, exercise, setIndex, now) {
  const { active: workout, restSeconds } = state.plyo;
  if (!workout) return state;
  const { active, restEndsAt } = tap(workout, exercise, setIndex, now, restSeconds, state.restEndsAt);
  return { ...withPlyo(state, { active }), restEndsAt };
}

/** Saves the plyometric training and moves on to the other one. */
export function finishPlyo(state, now) {
  const { active, history } = state.plyo;
  if (!active) return state;
  const change = {
    next: otherDay(active.day),
    active: null,
    history: [...history, { ...active, finishedAt: now }],
  };
  return { ...withPlyo(state, change), restEndsAt: null };
}

export function discardPlyo(state) {
  return { ...withPlyo(state, { active: null }), restEndsAt: null };
}

function otherDay(day) {
  return day === 'A' ? 'B' : 'A';
}

/** An exercise only succeeds if every set was marked as done. Blank sets count as failed. */
export function succeeded(log) {
  return log.sets.every((r) => r === 'DONE');
}

/**
 * Success adds 2.5 kg. Otherwise the weight stays, until every third failure in a row at the
 * same weight, which takes 2.5 kg off.
 */
export function nextWeight(log, earlier) {
  let change = 0;
  if (succeeded(log)) change = WEIGHT_STEP_KG;
  else if (failureCount(log, earlier) === FAILURES_BEFORE_DECREASE) change = -WEIGHT_STEP_KG;
  // Rounded to two decimals, so adding steps to a weight like 60.1 stays exact.
  const next = Math.round((log.weightKg + change) * 100) / 100;
  return Math.min(Math.max(next, 0), MAX_WEIGHT_KG);
}

/** Which failure in the current round of three the failed log is: 1, 2 or 3. */
export function failureCount(log, earlier) {
  let inARow = 1;
  for (const workout of [...earlier].reverse()) {
    const previous = workout.exercises.find((l) => l.exercise === log.exercise);
    if (!previous) continue;
    if (succeeded(previous) || previous.weightKg !== log.weightKg) break;
    inARow++;
  }
  return ((inARow - 1) % FAILURES_BEFORE_DECREASE) + 1;
}

/**
 * The fewest plates for one side that make the weight, or the closest weight below it.
 * Returns null if the bar alone is already heavier.
 */
export function platesFor(weightKg, barKg, plates) {
  if (weightKg < barKg) return null;
  const target = Math.floor((weightKg - barKg) / 2 / PLATE_UNIT_KG + 1e-6);
  const sizes = [...plates].sort((a, b) => b - a);

  // best[n] holds the fewest plates that add up to exactly n units, or is missing if impossible.
  const best = [[]];
  for (let n = 1; n <= target; n++) {
    for (const plate of sizes) {
      const rest = best[n - plate / PLATE_UNIT_KG];
      if (rest && (!best[n] || rest.length + 1 < best[n].length)) best[n] = [...rest, plate];
    }
  }
  const perSide = best.findLast((load) => load).sort((a, b) => b - a);
  return { perSide, totalKg: barKg + 2 * perSide.reduce((sum, p) => sum + p, 0) };
}

export function plateText(weightKg, barKg, plates) {
  const load = platesFor(weightKg, barKg, plates);
  if (!load) return `Lighter than the ${barKg} kg bar`;
  const text = load.perSide.length ? `Per side: ${load.perSide.join(' + ')}` : 'Bar only';
  const exact = weightKg - load.totalKg < 0.001;
  return exact ? text : `${text} (makes ${load.totalKg} kg)`;
}

/** Reads a typed weight, with either a comma or a point. Returns null if it is not usable. */
export function parseWeight(text) {
  if (!/^\d{1,3}([.,]\d{0,2})?$/.test(text.trim())) return null;
  const kg = Number(text.trim().replace(',', '.'));
  return kg <= MAX_WEIGHT_KG ? kg : null;
}

/** 150 becomes "2:30". */
export function formatDuration(seconds) {
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`;
}

export function encodeState(state) {
  return JSON.stringify(state);
}

/** Reads saved or imported data. Throws if anything in it is not what the app expects. */
export function decodeState(text) {
  const json = JSON.parse(text);
  const defaults = defaultState();
  check(isObject(json) && isObject(json.settings), 'not a Barbell file');
  check(json.nextTraining in TRAININGS, 'nextTraining');

  const settings = {};
  for (const exercise of Object.keys(EXERCISES)) {
    const s = json.settings[exercise];
    check(isObject(s) && isWeight(s.weightKg), exercise);
    check(isWithin(s.sets, SETS_RANGE) && isWithin(s.reps, REPS_RANGE), exercise);
    settings[exercise] = { weightKg: s.weightKg, sets: s.sets, reps: s.reps };
  }
  check(Array.isArray(json.history), 'history');
  const restSeconds = json.restSeconds ?? defaults.restSeconds;
  const restEndsAt = json.restEndsAt ?? null;
  const barKg = json.barKg ?? defaults.barKg;
  const plates = json.plates ?? defaults.plates;
  check(isWithin(restSeconds, REST_RANGE), 'restSeconds');
  check(restEndsAt === null || Number.isFinite(restEndsAt), 'restEndsAt');
  check(isWeight(barKg), 'barKg');
  check(Array.isArray(plates) && plates.every((p) => PLATE_SIZES_KG.includes(p)), 'plates');
  return {
    version: 1,
    nextTraining: json.nextTraining,
    settings,
    active: json.active == null ? null : decodeWorkout(json.active, false),
    history: json.history.map((workout) => decodeWorkout(workout, true)),
    restSeconds,
    restEndsAt,
    barKg,
    plates,
    plyo: json.plyo == null ? defaults.plyo : decodePlyo(json.plyo),
  };
}

function decodePlyo(plyo) {
  check(isObject(plyo) && isObject(plyo.plans) && isObject(plyo.doses), 'plyo');
  check(plyo.next === 'A' || plyo.next === 'B', 'plyo next');
  check(isWithin(plyo.restSeconds, REST_RANGE), 'plyo restSeconds');
  check(Array.isArray(plyo.history), 'plyo history');
  const plans = {};
  for (const day of ['A', 'B']) {
    const plan = plyo.plans[day];
    check(Array.isArray(plan) && plan.every(isPlyoExercise) && new Set(plan).size === plan.length, 'plyo plan');
    plans[day] = [...plan];
  }
  const doses = {};
  for (const [exercise, dose] of Object.entries(plyo.doses)) {
    check(isPlyoExercise(exercise) && isObject(dose), 'plyo dose');
    check(isWithin(dose.sets, SETS_RANGE) && isPlyoAmount(exercise, dose.amount), 'plyo dose');
    doses[exercise] = { sets: dose.sets, amount: dose.amount };
  }
  return {
    plans,
    doses,
    next: plyo.next,
    active: plyo.active == null ? null : decodePlyoWorkout(plyo.active, false),
    history: plyo.history.map((workout) => decodePlyoWorkout(workout, true)),
    restSeconds: plyo.restSeconds,
  };
}

function decodePlyoWorkout(workout, finished) {
  check(isObject(workout) && (workout.day === 'A' || workout.day === 'B'), 'plyo day');
  check(!finished || Number.isFinite(workout.finishedAt), 'plyo finishedAt');
  check(Array.isArray(workout.exercises), 'plyo exercises');
  return {
    day: workout.day,
    finishedAt: finished ? workout.finishedAt : null,
    exercises: workout.exercises.map((log) => {
      check(isObject(log) && isPlyoExercise(log.exercise), 'plyo exercise');
      check(isPlyoAmount(log.exercise, log.amount), 'plyo amount');
      check(Array.isArray(log.sets) && log.sets.every((r) => RESULTS.includes(r)), 'plyo sets');
      return { exercise: log.exercise, amount: log.amount, sets: [...log.sets] };
    }),
  };
}

function isPlyoExercise(name) {
  return typeof name === 'string' && Object.hasOwn(PLYO_EXERCISES, name);
}

function isPlyoAmount(exercise, amount) {
  return isWithin(amount, PLYO_UNITS[PLYO_EXERCISES[exercise].unit].range);
}

function decodeWorkout(workout, finished) {
  check(isObject(workout) && workout.training in TRAININGS, 'training');
  check(!finished || Number.isFinite(workout.finishedAt), 'finishedAt');
  check(Array.isArray(workout.exercises), 'exercises');
  return {
    training: workout.training,
    finishedAt: finished ? workout.finishedAt : null,
    exercises: workout.exercises.map((log) => {
      check(isObject(log) && log.exercise in EXERCISES && isWeight(log.weightKg), 'exercise');
      check(isWithin(log.reps, REPS_RANGE), 'reps');
      check(Array.isArray(log.sets) && log.sets.every((r) => RESULTS.includes(r)), 'sets');
      return { exercise: log.exercise, weightKg: log.weightKg, reps: log.reps, sets: [...log.sets] };
    }),
  };
}

function check(ok, what) {
  if (!ok) throw new Error(`Unexpected data: ${what}`);
}

function isObject(value) {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isWithin(value, [min, max]) {
  return Number.isInteger(value) && value >= min && value <= max;
}

function isWeight(value) {
  return Number.isFinite(value) && value >= 0 && value <= MAX_WEIGHT_KG;
}
