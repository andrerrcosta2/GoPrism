package lab.synktactics.extensions.goprism.ux

import com.intellij.openapi.editor.Editor
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import javax.swing.JScrollPane
import javax.swing.JTextArea
import kotlin.test.assertFailsWith

class UxWindowsUtilsTest : BasePlatformTestCase() {

    fun `test config requires project`() {
        val editor = mock<Editor>()
        whenever(editor.project).thenReturn(project)

        val config = Window.Config("Title", 100, 100, editor)

        assertEquals(project, config.requireProject())
    }

    fun `test config without project throws`() {
        val editor = mock<Editor>()
        whenever(editor.project).thenReturn(null)

        val config = Window.Config("Title", 100, 100, editor)

        assertFailsWith<IllegalStateException> {
            config.requireProject()
        }
    }

    fun `test description panel wraps text area`() {
        val component = descriptionPanel("Hello")

        assertTrue(component is JScrollPane)
        val scrollPane = component as JScrollPane
        val view = scrollPane.viewport.view

        assertTrue(view is JTextArea)
        val area = view as JTextArea
        assertEquals("Hello", area.text)
        assertFalse(area.isEditable)
        assertTrue(area.lineWrap)
        assertTrue(area.wrapStyleWord)
    }
}
