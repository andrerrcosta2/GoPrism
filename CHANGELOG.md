# Changelog

## [1.0.1] - 2026-07-03

### Fixed
- Layout resolution for user-defined type aliases (`type MyInt int64`)
- False positive "infinite recursion" for structs with struct fields
- Array/slice of struct layout calculation
- Pointer type layout (now reports WORD size correctly)
- Multi-level type alias resolution in struct fields

### Added
- Generic type parameter resolution with bounds:
    - Slice constraints: `[S []E]` → slice layout
    - Interface constraints: `[T KnownInterface]` → interface layout
    - Concrete type constraints: `[T SimpleStruct]` → struct layout
    - Tilde constraints: `[S ~[]E]` → proper unwrapping
- Unbounded generic parameters (`[T any]`) now show "undefined layout"
- Partial resolution for structs with mixed bounded/unbounded generics

### Changed
- Complete rewrite of type resolution pipeline
- Unified type hierarchy (`Golang.Type` sealed class)
- Removed redundant classification layer

### Known Issues
- **IntelliJ Go Plugin Parser Bug:** `[T *int32]` generic constraints are parsed as arrays.
  