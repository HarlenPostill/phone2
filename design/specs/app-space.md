# App space

Opening an app becomes a deliberate choice. Tapping a bubble opens a small **space** for that app,
over some of the neighbouring bubbles. The space offers the app itself and its shortcuts, such as
Instagram → Direct, so you can go straight to the reason you're opening it, without passing
through its home feed.

**Chosen: C · Orbit.** It's drawn as **Home · App space** (tap: shortcuts) and **Home · App
actions** (long-press: system actions) on the Design System page of `phone2.fig`. These were the three directions reviewed, each with Instagram tapped on Home · All;
the Proposals page that held them has been removed:

| Direction | What it is |
|---|---|
| **A · Bloom** | A glass panel grows down out of the tapped bubble and covers the rows below it. The bubble stays on top with its ring. Shortcuts are 2 × 2 cards, with an "Open Instagram" button underneath |
| **B · Live card** | Like the Vita LiveArea: a card rises from the tapped row. It has a header with the latest notification, a big "gate" in the app's colours with **Start**, and round shortcut buttons |
| **C · Orbit** | The bubble grows where it is, and its shortcuts fan out around it as small spheres over the neighbours. Tap the middle again to open. This is the lightest of the three, and fits about 4 shortcuts |

## Behaviour (any direction)

- **Tap a bubble.** If the app has shortcuts, its space opens, springing out of the bubble on
  `spring/firm`. The rest of the home dims under `vita/veil`. If it has no shortcuts, the app
  opens straight away, as it does now.
- **Open the app** by tapping the bubble again, or the Open / Start button.
- **Open a shortcut** by tapping it. Shortcuts come from the app (`LauncherApps`, both manifest and
  dynamic), in the app's own order, up to 4.
- **Close** by tapping outside, Back, swiping the pager, or Home.
- **Badges:** a bubble with unread notifications can show the latest one in the space (B shows
  it in the header).
- **Long-press** opens the same orbit with the app's system actions instead of its shortcuts:
  **App info**, **Notifications** (the app's notification history, below), **Play Store** (its store
  page, only when the Play Store installed it) and **Uninstall** (only for apps that aren't part of
  the system). They're glyph spheres on `vita/badge` with white glyphs. There's no name pill on
  long-press any more.
- **Notification history**: Notifications opens a glass card that rises from the bottom over
  `vita/veil` (like Add to collection): the app and **Done**, then everything the app has sent,
  read or not, newest first: sender (`type/label`), message (`type/body`, `vita/mute`, two lines),
  the time, and the accent unread dot on unread ones. Tapping one marks it read and opens the app.
  The last row, **Notification settings ›**, opens the system's settings for the app. Empty, it
  says "No notifications yet". Marking things read (Unread, opening the app) keeps them here.
- **Search** is unchanged: its top hit already shows shortcuts as chips.

## Limits

- Android only shares shortcuts with the **default home app**. Before phone2 is set as home, every
  app has no shortcuts, so every tap opens the app directly.
- Shortcut icons come from the app and fill the sphere the same way app icons fill bubbles. If a
  shortcut has no icon, it uses the app's icon.

## Orbit layout

- The tapped bubble grows where it is, to 100 (`size/orbitBubble`), with its focus ring and
  badge. It doesn't move, and the grid hides its own copy while the orbit is open, so there's only
  ever one bubble.
- Shortcuts are 56 spheres (`size/orbitSphere`), each with a glass name pill under it (at most 108
  wide, `size/orbitSpread`). They fan out on an arc around the bubble, about 133 out
  (`size/orbitSpread` by `size/orbitRise`). When the bubble is in a corner and no arc fits, they
  sit in a two-column cluster beside it instead. The layout tries every direction, spacing and a
  slightly wider radius, and keeps the one where every sphere and pill stays on screen (clear of
  the category bar and navigation bar), clear of the bubble and of each other, and facing the
  middle of the screen, leaning upwards.
- The items read like text: the app's first shortcut (or App info) takes the top-left spot, then
  left to right, top to bottom.
- There's no "Tap … again to open" hint. Tapping the bubble again still opens the app.
- Motion: the veil and the bubble's growth move on `spring/firm`. Shortcuts fly out from the bubble one
  after another (40 ms apart) on `spring/bouncy`, and fold back in on `spring/firm` when the orbit
  closes.

## Decisions

- Apps with no shortcuts open straight away.
- There's no double-tap shortcut: tapping again, while the orbit is open, opens the app.
