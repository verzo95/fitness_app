import * as L from '../site/logic.js';
import { EXERCISES, GROUPS, LEVELS, TYPES, UNITS } from '../site/exercises.js';
import { figureAt, HEAD_RADIUS, MARK_SPACING, roundTime, SOLE } from '../site/figure.js';

const tests = {};
const same = (actual, expected) => {
  const [a, e] = [JSON.stringify(actual), JSON.stringify(expected)];
  if (a !== e) throw new Error(`expected ${e} but was ${a}`);
};
const throws = (fn) => {
  try {
    fn();
  } catch {
    return;
  }
  throw new Error('expected an error');
};

/** The barbell exercises that are in the trainings at first. */
const LIFTS = ['SQUAT', 'BENCH_PRESS', 'ROW', 'DEADLIFT', 'SHOULDER_PRESS'];
const start = LIFTS.reduce(
  (state, exercise) => L.withSettings(state, exercise, { weightKg: 60, sets: 3 }),
  L.defaultState(),
);
const weight = (state, exercise) => L.settingsFor(state, exercise).weightKg;

/** Does the next training. Exercises in `failed` miss their last set, all others succeed. */
function train(state, ...failed) {
  state = L.startWorkout(state);
  for (const log of state.active.exercises) {
    log.sets.forEach((_, i) => {
      state = L.tapSet(state, log.exercise, i, 0);
      if (failed.includes(log.exercise) && i === log.sets.length - 1) {
        state = L.tapSet(state, log.exercise, i, 0);
      }
    });
  }
  return L.finishWorkout(state, 1);
}

/** The squat weight after each training. */
function squats(state, ...successes) {
  return successes.map((ok) => {
    state = ok ? train(state) : train(state, 'SQUAT');
    return weight(state, 'SQUAT');
  });
}
const Y = true;
const N = false;

tests['only successful exercises in the training go up'] = () => {
  const state = train(start, 'BENCH_PRESS');
  same(LIFTS.map((e) => weight(state, e)), [62.5, 60, 62.5, 60, 60]);
};
tests['trainings alternate and are saved'] = () => {
  const state = train(train(start));
  same(state.history.map((w) => w.training), ['A', 'B']);
  same([state.next, state.active], ['A', null]);
};
tests['third failure goes down and the count restarts'] = () =>
  same(squats(start, N, N, N, N, N, N), [60, 60, 57.5, 57.5, 57.5, 55]);
tests['success restarts the count'] = () =>
  same(squats(start, N, N, Y, N, N, N), [60, 60, 62.5, 62.5, 62.5, 60]);
tests['returning to a weight starts a new count'] = () =>
  same(squats(start, N, N, N, Y, N, N, N), [60, 60, 57.5, 60, 60, 60, 57.5]);
tests['failures are counted across alternating trainings'] = () => {
  let state = start;
  const weights = Array.from({ length: 5 }, () => {
    state = train(state, 'BENCH_PRESS');
    return weight(state, 'BENCH_PRESS');
  });
  same(weights, [60, 60, 60, 60, 57.5]);
};
tests['changing the weight by hand restarts the count'] = () => {
  const changed = L.withSettings(train(train(start, 'SQUAT'), 'SQUAT'), 'SQUAT', { weightKg: 50 });
  same(squats(changed, N, N, N), [50, 50, 47.5]);
};
tests['a weight changed during the training is kept'] = () => {
  const state = train(L.withSettings(L.startWorkout(start), 'SQUAT', { weightKg: 80 }));
  same([weight(state, 'SQUAT'), weight(state, 'ROW')], [80, 62.5]);
};
tests['blank sets count as failed'] = () => {
  let state = start;
  for (let i = 0; i < 3; i++) state = L.finishWorkout(L.startWorkout(state), 1);
  same(weight(state, 'SQUAT'), 57.5);
};
tests['failure count runs from one to three'] = () => {
  let state = start;
  const counts = Array.from({ length: 4 }, () => {
    state = train(state, 'SQUAT');
    return L.failureCount(state.history.at(-1).exercises[0], state.history.slice(0, -1));
  });
  same(counts, [1, 2, 3, 1]);
};
tests['weights stay within limits and exact'] = () => {
  const at = (weightKg) => L.withSettings(start, 'SQUAT', { weightKg });
  same(squats(at(500), Y), [500]);
  same(squats(at(1), N, N, N), [1, 1, 0]);
  same(squats(at(60.1), Y, Y, Y), [62.6, 65.1, 67.6]);
};
tests['discarding keeps the same training next'] = () =>
  same(L.discardWorkout(L.startWorkout(start)), start);

tests['rest starts after a done set and survives a correction'] = () => {
  const done = L.tapSet(L.startWorkout(start), 'SQUAT', 0, 1000);
  same(done.restEndsAt, 181000);
  const failed = L.tapSet(done, 'SQUAT', 0, 2000);
  same(failed.restEndsAt, 181000);
  same(L.tapSet(failed, 'SQUAT', 0, 3000).restEndsAt, null);
  same(L.tapSet(failed, 'SQUAT', 1, 10000).restEndsAt, 190000);
};
tests['rest stops with the training, when skipped or when off'] = () => {
  const resting = L.tapSet(L.startWorkout(start), 'SQUAT', 0, 0);
  same(
    [L.stopRest(resting), L.finishWorkout(resting, 1), L.discardWorkout(resting)].map((s) => s.restEndsAt),
    [null, null, null],
  );
  const off = L.startWorkout({ ...start, restSeconds: 0 });
  same(L.tapSet(off, 'SQUAT', 0, 0).restEndsAt, null);
};
tests['no rest after the last set'] = () => {
  let state = start;
  for (const e of LIFTS) state = L.withSettings(state, e, { sets: 1 });
  state = L.tapSet(L.tapSet(L.startWorkout(state), 'SQUAT', 0, 0), 'ROW', 0, 0);
  same(state.restEndsAt, 180000);
  same(L.tapSet(state, 'BENCH_PRESS', 0, 0).restEndsAt, null);
};

tests['plates'] = () => {
  const text = (kg, bar = 20, plates = L.PLATE_SIZES_KG) => L.plateText(kg, bar, plates);
  same(text(62.5), 'Per side: 20 + 1.25');
  same(text(147.5), 'Per side: 25 + 25 + 10 + 2.5 + 1.25');
  same(text(60, 15), 'Per side: 20 + 2.5');
  same(text(20), 'Bar only');
  same(text(17.5), 'Lighter than the 20 kg bar');
  same(text(80, 20, [20, 15]), 'Per side: 15 + 15');
  same(text(62.5, 20, [20, 10]), 'Per side: 20 (makes 60 kg)');
  same(text(60, 20, []), 'Bar only (makes 20 kg)');
  for (let kg = 20; kg <= 500; kg += 2.5) same(L.platesFor(kg, 20, L.PLATE_SIZES_KG).totalKg, kg);
};

tests['typed weights'] = () => {
  same(['62,5', '62.5', '60', '500', '0'].map(L.parseWeight), [62.5, 62.5, 60, 500, 0]);
  same(['', 'abc', '-5', '501', '1e2', '60,5,5'].map(L.parseWeight), Array(6).fill(null));
  same([L.formatDuration(150), L.formatDuration(9)], ['2:30', '0:09']);
};

const mixed = ['POGO_JUMPS', 'PLANK', 'SQUAT'].reduce((s, e) => L.toggleExercise(s, 'C', e), { ...start, count: 3, next: 'C' });

tests['exercises are complete'] = () => {
  for (const [name, e] of Object.entries(EXERCISES)) {
    const { range, step } = UNITS[e.unit];
    same([name, GROUPS[e.group].type in TYPES, e.level in LEVELS, e.how.length > 0], [name, true, true, true]);
    same(e.seconds > 0, true);
    same([e.amount >= range[0], e.amount <= range[1], (e.amount - range[0]) % step], [true, true, 0]);
  }
  // Every type and group has something in it.
  same(new Set(Object.values(EXERCISES).map((e) => e.group)).size, Object.keys(GROUPS).length);
  same(new Set(Object.values(GROUPS).map((g) => g.type)).size, Object.keys(TYPES).length);
};
tests['a training can hold any mix, in the chosen order'] = () => {
  same(mixed.plans.C, ['POGO_JUMPS', 'PLANK', 'SQUAT']);
  same(L.moveUp(mixed, 'C', 'SQUAT').plans.C, ['POGO_JUMPS', 'SQUAT', 'PLANK']);
  same(L.moveUp(mixed, 'C', 'POGO_JUMPS'), mixed);
  same(L.toggleExercise(mixed, 'C', 'PLANK').plans.C, ['POGO_JUMPS', 'SQUAT']);
  const [pogo, plank, squat] = L.startWorkout(mixed).active.exercises;
  same(pogo, { exercise: 'POGO_JUMPS', weightKg: null, amount: 20, sets: Array(3).fill('PENDING') });
  same([plank.weightKg, plank.amount, squat.weightKg], [null, 30, 60]);
};
tests['only exercises with weight change after a training'] = () => {
  const done = train(L.withSettings(mixed, 'PLANK', { amount: 45 }));
  same([weight(done, 'SQUAT'), weight(done, 'POGO_JUMPS')], [62.5, null]);
  same(L.settingsFor(done, 'PLANK'), { weightKg: null, sets: 3, amount: 45 });
  same('POGO_JUMPS' in done.settings, false);
};
tests['one to four trainings take turns and empty ones are skipped'] = () => {
  const turns = (state, n) =>
    Array.from({ length: n }, () => {
      state = train(state);
      return state.history.at(-1).training;
    }).join('');
  same(turns({ ...start, count: 1 }, 3), 'AAA');
  same(turns(mixed, 4), 'CABC');
  same(turns({ ...mixed, count: 4 }, 5), 'CABCA');
  same(turns(L.toggleExercise({ ...mixed, count: 4 }, 'D', 'PLANK'), 5), 'CDABC');
  // Fewer trainings hides the last ones, but keeps what is in them.
  same([L.nextTraining({ ...mixed, count: 2 }), { ...mixed, count: 2 }.plans.C.length], ['A', 3]);
  same(L.finishWorkout({ ...L.startWorkout(mixed), count: 2 }, 1).next, 'A');
  const empty = { ...start, plans: { A: [], B: [], C: [], D: [] } };
  same([L.nextTraining(empty), L.startWorkout(empty)], [null, empty]);
};
tests['sets without weight have their own rest'] = () => {
  const state = L.startWorkout(mixed);
  same([L.tapSet(state, 'PLANK', 0, 0).restEndsAt, L.tapSet(state, 'SQUAT', 0, 0).restEndsAt], [90000, 180000]);
};
tests['time is estimated from sets, reps and rest'] = () => {
  same([L.setSeconds('POGO_JUMPS', 20), L.setSeconds('SKATER_JUMPS', 8), L.setSeconds('SIDE_PLANK', 20)], [10, 24, 40]);
  // Pogo jumps 3 × (10 + 10 + 90), plank 3 × (30 + 10 + 90) and squat 3 × (20 + 10 + 180), without the last rest.
  same([L.exerciseSeconds(mixed, 'POGO_JUMPS'), L.trainingSeconds(mixed, 'C'), L.trainingSeconds(mixed, 'D')], [330, 1170, 0]);
  same([5, 330, 576, 584, 585, 1290].map(L.aboutText), [0.5, 5.5, 9.5, 9.5, 10, 22].map((m) => `about ${m} min`));
};

/** What the app saved before trainings could hold any exercise. */
const lift = (weightKg, sets = 5) => ({ weightKg, sets, reps: 5 });
const old = {
  version: 1,
  nextTraining: 'B',
  settings: { SQUAT: lift(72.5), BENCH_PRESS: lift(50), ROW: lift(40), DEADLIFT: lift(90, 1), SHOULDER_PRESS: lift(30) },
  active: null,
  history: [
    { training: 'A', finishedAt: 1000, exercises: [{ exercise: 'SQUAT', weightKg: 70, reps: 5, sets: ['DONE', 'DONE'] }] },
    { training: 'A', finishedAt: 3000, exercises: [{ exercise: 'SQUAT', weightKg: 72.5, reps: 5, sets: ['DONE', 'FAILED'] }] },
  ],
  restSeconds: 150,
  restEndsAt: null,
  barKg: 15,
  plates: [20, 10],
  plyo: {
    plans: { A: ['POGO_JUMPS', 'A_SKIP'], B: ['BOX_JUMP'] },
    doses: { A_SKIP: { sets: 4, amount: 25 } },
    next: 'B',
    active: null,
    history: [{ day: 'A', finishedAt: 2000, exercises: [{ exercise: 'A_SKIP', amount: 25, sets: ['DONE', 'PENDING'] }] }],
    restSeconds: 60,
  },
};
const read = (data) => L.decodeState(JSON.stringify(data), 5000);
tests['older data keeps everything, with plyo as Training C and D'] = () => {
  const state = read(old);
  same([state.version, state.count, state.next], [2, 4, 'B']);
  same(state.plans, {
    A: ['SQUAT', 'BENCH_PRESS', 'ROW'],
    B: ['SQUAT', 'DEADLIFT', 'SHOULDER_PRESS'],
    C: ['POGO_JUMPS', 'A_SKIP'],
    D: ['BOX_JUMP'],
  });
  same(L.settingsFor(state, 'SQUAT'), { weightKg: 72.5, sets: 5, amount: 5 });
  same(L.settingsFor(state, 'A_SKIP'), { weightKg: null, sets: 4, amount: 25 });
  same([state.restSeconds, state.lightRestSeconds, state.barKg, state.plates], [150, 60, 15, [20, 10]]);
  same(state.history.map((w) => [w.label, w.finishedAt]), [['Training A', 1000], ['Plyo A', 2000], ['Training A', 3000]]);
  same(state.history[1].exercises, [{ exercise: 'A_SKIP', weightKg: null, amount: 25, sets: ['DONE', 'PENDING'] }]);
  same(L.decodeState(L.encodeState(state)), state);
  // The failure before the change still counts.
  same(L.failureCount({ ...state.history[2].exercises[0] }, state.history), 2);
};
tests['older data without plyo keeps two trainings'] = () => {
  const { plyo, restSeconds, restEndsAt, barKg, plates, ...oldest } = old;
  const state = read(oldest);
  same([state.count, state.plans.C, state.restSeconds, state.lightRestSeconds], [2, [], 180, 90]);
  same(state.plates, L.PLATE_SIZES_KG);
  const onlyB = read({ ...old, plyo: { ...plyo, plans: { A: [], B: ['BOX_JUMP'] } } });
  same([onlyB.count, onlyB.plans.C, onlyB.plans.D], [3, ['BOX_JUMP'], []]);
};
tests['older trainings in progress are kept'] = () => {
  const active = { training: 'B', finishedAt: null, exercises: [{ exercise: 'DEADLIFT', weightKg: 90, reps: 5, sets: ['PENDING'] }] };
  const jumping = { day: 'B', finishedAt: null, exercises: [{ exercise: 'BOX_JUMP', amount: 5, sets: ['DONE', 'PENDING'] }] };
  const plyo = { ...old.plyo, active: jumping };
  same([read({ ...old, active }).active.label, read({ ...old, active }).active.exercises[0].amount], ['Training B', 5]);
  same([read({ ...old, plyo }).active.label, read({ ...old, plyo }).active.training], ['Plyo B', 'D']);
  // Only one can be in progress now, so the plyo one is saved with the sets that were done.
  const both = read({ ...old, active, plyo });
  same([both.active.label, both.history.at(-1).label, both.history.at(-1).finishedAt], ['Training B', 'Plyo B', 5000]);
};
const moves = await (await fetch('../site/moves/moves.json')).json();
tests['figures keep their feet on the ground and their legs in one piece'] = () => {
  same(Object.keys(moves), Object.keys(EXERCISES));
  const problems = new Set();
  for (const [name, move] of Object.entries(moves)) {
    if (!move.rise) same([name, (move.travel ?? 0) % MARK_SPACING], [name, 0]);
    /** How high the ground or what stands on it is, at a place on the screen. */
    const floor = (figure, x) => {
      const world = x + figure.camera;
      if (move.rise) return Math.floor(world / move.travel) * move.rise - figure.cameraY;
      const inRound = move.travel ? ((world % move.travel) + move.travel) % move.travel : world;
      const box = move.boxes?.find((b) => inRound > b.x + 1 && inRound < b.x + b.width - 1);
      return box?.height ?? (move.slope ?? 0) * x;
    };
    for (let i = 0; i <= 200; i++) {
      const at = ((roundTime(move) * i) / 200) * 0.99999;
      const f = figureAt(move, at);
      const report = (what) => problems.add(`${name} at ${at.toFixed(2)}: ${what}`);
      for (const side of ['near', 'far']) {
        const [hip, , ankle, toe] = f[`${side}Leg`];
        const under = Math.min(...[ankle, toe].map(([x, y]) => y - floor(f, x) - SOLE));
        if (under < -1) report(`${side} foot ${-under.toFixed(1)} too low`);
        const length = Math.hypot(hip[0] - ankle[0], hip[1] - ankle[1]);
        if (length > 64.5) report(`${side} leg ${length.toFixed(1)} long`);
      }
      for (const side of ['near', 'far']) {
        const [shoulder, , hand] = f[`${side}Arm`];
        const length = Math.hypot(shoulder[0] - hand[0], shoulder[1] - hand[1]);
        if (length > 42) report(`${side} arm ${length.toFixed(1)} long`);
        if (hand[1] < 2 && !move.rise) report(`${side} hand too low`);
      }
      if (f.head[1] < HEAD_RADIUS - 1 && !move.rise) report('head too low');
      const highest = Math.max(f.head[1] + HEAD_RADIUS, f.nearArm[2][1] + 3, f.farArm[2][1] + 3);
      if (highest > move.height) report(`needs ${highest.toFixed(0)} height`);
    }
  }
  if (problems.size > 0) throw new Error([...problems].join('\n  '));
};
tests['figures repeat without a jump'] = () => {
  for (const move of Object.values(moves).filter((m) => !m.cut)) {
    const [end, start] = [roundTime(move) - 1e-6, 0].map((t) => figureAt(move, t));
    for (const part of ['torso', 'nearLeg', 'farLeg', 'nearArm', 'farArm']) {
      same(end[part].flat().map((n) => Math.round(n * 10) + 0), start[part].flat().map((n) => Math.round(n * 10) + 0));
    }
  }
};

tests['data survives saving and loading'] = () => {
  const state = L.tapSet(L.startWorkout(train(mixed, 'SQUAT')), 'ROW', 0, 5);
  same(L.decodeState(L.encodeState(state)), state);
};
tests['wrong files are refused'] = () => {
  const good = train(mixed);
  const bad = [
    'hello',
    '[]',
    '{}',
    ...[
      { ...good, version: 3 },
      { ...good, next: 'E' },
      { ...good, count: 5 },
      { ...good, plans: { ...good.plans, D: ['NOPE'] } },
      { ...good, plans: { ...good.plans, D: ['PLANK', 'PLANK'] } },
      { ...good, history: [{ training: 'A' }] },
      { ...good, plates: [3] },
      L.withSettings(good, 'ROW', { weightKg: '60' }),
      L.withSettings(good, 'ROW', { sets: 1000000 }),
      L.withSettings(good, 'PLANK', { weightKg: 20 }),
      L.withSettings(good, 'PLANK', { amount: 9999 }),
      { ...old, nextTraining: 'C' },
      { ...old, settings: { ...old.settings, ROW: { weightKg: 40 } } },
    ].map((state) => JSON.stringify(state)),
  ];
  bad.forEach((text) => throws(() => L.decodeState(text)));
};
const lines = Object.entries(tests).map(([name, run]) => {
  try {
    run();
    return `ok    ${name}`;
  } catch (e) {
    return `FAIL  ${name}: ${e.message}`;
  }
});
const failed = lines.filter((l) => l.startsWith('FAIL')).length;
document.getElementById('out').textContent =
  `${lines.length - failed} passed, ${failed} failed\n\n${lines.join('\n')}`;
