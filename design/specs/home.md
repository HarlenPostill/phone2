# Home

The launcher's home screen, in the Vita bubble style. In `phone2.fig` it lives on the
**Design System** page: five screens in a row at y = 0, with the **Foundations** and
**Components** boards below them. The concept history is in `concept-05b-vita.md`.
Screens are 393 × 852 dp.

## Structure

- **Status bar**: stock Android, 40 tall. Time and notification icons on the left; wifi, signal,
  battery and % on the right.
- **Category bar** (y 46, 44 tall): swipe left or right between category pages. **All** is the left
  end, then **Unread**, then the spaces: Talk, Listen, Go, Work, Play.
  - The current category is a white glossy pill (40 tall) with its icon, label and, on Unread,
    the count.
  - Other categories are glass circles (36). Unread is a small pill that always shows its count;
    the count is hidden at 0.
- **Bubbles**: 84 dp in a honeycomb. Rows of 3 (centres 82 / 196 / 310) and 2 (139 / 253) alternate,
  100 apart.
  - A badge (26) shows the unread count; a "NEW" tag marks newly installed apps; Selected is a
    3 px accent ring with a glow.
  - Each page scrolls vertically. Page dots run down the right edge (x 376), and the current one
    is a 22-tall pill.
- **Pull down to search**: pulling down from the top of the list opens the search island over a
  veil (#F1F5FF at 96%).

## Pages

| Page | What's on it |
|---|---|
| All | Every app. A "Pull down to search" hint under the bar, then the bubbles from y 118, paged vertically |
| Unread | "12 unread" + **Mark all read**, the apps with notifications, and the reverse sheet (below) |
| Unread (all read) | Sheet gone. "All caught up" empty state with a green check sphere (112) |
| Space (Listen) | Tinted wallpaper (#FFF4F0 → #FFD3E0), a live strip on top (Now Playing, 72 tall), the space's apps from y 200, and edge hints naming the neighbouring categories |
| Search | Island (369 × 164, radius 34): orb, query, App / Web / Ask switch, top hit with actions. Then app pills, Ask card, web rows and a frosted keyboard |

## Reverse sheet (Unread)

- The home page is a card (radius 44, 590 tall) lifted off the bottom of the screen.
  Notifications sit outside it, on black (#05070D) underneath.
- Rows are 64 tall: a 40 sphere, sender (white 13.5 / 600), message (#9AA3BD 12.5), time
  (#5D6680 11) and a blue unread dot.
- At most 3.5 rows show. The half row fades into black to show that the list scrolls, and a thin
  scroll thumb sits at the right edge.
- The card has a drag handle at its bottom edge.
- When everything is read, the sheet goes away and the card fills the screen again
  ("Unread (all read)").

## Components (Design System page)

- Bubble: Default, Badge, New and Selected
- Sphere: 40 and 28
- Status bar
- Category bar: All, Unread and Space
- Summary row, Now playing strip, Page dots
- Notification row and Notification sheet
- Search island, Glass pill, App switch, Ask orb

The screens are drawn as plain layers, not instances: each bubble needs its own glyph and
colours.

## Tokens

The Vita colours are the `vita/…` group in `design/tokens/Color/*.tokens.json`, the Color
variables in `phone2.fig`, and `VitaColors` (`Phone2.vita`) in `designsystem/`. Gradients are a
`start` / `end` pair (`vita/wallpaper/start` → `vita/wallpaper/end`). Sizes and the layout numbers
above are `size/…` (`Size.kt`), and motion is `motion/…` (see `motion.md`).

## Build notes

- Bubbles show the real app icon full-bleed in the sphere (adaptive icon layers, or a legacy icon
  on white), with the gloss, rim and depth on top. The fig's glyph-on-brand-gradient bubbles stay
  as the reference look.
- Apps go into spaces from a hand-made package map, then Android's `ApplicationInfo.category`.
  Apps that match neither only show in All.
- Unread uses sample notifications for now (`SampleNotifications`), behind a `NotificationSource`
  interface that a NotificationListenerService can replace. The Listen "Now playing" strip is a
  sample too.
- Search: App opens the top hit (or its shortcuts, when phone2 is the default home app). Web hands
  the query to the browser (`ACTION_WEB_SEARCH`), and Ask to the default assistant
  (`ACTION_ASSIST`).
- Long-press a bubble to select it and show its name.
