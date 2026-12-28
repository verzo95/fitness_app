import * as L from './logic.js';
import { PLYO_EXERCISES, PLYO_GROUPS, PLYO_LEVELS, PLYO_UNITS } from './plyo-exercises.js';
import { createFigure } from './plyo-figure.js';

const STORAGE_KEY = 'barbell-state';
const app = document.getElementById('app');
const restBar = document.getElementById('rest');
const restText = document.getElementById('rest-text');
const restClose = document.getElementById('rest-close');
const dialog = document.getElementById('dialog');

let state = load();
let screen = 'home';
let plyoDay = 'A'; // Which plyometric training is being changed.
let plyoLevel = null; // Which level the exercise list shows. Null shows all.

// ---------- Saving ----------

function load() {
  const text = localStorage.getItem(STORAGE_KEY);
  if (text === null) return L.defaultState();
  try {
    return L.decodeState(text);
  } catch {
    // Set aside, so the training data in it can still be recovered.
    localStorage.setItem(`${STORAGE_KEY}-unreadable-${Date.now()}`, text);
    return L.defaultState();
  }
}

/** Saves after every change, so nothing is lost if the app closes during a training. */
function save(newState) {
  state = newState;
  try {
    localStorage.setItem(STORAGE_KEY, L.encodeState(state));
  } catch {
    showDialog('Not saved', 'Your phone refused to save this change. Check if its storage is full.', [
      ['OK', () => {}],
    ]);
  }
}

function update(newState) {
  save(newState);
  render();
}

function goTo(name) {
  screen = name;
  figures.clear();
  render();
  window.scrollTo(0, 0);
  showNewVersion();
}

// ---------- Building blocks ----------

/** Creates an element. Text always goes in as text, never as HTML. */
function h(tag, props = {}, ...children) {
  const element = document.createElement(tag);
  for (const [name, value] of Object.entries(props)) {
    if (name.startsWith('on')) element.addEventListener(name.slice(2), value);
    else if (value === true) element.setAttribute(name, '');
    else if (value !== false && value != null) element.setAttribute(name, value);
  }
  element.append(...children.flat(Infinity).filter((child) => child != null && child !== false));
  return element;
}

function button(label, onclick, props = {}) {
  return h('button', { type: 'button', onclick, ...props }, label);
}

function page(title, actions, ...content) {
  return [
    h('header', {}, h('h1', {}, title), actions.map(([label, go]) => button(label, go, { class: 'text' }))),
    h('main', {}, content),
  ];
}

function exerciseLine(name, detail, value) {
  return h(
    'div',
    { class: 'line' },
    h('div', {}, h('div', {}, name), h('div', { class: 'muted small' }, detail)),
    h('strong', {}, value),
  );
}

function logLine(log) {
  return exerciseLine(L.EXERCISES[log.exercise], `${log.sets.length} × ${log.reps}`, `${log.weightKg} kg`);
}

function plyoLine(exercise, sets, amount) {
  const { label, level } = PLYO_EXERCISES[exercise];
  return exerciseLine(label, PLYO_LEVELS[level], L.doseText(exercise, sets, amount));
}

function plyoInstructions(exercise) {
  const { how, needs } = PLYO_EXERCISES[exercise];
  return [h('p', { class: 'small' }, how), needs && h('p', { class: 'small muted' }, `You need ${needs}.`)];
}

let moves = {}; // How the figures move.
const figures = new Map(); // The figures on this screen by exercise, kept when the screen is drawn again.
let lastFrame = null;

/** A moving figure that shows the exercise. Tapping it starts or stops it. */
function plyoFigure(exercise, autoplay) {
  const move = moves[exercise];
  if (!move) return null;
  if (!figures.has(exercise)) {
    const playing = autoplay && !matchMedia('(prefers-reduced-motion: reduce)').matches;
    figures.set(exercise, { playing, seconds: move.still });
  }
  const figure = figures.get(exercise);
  const { root, draw } = createFigure(move);
  const { label } = PLYO_EXERCISES[exercise];
  const element = button(
    [root, h('span', { class: 'play', 'aria-hidden': 'true' }, '▶')],
    () => {
      figure.playing = !figure.playing;
      show();
      playFigures();
    },
    { id: `figure-${exercise}` },
  );
  const show = () => {
    element.classList.toggle('playing', figure.playing);
    element.setAttribute('aria-label', `${figure.playing ? 'Pause' : 'Play'} ${label} animation`);
  };
  element.classList.add('figure');
  Object.assign(figure, { element, draw });
  show();
  draw(figure.seconds);
  playFigures();
  return element;
}

function playFigures() {
  if (lastFrame !== null) return;
  lastFrame = performance.now();
  requestAnimationFrame(moveFigures);
}

/** Runs before every screen refresh, as long as a figure is playing. */
function moveFigures(now) {
  const playing = [...figures.values()].filter((f) => f.playing && f.element.isConnected);
  // Continues where it was after the app was in the background.
  const passed = Math.min(Math.max(now - lastFrame, 0), 100) / 1000;
  for (const figure of playing) {
    figure.seconds += passed;
    figure.draw(figure.seconds);
  }
  lastFrame = playing.length > 0 ? now : null;
  if (playing.length > 0) requestAnimationFrame(moveFigures);
}

/** How long the whole training takes. */
function plyoTotal(day) {
  const text =
    state.plyo.plans[day].length === 0
      ? `No exercises in Plyo ${day} yet.`
      : `Total ${L.aboutText(L.plyoDaySeconds(state, day))}, with rests but without warm-up`;
  return h('div', { class: 'small muted total' }, text);
}

/** Buttons are [label, action, class]. */
function showDialog(title, text, buttons) {
  dialog.replaceChildren(
    h('h2', {}, title),
    h('p', {}, text),
    h(
      'div',
      { class: 'buttons' },
      buttons.map(([label, action, style = '']) =>
        button(label, () => (dialog.close(), action()), { class: `text ${style}` }),
      ),
    ),
  );
  if (!dialog.open) dialog.showModal();
}

// ---------- Screens ----------

/** iPhones only. True when opened in a browser tab instead of from the home screen. */
const inSafariTab = navigator.standalone === false;

const screens = {
  home() {
    const { active } = state;
    const training = L.TRAININGS[active?.training ?? state.nextTraining];
    const lines = active
      ? active.exercises.map(logLine)
      : training.exercises.map((exercise) => {
          const s = state.settings[exercise];
          return exerciseLine(L.EXERCISES[exercise], `${s.sets} × ${s.reps}`, `${s.weightKg} kg`);
        });
    return page(
      'Barbell',
      [
        ['History', () => goTo('history')],
        ['Settings', () => goTo('settings')],
      ],
      inSafariTab &&
        h(
          'section',
          { class: 'card' },
          h('h2', {}, 'Install this app first'),
          h(
            'p',
            {},
            'Tap Share, then Add to Home Screen, and open Barbell from there. ' +
              'What you fill in here does not move along to the installed app.',
          ),
        ),
      h(
        'section',
        { class: 'card' },
        h('div', { class: 'label' }, active ? 'In progress' : 'Next'),
        h('h2', {}, training.label),
        lines,
        button(active ? 'Continue training' : 'Start training', () => {
          save(L.startWorkout(state));
          goTo('workout');
        }),
      ),
      !active &&
        state.history.length === 0 &&
        h('p', { class: 'small' }, 'First time? Set your starting weights in Settings.'),
      plyoHomeCard(),
    );
  },

  workout() {
    const workout = state.active;
    const finish = () => {
      save(L.finishWorkout(state, Date.now()));
      goTo('summary');
    };
    return page(
      L.TRAININGS[workout.training].label,
      [['Home', () => goTo('home')]],
      h('p', { class: 'small' }, "Tap a set once if you did all reps, twice if you didn't."),
      workout.exercises.map((log) =>
        h(
          'section',
          { class: 'card' },
          logLine(log),
          h('p', { class: 'small' }, L.plateText(log.weightKg, state.barKg, state.plates)),
          h('div', { class: 'sets' }, log.sets.map((result, i) => setButton(log.exercise, L.EXERCISES[log.exercise], i, result, L.tapSet))),
        ),
      ),
      finishButtons(L.TRAININGS[workout.training].label, L.pendingSets(workout), finish, L.discardWorkout),
    );
  },

  plyoWorkout() {
    const workout = state.plyo.active;
    const label = `Plyo ${workout.day}`;
    const finish = () => {
      save(L.finishPlyo(state, Date.now()));
      goTo('history');
    };
    return page(
      label,
      [['Home', () => goTo('home')]],
      h('p', { class: 'small' }, "Tap a set once if you did all of it, twice if you didn't."),
      workout.exercises.map((log) =>
        h(
          'section',
          { class: 'card' },
          plyoLine(log.exercise, log.sets.length, log.amount),
          plyoFigure(log.exercise, true),
          plyoInstructions(log.exercise),
          h(
            'div',
            { class: 'sets' },
            log.sets.map((result, i) =>
              setButton(log.exercise, PLYO_EXERCISES[log.exercise].label, i, result, L.tapPlyoSet),
            ),
          ),
        ),
      ),
      finishButtons(label, L.pendingSets(workout), finish, L.discardPlyo),
    );
  },

  /** Shows what is in Plyo A and B, and how much of it to do. */
  plyoPlan() {
    const { plyo } = state;
    const plan = plyo.plans[plyoDay];
    return page(
      'Plyometrics',
      [['Done', () => goTo('home')]],
      plyo.active &&
        h('p', { class: 'small' }, `You have Plyo ${plyo.active.day} in progress. Changes here apply from the next one.`),
      h(
        'div',
        { class: 'chips' },
        ['A', 'B'].map((day) =>
          button(
            `Plyo ${day} (${plyo.plans[day].length})`,
            () => {
              plyoDay = day;
              render();
            },
            { id: `plyo-${day}`, 'aria-pressed': `${day === plyoDay}` },
          ),
        ),
      ),
      plyoTotal(plyoDay),
      plan.map((exercise) => {
        const { label, level, unit } = PLYO_EXERCISES[exercise];
        const { sets, amount } = L.plyoDose(state, exercise);
        const u = PLYO_UNITS[unit];
        const change = (value) => L.withPlyoDose(state, exercise, value);
        return h(
          'section',
          { class: 'card' },
          h(
            'div',
            { class: 'line' },
            h(
              'div',
              {},
              h('h2', {}, label),
              h(
                'div',
                { class: 'muted small' },
                `${PLYO_LEVELS[level]} · ${L.aboutText(L.plyoExerciseSeconds(state, exercise))}`,
              ),
            ),
            button('Remove', () => update(L.togglePlyo(state, plyoDay, exercise)), {
              class: 'text',
              'aria-label': `Remove ${label}`,
            }),
          ),
          h(
            'div',
            { class: 'line' },
            stepper('Sets', `${label} sets`, sets, L.SETS_RANGE, 1, (value) => change({ sets: value })),
            stepper(u.label, `${label} ${u.label.toLowerCase()}`, amount, u.range, u.step, (value) =>
              change({ amount: value }),
            ),
          ),
        );
      }),
      button('Add exercises', () => goTo('plyoLibrary')),
      h(
        'section',
        { class: 'card' },
        h('h2', {}, 'Good to know'),
        h(
          'p',
          { class: 'small' },
          'New to this? Start with 3 to 5 easy exercises. Do them warmed up and with fresh legs, and ' +
            'leave about two days between plyometric trainings. Stop a set when your landings get ' +
            'heavy or slow, and skip jumping if something hurts.',
        ),
        stepper(
          'Rest after each set',
          'plyo rest time',
          plyo.restSeconds,
          L.REST_RANGE,
          L.REST_STEP,
          (restSeconds) => L.withPlyo(state, { restSeconds }),
          restLabel,
        ),
      ),
    );
  },

  /** All exercises, to add to or take out of one training. */
  plyoLibrary() {
    const plan = state.plyo.plans[plyoDay];
    const chosen = (level) => Object.entries(PLYO_EXERCISES).filter(([, e]) => !level || e.level === level);
    return page(
      `Plyo ${plyoDay} (${plan.length})`,
      [['Done', () => goTo('plyoPlan')]],
      h(
        'div',
        { class: 'chips sticky' },
        plyoTotal(plyoDay),
        [[null, 'All'], ...Object.entries(PLYO_LEVELS)].map(([level, label]) =>
          button(
            label,
            () => {
              plyoLevel = level;
              goTo('plyoLibrary');
            },
            { id: `level-${label}`, 'aria-pressed': `${level === plyoLevel}` },
          ),
        ),
      ),
      Object.entries(PLYO_GROUPS).map(([group, { label: title, benefit }]) => {
        const exercises = chosen(plyoLevel).filter(([, e]) => e.group === group);
        if (exercises.length === 0) return null;
        return [
          h('div', {}, h('h2', {}, title), h('div', { class: 'muted small' }, benefit)),
          exercises.map(([exercise, { label, level }]) => {
            const { sets, amount } = L.plyoDose(state, exercise);
            const added = plan.includes(exercise);
            return h(
              'section',
              { class: 'card' },
              h(
                'div',
                { class: 'line' },
                h(
                  'div',
                  {},
                  h('div', {}, label),
                  h(
                    'div',
                    { class: 'muted small' },
                    `${PLYO_LEVELS[level]} · ${L.doseText(exercise, sets, amount)} · ` +
                      L.aboutText(L.plyoExerciseSeconds(state, exercise)),
                  ),
                ),
                h(
                  'div',
                  { class: 'chips' },
                  button(added ? '✓ Added' : 'Add', () => update(L.togglePlyo(state, plyoDay, exercise)), {
                    id: `add-${exercise}`,
                    'aria-pressed': `${added}`,
                    'aria-label': `Add ${label}`,
                  }),
                ),
              ),
              plyoFigure(exercise, false),
              plyoInstructions(exercise),
            );
          }),
        ];
      }),
    );
  },

  summary() {
    const workout = state.history.at(-1);
    const earlier = state.history.slice(0, -1);
    return page(
      'Training saved',
      [],
      h(
        'section',
        { class: 'card' },
        h('h2', {}, 'Next time'),
        workout.exercises.map((log) => {
          const now = state.settings[log.exercise].weightKg;
          return exerciseLine(
            L.EXERCISES[log.exercise],
            L.succeeded(log)
              ? 'All sets done'
              : `Failed ${L.failureCount(log, earlier)} of ${L.FAILURES_BEFORE_DECREASE}`,
            now === log.weightKg ? `${now} kg` : `${log.weightKg} → ${now} kg`,
          );
        }),
      ),
      button('Done', () => goTo('home')),
    );
  },

  history() {
    const symbols = { PENDING: '–', DONE: '✓', FAILED: '✕' };
    // Barbell and plyometric trainings together, with the newest first.
    const entries = [
      ...state.history.map((w) => ({ ...w, title: L.TRAININGS[w.training].label, line: logLine })),
      ...state.plyo.history.map((w) => ({
        ...w,
        title: `Plyo ${w.day}`,
        line: (log) => plyoLine(log.exercise, log.sets.length, log.amount),
      })),
    ]
      .reverse()
      .sort((a, b) => b.finishedAt - a.finishedAt);
    return page(
      'History',
      [['Home', () => goTo('home')]],
      entries.length === 0 && h('p', {}, 'No trainings yet. They appear here when you finish them.'),
      entries.map((workout) =>
        h(
          'section',
          { class: 'card' },
          h(
            'div',
            {},
            h('div', { class: 'label' }, formatDate(workout.finishedAt)),
            h('h2', {}, workout.title),
          ),
          workout.exercises.map((log) => {
            const done = log.sets.filter((r) => r === 'DONE').length;
            return h(
              'div',
              {},
              workout.line(log),
              h(
                'div',
                { role: 'img', 'aria-label': `${done} of ${log.sets.length} sets done` },
                log.sets.map((r) => symbols[r]).join('  '),
              ),
            );
          }),
        ),
      ),
    );
  },

  settings() {
    return page(
      'Settings',
      [['Done', () => goTo('home')]],
      state.active &&
        h('p', { class: 'small' }, 'You have a training in progress. New weights, sets and reps apply from the next one.'),
      Object.entries(L.EXERCISES).map(([exercise, name]) => {
        const s = state.settings[exercise];
        const change = (value) => L.withSettings(state, exercise, value);
        return h(
          'section',
          { class: 'card' },
          h('h2', {}, name),
          weightField(`${name} weight in kg, including the bar`, 'Weight in kg, including the bar', s.weightKg, (weightKg) =>
            change({ weightKg }),
          ),
          h(
            'div',
            { class: 'line' },
            stepper('Sets', `${name} sets`, s.sets, L.SETS_RANGE, 1, (sets) => change({ sets })),
            stepper('Reps', `${name} reps`, s.reps, L.REPS_RANGE, 1, (reps) => change({ reps })),
          ),
        );
      }),
      h(
        'section',
        { class: 'card' },
        h('h2', {}, 'Rest timer'),
        stepper(
          'Rest after each set',
          'rest time',
          state.restSeconds,
          L.REST_RANGE,
          L.REST_STEP,
          (restSeconds) => ({ ...state, restSeconds }),
          restLabel,
        ),
        h('p', { class: 'small muted' }, 'You only hear the timer while Barbell is open on your screen.'),
      ),
      h(
        'section',
        { class: 'card' },
        h('h2', {}, 'Bar and plates'),
        weightField('Weight of the bar in kg', 'Weight of the bar in kg', state.barKg, (barKg) => ({ ...state, barKg })),
        h('div', { class: 'small' }, 'Plates you can use (kg)'),
        h(
          'div',
          { class: 'chips' },
          L.PLATE_SIZES_KG.map((size) => {
            const selected = state.plates.includes(size);
            return button(
              `${size}`,
              () =>
                update({
                  ...state,
                  plates: selected
                    ? state.plates.filter((p) => p !== size)
                    : L.PLATE_SIZES_KG.filter((p) => p === size || state.plates.includes(p)),
                }),
              { 'aria-pressed': `${selected}`, 'aria-label': `${size} kg plates` },
            );
          }),
        ),
      ),
      h(
        'section',
        { class: 'card' },
        h('h2', {}, 'Backup'),
        h(
          'p',
          { class: 'small' },
          'Your progress is only on this phone. Export it now and then, and save the file in iCloud Drive for example.',
        ),
        h(
          'div',
          { class: 'buttons' },
          button('Export', exportBackup, { class: 'outlined' }),
          button('Import', importBackup, { class: 'outlined' }),
        ),
      ),
    );
  },
};

/** The plyometrics part of the home screen. */
function plyoHomeCard() {
  const { active, plans } = state.plyo;
  const day = active?.day ?? L.nextPlyoDay(state);
  const openPlan = () => {
    plyoDay = L.nextPlyoDay(state) ?? 'A';
    goTo('plyoPlan');
  };
  return h(
    'section',
    { class: 'card' },
    h('div', { class: 'label' }, active ? 'Plyometrics in progress' : 'Plyometrics for runners'),
    h('h2', {}, day ? `Plyo ${day}` : 'Plyo A and B'),
    !day && [
      h('p', { class: 'small' }, `Make your own two trainings from ${Object.keys(PLYO_EXERCISES).length} exercises.`),
      button('Choose exercises', openPlan),
    ],
    day && [
      !active && plyoTotal(day),
      active
        ? active.exercises.map((log) => plyoLine(log.exercise, log.sets.length, log.amount))
        : plans[day].map((exercise) => {
            const { sets, amount } = L.plyoDose(state, exercise);
            return plyoLine(exercise, sets, amount);
          }),
      button(`${active ? 'Continue' : 'Start'} Plyo ${day}`, () => {
        save(L.startPlyo(state));
        goTo('plyoWorkout');
      }),
      button('Change exercises', openPlan, { class: 'text' }),
    ],
  );
}

/** The buttons at the end of a training. `discard` returns the state without the training. */
function finishButtons(label, pending, finish, discard) {
  return [
    button('Finish training', () => {
      if (pending === 0) finish();
      else
        showDialog('Finish training?', `Sets you haven't marked: ${pending}. They count as failed.`, [
          ['Keep training', () => {}],
          ['Finish', finish],
        ]);
    }),
    button(
      'Discard training',
      () =>
        showDialog('Discard training?', `The sets you marked are deleted, and ${label} stays next.`, [
          ['Keep training', () => {}],
          [
            'Discard',
            () => {
              save(discard(state));
              goTo('home');
            },
            'danger',
          ],
        ]),
      { class: 'text danger' },
    ),
  ];
}

function restLabel(seconds) {
  return seconds === 0 ? 'Off' : L.formatDuration(seconds);
}

function setButton(exercise, name, index, result, tap) {
  const status = { PENDING: 'not marked', DONE: 'done', FAILED: 'failed' }[result];
  return button(
    { PENDING: `${index + 1}`, DONE: '✓', FAILED: '✕' }[result],
    () => {
      prepareSound();
      update(tap(state, exercise, index, Date.now()));
    },
    { class: result, id: `${exercise}-${index}`, 'aria-label': `${name} set ${index + 1}, ${status}` },
  );
}

/** Saves while typing, without redrawing, so the keyboard stays open. Only valid weights are saved. */
function weightField(name, label, weightKg, change) {
  const error = h('div', { class: 'error', role: 'alert' });
  const input = h('input', {
    value: weightKg,
    inputmode: 'decimal',
    autocomplete: 'off',
    'aria-label': name,
    oninput: () => {
      const kg = L.parseWeight(input.value);
      error.textContent = kg === null ? `Not saved. Enter a weight from 0 to ${L.MAX_WEIGHT_KG} kg.` : '';
      if (kg !== null) save(change(kg));
    },
  });
  return h('label', { class: 'field' }, h('span', {}, label), input, error);
}

function stepper(label, name, value, [min, max], step, change, display = String) {
  const move = (by) => () => update(change(value + by));
  return h(
    'div',
    {},
    h('div', { class: 'small' }, label),
    h(
      'div',
      { class: 'stepper' },
      button('−', move(-step), {
        class: 'outlined',
        disabled: value - step < min,
        id: `less ${name}`,
        'aria-label': `Decrease ${name}`,
      }),
      h('output', {}, display(value)),
      button('+', move(step), {
        class: 'outlined',
        disabled: value + step > max,
        id: `more ${name}`,
        'aria-label': `Increase ${name}`,
      }),
    ),
  );
}

function formatDate(time) {
  const options = { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' };
  return new Date(time).toLocaleDateString('en-GB', options);
}

function render() {
  if (screen === 'workout' && !state.active) screen = 'home';
  if (screen === 'plyoWorkout' && !state.plyo.active) screen = 'home';
  const focused = document.activeElement?.id;
  const scroll = window.scrollY;
  app.replaceChildren(...screens[screen]());
  if (focused) document.getElementById(focused)?.focus({ preventScroll: true });
  window.scrollTo(0, scroll);
  updateRest();
}

// ---------- Backup ----------

async function exportBackup() {
  const name = `barbell-${new Date().toLocaleDateString('sv')}.json`;
  const file = new File([L.encodeState(state)], name, { type: 'application/json' });
  if (navigator.canShare?.({ files: [file] })) {
    try {
      await navigator.share({ files: [file] });
      return;
    } catch (e) {
      if (e.name === 'AbortError') return; // The share sheet was closed.
    }
  }
  const url = URL.createObjectURL(file);
  h('a', { href: url, download: name }).click();
  setTimeout(() => URL.revokeObjectURL(url), 60000);
}

function finishedCount({ history, plyo }) {
  return history.length + plyo.history.length;
}

function importBackup() {
  const input = h('input', {
    type: 'file',
    accept: '.json,application/json',
    onchange: async () => {
      let imported;
      try {
        imported = L.decodeState(await input.files[0].text());
      } catch {
        showDialog('Not imported', "This file is not a Barbell backup, or it's damaged. Nothing was changed.", [
          ['OK', () => {}],
        ]);
        return;
      }
      showDialog(
        'Replace everything?',
        `The backup has ${finishedCount(imported)} finished trainings. It replaces the ` +
          `${finishedCount(state)} on this phone, and your settings.`,
        [
          ['Cancel', () => {}],
          [
            'Replace',
            () => {
              // A rest that was running when the backup was made means nothing now.
              save(L.stopRest(imported));
              goTo('home');
            },
            'danger',
          ],
        ],
      );
    },
  });
  input.click();
}

// ---------- Rest timer ----------

let audio = null;
let alertedFor = null;
let wakeLock = null;

/** iPhones only allow sound that was set up during a tap. */
function prepareSound() {
  const AudioContext = window.AudioContext ?? window.webkitAudioContext;
  if (!AudioContext) return;
  audio ??= new AudioContext();
  audio.resume().catch(() => {});
}

function beep() {
  if (!audio) return;
  for (let i = 0; i < 3; i++) {
    const at = audio.currentTime + i * 0.35;
    const tone = audio.createOscillator();
    const volume = audio.createGain();
    tone.frequency.value = 880;
    volume.gain.setValueAtTime(0.5, at);
    volume.gain.exponentialRampToValueAtTime(0.001, at + 0.25);
    tone.connect(volume).connect(audio.destination);
    tone.start(at);
    tone.stop(at + 0.25);
  }
}

function updateRest() {
  const { restEndsAt } = state;
  const resting = restEndsAt !== null;
  const visible = resting && (screen === 'workout' || screen === 'plyoWorkout');
  restBar.hidden = !visible;
  document.body.classList.toggle('resting', visible);
  keepScreenOn(resting && Date.now() < restEndsAt);
  if (!resting) return;

  const remaining = restEndsAt - Date.now();
  const over = remaining <= 0;
  // Rounded up, so it shows 0:01 until the rest is really over.
  restText.textContent = over ? 'Rest is over' : `Rest ${L.formatDuration(Math.ceil(remaining / 1000))}`;
  restClose.textContent = over ? 'Close' : 'Skip';
  restBar.classList.toggle('over', over);
  if (over && alertedFor !== restEndsAt) {
    alertedFor = restEndsAt;
    // No sound if the rest ended long ago, while the phone was locked.
    if (remaining > -5000) beep();
  }
}

/** Keeps the screen from locking during a rest, because a locked iPhone can't play the alert. */
function keepScreenOn(on) {
  if (!on) {
    wakeLock?.then((lock) => lock?.release());
    wakeLock = null;
  } else if (!wakeLock && navigator.wakeLock && document.visibilityState === 'visible') {
    // Not all iPhones support this, and it can be refused in low power mode.
    const request = navigator.wakeLock.request('screen').then(
      (lock) => {
        // The phone releases it when you leave the app. It's then requested again on return.
        lock.addEventListener('release', () => {
          if (wakeLock === request) wakeLock = null;
        });
        return lock;
      },
      () => null,
    );
    wakeLock = request;
  }
}
restClose.addEventListener('click', () => update(L.stopRest(state)));
setInterval(() => state.restEndsAt !== null && updateRest(), 250);

// ---------- New versions ----------

let newVersion = false;

/** Looks for a new version at the start, and every time you come back to the app. */
async function keepUpToDate() {
  const workers = navigator.serviceWorker;
  if (!workers) return;
  // The first time there is no older version to replace.
  if (workers.controller) {
    workers.addEventListener('controllerchange', () => {
      newVersion = true;
      showNewVersion();
    });
  }
  try {
    const registration = await workers.register('sw.js');
    document.addEventListener('visibilitychange', () => {
      if (document.visibilityState === 'visible') registration.update().catch(() => {});
    });
  } catch {
    // Without internet it's tried again next time.
  }
}

/** Starts the new version, but only on the home screen, so it never interrupts you. */
function showNewVersion() {
  if (newVersion && screen === 'home' && !dialog.open && state.restEndsAt === null) location.reload();
}

// ---------- Start ----------

// Keeps two open windows from overwriting each other's changes.
window.addEventListener('storage', (event) => {
  if (event.key !== STORAGE_KEY) return;
  state = load();
  render();
});

navigator.storage?.persist?.();
keepUpToDate();
render();
// The app works without the figures, so they don't hold it up.
fetch('moves/plyo-moves.json')
  .then((response) => response.json())
  .then((loaded) => {
    moves = loaded;
    if (screen === 'plyoLibrary' || screen === 'plyoWorkout') render();
  })
  .catch(() => {});
