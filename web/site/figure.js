// Works out where the moving figure's joints are. The Android app does the same, in Figure.kt.
//
// Both use moves/moves.json. Per exercise it has:
//   view      'side' (moving to the right) or 'front'
//   time      seconds until the movement repeats, or until the other leg's turn if `mirror` is set
//   still     the moment to show while the figure stands still
//   height    how much room it needs above the ground, and `below` how much under it
//   travel    how far the figure moves forward in one full round. The ground moves instead of the figure.
//   mirror    true if the poses are only one side, and the other side follows
//   cut       true if it starts over with a jump, instead of moving back to the first pose
//   boxes     boxes, benches, hurdles and lines on the ground. With `travel` they come back every round.
//   slope     how steep the hill is. Heights in the poses are then measured from the hill.
//   rise      how high one stair is. `travel` is then how deep it is.
//   rope      true for a jump rope, which passes under the feet halfway
//   approach  front view only: how fast the line on the ground comes towards you
//   straight  true if almost straight legs should be drawn straight, as in a plank
//   lines     bars and other thin things, as [from x, from y, to x, to y]. A bar seen from its end has both the same.
//   hands     'place' if the poses say where the hands are, instead of the angles of the arms. With
//             'shoulder' that is measured from the shoulders. `elbow` is then -1 to bend it the other way.
//   barbell   true for a barbell in the hands, seen from its end
//   band      where a stretchy band hangs, as [x, y]. It goes around the feet.
//   head      the angle of the head, if it is not in line with the body//   poses     [time, hip x, hip y, lean, near ankle x, y, toes down, far ankle x, y, toes down,
//              near upper arm, near forearm, far upper arm, far forearm]
//             or, with both sides doing the same,
//             [time, hip x, hip y, lean, ankle x, y, toes down, upper arm, forearm]
//             With `hands`, the two numbers of each arm are the hand's x and y.
// Positions are measured from the ground, and angles are in degrees. Arm angles start from hanging down.
// In the front view, 'near' is the leg on the right of the screen.
//
// web/tests/figure-sources.md says which description every movement was checked against.

const THIGH = 32;
const SHIN = 32;
const FOOT = 12;
/** Half the thickness of the foot, so how high its line is when it stands on the ground. */
export const SOLE = 4;
const TORSO = 46;
const HEAD = 16;
const UPPER_ARM = 21;
const FOREARM = 20;
export const HEAD_RADIUS = 9;
/** How far the rope goes above the hands. */
const ROPE_UP = 88;
/** Distance between the marks on the ground. `travel` must be a multiple of it, except on stairs. */
export const MARK_SPACING = 40;

const rad = (degrees) => (degrees * Math.PI) / 180;

/** Seconds in one full round, with both sides. */
export const roundTime = (move) => move.time * (move.mirror ? 2 : 1);

/** Writes out a pose in which both sides do the same. The far side is a bit off, so you can see it. */
function bothSides(move, pose) {
  if (pose.length > 9) return pose;
  const [t, x, y, lean, ax, ay, pitch, upper, fore] = pose;
  const far = move.straight ? 0 : 4;
  return move.view === 'front'
    ? [t, x, y, lean, ax + 6, ay, pitch, ax - 6, ay, pitch, upper, fore, -upper, move.hands ? fore : -fore]
    : move.hands
    ? [t, x, y, lean, ax, ay, pitch, ax + far, ay, pitch, upper, fore, upper + 2, fore]
    : [t, x, y, lean, ax, ay, pitch, ax + far, ay, pitch, upper, fore, upper - 4, fore - 4];
}

function otherSide(move, [t, x, y, lean, nx, ny, np, fx, fy, fp, nu, nf, fu, ff]) {
  const time = t + move.time;
  if (move.view === 'front') return [time, -x, y, -lean, -fx, fy, fp, -nx, ny, np, -fu, -ff, -nu, -nf];
  const d = (move.travel ?? 0) / 2;
  return [time, x + d, y, lean, fx + d, fy, fp, nx + d, ny, np, fu, ff, nu, nf];
}

const writtenOut = new WeakMap();

function allPoses(move) {
  if (!writtenOut.has(move)) {
    const given = move.poses.map((pose) => bothSides(move, pose));
    writtenOut.set(move, move.mirror ? [...given, ...given.map((pose) => otherSide(move, pose))] : given);
  }
  return writtenOut.get(move);
}

/** The pose at a moment, moving smoothly between the given poses without going past them. */
function poseAt(move, time) {
  const round = roundTime(move);
  const poses = allPoses(move);
  const count = poses.length;
  const key = (index, channel) => {
    const rounds = Math.floor(index / count);
    if (move.cut && rounds !== 0) {
      return channel === 0 ? rounds * round : poses[rounds < 0 ? 0 : count - 1][channel];
    }
    const shift = [round, move.travel ?? 0, move.rise ?? 0, 0, move.travel ?? 0, move.rise ?? 0, 0, move.travel ?? 0, move.rise ?? 0];
    return poses[index - rounds * count][channel] + rounds * (shift[channel] ?? 0);
  };
  let i = count - 1;
  while (poses[i][0] > time) i--;
  const length = key(i + 1, 0) - key(i, 0);
  const u = (time - key(i, 0)) / length;
  return poses[0].map((_, channel) => {
    const slope = (j) => (key(j + 1, channel) - key(j, channel)) / (key(j + 1, 0) - key(j, 0));
    const tangent = (j) => {
      const [a, b] = [slope(j - 1), slope(j)];
      return a * b > 0 ? (2 * a * b) / (a + b) : 0;
    };
    const [from, to] = [key(i, channel), key(i + 1, channel)];
    return (
      from * (1 + 2 * u) * (1 - u) ** 2 +
      to * u * u * (3 - 2 * u) +
      length * (tangent(i) * u * (1 - u) ** 2 - tangent(i + 1) * u * u * (1 - u))
    );
  });
}

/** Lines from joint to joint, as [x, y] with y upwards. The figure stays in place while the ground moves. */
export function figureAt(move, seconds) {
  const round = roundTime(move);
  const time = ((seconds % round) + round) % round;
  const [, x, hipY, lean, nx, ny, np, fx, fy, fp, nu, nf, fu, ff] = poseAt(move, time);
  const camera = ((move.travel ?? 0) * time) / round;
  const cameraY = ((move.rise ?? 0) * time) / round;
  const slope = move.slope ?? 0;
  const front = move.view === 'front';
  /** From a place in the world to a place on the screen. */
  const place = (px, py) => [px - camera, py - cameraY + slope * (px - camera)];
  const up = (from, length, angle = lean) => [from[0] + length * Math.sin(rad(angle)), from[1] + length * Math.cos(rad(angle))];
  const down = (from, length, angle) => [from[0] + length * Math.sin(rad(angle)), from[1] - length * Math.cos(rad(angle))];
  const hip = place(x, hipY);
  const neck = up(hip, TORSO);

  const leg = (ankleX, ankleY, pitch, side) => {
    const start = front ? [hip[0] + 6 * side, hip[1]] : hip;
    // Between two poses the toes could sink into the ground. The heel then goes up instead.
    const ankle = place(ankleX, Math.max(ankleY, SOLE + FOOT * Math.sin(rad(pitch))));
    const [dx, dy] = [ankle[0] - start[0], ankle[1] - start[1]];
    const distance = Math.hypot(dx, dy);
    // From the front, most of the bend points at you, so little of it shows.
    let bend = Math.sqrt(Math.max(0, THIGH * SHIN - (distance / 2) ** 2)) * (front ? 0.35 * side : 1);
    if (move.straight) bend *= Math.min(1, Math.max(0, (THIGH + SHIN - distance) / 6));
    const knee = [start[0] + dx / 2 - (dy / distance) * bend, start[1] + dy / 2 + (dx / distance) * bend];
    const angle = rad(pitch) - Math.atan(slope);
    const forward = front ? 5 * side : FOOT * Math.cos(angle);
    return [start, knee, ankle, [ankle[0] + forward, ankle[1] - FOOT * Math.sin(angle)]];
  };
  const arm = (upper, fore, side) => {
    const shoulder = front ? [neck[0] + 9 * side, neck[1] - 3] : neck;
    if (move.hands) {
      const hand = move.hands === 'shoulder' ? [neck[0] + upper, neck[1] + fore] : place(upper, fore);
      const [dx, dy] = [hand[0] - shoulder[0], hand[1] - shoulder[1]];
      const distance = Math.hypot(dx, dy);
      const bend = Math.sqrt(Math.max(0, UPPER_ARM * FOREARM - (distance / 2) ** 2)) * (move.elbow ?? 1) * (front ? side : 1);
      return [shoulder, [shoulder[0] + dx / 2 + (dy / distance) * bend, shoulder[1] + dy / 2 - (dx / distance) * bend], hand];
    }    const elbow = down(shoulder, UPPER_ARM, upper);
    return [shoulder, elbow, down(elbow, FOREARM, fore)];
  };
  const figure = {
    camera,
    cameraY,
    /** From 0 to 1, how far this round is. */
    progress: time / round,
    torso: [hip, neck],
    head: up(neck, HEAD, move.head),
    nearLeg: leg(nx, ny, np, 1),
    farLeg: leg(fx, fy, fp, -1),
    nearArm: arm(nu, nf, 1),
    farArm: arm(fu, ff, -1),
  };
  if (move.band) figure.band = [move.band, figure.farLeg[2], figure.nearLeg[2], move.band];
  if (move.rope) figure.rope = ropeBetween(figure.farArm[2], figure.nearArm[2], figure.progress);
  return figure;
}

/** The rope as a curve: from hand to hand, with the two points in the middle that pull it into shape. */
function ropeBetween(left, right, progress) {
  const turn = Math.cos(2 * Math.PI * progress);
  // A curve gets three quarters of the way to the points that pull it.
  const pull = (turn * (turn > 0 ? ROPE_UP : left[1] - 2)) / 0.75;
  return [left, [left[0] - 12, left[1] + pull], [right[0] + 12, right[1] + pull], right];
}

// ---------- Drawing ----------

const SVG = 'http://www.w3.org/2000/svg';
/** The widest card. The ground runs past the edges, where it's cut off. */
const WIDTH = 800;
/** Room for the ground and its marks. */
const BELOW = 12;
/** A box this low is a line on the ground. */
const LINE_HEIGHT = 3;
/** How far a line is drawn below the top of the ground, so you can see it. */
const LINE_DEPTH = 4;
/** Distance between the stripes of a line that comes towards you. */
const STRIPE_SPACING = 15;
/** The same for every exercise, so the figure always has the same size. */
const PIXELS_PER_UNIT = 0.85;
/** Half the size of the biggest plate on the bar. */
const PLATE_RADIUS = 16;
/** A pull-up bar seen from its end. */
const BAR_RADIUS = 6;

function svg(tag, attributes, parent) {
  const element = document.createElementNS(SVG, tag);
  for (const [name, value] of Object.entries(attributes)) element.setAttribute(name, value);
  parent?.append(element);
  return element;
}

/** A drawing of one exercise. Its `draw` shows the figure at a moment. */
export function createFigure(move) {
  const top = move.height;
  const below = move.below ?? BELOW;
  const slope = move.slope ?? 0;
  const front = move.view === 'front';
  const root = svg('svg', {
    viewBox: `-1 0 2 ${top + below}`,
    height: (top + below) * PIXELS_PER_UNIT,
    'aria-hidden': 'true',
  });
  const line = (name, width) => svg('polyline', { class: name, 'stroke-width': width }, root);
  const y = (height) => (top - height).toFixed(1);

  // From back to front. Seen from the front, neither side is further away.
  const parts = { farArm: line(front ? 'arm' : 'far', 6), farLeg: line(front ? '' : 'far', 8) };
  // With travel, the same boxes also stand one or more rounds ahead and behind.
  const rounds = move.travel ? [-3, -2, -1, 0, 1, 2, 3] : [0];
  const boxes = (move.boxes ?? []).flatMap((box) =>
    rounds.map((round) => {
      const isLine = box.height <= LINE_HEIGHT;
      const shape = {
        class: isLine ? 'line' : 'prop',
        width: box.width,
        height: box.height + (isLine ? LINE_DEPTH : 0),
        y: top - box.height,
        rx: Math.min(2, box.width / 2),
      };
      return { x: box.x + round * (move.travel ?? 0), element: svg('rect', shape, root) };
    }),
  );
  for (const [fromX, fromY, toX, toY] of move.lines ?? []) {
    if (fromX === toX && fromY === toY) svg('circle', { class: 'line', cx: fromX, cy: y(fromY), r: BAR_RADIUS }, root);
    else svg('path', { class: 'bar', d: `M${fromX} ${y(fromY)}L${toX} ${y(toY)}` }, root);
  }
  const stairs = move.rise && svg('path', { class: 'prop' }, root);
  if (slope) {
    const [left, right] = [-WIDTH / 2, WIDTH / 2];
    svg('path', { class: 'prop', d: `M${left} ${y(slope * left)}L${right} ${y(slope * right)}V${top + 200}H${left}Z` }, root);
  } else if (!move.rise) {
    svg('path', { class: 'ground', d: `M${-WIDTH / 2} ${top}h${WIDTH}` }, root);
  }
  const marks = move.travel && !move.rise && svg('path', { class: 'ground' }, root);
  const stripes = move.approach && svg('path', { class: 'stripes' }, root);
  parts.nearLeg = line('', 8);
  parts.torso = line('', 11);
  const head = svg('circle', { class: 'head', r: HEAD_RADIUS }, root);
  if (move.band) parts.band = line('band', 3);
  parts.nearArm = line('arm', 6);
  if (front) root.append(parts.farArm);
  const plate = move.barbell && svg('circle', { class: 'plate', r: PLATE_RADIUS }, root);
  const rope = move.rope && svg('path', { class: 'rope' }, root);

  const draw = (seconds) => {
    const figure = figureAt(move, seconds);
    for (const [name, element] of Object.entries(parts)) {
      element.setAttribute('points', figure[name].map(([px, py]) => `${px.toFixed(1)},${y(py)}`).join(' '));
    }
    head.setAttribute('cx', figure.head[0].toFixed(1));
    head.setAttribute('cy', y(figure.head[1]));
    if (plate) {
      plate.setAttribute('cx', figure.nearArm[2][0].toFixed(1));
      plate.setAttribute('cy', y(figure.nearArm[2][1]));
    }
    for (const box of boxes) box.element.setAttribute('x', (box.x - figure.camera).toFixed(1));
    if (marks) {
      let d = '';
      for (let x = -WIDTH / 2 - (figure.camera % MARK_SPACING); x < WIDTH / 2; x += MARK_SPACING) {
        d += `M${x.toFixed(1)} ${y(slope * x)}l-6 8`;
      }
      marks.setAttribute('d', d);
    }
    if (stairs) {
      let d = `M${-WIDTH / 2} ${top + 200}`;
      for (let step = -Math.ceil(WIDTH / 2 / move.travel); step * move.travel < WIDTH / 2 + move.travel; step++) {
        d += `L${(step * move.travel - figure.camera).toFixed(1)} ${y((step - 1) * move.rise - figure.cameraY)}V${y(step * move.rise - figure.cameraY)}`;
      }
      stairs.setAttribute('d', `${d}V${top + 200}Z`);
    }
    if (stripes) {
      let d = '';
      for (let at = ((figure.progress * move.approach) % STRIPE_SPACING) - STRIPE_SPACING; at < below; at += STRIPE_SPACING) {
        if (at + 8 > 0) d += `M0 ${(top + Math.max(at, 0)).toFixed(1)}V${(top + at + 8).toFixed(1)}`;
      }
      stripes.setAttribute('d', d);
    }
    if (rope) {
      const [a, b, c, e] = figure.rope.map(([px, py]) => `${px.toFixed(1)} ${y(py)}`);
      rope.setAttribute('d', `M${a}C${b} ${c} ${e}`);
    }
  };
  return { root, draw };
}
