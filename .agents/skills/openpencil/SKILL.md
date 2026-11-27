---
name: openpencil
description: Work in the phone2 launcher's OpenPencil design file (design/phone2.fig) without breaking OpenPencil or losing work. Use for anything that reads or writes the file through OpenPencil's MCP: adding or changing component sets or screens, mockups, proposals, before/after boards, exporting images, saving, or recovering a hung OpenPencil. Covers canvas-first proposals, the opclient helpers, the one-writer lock, timeouts that still land, dropped files, saving and cleaning up after yourself.
---

# OpenPencil

`design/README.md` is the reference (scripts, workflows, JSX gotchas). This skill is how to drive
OpenPencil without it breaking under you.

## Proposals and exploration

Explore cheaply first: a quick HTML mockup (or a Compose preview in `launcher/`) is far fewer calls
than OpenPencil. Only the picked direction goes into `phone2.fig`, on a **Proposals** page, built
from the file's components and with its `(dark)` copy.

## Before you start

1. `bash design/tools/recover.sh`: checks OpenPencil is answering with the file open and stays
   open, reopens the file (or restarts the app) if not, and waits until page reads answer.
   Unsaved work is lost on a restart, so check with the user first if someone might be mid-build.
2. If `design/.openpencil.lock` names a live process, wait. Delete it only when its pid is gone.

## Write scripts on opclient.mjs

One script per job, run in the foreground, never `mcp.mjs` in a loop:

```js
import { connect, tokens } from '<repo>/design/tools/opclient.mjs';
const { c } = tokens();                    // c('green/default') → {color["green/default"]}
const op = await connect();                // lock + document; reads retry on timeouts
try {
  const page = await op.page('Proposals'); // finds or creates; a late-landing create isn't doubled
  const [old] = await op.topLevel(page, 'Home');            // re-runnable: skip or replace_id
  const scr = await op.render(page, `<Frame name="Home" w={375} h={812} bg=${c('background')}>…</Frame>`, { x: 0, y: 0 });
  await op.render(page, `<Frame name="dock" …>…</Frame>`, { parent_id: scr.id, x: 20, y: 116 });
  await op.fill(scr.id, page, {
    images: { wallpaper: 'design/assets/wallpaper.webp' },
    gradients: [['shade', 'textStrong@0', 'imageScrim']],
    texts: { clock: '09:41' },
  });
  await op.exportPng(scr.id, '<scratchpad>/home.png', page);  // any path
} finally { await op.close(); }            // never p.kill(): killed bridges linger as idle agents
```

- `render` prefixes the Light token defs and needs a unique `name` on the root element: on a
  timeout it looks for that name instead of drawing twice.
- `write(name, args, page, landed)` does the same for any other write: pass a `landed()` check.
- Make scripts re-runnable (look up by name first), so after a dropped file you just re-run.
- Unsure of a tool's arguments? `node design/tools/mcp.mjs --schema export_image query_nodes`.
  Don't guess: a wrong key is a wasted round trip.
- One-off export: `node design/tools/export.mjs "<Screen name>" out.png [page]`.

## Things that break OpenPencil

- **Parallel writers** crash it. `session.mjs` enforces one writer (`opclient`, `save`, writing
  `mcp.mjs` calls); reads don't take the lock.
- **`defineMode` in a render, then an image fill**, closes the document. Renders define Light only;
  dark copies switch with `set_variable_mode`.
- **Changing an existing set's variants** closes the document a few seconds later (README).
- **Big renders** time out: a frame first, then each row with `parent_id`.

## When it goes wrong

- `RPC timeout` on a write: it often lands later. The helpers check; by hand, read back (count the
  parent's children, `query_nodes` by name) before retrying.
- Every call timing out: poll `list_documents` for a minute or two before running `recover.sh`.
- "OpenPencil dropped the file" (from opclient), or `Document "tab-N" not found`: the app closed the
  document and everything unsaved went with it. `recover.sh`, then re-run your script.
- After any reopen, ids change and `<Instance>` can say "component not found": re-place the set, or
  draw that piece as plain JSX in a mockup.
- Export each piece as soon as it's drawn, so a drop can't cost you the result.

## JSX traps that waste a render

- A frame with a width but no `flex` is a plain 100-tall box: give rows and columns `flex`.
- `bg="linear-gradient(…)"` renders black: name the layer and use `fill` gradients.
- One `defineVars("Color")` per render (`render` adds it; pass `defs: false` if you write your own).
- More in `design/README.md` → Gotchas (strokes vs borders, rotation, `justify="between"`, icons).

## Saving

- `node design/tools/save.mjs`, never a bare `save_document`: it saves, checks the file's mtime,
  then closes and reopens so OpenPencil doesn't hold writes for Reload. If the save didn't land,
  save from the app (⌘S).
- Only save what belongs in the file. Proposals stay unsaved unless the user asks; don't commit
  `design/phone2.fig` changes unasked.

## Cleaning up

- Delete probe nodes and failed or duplicate renders.
- Close your connection; the lock releases when your process exits. `.op-tmp/` should be empty.
- Leave OpenPencil with the file open (`recover.sh` reports it).
- Tell the user what's unsaved on the canvas, if anything.
