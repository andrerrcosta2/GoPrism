package lab.synktactics.extensions.goprism.ux

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class UxPanelsTest : BasePlatformTestCase() {

    fun `test panel context stores editor`() {
        val editorPanel = Panel.Editor(
            project = project,
            code = """
                package main

                func main() {}
            """.trimIndent()
        )
        val context = Panel.Context(editorPanel)

        assertEquals(editorPanel, context.editor)
        editorPanel.dispose()
    }

    fun `test editor panel builds and disposes`() {
        val panel = Panel.Editor(
            project = project,
            code = """
                package main

                func main() {}
            """.trimIndent()
        )

        assertTrue(panel.componentCount > 0)

        panel.dispose()
    }
}
