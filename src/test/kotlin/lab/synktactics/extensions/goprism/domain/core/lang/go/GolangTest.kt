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

        assertTrue(result is Golang.Struct.Invalid)
        val invalid = result as Golang.Struct.Invalid
        assertTrue(invalid.reason.contains("Cannot resolve layout for type"))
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
        assertEquals("Recursive value type (infinite size)", invalid.reason)
    }
}
