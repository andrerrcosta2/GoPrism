package lab.synktactics.extensions.goprism.config.helper

import lab.synktactics.extensions.goprism.config.GolangTestCase

class TestGoTypeTest : GolangTestCase() {

    fun `test all primitive toString`() {
        assertEquals("bool", TestGoType.bool().toString())
        assertEquals("string", TestGoType.string().toString())

        assertEquals("int8", TestGoType.int8().toString())
        assertEquals("int16", TestGoType.int16().toString())
        assertEquals("int32", TestGoType.int32().toString())
        assertEquals("int64", TestGoType.int64().toString())
        assertEquals("int", TestGoType.int().toString())

        assertEquals("uint8", TestGoType.uint8().toString())
        assertEquals("uint16", TestGoType.uint16().toString())
        assertEquals("uint32", TestGoType.uint32().toString())
        assertEquals("uint64", TestGoType.uint64().toString())
        assertEquals("uint", TestGoType.uint().toString())

        assertEquals("float32", TestGoType.float32().toString())
        assertEquals("float64", TestGoType.float64().toString())

        assertEquals("complex64", TestGoType.complex64().toString())
        assertEquals("complex128", TestGoType.complex128().toString())
    }

    fun `test all primitive asGoType`() {
        val file = useMainFile()

        val types = listOf(
            TestGoType.bool(),
            TestGoType.string(),
            TestGoType.int8(),
            TestGoType.int16(),
            TestGoType.int32(),
            TestGoType.int64(),
            TestGoType.int(),
            TestGoType.uint8(),
            TestGoType.uint16(),
            TestGoType.uint32(),
            TestGoType.uint64(),
            TestGoType.uint(),
            TestGoType.float32(),
            TestGoType.float64(),
            TestGoType.complex64(),
            TestGoType.complex128(),
        )

        types.forEach {
            val psi = it.asGoType(project, file)
            assertEquals(it.toString(), psi.text)
        }
    }


    fun `test bool toString`() {
        val type = TestGoType.bool()
        assertEquals("bool", type.toString())
    }

    fun `test bool asGoType`() {
        val type = TestGoType.bool()
        val file = useMainFile() // package main ...

        // Use the file directly as context
        val psiType = type.asGoType(project, file)

        assertEquals("bool", psiType.text)
        // Check if it's actually the Go plugin's internal GoType
        assertTrue("Should be a GoType instance", psiType is com.goide.psi.GoType)
    }


    fun `test array toString`() {
        val t = TestGoType.array(10, TestGoType.int32())
        assertEquals("[10]int32", t.toString())
    }

    fun `test array asGoType`() {
        val file = useMainFile()
        val t = TestGoType.array(10, TestGoType.int32())

        val psi = t.asGoType(project, file)

        assertEquals("[10]int32", psi.text)
    }


    fun `test slice toString`() {
        val t = TestGoType.slice(TestGoType.int32())
        assertEquals("[]int32", t.toString())
    }

    fun `test slice asGoType`() {
        val file = useMainFile()
        val t = TestGoType.slice(TestGoType.int32())

        val psi = t.asGoType(project, file)

        assertEquals("[]int32", psi.text)
    }


    fun `test pointer toString`() {
        val t = TestGoType.pointer(TestGoType.int32())
        assertEquals("*int32", t.toString())
    }

    fun `test pointer asGoType`() {
        val file = useMainFile()
        val t = TestGoType.pointer(TestGoType.int32())

        val psi = t.asGoType(project, file)
        assertEquals("*int32", psi.text)
    }


    fun `test map toString`() {
        val t = TestGoType.map(TestGoType.string(), TestGoType.int32())
        assertEquals("map[string]int32", t.toString())
    }

    fun `test map asGoType`() {
        val file = useMainFile()
        val t = TestGoType.map(TestGoType.string(), TestGoType.int32())
        val psi = t.asGoType(project, file)
        assertEquals("map[string]int32", psi.text)
    }

    fun `test function toString`() {
        val fn = TestGoType.function(
            input = listOf(
                TestGoType.decl("a", TestGoType.int32()),
                TestGoType.decl("b", TestGoType.string()),
            ),
            output = listOf(
                TestGoType.decl(null, TestGoType.bool())
            ),
        )
        assertEquals("func(a int32, b string) bool", fn.toString())
    }

    fun `test function multi return toString`() {
        val fn = TestGoType.function(
            input = listOf(TestGoType.decl("x", TestGoType.int())),
            output = listOf(
                TestGoType.decl(null, TestGoType.bool()),
                TestGoType.decl(null, TestGoType.int32()),
            ),
        )
        assertEquals("func(x int) (bool, int32)", fn.toString())
    }

    fun `test function asGoType`() {
        val file = useMainFile()
        val fn = TestGoType.function(
            input = listOf(TestGoType.decl("a", TestGoType.int32())),
            output = listOf(TestGoType.decl(null, TestGoType.bool())),
        )
        val psi = fn.asGoType(project, file)
        assertEquals("func(a int32) bool", psi.text)
    }

    fun `test decl render with tag`() {
        val decl = TestGoType.decl("field", TestGoType.string(), "json:\"field\"")
        assertEquals("field string `json:\"field\"`", decl.toString())
    }

    fun `test struct toString`() {
        val struct = TestGoType.struct(
            listOf(
                TestGoType.decl("A", TestGoType.int32()),
                TestGoType.decl("B", TestGoType.string(), "json:\"b\""),
            ),
        )
        assertEquals("struct { A int32; B string `json:\"b\"` }", struct.toString())
    }

    fun `test struct asGoType`() {
        val file = useMainFile()
        val struct = TestGoType.struct(
            listOf(
                TestGoType.decl("A", TestGoType.int32()),
                TestGoType.decl("B", TestGoType.string()),
            ),
        )
        val psi = struct.asGoType(project, file)
        assertEquals("struct { A int32; B string }", psi.text)
    }

    fun `test interface toString`() {
        val iface = TestGoType.interfaceOf(
            listOf(
                TestGoType.decl(
                    "Do",
                    TestGoType.function(
                        input = listOf(TestGoType.decl("x", TestGoType.int32())),
                        output = listOf(TestGoType.decl(null, TestGoType.bool())),
                    ),
                ),
            ),
        )
        assertEquals("interface { Do(x int32) bool }", iface.toString())
    }

    fun `test interface asGoType`() {
        val file = useMainFile()
        val iface = TestGoType.interfaceOf(
            listOf(
                TestGoType.decl(
                    "Do",
                    TestGoType.function(
                        input = listOf(TestGoType.decl("x", TestGoType.int32())),
                        output = listOf(TestGoType.decl(null, TestGoType.bool())),
                    ),
                ),
                TestGoType.decl(
                    "Noop",
                    TestGoType.function(
                        input = emptyList(),
                        output = emptyList(),
                    ),
                ),
            ),
        )
        val psi = iface.asGoType(project, file)
        assertEquals("interface { Do(x int32) bool; Noop() }", psi.text)
    }
}
