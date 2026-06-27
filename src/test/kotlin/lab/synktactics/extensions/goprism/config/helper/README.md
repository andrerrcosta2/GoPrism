# TestGoType helper

`TestGoType.kt` is a tiny DSL used by tests to build Go PSI `GoType` / `GoFile` nodes without fixtures or mocks.

It works in two layers:

1. **String rendering**: every `TestGoType` is just an object whose `toString()` returns valid Go type syntax (for example `"int32"`, `"*int32"`, `"map[string]int32"`, `"struct { A int32; B string }"`).
2. **PSI materialization**: `asGoType(project, context)` calls the Go plugin’s `GoElementFactory.createType(...)` to parse that type text into a real `com.goide.psi.GoType` subtree.

That means:

- You compose types with Kotlin objects.
- You get back real Go PSI nodes, so you can exercise resolution, layout logic, etc.

## Core APIs

### `TestGoType.*()` factories

`TestGoType` is a sealed interface with a `companion object` full of factories. Each factory returns an anonymous object whose `toString()` is the Go syntax for that type.

Examples:

```kotlin
val t1 = TestGoType.int32()                 // "int32"
val t2 = TestGoType.pointer(TestGoType.int32()) // "*int32"
val t3 = TestGoType.slice(TestGoType.string())  // "[]string"
val t4 = TestGoType.map(TestGoType.string(), TestGoType.int32()) // "map[string]int32"
```

### `asGoType(project, context)`

```kotlin
val file = useMainFile()
val psiType = TestGoType.pointer(TestGoType.int32()).asGoType(project, file)
assertEquals("*int32", psiType.text)
```

`context` should be a PSI element from a Go file in the test project (often `useMainFile()`), so the Go plugin can parse the type in a realistic environment.

### `TestGoType.decl(...)` and struct/interface members

Struct fields and function parameters are represented as `TestGoType.Decl<T>`.

```kotlin
val decl = TestGoType.decl("field", TestGoType.string(), "json:\"field\"")
assertEquals("field string `json:\"field\"`", decl.toString())
```

Those declarations are used by helpers like `struct(...)`, `function(...)`, and `interfaceOf(...)` to build composite types.

### `aliasFor(project, alias, target)`

`aliasFor(...)` creates a small Go file containing:

- a type alias declaration: `type T = <target>`
- a variable declaration using that alias: `var x T`

It then extracts and returns the PSI type of `x` (a `GoType`), so tests can validate how aliases behave in layout/type logic.

## File helpers (real Go PSI files)

`TestGoType.kt` also provides `TestGoFile.fromText(...)` which builds a real `GoFile`:

```kotlin
val file = TestGoFile.fromText(
  project,
  "type A struct { B B }",
  "type B struct { A A }",
)
```

Plus small utilities to locate types inside that file:

- `GoFile.findType(name: String): GoTypeSpec`
- `GoFile.findStruct(name: String): GoStructType`

These are used heavily in `GoTypeExtensionsTest.kt` for end-to-end PSI-based scenarios.

## Where to look for usage

- `GoTypeExtensionsTest.kt` exercises layout resolution and recursion detection using `TestGoFile.fromText(...)` and `findStruct(...)`.
- `TestGoTypeTest.kt` focuses on `toString()` and `asGoType(...)` correctness for the DSL building blocks.

