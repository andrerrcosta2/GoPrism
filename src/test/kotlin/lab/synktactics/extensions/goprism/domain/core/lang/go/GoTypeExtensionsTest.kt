package lab.synktactics.extensions.goprism.domain.core.lang.go

import com.goide.psi.GoTypeReferenceExpression
import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.TestGoFile
import lab.synktactics.extensions.goprism.config.helper.TestGoType
import lab.synktactics.extensions.goprism.config.helper.asGoType
import lab.synktactics.extensions.goprism.config.helper.findStruct


class GoTypeExtensionsTest : GolangTestCase() {

    /*******************************************************
     * ************** IS-LAYOUT-RESOLVABLE *****************
     * *****************************************************/

    fun `test inspect recursive structs`() {
        enableLogs()

        val file = TestGoFile.fromText(
            project,
            "type A struct { B B }",
            "type B struct { A A }"
        )

        val struct = file.findStruct("A")

        struct.fieldDeclarationList.forEach { decl ->
            val type = decl.type!!

            println("text=${type.text}")
            println("class=${type::class}")
            println("valid=${type.isValid}")
            println("resolved=${(type as? GoTypeReferenceExpression)
                ?.reference?.resolve()}")
        }
    }

    fun `test mutually recursive structs are invalid`() {
        enableLogs()

        val file =
            TestGoFile.fromText(
                project,

                "type A struct { B B }",
                "type B struct { A A }"
            )

        val structA = file.findStruct("A")
        val structB = file.findStruct("B")

        assertFalse(structA.isLayoutResolvable())
        assertFalse(structB.isLayoutResolvable())
    }

    fun `test self recursive struct is invalid`() {
        val file =
            TestGoFile.fromText(
                project,
                "type A struct { A A }"
            )

        val structA = file.findStruct("A")
        assertFalse(structA.isLayoutResolvable())
    }

    fun `test longer cycle is invalid`() {
        val file =
            TestGoFile.fromText(
                project,
                "type A struct { B B }",
                "type B struct { C C }",
                "type C struct { A A }"
            )

        assertFalse(file.findStruct("A").isLayoutResolvable())
        assertFalse(file.findStruct("B").isLayoutResolvable())
        assertFalse(file.findStruct("C").isLayoutResolvable())
    }

    fun `test pointer recursion is allowed`() {
        val file =
            TestGoFile.fromText(
                project,
                "type A struct { Next *A }"
            )

        assertTrue(file.findStruct("A").isLayoutResolvable())
    }

    fun `test map breaks cycles`() {
        val file =
            TestGoFile.fromText(
                project,
                "type A struct { M map[string]A }"
            )

        assertTrue(file.findStruct("A").isLayoutResolvable())
    }


    /*******************************************************
     * ****************** LAYOUT-INFO **********************
     * *****************************************************/

    fun `test map type returns pointer layout`() {
        val type = TestGoType.map(TestGoType.string(), TestGoType.int32())
            .asGoType(project, useMainFile())
        assertEquals(Golang.Layout.Info.POINTER, type.layoutInfo())
    }

    fun `test pointer type returns pointer layout`() {
        val type = TestGoType.pointer(TestGoType.int32())
            .asGoType(project, useMainFile())
        assertEquals(Golang.Layout.Info.POINTER, type.layoutInfo())
    }

    fun `test channel type returns pointer layout`() {
        val type = TestGoType.channel(TestGoType.int32())
            .asGoType(project, useMainFile())
        assertEquals(Golang.Layout.Info.POINTER, type.layoutInfo())
    }

    fun `test function type returns pointer layout`() {
        val type = TestGoType.function(emptyList(), emptyList())
            .asGoType(project, useMainFile())
        assertEquals(Golang.Layout.Info.POINTER, type.layoutInfo())
    }

    fun `test interface type returns two words`() {
        val type = TestGoType.interfaceOf(emptyList())
            .asGoType(project, useMainFile())
        assertEquals(Golang.Layout.Info.INTERFACE, type.layoutInfo())
    }


    fun `test slice returns 3 words`() {
        val type = TestGoType.slice(TestGoType.int32())
            .asGoType(project, useMainFile())
        assertEquals(Golang.Layout.Info.SLICE, type.layoutInfo())
    }


    fun `test array returns element size times length`() {
        useMainFile()
        val type = TestGoType.array(5, TestGoType.int32())
            .asGoType(project, useMainFile())

        val info = type.layoutInfo()
        assertEquals(
            Golang.Layout.Info.array(5, Golang.Layout.Info.INT32),
            info
        )
    }

    fun `test invalid array length should return null`() {
        val type = TestGoType.array(-5, TestGoType.int32())
            .asGoType(project, useMainFile())
        assertNull(type.layoutInfo())
    }

    fun `test array with unresolved element returns null`() {
        val type = TestGoType.array(5, TestGoType.unresolved())
            .asGoType(project, useMainFile())
        assertNull(type.layoutInfo())
    }


    fun `test struct valid returns correct layout`() {
        val struct = TestGoType.struct(
            listOf(
                TestGoType.decl("A", TestGoType.int()),
                TestGoType.decl("B", TestGoType.int32()),
            )
        ).asGoType(project, useMainFile())

        assertEquals(Golang.Layout.Info(16, 8), struct.layoutInfo())
    }


    fun `test struct invalid returns null`() {
        val file = useMainFile()

        val struct = TestGoType.struct(
            listOf(
                TestGoType.decl("A", TestGoType.unresolved())
            )
        ).asGoType(project, file)

        val info = struct.layoutInfo()

        assertNull(info)
    }


    fun `test primitive aliases resolve`() {
        val cases = listOf(
            TestGoType.int8() to Golang.Layout.Info.INT8,
            TestGoType.int32() to Golang.Layout.Info.INT32,
            TestGoType.uint64() to Golang.Layout.Info.INT,
            TestGoType.pointer(TestGoType.int32()) to Golang.Layout.Info.POINTER,
        )

        cases.forEach { (alias, expected) ->

            val type =
                TestGoType.aliasFor(project, "T", alias)

            assertEquals(
                expected,
                type.layoutInfo()
            )
        }
    }

    fun `test all primitive layouts`() {
        val file = useMainFile()

        val cases = listOf(
            TestGoType.bool() to Golang.Layout.Info.INT8,
            TestGoType.int8() to Golang.Layout.Info.INT8,
            TestGoType.int16() to Golang.Layout.Info.INT16,
            TestGoType.int32() to Golang.Layout.Info.INT32,
            TestGoType.int64() to Golang.Layout.Info.INT64,
            TestGoType.int() to Golang.Layout.Info.INT,
            TestGoType.uint8() to Golang.Layout.Info.UINT8,
            TestGoType.uint16() to Golang.Layout.Info.UINT16,
            TestGoType.uint32() to Golang.Layout.Info.UINT32,
            TestGoType.uint64() to Golang.Layout.Info.UINT64,
            TestGoType.uint() to Golang.Layout.Info.UINT,
            TestGoType.float32() to Golang.Layout.Info.FLOAT32,
            TestGoType.float64() to Golang.Layout.Info.FLOAT64,
            TestGoType.string() to Golang.Layout.Info.STRING,
            TestGoType.complex64() to Golang.Layout.Info.COMPLEX64,
            TestGoType.complex128() to Golang.Layout.Info.COMPLEX128,
        )

        cases.forEach { (type, expected) ->
            val actual = type.asGoType(project, file).layoutInfo()
            assertEquals("Failed for $type", expected, actual)
        }
    }

}
