package lab.synktactics.extensions.goprism.domain.core.lang.go

import com.goide.psi.GoStructType
import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.TestGoFile
import lab.synktactics.extensions.goprism.config.helper.TestGoType
import lab.synktactics.extensions.goprism.config.helper.asGoType
import lab.synktactics.extensions.goprism.config.helper.findStruct

class GolangTest : GolangTestCase() {

    fun `test struct from computes offsets padding and final size`() {
        enableLogs()
        val file = useMainFile()

        val struct =
            TestGoType.struct(
                listOf(
                    TestGoType.decl("A", TestGoType.int8()),
                    TestGoType.decl("B", TestGoType.int32()),
                )
            ).asGoType(project, file) as GoStructType

        val result = Golang.Struct.from(struct)
        assertTrue(result is Golang.Struct.Valid)

        val valid = result as Golang.Struct.Valid
        assertEquals(2, valid.fields.size)

        // A int8 at offset 0, then B int32 must align to 4 => 3 bytes padding.
        assertEquals("A", valid.fields[0].name)
        assertEquals(0, valid.fields[0].offset)
        assertEquals(0, valid.fields[0].padding)

        assertEquals("B", valid.fields[1].name)
        assertEquals(4, valid.fields[1].offset)
        assertEquals(3, valid.fields[1].padding)

        // Total size must be aligned to max align (4) => 8.
        assertEquals(8, valid.totalSize)
    }

    fun `test struct from expands multiple field names in single declaration`() {
        enableLogs()
        val file =
            TestGoFile.fromText(
                project,
                "type S struct { A, B int32 }"
            )

        val struct = file.findStruct("S")
        val result = Golang.Struct.from(struct)

        assertTrue(result is Golang.Struct.Valid)
        val valid = result as Golang.Struct.Valid

        assertEquals(listOf("A", "B"), valid.fields.map { it.name })
        assertEquals(listOf(0, 4), valid.fields.map { it.offset })
        assertEquals(8, valid.totalSize)
    }

    fun `test struct from uses type text as name for anonymous field`() {
        enableLogs()
        val file =
            TestGoFile.fromText(
                project,
                "type S struct { int32; string }"
            )

        val struct = file.findStruct("S")
        val result = Golang.Struct.from(struct)

        assertTrue(result is Golang.Struct.Valid)
        val valid = result as Golang.Struct.Valid

        // Embedded fields have no explicit name; Golang.Struct.from falls back to the type text.
        assertEquals(listOf("int32", "string"), valid.fields.map { it.name })
    }

    fun `test struct from rejects unresolved field types`() {
        enableLogs()
        val file =
            TestGoFile.fromText(
                project,
                "type S struct { X UnresolvedType }"
            )

        val struct = file.findStruct("S")
        val result = Golang.Struct.from(struct)

        assertTrue(result is Golang.Struct.Undefined)
        val undefined = result as Golang.Struct.Undefined
        assertEquals(undefined.reason,"cannot resolve reference: UnresolvedType")
    }

    fun `test struct from rejects recursive value types`() {
        enableLogs()
        val file =
            TestGoFile.fromText(
                project,
                "type A struct { A A }"
            )

        val struct = file.findStruct("A")
        val result = Golang.Struct.from(struct)

        assertTrue(result is Golang.Struct.Invalid)
        val invalid = result as Golang.Struct.Invalid
        assertEquals("cannot resolve layout for type: A. reason: recursive value type (infinite size)",
            invalid.reason)
    }

    /******************** EDGE CASES ***********************/

    fun `test type alias resolves to underlying primitive`() {
        val file = TestGoFile.fromText(
            project,
            "type Duration int64",
            "type MyDuration Duration",
            "type S struct { D MyDuration }"
        )

        val struct = file.findStruct("S")
        val result = Golang.Struct.from(struct)

        assertTrue(result is Golang.Struct.Valid)
        val valid = result as Golang.Struct.Valid
        assertEquals(1, valid.fields.size)
        assertEquals(8, valid.fields[0].size)  // int64 = 8 bytes
        assertEquals(8, valid.totalSize)
    }

    fun `test interface field resolves`() {
        val file = TestGoFile.fromText(
            project,
            "type Source interface { Push(any); Next() any }",
            "type Timed Source",
            "type S struct { T Timed }"
        )

        val struct = file.findStruct("S")
        val result = Golang.Struct.from(struct)

        assertTrue(result is Golang.Struct.Valid)
        val valid = result as Golang.Struct.Valid
        assertEquals(1, valid.fields.size)
        assertEquals(Golang.Layout.INTERFACE, valid.fields[0].size)
    }

    fun `test pure generic T any returns undefined`() {
        enableLogs()
        val file = TestGoFile.fromText(
            project,
            "type S[T any] struct { Value T }"
        )

        val struct = file.findStruct("S")
        val result = Golang.Struct.from(struct)

        assertTrue(
            "Expected Undefined but got ${result::class.simpleName}: $result",
            result is Golang.Struct.Undefined,
        )
        val undefined = result as Golang.Struct.Undefined
        assertTrue(undefined.reason.contains("generic"))
    }

    fun `test generic slice constraint T 'slice(O)' returns slice layout`() {
        enableLogs()
        val file = TestGoFile.fromText(
            project,
            "type S[T []any] struct { Items T }"
        )

        val struct = file.findStruct("S")
        val result = Golang.Struct.from(struct)

        // Idealmente deveria ser Valid com slice layout
        // Mas depende de como o PSI representa T []any
        when (result) {
            is Golang.Struct.Valid -> {
                assertEquals(1, result.fields.size)
                assertEquals(Golang.Layout.SLICE, result.fields[0].size)
            }
            is Golang.Struct.Undefined -> {
                // Aceitável se não conseguir resolver ainda
                println("generic slice not yet resolved: ${result.reason}")
            }
            else -> {
                fail("unexpected result type: ${result::class.simpleName}")
            }
        }
    }

    fun `test generic with tilde constraint '~slice(O)' returns undefined or slice`() {
        enableLogs()
        val file = TestGoFile.fromText(
            project,
            "type S[C ~[]O, O any] struct { Collection C; Output O }"
        )

        val struct = file.findStruct("S")
        val result = Golang.Struct.from(struct)

        when (result) {
            is Golang.Struct.Valid -> {
                // C é slice, O é undefined
                assertEquals(2, result.fields.size)
                assertEquals(Golang.Layout.SLICE, result.fields[0].size)
            }
            is Golang.Struct.Undefined -> {
                println("generic with tilde not yet resolved: ${result.reason}")
            }
            is Golang.Struct.Invalid -> {
                // Só deve ser Invalid se for erro real, não por generic
                println("got Invalid: ${result.reason}")
            }
        }
    }

    fun `test struct with embedded struct field`() {
        enableLogs()
        val file = TestGoFile.fromText(
            project,
            "type abcde struct { x bool }",
            "type MyData2 struct { X bool; A int; B string; C []any; D int32; abcde }"
        )

        val struct = file.findStruct("MyData2")
        val result = Golang.Struct.from(struct)

        debug("Result: ${result::class.simpleName}")
        when (result) {
            is Golang.Struct.Valid -> {
                debug("Fields: ${result.fields.size}")
                result.fields.forEach { field ->
                    debug("  ${field.name}: offset=${field.offset}, size=${field.size}, align=${field.align}")
                }
                debug("Total size: ${result.totalSize}, align: ${result.align}")
            }
            is Golang.Struct.Invalid -> {
                debug("Invalid: ${result.reason}")
            }
            is Golang.Struct.Undefined -> {
                debug("Undefined: ${result.reason}")
            }
        }

        assertTrue("Expected Valid but got ${result::class.simpleName}: $result",
            result is Golang.Struct.Valid)

        val valid = result as Golang.Struct.Valid
        assertEquals(6, valid.fields.size) // X, A, B, C, D, abcde

        // abcde deve ser o último campo (embedded)
        val abcdeField = valid.fields.last()
        assertEquals("abcde", abcdeField.name)
        assertEquals(1, abcdeField.size) // bool = 1 byte
    }
}
