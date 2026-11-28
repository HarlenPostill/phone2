# Design

`design/phone2.fig` is the launcher's design file, opened in [OpenPencil](https://openpencil.dev).
Agents and scripts drive it through OpenPencil's MCP server (`openpencil-mcp`, from the global
`@open-pencil/mcp` package) using the helpers in `design/tools`.

| Path | What it's for |
|---|---|
| `phone2.fig` | The design file: foundations, components, screens |
| `tokens/` | DTCG token files. The source of truth for colour, spacing, size and motion, mirrored in `designsystem/` |
| `specs/` | One spec per launcher surface |
| `tools/` | Node helpers for OpenPencil's MCP (see below) |

## Design and code stay in sync

Token names match one-to-one across the three places they live:

- `design/tokens/*.tokens.json`
- the Color / Spacing / Size / Motion variable collections in `phone2.fig`
- `designsystem/src/main/java/.../designsystem/{Color,VitaColors,Spacing,Size,Motion,Type}.kt`

Change a token in all three in the same commit. `import_design_tokens` with `<Collection>/<Mode>.tokens.json`
paths updates the fig variables; it skips `duration` and `cubicBezier` tokens, so the Motion durations (FLOAT,
ms) and easings (STRING) are set by hand. Screens are drawn at the target phone's size in dp.

## Tools

Run from the repo root. Requires the OpenPencil app running and `openpencil-mcp` on `PATH`
(`npm i -g @open-pencil/mcp`).

| Script | What it does |
|---|---|
| `mcp.mjs '<json [{name, arguments}]>'` | Runs raw MCP calls. `--list` lists tools, `--schema <tool…>` prints arguments |
| `opclient.mjs` | Library for scripts: connection, lock, retries on timeouts, `render`, `fill`, `exportPng` |
| `save.mjs` | Saves `phone2.fig` and checks the file on disk changed |
| `export.mjs "<node name>" <out.png> [page]` | Exports a node to PNG |
| `recover.sh` | Restarts OpenPencil when it hangs or drops the file, and reopens it |
| `session.mjs`, `doc.mjs` | One-writer lock (`design/.openpencil.lock`) and finding the open document |

Agents: load the `openpencil` skill (`.agents/skills/openpencil`) before driving OpenPencil.

- One writer at a time. Parallel writers crash OpenPencil.
- Save often (`node design/tools/save.mjs`), then check `stat design/phone2.fig` changed.
- When every call is an RPC timeout or the file was dropped: `bash design/tools/recover.sh`.
  Unsaved work is lost.
- OpenPencil only writes inside the repo; exports go via `.op-tmp/`. Don't set `OP_ROOT`.

## OpenPencil gotchas (0.17)

- **Changing an existing component set's variants closes the document** a few seconds later.
  Render whole `<ComponentSet>`s only.
- **Rendering onto a page that hasn't been saved yet closes the document** a few seconds later. After
  creating a page, run `node design/tools/save.mjs` before the first render on it.
- **A render that calls `defineMode` makes the next `set_image_fill` close the document.** Renders
  define Light only (`tokens().defs`); dark copies switch with `set_variable_mode`.
- Pass `page_id` on every call; `switch_page` doesn't change where the next call lands.
- A frame with a width but no `flex` is a plain 100-tall box: give rows and columns `flex`.
- `bg="linear-gradient(…)"` renders black: name the layer and set the gradient with `set_fill`.
- Two `defineVars("Color")` in one render fail.
- `<Icon>` ignores rotation: rotate a wrapper `<Frame rotate={deg}>`.
- `justify="between"` on a frame that hugs its content drops the gap: give one child `grow={1}`.
- If OpenPencil shows "changed on disk", every write hangs until Reload is clicked. `save.mjs`
  closes and reopens the file to avoid it.
- `export_image` takes `ids` (an array) and needs `scale` ≥ 0.1.
- `find_nodes` is page-scoped and matches substrings; to search under a node use `query_nodes`
  with `//*[@id='<id>']//*[@name='<layer>']`.
- Iconify sets OpenPencil hasn't cached are fetched live and can fail; `mdi:` is cached.
