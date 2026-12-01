# Collections

Your own pages of apps. A collection has a name, an icon and the apps you put in it. It gets a
chip and a page in the category bar after the spaces, and works like a space, except that an app
can be in any number of collections. Drawn as **Home · Add to collection** and
**Settings · Collection** on the Design System page of `phone2.fig`; the Collections group is on
**Settings**, and its parts are on **Components · Settings**.

## Making one

- **From an app:** long-press its bubble. The orbit's first action is **Collections**
  (`mdi:folder-plus`). It opens **Add to collection**: over `vita/veil`, a glass card rises from
  the bottom on `spring/firm` with the app, a toggle per collection, and a "New
  collection" field. Typing a name and tapping Create (or Done on the keyboard) makes the
  collection with this app already in it. Toggles tick (`Haptic.Tick`); Create confirms. Done,
  Back or tapping the veil closes it.
- **From Launcher settings:** the **Collections** group (after Home) lists each collection with
  its icon and its app count on the right, then **New collection**, which makes "Collection N" and opens it.

## Editing one (Settings · Collection)

- **Name**: a text field; the title and chip follow as you type. A blank name shows "Untitled".
  Names stop at 18 characters (`AppCollection.NAME_MAX`) so the open chip always fits on screen;
  a muted "11/18" on the right shows how close you are. Done on the keyboard puts it away.
- **Icon**: 54 choices (`IconChoice`), in pages of three rows of six that swipe up and down like
  Home's pages, with the same page dots on the right. It opens on the chosen icon's page. The
  first page is the original twelve (star, heart, home, folder, camera, coffee, cart, dumbbell,
  palette, airplane, school, sparkle) and six more; then food, places, nature, weather, money,
  making, media, health and people. The chosen one is on `vita/badge` with an accent ring; the
  rest are flat `vita/track` discs with a muted glyph. A new collection takes the first icon no
  other collection uses.
- **Apps · N**: a **Search apps** field first (magnifier sphere, a clear ✕ while there's a
  query), then every app with a toggle, filtered to names containing the query. What was in the
  collection when you opened the page comes first; the order holds still while you toggle, so
  rows don't jump. No match says "No apps match “…”".
- **Delete collection**: its apps stay on Home.

## On Home

- The chip uses the collection's icon and name, after Play. Its page shows its apps in the order
  they were added, on a space's wallpaper gradient picked from the collection's id (the same one
  every time).
- An empty collection says "Nothing in Travel yet", with an **Add apps** pill that opens it in
  Launcher settings, and "or long-press any app › Collections".
- Hidden apps stay out of collection pages, as they do everywhere on Home.
- With collections the chips can outgrow the screen. The category bar then scrolls sideways and
  follows the open category on `spring/firm`, so its pill stays in view; when everything fits it
  stays centred.

## Not now

- Reordering apps inside a collection, or reordering collections.
- Hiding a collection without deleting it.
