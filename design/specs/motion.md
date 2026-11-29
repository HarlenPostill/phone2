# Motion

The motion tokens and which interaction uses which. Tokens live in
`design/tokens/Motion.tokens.json`, the **Motion** variables in `phone2.fig`, and
`designsystem/.../Motion.kt` (`Phone2.motion`). The Foundations board on the Design System page
has a Motion section that draws the curves.

## Tokens

| Token | Value | For |
|---|---|---|
| `motion/duration/short` | 150 ms | Fades out, small colour changes, a count rolling out |
| `motion/duration/medium` | 300 ms | Fades in, search results appearing |
| `motion/duration/long` | 500 ms | Rare: big content swaps |
| `motion/duration/ambient` | 24 s | One loop of the wallpaper waves drifting (linear) |
| `motion/easing/standard` | cubic-bezier(0.2, 0, 0, 1) | The default for tweens |
| `motion/easing/emphasized` | cubic-bezier(0.05, 0.7, 0.1, 1) | Content entering the screen |
| `motion/easing/decelerate` | cubic-bezier(0, 0, 0, 1) | Something settling where it lands |
| `motion/spring/bouncy` | damping 0.5, stiffness 400 | Bubbles: press, badge, count, the caught-up sphere |
| `motion/spring/firm` | damping 0.86, stiffness 500 | Sheets and pages |
| `motion/spring/gentle` | damping 1, stiffness 200 | Layout: sizes and widths |
| `motion/pressedScale/bubble` | 0.9 | A pressed bubble |
| `motion/pressedScale/pill` | 0.96 | A pressed pill, chip, card or row |

Prefer springs for anything the finger drives or interrupts; use durations and easings for fades.
In the fig, durations are FLOAT variables in ms, easings are STRING variables, and each spring is
two FLOAT variables (`…/dampingRatio`, `…/stiffness`).

## Interactions

| Interaction | Tokens |
|---|---|
| Bubble press | Scales to `pressedScale/bubble` and back on `spring/bouncy` |
| Bubble long-press | Opens the orbit with system actions, the same motion as a tap's shortcuts |
| Pill, chip, Ask card, web row press | `pressedScale/pill` on `spring/bouncy` |
| Category pager settle (swipe or tap a category; loops at both ends) | `spring/firm` snap |
| Category pill growing and shrinking | No spring of its own: each chip's width, height, label and colour follow the pager position frame by frame, so it tracks the finger and settles with the pager's `spring/firm` |
| Wallpaper | Waves drift on `duration/ambient`; waves and bokeh move with the pager (`size/wallpaperParallax`), and the gradient blends into the next category's |
| Vertical page snap inside a category | `spring/firm` snap; page dots stretch with the drag. Down past the last page lands on a copy of the first and jumps back to it |
| Reverse sheet lifting in and out | Follows the pager's distance from Unread; when all is read it drops on `spring/firm` while the pager slides back to All, then the Unread chip folds away on `spring/gentle` |
| Pull to search | Follows the finger (half speed), then opens or springs back on `spring/firm`. Opens past 88 dp (`size/pullThreshold`) or on a fast fling |
| Search results appearing | Unfold on `spring/firm`; sections rise and fade in 45 ms apart on `spring/firm`; app pills pop in 45 ms apart on `spring/bouncy` |
| Search island size | Follows its content on `spring/firm` (top hit appearing, changing, leaving) |
| Top hit changing | New app slides up and fades in on `spring/firm`; the old one leaves on `duration/short` |
| Empty search hint | Rolls to the next hint every `duration/ambient` / 8: in on `spring/firm`, out on `duration/medium` |
| Auto's pick glyph, "↵" marker | Pop in on `spring/bouncy`, out on `duration/short` |
| Auto / Web / Ask switch | The thumb slides (position and width) on `spring/firm`; text colour on `duration/short` |
| Badge or count changing | The number rolls up (more) or down (fewer) on `spring/bouncy`; a badge pops in on `spring/bouncy` and out on `duration/short` |
| Notification row read | Unread dot shrinks on `spring/bouncy`; the row leaves with the list's item animation |

Fades that touch a shadow (the open category pill, the selected-bubble ring, search cards) use
`CompositingStrategy.ModulateAlpha`, so the shadow isn't clipped to the view's box while it fades.

## Haptics

`Haptic` in `designsystem/.../Haptics.kt` (`rememberHaptics()`). Each one maps to the platform's
own feedback, so it follows the system haptics setting. Keep them light: one per moment, and only
for something the finger did. Scrolls the launcher makes on its own (a category chip's glide,
Home, the sheet dropping) are silent.

| Haptic | Platform feedback | When |
|---|---|---|
| `Tick` | `CLOCK_TICK` | A category page changes under the finger (once per category), a vertical page snaps over, a category chip is tapped (once), the Auto / Web / Ask switch changes |
| `Threshold` | `GESTURE_THRESHOLD_ACTIVATE` (Android 14+), else `CONTEXT_CLICK` | Pull to search passes 88 (`size/pullThreshold`), or a fast fling opens search short of it |
| `ThresholdRelease` | `GESTURE_THRESHOLD_DEACTIVATE` (Android 14+), else `CLOCK_TICK` | The pull goes back under 88 |
| `Focus` | `CONTEXT_CLICK` | A tap opens an app's orbit |
| `LongPress` | `LONG_PRESS` | A long-press opens a bubble's system actions |
| `Confirm` | `CONFIRM` | Mark all read |

Opening an app or a shortcut has no haptic of its own: the launch animation is the feedback.
