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
| Bubble selected (long-press) | Ring and name pill pop in on `spring/bouncy` |
| Pill, chip, Ask card, web row press | `pressedScale/pill` on `spring/bouncy` |
| Category pager settle (swipe or tap a category) | `spring/firm` snap |
| Category pill growing and shrinking as the selection moves | `spring/gentle` width and height; label fades on `duration/short` |
| Vertical page snap inside a category | `spring/firm` snap; page dots stretch with the drag |
| Reverse sheet lifting in and out | Follows the pager's distance from Unread; when all is read it drops on `spring/firm` |
| "All caught up" sphere | Scales in on `spring/bouncy`; the page crossfades in on `duration/medium`, out on `duration/short` |
| Pull to search | Follows the finger (half speed), then opens or springs back on `spring/firm`. Opens past 88 dp (`size/pullThreshold`) or on a fast fling |
| Search results appearing | Fade on `duration/medium` and slide on `spring/firm` |
| App / Web / Ask switch | Pill on `spring/firm`, text colour on `duration/short` |
| Badge or count changing | The number rolls up (more) or down (fewer) on `spring/bouncy`; a badge pops in on `spring/bouncy` and out on `duration/short` |
| Notification row read | Unread dot shrinks on `spring/bouncy`; the row leaves with the list's item animation |
