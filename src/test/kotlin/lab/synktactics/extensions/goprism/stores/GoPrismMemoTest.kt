package lab.synktactics.extensions.goprism.stores

import com.goide.psi.GoFile
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.PsiDocumentManager
import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.TestGoFile
import lab.synktactics.extensions.goprism.config.helper.findStruct

class GoPrismMemoTest: GolangTestCase() {

    private fun assertLocked(file: GoFile, structName: String, expected: Boolean) {
        val struct = file.findStruct(structName)
        val locked = GoPrismMemo(struct).uxState().lock.locked
        if (expected) assertTrue("Expected $structName to be locked", locked)
        else assertFalse("Expected $structName to be unlocked", locked)
    }

    private fun goFileFromDecl(vararg decls: String): GoFile =
        TestGoFile.fromText(project, *decls)

    fun `test ignore-layout annotation detected`() {
        enableLogs()

        val file = goFileFromDecl(
            """
            // goprism:ignore-layout
            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = true)
    }

    fun `test struct without annotation is unlocked`() {

        val file = goFileFromDecl(
            """
            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = false)
    }

    fun `test ignore-layout survives blank lines`() {
        enableLogs()

        val file = goFileFromDecl(
            """
            // goprism:ignore-layout


            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = true)
    }

    fun `test ignore-layout survives other comments`() {
        enableLogs()

        val file = goFileFromDecl(
            """
            // hello
            // foo
            // goprism:ignore-layout

            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = true)
    }

    fun `test ignore-layout survives multiple blank lines`() {
        val file = goFileFromDecl(
            """
            // goprism:ignore-layout



            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = true)
    }

    fun `test ignore-layout survives doc comments in between`() {
        val file = goFileFromDecl(
            """
            // goprism:ignore-layout
            // This is a doc line.
            // Another doc line.
            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = true)
    }

    fun `test ignore-layout among multiple annotations applies`() {
        val file = goFileFromDecl(
            """
            // goprism:some-other-annotation
            // goprism:ignore-layout
            // goprism:another-one
            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = true)
    }

    fun `test ignore-layout above generic struct locks it`() {
        val file = goFileFromDecl(
            """
            // goprism:ignore-layout
            type Box[T any] struct { V T }
            """.trimIndent()
        )

        assertLocked(file, "Box", expected = true)
    }

    fun `test ignore-layout only applies to nearest following struct`() {
        val file = goFileFromDecl(
            """
            // goprism:ignore-layout
            type A struct { X int }

            type B struct { Y int }
            """.trimIndent()
        )

        assertLocked(file, "A", expected = true)
        assertLocked(file, "B", expected = false)
    }

    fun `test multiple structs in same file with mixed annotations`() {
        val file = goFileFromDecl(
            """
            // goprism:ignore-layout
            type A struct { X int }

            type B struct { Y int }

            // goprism:ignore-layout
            type C struct { Z int }
            """.trimIndent()
        )

        assertLocked(file, "A", expected = true)
        assertLocked(file, "B", expected = false)
        assertLocked(file, "C", expected = true)
    }

    fun `test windows CRLF newlines`() {
        val crlf =
            """
            // goprism:ignore-layout

            type MyData struct { A int }
            """.trimIndent().replace("\n", "\r\n")

        val file = goFileFromDecl(crlf)
        assertLocked(file, "MyData", expected = true)
    }

    fun `test unix LF newlines`() {
        val lf =
            """
            // goprism:ignore-layout

            type MyData struct { A int }
            """.trimIndent() // LF in Kotlin source

        val file = goFileFromDecl(lf)
        assertLocked(file, "MyData", expected = true)
    }

    fun `test leading tabs and spaces before annotation`() {
        val file = goFileFromDecl(
            """
            \t   //    goprism:ignore-layout
            type MyData struct { A int }
            """.trimIndent().replace("\\t", "\t")
        )

        assertLocked(file, "MyData", expected = true)
    }

    fun `test annotation below struct does not apply`() {
        val file = goFileFromDecl(
            """
            type MyData struct { A int }
            // goprism:ignore-layout
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = false)
    }

    fun `test malformed annotation does not apply`() {
        val file = goFileFromDecl(
            """
            // goprism:ignore-layout extra
            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = false)
    }

    fun `test partial matches do not apply`() {
        val file = goFileFromDecl(
            """
            // goprism:ignore-lay
            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = false)
    }

    fun `test prose mention does not apply`() {
        val file = goFileFromDecl(
            """
            // We should goprism:ignore-layout this sometime.
            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = false)
    }

    fun `test block comment does not apply`() {
        val file = goFileFromDecl(
            """
            /* goprism:ignore-layout */
            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = false)
    }

    fun `test duplicate annotations still lock`() {
        val file = goFileFromDecl(
            """
            // goprism:ignore-layout
            // goprism:ignore-layout
            type MyData struct { A int }
            """.trimIndent()
        )

        assertLocked(file, "MyData", expected = true)
    }

    fun `test file with only comments has no structs`() {
        val file = goFileFromDecl(
            """
            // goprism:ignore-layout
            // nothing else
            """.trimIndent()
        )

        // Boundary: should not throw during file creation; nothing to assert structurally here.
        assertTrue(file.text.contains("ignore-layout"))
    }

    fun `test memo cache invalidation after document edit`() {
        val initial = """
            package test

            // goprism:ignore-layout
            type MyData struct { A int }
        """.trimIndent()

        val psi = givenGoFile(initial, "memo.go") as GoFile
        val doc = myFixture.getDocument(psi)
        PsiDocumentManager.getInstance(project).commitDocument(doc)

        assertLocked(psi, "MyData", expected = true)

        val updated = """
            package test

            type MyData struct { A int }
        """.trimIndent()

        WriteCommandAction.runWriteCommandAction(project) {
            doc.setText(updated)
        }
        PsiDocumentManager.getInstance(project).commitDocument(doc)

        val reparsed = myFixture.file as GoFile
        assertLocked(reparsed, "MyData", expected = false)
    }
}

