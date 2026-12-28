// The training rules, without anything that touches the screen or storage.
// Saved data has the same format as the Android app's state.json.

import { EXERCISES, UNITS } from './exercises.js';

/** As many trainings as there can be. `count` in the state says how many are used. */
export const TRAININGS = ['A', 'B', 'C', 'D'];
export const COUNT_RANGE = [1, TRAININGS.length];
export const SETS_RANGE = [1, 10];
export const REST_RANGE = [0, 600]; // Seconds. Zero means the rest timer is off.
export const REST_STEP = 30;
export const MAX_WEIGHT_KG = 500;
export const WEIGHT_STEP_KG = 2.5;
export const FAILURES_BEFORE_DECREASE = 3;
/** Every exercise with weight starts with an empty bar. */
const START_WEIGHT_KG = 20;
export const PLATE_SIZES_KG = [25, 20, 15, 10, 5, 2.5, 1.25];
const PLATE_UNIT_KG = 1.25;

const RESULTS = ['PENDING', 'DONE', 'FAILED'];

export function defaultState() {
  return {
    version: 2,
    count: 2,
    next: 'A',
    // Trainings above the count keep their exercises, for when the user wants them back.
    plans: { A: ['SQUAT', 'BENCH_PRESS', 'ROW'], B: ['SQUAT', 'DEADLIFT', 'SHOULDER_PRESS'], C: [], D: [] },
    settings: {}, // Only the exercises that changed. The others use their own defaults.
    active: null,
    history: [],
    restSeconds: 180,
    lightRestSeconds: 90,
    restEndsAt: null,
    barKg: 20,
    plates: [...PLATE_SIZES_KG],
  };
}

// ---------- The trainings and what is in them ----------

export const trainingLabel = (training) => `Training ${training}`;

export function trainingsInUse(state) {
  return TRAININGS.slice(0, state.count);
}

/** The training to do next. Skips the ones without exercises, and is null if all are empty. */
export function nextTraining(state) {
  const inUse = trainingsInUse(state);
  const first = Math.max(0, inUse.indexOf(state.next));
  return [...inUse.slice(first), ...inUse.slice(0, first)].find((t) => state.plans[t].length > 0) ?? null;
}

/** Adds the exercise at the end of the training, or takes it out. */
export function toggleExercise(state, training, exercise) {
  const plan = state.plans[training];
  const changed = plan.includes(exercise) ? plan.filter((e) => e !== exercise) : [...plan, exercise];
  return { ...state, plans: { ...state.plans, [training]: changed } };
}

/** Swaps the exercise with the one before it. */
export function moveUp(state, training, exercise) {
  const plan = [...state.plans[training]];
  const i = plan.indexOf(exercise);
  if (i < 1) return state;
  [plan[i - 1], plan[i]] = [plan[i], plan[i - 1]];
  return { ...state, plans: { ...state.plans, [training]: plan } };
}

/** How much to do: `sets`, `amount` and, for exercises with weight only, `weightKg`. */
export function settingsFor(state, exercise) {
  const { sets, amount, weighted } = EXERCISES[exercise];
  return state.settings[exercise] ?? { weightKg: weighted ? START_WEIGHT_KG : null, sets, amount };
}

export function withSettings(state, exercise, change) {
  const settings = { ...state.settings, [exercise]: { ...settingsFor(state, exercise), ...change } };
  return { ...state, settings };
}

/** Exercises with weight have their own, longer rest. */
function restAfter(state, exercise) {
  return EXERCISES[exercise].weighted ? state.restSeconds : state.lightRestSeconds;
}

// ---------- Time ----------

/** Getting into position and marking the set, for every set. */
const SET_UP_SECONDS = 10;

/** The estimated time to do one set, without rest. */
export function setSeconds(exercise, amount) {
  const { unit, seconds } = EXERCISES[exercise];
  return Math.round(amount * (UNITS[unit].sides ? 2 : 1) * seconds);
}

/** The estimated time for one exercise, with a rest after every set. */
export function exerciseSeconds(state, exercise) {
  const { sets, amount } = settingsFor(state, exercise);
  return sets * (setSeconds(exercise, amount) + SET_UP_SECONDS + restAfter(state, exercise));
}

/** The estimated time for a whole training. There is no rest after the last set. */
export function trainingSeconds(state, training) {
  const plan = state.plans[training];
  if (plan.length === 0) return 0;
  return plan.reduce((sum, exercise) => sum + exerciseSeconds(state, exercise), -restAfter(state, plan.at(-1)));
}

/** For example "about 5.5 min". Rounded to half minutes, and to whole ones from 10 minutes. */
export function aboutText(seconds) {
  const halves = Math.max(1, Math.floor((seconds + 15) / 30));
  return `about ${halves < 20 ? halves / 2 : Math.floor((seconds + 30) / 60)} min`;
}

/** For example "3 × 8 per leg" or "3 × 20 m". */
export function doseText(exercise, sets, amount) {
  return `${sets} × ${amount}${UNITS[EXERCISES[exercise].unit].suffix}`;
}

// ---------- Doing a training ----------

/** Starts the next training, or keeps the one already in progress. */
export function startWorkout(state) {
  const training = nextTraining(state);
  if (state.active || !training) return state;
  const exercises = state.plans[training].map((exercise) => {
    const { weightKg, sets, amount } = settingsFor(state, exercise);
    return { exercise, weightKg, amount, sets: Array(sets).fill('PENDING') };
  });
  return { ...state, active: { training, label: trainingLabel(training), finishedAt: null, exercises } };
}

export function pendingSets(workout) {
  return workout.exercises.flatMap((log) => log.sets).filter((r) => r === 'PENDING').length;
}

/** Changes the result of a set. Marking it as done starts the rest, unless it was the last set. */
export function tapSet(state, exercise, setIndex, now) {
  const workout = state.active;
  if (!workout) return state;
  const restSeconds = restAfter(state, exercise);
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
  let { restEndsAt } = state;
  if (result === 'DONE') restEndsAt = restSeconds > 0 ? now + restSeconds * 1000 : null;
  if (result === 'PENDING' || pendingSets(active) === 0) restEndsAt = null;
  return { ...state, active, restEndsAt };
}

export function stopRest(state) {
  return { ...state, restEndsAt: null };
}

/** Saves the training, sets the next weight of the exercises with weight and moves on to the next training. */
export function finishWorkout(state, now) {
  const workout = state.active;
  if (!workout) return state;
  const settings = { ...state.settings };
  for (const log of workout.exercises) {
    const current = settingsFor(state, log.exercise);
    // A weight changed by hand during the training is the user's choice, so it stays.
    if (log.weightKg !== null && current.weightKg === log.weightKg) {
      settings[log.exercise] = { ...current, weightKg: nextWeight(log, state.history) };
    }
  }
  const inUse = trainingsInUse(state);
  return {
    ...state,
    settings,
    next: inUse[(inUse.indexOf(workout.training) + 1) % inUse.length],
    active: null,
    history: [...state.history, { ...workout, finishedAt: now }],
    restEndsAt: null,
  };
}

export function discardWorkout(state) {
  return { ...state, active: null, restEndsAt: null };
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

// ---------- Saved data ----------

export function encodeState(state) {
  return JSON.stringify(state);
}

/** Reads saved or imported data. Throws if anything in it is not what the app expects. */
export function decodeState(text, now = Date.now()) {
  let json = JSON.parse(text);
  check(isObject(json), 'not a Barbell file');
  if (json.version === 1) json = fromVersion1(json, now);
  check(json.version === 2 && isWithin(json.count, COUNT_RANGE), 'not a Barbell file');
  check(TRAININGS.includes(json.next), 'next');
  check(isObject(json.plans) && isObject(json.settings), 'plans');

  const plans = {};
  for (const training of TRAININGS) {
    const plan = json.plans[training];
    check(Array.isArray(plan) && plan.every(isExercise) && new Set(plan).size === plan.length, 'plan');
    plans[training] = [...plan];
  }
  const settings = {};
  for (const [exercise, s] of Object.entries(json.settings)) {
    check(isExercise(exercise) && isObject(s) && isWithin(s.sets, SETS_RANGE), exercise);
    check(isAmount(exercise, s.amount), exercise);
    settings[exercise] = { weightKg: decodeWeight(exercise, s.weightKg), sets: s.sets, amount: s.amount };
  }
  const { restSeconds, lightRestSeconds, barKg, plates } = json;
  const restEndsAt = json.restEndsAt ?? null;
  check(isWithin(restSeconds, REST_RANGE) && isWithin(lightRestSeconds, REST_RANGE), 'restSeconds');
  check(restEndsAt === null || Number.isFinite(restEndsAt), 'restEndsAt');
  check(isWeight(barKg), 'barKg');
  check(Array.isArray(plates) && plates.every((p) => PLATE_SIZES_KG.includes(p)), 'plates');
  check(Array.isArray(json.history), 'history');
  return {
    version: 2,
    count: json.count,
    next: json.next,
    plans,
    settings,
    active: json.active == null ? null : decodeWorkout(json.active, false),
    history: json.history.map((workout) => decodeWorkout(workout, true)),
    restSeconds,
    lightRestSeconds,
    restEndsAt,
    barKg,
    plates: [...plates],
  };
}

function decodeWorkout(workout, finished) {
  check(isObject(workout) && TRAININGS.includes(workout.training), 'training');
  check(typeof workout.label === 'string' && workout.label.length <= 40, 'label');
  check(!finished || Number.isFinite(workout.finishedAt), 'finishedAt');
  check(Array.isArray(workout.exercises), 'exercises');
  return {
    training: workout.training,
    label: workout.label,
    finishedAt: finished ? workout.finishedAt : null,
    exercises: workout.exercises.map((log) => {
      check(isObject(log) && isExercise(log.exercise) && isAmount(log.exercise, log.amount), 'exercise');
      check(Array.isArray(log.sets) && log.sets.every((r) => RESULTS.includes(r)), 'sets');
      const weightKg = decodeWeight(log.exercise, log.weightKg);
      return { exercise: log.exercise, weightKg, amount: log.amount, sets: [...log.sets] };
    }),
  };
}

/**
 * Before version 2 there were two fixed barbell trainings, and separately Plyo A and B.
 * The plyo trainings that had exercises become Training C and D. Nothing else changes.
 */
function fromVersion1(old, now) {
  const defaults = defaultState();
  const plyo = old.plyo ?? { plans: { A: [], B: [] }, doses: {}, active: null, history: [], restSeconds: 90 };
  check(isObject(old.settings) && isObject(plyo) && isObject(plyo.plans) && isObject(plyo.doses), 'version 1');
  check(old.nextTraining === 'A' || old.nextTraining === 'B', 'version 1 nextTraining');
  check(Array.isArray(old.history) && Array.isArray(plyo.history), 'version 1 history');

  const settings = { ...plyo.doses };
  for (const [exercise, s] of Object.entries(old.settings)) {
    check(isObject(s), 'version 1 settings');
    settings[exercise] = { weightKg: s.weightKg, sets: s.sets, amount: s.reps };
  }
  const barbell = (w) => ({
    ...w,
    label: trainingLabel(w.training),
    exercises: w.exercises.map(({ reps, ...log }) => ({ ...log, amount: reps })),
  });
  const plans = { ...defaults.plans };
  const days = ['A', 'B'].filter((day) => plyo.plans[day].length > 0);
  days.forEach((day, i) => (plans[TRAININGS[2 + i]] = plyo.plans[day]));
  const trainingFor = (day) => TRAININGS[2 + Math.max(0, days.indexOf(day))];
  const plyometric = ({ day, ...w }) => ({ ...w, training: trainingFor(day), label: `Plyo ${day}` });

  const history = [...old.history.map(barbell), ...plyo.history.map(plyometric)];
  let active = old.active ? barbell(old.active) : null;
  if (plyo.active) {
    const workout = plyometric(plyo.active);
    // Only one training can be in progress now. If there were two, the plyo one is saved as it is.
    if (!active) active = workout;
    else if (pendingSets(workout) < workout.exercises.flatMap((log) => log.sets).length) {
      history.push({ ...workout, finishedAt: now });
    }
  }
  return {
    version: 2,
    count: 2 + days.length,
    next: old.nextTraining,
    plans,
    settings,
    active,
    history: history.sort((a, b) => a.finishedAt - b.finishedAt),
    // Files from before the timer and the plates don't have these.
    restSeconds: old.restSeconds ?? defaults.restSeconds,
    lightRestSeconds: plyo.restSeconds,
    restEndsAt: old.restEndsAt ?? null,
    barKg: old.barKg ?? defaults.barKg,
    plates: old.plates ?? defaults.plates,
  };
}

function isExercise(name) {
  return typeof name === 'string' && Object.hasOwn(EXERCISES, name);
}

function isAmount(exercise, amount) {
  return isWithin(amount, UNITS[EXERCISES[exercise].unit].range);
}

/** Only exercises with weight have one. */
function decodeWeight(exercise, weightKg = null) {
  check(EXERCISES[exercise].weighted ? isWeight(weightKg) : weightKg === null, `weight of ${exercise}`);
  return weightKg;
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
