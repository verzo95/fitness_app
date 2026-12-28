import * as L from '../site/logic.js';
import { PLYO_EXERCISES, PLYO_GROUPS, PLYO_LEVELS, PLYO_UNITS } from '../site/plyo-exercises.js';
import { figureAt, HEAD_RADIUS, MARK_SPACING, roundTime, SOLE } from '../site/plyo-figure.js';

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

const start = Object.keys(L.EXERCISES).reduce(
  (state, exercise) => L.withSettings(state, exercise, { weightKg: 60, sets: 3 }),
  L.defaultState(),
);
const weight = (state, exercise) => state.settings[exercise].weightKg;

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
  same(Object.keys(L.EXERCISES).map((e) => weight(state, e)), [62.5, 60, 62.5, 60, 60]);
};
tests['trainings alternate and are saved'] = () => {
  const state = train(train(start));
  same(state.history.map((w) => w.training), ['A', 'B']);
  same([state.nextTraining, state.active], ['A', null]);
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
  for (const e of Object.keys(L.EXERCISES)) state = L.withSettings(state, e, { sets: 1 });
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

const plyo = ['POGO_JUMPS', 'A_SKIP'].reduce((s, e) => L.togglePlyo(s, 'A', e), start);

tests['plyometric exercises are complete'] = () => {
  for (const e of Object.values(PLYO_EXERCISES)) {
    const { range, step } = PLYO_UNITS[e.unit];
    same([e.group in PLYO_GROUPS, e.level in PLYO_LEVELS, e.how.length > 0], [true, true, true]);
    same(e.seconds > 0, true);
    same([e.amount >= range[0], e.amount <= range[1], (e.amount - range[0]) % step], [true, true, 0]);
  }
};
tests['plyo plans keep the chosen order'] = () => {
  same(plyo.plyo.plans, { A: ['POGO_JUMPS', 'A_SKIP'], B: [] });
  same(L.togglePlyo(plyo, 'A', 'POGO_JUMPS').plyo.plans.A, ['A_SKIP']);
  same(L.startPlyo(start), start);
};
tests['plyo trainings alternate and skip an empty one'] = () => {
  const done = L.finishPlyo(L.startPlyo(plyo), 1);
  same([done.plyo.next, L.nextPlyoDay(done), L.nextPlyoDay(start)], ['B', 'A', null]);
  same(L.nextPlyoDay(L.togglePlyo(done, 'B', 'BOX_JUMP')), 'B');
};
tests['plyo leaves the barbell trainings alone'] = () => {
  const done = L.finishPlyo(L.startPlyo(plyo), 1);
  same({ ...done, plyo: null }, { ...start, plyo: null });
};
tests['plyo uses changed doses and its own rest'] = () => {
  const state = L.startPlyo(L.withPlyoDose(plyo, 'A_SKIP', { amount: 30 }));
  same(state.plyo.active.exercises[1], { exercise: 'A_SKIP', amount: 30, sets: Array(3).fill('PENDING') });
  same(L.tapPlyoSet(state, 'A_SKIP', 0, 0).restEndsAt, 90000);
  same(L.discardPlyo(L.tapPlyoSet(state, 'A_SKIP', 0, 0)).plyo.active, null);
};
tests['plyo time is estimated from sets, reps and rest'] = () => {
  same([L.plyoSetSeconds('POGO_JUMPS', 20), L.plyoSetSeconds('SKATER_JUMPS', 8)], [10, 24]);
  // Pogo jumps 3 × (10 + 10 + 90) and A-skip 3 × (12 + 10 + 90), without the last rest.
  same([L.plyoExerciseSeconds(plyo, 'POGO_JUMPS'), L.plyoDaySeconds(plyo, 'A'), L.plyoDaySeconds(plyo, 'B')], [330, 576, 0]);
  same(L.plyoDaySeconds(L.withPlyo(plyo, { restSeconds: 0 }), 'A'), 126);
  same([5, 330, 576, 584, 585, 1290].map(L.aboutText), [0.5, 5.5, 9.5, 9.5, 10, 22].map((m) => `about ${m} min`));
};
tests['plyo survives saving and loading'] = () => {
  const done = L.finishPlyo(L.startPlyo(L.withPlyoDose(plyo, 'A_SKIP', { amount: 30 })), 1);
  const state = L.tapPlyoSet(L.startPlyo(done), 'A_SKIP', 0, 5);
  same(L.decodeState(L.encodeState(state)), state);
};
tests['files from before plyometrics load and wrong ones are refused'] = () => {
  const { plyo: _, ...old } = start;
  same(L.decodeState(JSON.stringify(old)), start);
  for (const change of [{ plans: { A: ['NOPE'], B: [] } }, { doses: { A_SKIP: { sets: 3, amount: 9999 } } }, { next: 'C' }]) {
    throws(() => L.decodeState(JSON.stringify(L.withPlyo(plyo, change))));
  }
};

const moves = await (await fetch('../site/moves/plyo-moves.json')).json();
tests['figures keep their feet on the ground and their legs in one piece'] = () => {
  same(Object.keys(moves), Object.keys(PLYO_EXERCISES));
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
  const state = L.tapSet(L.startWorkout(train(start, 'ROW')), 'DEADLIFT', 0, 5);
  same(L.decodeState(L.encodeState(state)), state);
};
tests['older files without timer and plates load'] = () => {
  const { restSeconds, restEndsAt, barKg, plates, ...old } = train(start);
  same(L.decodeState(JSON.stringify(old)), train(start));
};
tests['wrong files are refused'] = () => {
  const good = train(start);
  const bad = [
    'hello',
    '[]',
    '{}',
    JSON.stringify({ ...good, nextTraining: 'C' }),
    JSON.stringify({ ...good, history: [{ training: 'A' }] }),
    JSON.stringify({ ...good, plates: [3] }),
    JSON.stringify(L.withSettings(good, 'ROW', { weightKg: '60' })),
    JSON.stringify(L.withSettings(good, 'ROW', { sets: 1000000 })),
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
