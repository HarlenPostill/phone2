# Pool

The home's bubbles are glass balls, so Home can turn into a pool table. Pinch in (zoom out) on any
category and the bubbles on screen become balls on green felt. You get a cue ball and a cue, and
you play pool with your apps. It's for fun only. Potting an app takes it off the table for this
game, and Home is untouched.

Drawn as **Home · Pool** on the Design System page of `phone2.fig`.

## Getting in

- **Pinch in** (two fingers moving together) anywhere on Home, on any category page, while
  nothing is open over it (no orbit, search, picker or history).
- Home stays where it is, and the pinch drives the change (its progress runs 0 → 1 as the span
  closes to `size/poolPinch`, 0.8, and holds there):
  - The bubbles on screen shrink to ball size (`size/poolZoom`) and gather into a tight rack,
    each pulled towards the middle of the group so neighbours end a ball width apart (plus 4%),
    like a racked opening shot. Bubbles on the pages either side don't move.
  - The table (rails, cushions, felt, pockets) fades in over the wallpaper, under the bubbles.
  - The category bar slides up off the top and fades out, and the page dots fade.
- Crossing 0.8 gives the `Threshold` haptic, and going back over it gives `ThresholdRelease`,
  like pull to search. Let go past it and the table opens. Let go before it and the bubbles grow
  back on `spring/firm`.
- The balls are the bubbles that were on screen: the current vertical page of the current
  category, every bubble whose centre is between the bottom of the category bar and the
  navigation bar. Each ball keeps its own app's face.

## The table

The table is skeuomorphic: a real table under a lamp, where nothing reads as flat. It fills the
screen. Measurements are in dp, from the screen's edges.

| Part | What it is |
|---|---|
| Rails | Mahogany, `size/poolRail` (20) wide at the sides and bottom, and from the top of the screen to the top cushion (status bar plus `size/poolTopRail`, 56). Each rail is shaded round across its width with `pool/wood` (`end` at the edges, `start` at a crown nearer the inside), has procedural `pool/woodGrain` lines along its length and a soft sheen on the crown. A `pool/woodEdge` lip and a dark line run where the wood meets the cushions |
| Diamonds | Mother-of-pearl rhombi (`pool/diamond`), three between each pair of pockets on the side and bottom rails, with a small drop shadow. None on the top rail, which holds the tray |
| Cushions | `size/poolCushion` (10) of rubber under cloth, inside the rails. They're shaded from the lit nose (`pool/cushion/start`) to the base (`end`), with a `pool/cushionEdge` highlight along the nose and a 7 dp shadow cast onto the bed. Each cushion stops at a pocket's mouth and its ends slant back into jaws |
| Felt | `pool/felt` under a lamp: a radial gradient from just above the centre, a tiled cloth texture of fine light and dark fibres, and a vignette towards the corners. It runs under the cushions into the pocket mouths |
| Play area | Inside the cushions. Balls stay inside it |
| Pockets | Six. Corners are `size/poolPocket` (58) across, sides `size/poolPocketSide` (50), set back into the rails (corners 0.42 × the cushion along each axis, sides 0.6 × the cushion). Each has a 4 dp `pool/leather` liner, lit from the top left, and a `pool/pocket` hole that's deepest at the far side with light catching its near wall, plus a throat shadow that darkens the cloth around it |
| Top rail | The **tray** on the left, inset 53 from each side to clear the top pockets: potted balls at 28, overlapping, each with a shadow on the wood. On the right, **SHOTS N** engraved in `pool/ebony` on a `pool/brass` plate |

### Balls

- App balls are the home bubbles' faces at `size/poolZoom` (0.48): 84 × 0.48 = 40 dp. There's
  no rim, so the icon is the ball's paint. They're lit like phenolic balls under the lamp: form
  shading away from the light, a darker silhouette all round, `pool/cushionEdge` bounce light from
  the felt along the bottom, a broad sheen, a crisp white hot spot and a faint second reflection.
  With Tilt shine the light slides as you tilt.
- Each ball casts a soft `pool/shadow` ellipse on the cloth, a little below it.
- Each ball starts on its rack spot: where its bubble was gathered to by the pinch.
- The **cue ball** is a 40 ball with a `pool/cueBall` face. It starts on the head spot (centred,
  a quarter of the play area's height up from its bottom cushion), or on the nearest spot to it
  that's clear of every app ball.

### Getting there

When you let go past the threshold, the table, the rack and the hidden header are already in
place. Over `duration/long` (emphasized), the pool balls fade in over their bubbles, and the
cue ball, cue, tray, plate and meter fade in, the cue ball and cue over the second half.

## Playing

- **Aim:** drag anywhere on the table (not on the meter) to turn the cue around the cue ball.
  The angle turns by the change in the finger's angle around the cue ball, like turning a dial.
  You can aim only while every ball is still. While balls move, the cue fades out on
  `duration/short`, and it comes back when they stop.
- **Aim guide:** a dashed `pool/guide` line runs from the cue ball to the first thing it would
  hit. That's a ball, drawn as a ghost-ball outline where the cue ball would touch it, with a
  short line in the direction the object ball would go. Or it's a cushion, drawn as a small
  ring.
- **The cue:** `size/poolCue` long (340), tapering from `size/poolCueTip` (7) to
  `size/poolCueButt` (15). From the tip: a `pool/chalk` leather tip, a `pool/ferrule`, the maple
  shaft (`pool/cue/start`), a steel joint (`pool/metal`) at 52%, the maple forearm
  (`pool/cue/end`) with a `pool/ebony` point, a steel ring, a `pool/wrap` linen wrap
  (cross-hatched) to 92%, a steel ring, the ebony sleeve and a black bumper. Every part is shaded
  round like a cylinder, and the cue casts a blurred `pool/shadow` on the cloth.
- **The power meter:** `size/poolMeter` × `size/poolMeterHeight` (44 × 200), 8 in from the
  right cushion, its bottom 16 above the bottom-right pocket. It's a groove (`pool/groove`, inner
  shadow) cut into a wooden surround with engraved quarter marks, and a domed `pool/brass` knob at
  the top. Drag down on it to pull back. The knob follows the finger, the groove behind it fills
  with `pool/power` (`start` to `end`), and the cue draws back from the ball by up to 20% of its
  length. Let go to shoot. Dragging back up to the top before you let go cancels the shot. A
  `Tick` haptic marks each quarter of the pull, and the shot gives `Confirm`. The meter dims to
  55% while balls roll.
- **Shots** counts each shot.

## Physics

The table is real-ish pool on a flat cloth, simulated at 8 substeps per frame in dp.

- **Slide, then roll.** Each ball has a velocity and a rolling velocity (its spin, measured as
  how fast its surface moves). A shot gives the cue ball speed but no spin, so it slides. Cloth
  friction (sliding, 3600 dp/s²) slows the slide and builds topspin until the ball rolls at
  5/7 of its speed. Rolling balls slow under rolling resistance (320 dp/s²) and a little drag
  (0.22 /s), and stop below 3 dp/s.
- **Ball on ball:** the hit is equal-mass and nearly elastic (restitution 0.94) along the line
  between the centres. Spin isn't passed on, so a rolling cue ball follows through after a
  full hit, and a stunned one stops dead.
- **Cushions:** restitution 0.72 on the speed into the cushion. The spin into the cushion
  reverses and drops to 30%, so the ball slides briefly after it bounces.
- **Pockets:** each pocket's mouth is a gap in its cushions: 3 ball radii along each cushion
  from a corner, and 2.1 radii either side of a side pocket's centre, like a real table's
  jaws. A ball inside a gap doesn't bounce off that cushion, and the cushion edge line stops at
  the gap. It drops when its centre is inside the pocket,
  or when it's more than half a ball past the cushion line inside the gap (it caught the jaw).
  A potted ball shrinks and darkens into the pocket over `duration/medium`, then joins the
  tray.
- **Scratch:** if the cue ball drops, it comes back on the head spot (moved up until it's
  clear of other balls) once everything has stopped.
- **Full power:** 2600 dp/s.

## Sounds

Synthesised at launch, played through `SoundPool` at the media volume, with no asset files.
Volume follows the hit's speed, and the pitch varies by ±5% so repeated clicks don't sound
mechanical.

| Sound | When | Recipe |
|---|---|---|
| Clack | Two balls hit | A 1.5 ms noise click plus damped partials at about 2.6, 3.9 and 5.4 kHz (12 to 25 ms) and a 1.25 kHz body. Three variants |
| Cushion | A ball hits a cushion | A soft, low thump: about 160 Hz plus filtered noise, 50 ms |
| Pocket | A ball drops | A low wooden thunk (about 95 Hz, 140 ms), then three rattle clicks closing up |
| Cue | The cue strikes | A leather tip on phenolic: about 900 Hz and 1.8 kHz partials with a noise attack, 15 ms |

At most 6 sounds start in a frame. Hits slower than 8 dp/s are silent.

## Leaving

- **Long-press** anywhere on the table (still for the long-press timeout) opens the same orbit
  as a long-pressed bubble. The cue ball grows where your finger is, over `vita/veil`, with
  two actions: **Leave** (`Mdi.home`) and **Rack again** (`Mdi.refresh`, which puts every ball
  back where it started and resets Shots). Tapping the cue ball or outside closes the orbit.
- **Back** or **Home** leaves too.
- Clearing every app ball shows **Cleared in N shots** over the table, with the orbit's two
  actions as glass pills.
- On leaving, it runs in reverse over `duration/long`. Each ball travels back to its home spot
  while growing to bubble size and fading out, and its home bubble moves back from the rack and
  grows with it. The table fades back to the wallpaper, and the category bar slides back down.

## Tokens

| Token | Value |
|---|---|
| `pool/felt/start`, `pool/felt/end` | #2A8F50, #0F4F2B |
| `pool/cushion/start`, `pool/cushion/end` | #2B8A4E, #0B3F22 |
| `pool/cushionEdge` | #6FD596 |
| `pool/wood/start`, `pool/wood/end` | #8A4422, #4A1F0D |
| `pool/woodGrain`, `pool/woodEdge` | #2E1206, #D9965E |
| `pool/pocket`, `pool/leather` | #020604, #1A0F0A |
| `pool/diamond/start`, `pool/diamond/end` | #FFFFFF, #C9D6E3 |
| `pool/sight` | #F3E7D3 |
| `pool/cue/start`, `pool/cue/end` | #F4E2BC (shaft), #C9A36A (forearm) |
| `pool/chalk`, `pool/ferrule`, `pool/ebony`, `pool/wrap` | #3F7FE8, #F7F3EA, #1C110C, #2C2C33 |
| `pool/metal/start`, `pool/metal/end` | #F2F4F7, #7D8590 |
| `pool/brass/start`, `pool/brass/end` | #FFE29A, #9C6A1E |
| `pool/groove` | #0A1A10 |
| `pool/shadow` | #00000080 |
| `pool/guide` | #FFFFFFB3 (70% white) |
| `pool/cueBall/start`, `pool/cueBall/end` | #FFFFFF, #E4E9F2 |
| `pool/power/start`, `pool/power/end` | #FFE066, #FF4D4D |
| `size/poolZoom` | 0.48 |
| `size/poolPinch` | 0.8 |
| `size/poolRail`, `size/poolCushion` | 20, 10 |
| `size/poolTopRail` | 56 |
| `size/poolPocket`, `size/poolPocketSide` | 58, 50 |
| `size/poolCue`, `size/poolCueTip`, `size/poolCueButt` | 340, 7, 15 |
| `size/poolMeter`, `size/poolMeterHeight` | 44, 200 |
