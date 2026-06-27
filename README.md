# GoPrism

GoPrism is a GoLand plugin for inspecting Go struct memory layout directly in the editor.

The current release focuses on one workflow: understanding how much space a struct uses, where alignment and padding affect it, and optionally reordering fields to reduce wasted space.

## Features

- Shows struct size and alignment above Go struct declarations.
- Displays field offsets and padding inline.
- Offers multiple layout views: offset table, memory range view, heatmap, and raw struct view.
- Adds an `optimize` action when a struct can be reordered to use less memory.
- Rewrites struct fields through GoLand when optimization is applied.
- Lets you lock a struct to prevent layout optimization for compatibility-sensitive types.

## Example

```go
type Example struct {
    a int8
    b int64
    c int16
}
```

GoPrism can show the layout cost of this field order and suggest a smaller layout by reordering fields according to their alignment requirements.

## Requirements

- GoLand 2025.2 or newer.

## Development

Run tests:

```powershell
.\gradlew.bat test
```

Run the plugin in a sandbox IDE:

```powershell
.\gradlew.bat runIde
```

Build the plugin ZIP:

```powershell
.\gradlew.bat buildPlugin
```

The generated ZIP is written under `build/distributions`.

## Publishing Notes

The plugin metadata lives in `src/main/resources/META-INF/plugin.xml`.

Before publishing a release:

- Update `version` and `changeNotes` in `build.gradle.kts`.
- Build with `.\gradlew.bat buildPlugin`.
- Test the generated ZIP in GoLand.
- Attach the ZIP to a GitHub release or publish it through JetBrains Marketplace.

## Current Scope

GoPrism currently analyzes Go struct layout and applies field reordering optimizations. More Go memory-layout and code-inspection features may be added over time.
