# Onboarding

The first run of phone2: a short, moving welcome, three setup pages with a few settings, a
permissions page, then the first arrival on Home, where the bubbles drop into place and the
categories pop in, and a two-step gesture tutorial. Drawn as a storyboard on the **Proposals**
page of `phone2.fig` (**Onboarding · …** frames, a caption under each saying what moves and on
which token). Screens are 393 × 852 dp.

## Flow

| # | Screen | Advances on |
|---|---|---|
| 1 | **Welcome**: the wallpaper alone, then "Welcome to", then "phone2", then **Get started** | Get started |
| 2 | **Setup · Spaces**: which spaces get a page (Talk, Listen, Go, Work, Play) | Continue |
| 3 | **Setup · Tap**: what a tap on a bubble does (Shortcuts or App) | Continue |
| 4 | **Setup · Feel**: Moving wallpaper, Haptics, Tilt shine, Badges | Continue |
| 4b | **Setup · Wallpaper**: match the home-screen wallpaper to Home | Continue (or Not now) |
| 5 | **Permissions**: default home app, notification access | Continue (or Not now) |
| 6 | **First arrival**: bubbles drop in, categories pop in | Plays once, on its own |
| 7 | **Tutorial**: swipe up for more apps, then swipe sideways between spaces | Doing each gesture |

Back goes to the previous step on 2 to 5. Every setup choice is a `LauncherSettings` value that
Settings shows later (settings.md), with the same defaults, so skipping straight through gives
the same launcher as before onboarding existed.

## Shared layout (steps 2 to 5)

- The Home wallpaper (`vita/wallpaper`, bokeh, waves) stays behind every step and keeps drifting.
  Each setup step blends the gradient a little further round the categories (Talk, Listen, Go…),
  so the background moves forward with you.
- **Progress** at the top (y 56): four dots, the current one a 22-wide `vita/accent` pill (the
  page dots turned sideways). The pill stretches to the next dot as the page changes.
- A glass sphere (52, `size/sphereLarge`) with the step's glyph, then the title (`type/title`,
  `vita/ink`) and one line under it (`type/body`, `vita/mute`), centred, from y 140.
- The choices sit in a `vita/glass` card (radius 24), 14 from the edges, using the Settings
  controls: Toggle, Segmented, choice cards.
- **Continue** is a full-width glossy pill (52 tall, `vita/routeOn`, white `type/label`) 34 above
  the bottom; **Back** is a `vita/accent` text button top-left from step 3.

## 1 · Welcome

- 0 ms: just the wallpaper. Waves drift at double speed for the first 1.2 s and ease down to the
  normal `duration/ambient` loop; the bokeh fades in, drifting up.
- 600 ms: "Welcome to" (`type/heading`, `vita/mute`) rises 12 and fades in on `spring/firm`.
- 900 ms: "phone2" (Geist 56 / 600, -2 tracking, `vita/ink`) rises letter by letter, 30 ms apart,
  on `spring/bouncy`. A glow band sweeps across the waves as the last letter lands.
- 1600 ms: the orb (`vita/orb`, 112, `size/sphereHero`) and **Get started** fade up together.
  Behind it, ghost bubbles float slowly past in the waves (12% opacity), a hint of what's coming.
- Tapping Get started: the wordmark lifts away and the first setup card rises in (`spring/firm`).

## 2 · Setup · Spaces

- "Pick your spaces". Five chips in a wrap (glass pills with the space's glyph and name). On:
  `vita/routeOn` with a white glyph; off: `vita/pillOff`. All on by default.
- A chip pops (`pressedScale/pill`, `spring/bouncy`) and its glyph flips colour on
  `duration/short`. A mini category bar above the chips shows the result live: chips you turn
  off fold out of it on `spring/gentle`.
- All and Unread are always on, shown as locked chips.

## 3 · Setup · Tap

- "What should a tap do?" Two tall choice cards side by side:
  - **Shortcuts** (default): a small orbit illustration, the bubble with three spheres around it.
    While selected, its spheres fly out and back in a loop (the orbit's own motion).
  - **App**: a bubble with an arrow out of it, which pulses once when picked.
- The selected card has the 3 px `vita/accent` ring with the focus glow; the other is plain glass.

## 4 · Setup · Feel

- "Make it feel right" / "Try them, and tilt your phone." One glass card: **Moving wallpaper**
  (Toggle), **Haptics** (Off · Subtle · Full), **Tilt shine** (Toggle, on, `mdi:rotate-3d-variant`;
  hidden on a phone without a motion sensor), **Badges** (Toggle).
- Tilt shine needs no permission, so it's a setting here, not a card on the permissions step.
  The three sample spheres above the card catch the light as you tilt; turning it off stills them.
- Each row previews itself: turning the wallpaper off freezes the waves behind the card; picking
  a haptic level plays that level's `Tick`; turning badges off pops the badge off a sample bubble
  in the row.

## 4b · Setup · Wallpaper

- "Match your wallpaper" / "So leaving an app fades straight into Home." The wallpaper behind
  blends back to All's own `vita/wallpaper`, which is what's on offer.
- Your system home-screen wallpaper shows for a moment as you close an app, before Home draws over
  it. One card, built like a permission card: a `vita/badge` sphere with `mdi:image`, **Home
  wallpaper**, "Your wallpaper flashes as you close an app. Use Home's colours instead.", and a
  **Match** button that turns into the green check once set. Under it, "Your lock screen stays as
  it is." with a lock glyph.
- Match sets the home-screen wallpaper only (`WallpaperManager.FLAG_SYSTEM`) to All's gradient,
  top to bottom, at the screen's size. The id the system returns is kept, so "matched" goes away
  if you change the wallpaper later. Settings › Look and feel › Match wallpaper does the same.
- Setting the wallpaper can restart the activity (the system's colours change), so the current
  step survives a restart.
- **Continue** reads "Not now" until it's matched.

## 5 · Permissions

- "A couple of permissions". One card per permission, each with a sphere, a title, one line on
  why, and a button that turns into a green check (`vita/success`) when granted.
  - **Default home app**: "So Home opens phone2, and apps share their shortcuts." Opens the
    system's home picker (`RoleManager.ROLE_HOME`). Without it there are no shortcuts
    (app-space.md › Limits).
  - **Notification access**: "For badges and the Unread page." Opens the notification listener
    settings for `Phone2NotificationListener`, which doesn't read anything yet (Unread still uses
    sample notifications).
- Coming back granted, the check pops in on `spring/bouncy` and the card's sphere glows once.
- **Continue** is always enabled. If nothing is granted it reads "Not now", and Settings › About
  keeps the way back to both.

## 6 · First arrival

This plays only the first time onboarding finishes (`LauncherSettings.firstArrivalPlayed`).
Later visits to Home don't replay it; Settings › About › **Replay onboarding** resets onboarding,
the arrival and the tutorial together. Timings are `ArrivalTiming` in `FirstArrival.kt`; the drop
is `size/arrivalDrop` (160).

- 0 ms: the permissions card falls away (`spring/firm`), leaving the empty wallpaper; the status
  bar fades in.
- 120 ms: the bubbles drop into place, filling the page from the bottom row up, like a jar
  filling: rows 70 ms apart, each row's bubbles 25 ms apart from left to right. Each bubble falls
  160 into its own slot and fades in on the way (`easing/emphasized`, 420 ms), squashes to
  1.12 × 0.88 as it lands, then settles on `spring/bouncy`. Bottom-up means a falling row never
  passes a landed one (rows are only 100 apart). A shadow grows under each slot as its bubble
  comes down. A light `Tick` per row, except with Haptics off.
- After each bubble lands: its badge or "NEW" tag pops on, on `spring/bouncy`.
- ~900 ms: the category bar pops in from the centre out: All first (the white pill), then
  Unread, Talk, Listen, Go, Work, Play, 50 ms apart, each from scale 0 on `spring/bouncy`.
- ~1300 ms: the page dots grow in down the right edge, then the tutorial begins.

## 7 · Tutorial

Coach marks over the real, live Home: the veil (`vita/veil` at 70%) dims everything except the
part being taught, and a glass coach card (radius 24) says what to do. The gesture is the real
one; doing it moves on.

1. **Swipe up for more apps.** A finger ghost (a 44 white circle with a soft shadow) rises from
   the bubbles with a fading trail, every 1.6 s. The page dots are lit and stretch as the ghost
   moves. Swiping up snaps to page 2 and the card says "That's page 2. Keep going, or…".
2. **Swipe sideways between spaces.** The category bar is lit; the ghost slides right to left
   across the bubbles and the wallpaper's hue starts to shift with it. Swiping lands on Unread
   (or the first space) and the coach card turns into a "You're all set" toast that floats off
   after 2 s.

- **Skip** sits top-right on each tutorial step. The tutorial doesn't come back after it's done
  or skipped.

## Storage

`LauncherSettings`: `onboardingDone`, `firstArrivalPlayed`, `tutorialDone`, plus the settings
above. `MainActivity` draws onboarding over Home while `onboardingDone` is false; Home stays
underneath (so the apps are loaded) and its bubbles wait, hidden, for the arrival.

## Tokens

- `size/button` (52): Get started and Continue. `size/arrivalDrop` (160). `size/fingerGhost` (44).
- `type/wordmark` (Geist 60 / 600, -2): "phone2" on the welcome.

## Not now

- Importing a layout from another launcher.
- Picking a wallpaper hue.
- Choosing which apps go in which space during setup (Settings › Sort into spaces does it).
