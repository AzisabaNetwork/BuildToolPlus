# BuildToolPlus

## Template feature (new)

### Commands

- `/buildtool template save <name>`: Save selected `Pos1` and `Pos2` as a template.
- `/buildtool template list`: List saved templates.
- `/buildtool template gui`: Open template GUI list.
- `/buildtool template delete <name>`: Delete a template.
- `/buildtool template cancel`: Cancel placement-ready mode.

### Flow

1. Switch to area selection mode and set `Pos1` / `Pos2`.
2. Run `/buildtool template save <name>`.
3. Open template list GUI from menu or command.
4. Click a template item to enter placement-ready mode.
5. Right-click a block to confirm template placement.

## Preview API

Plugin channel: `buildtoolplus:preview`

### Client -> Server

- `CLIENT_HELLO (byte=0)`
- `protocol (int)`
  - `1`: legacy
  - `2`: includes template placement state

### Server -> Client

- `SERVER_STATE (byte=1)`
- `protocol (int)`

V1 body:

- `modeOrdinal (int)`
- `buildAmount (int)`
- `surfacePlacement (boolean)`
- `replaceMode (boolean)`
- `offHandEnabled (boolean)`
- `undoEnabled (boolean)`
- `nextAlignmentOrdinal (int)`
- `pos1` (nullable block location)
- `pos2` (nullable block location)

V2 adds:

- `templatePlacementPending (boolean)`
- if pending:
  - `templateName (UTF)`
  - `templateSizeX (int)`
  - `templateSizeY (int)`
  - `templateSizeZ (int)`
  - `templateBlockCount (int)`

## Build

```powershell
.\gradlew.bat build
```

