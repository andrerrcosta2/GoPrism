package lab.synktactics.extensions.goprism.ux

import com.intellij.openapi.editor.Editor
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import org.mockito.Mockito.mock
import org.mockito.kotlin.whenever
import kotlin.test.assertFailsWith


class UxWindowTest : BasePlatformTestCase() {

    fun `test builder creates OptionsViewer correctly`() {
        val editor = mock<Editor>()

        val viewer = Window.OptionsViewer.builder()
            .editor(editor)
            .title("Test")
            .size(400, 300)
            .build()

        assertEquals("Test", viewer.config.title)
        assertEquals(400, viewer.config.width)
        assertEquals(300, viewer.config.height)
        assertEquals(editor, viewer.config.editor)
    }

    fun `test builder without editor fails`() {
        val builder = Window.OptionsViewer.builder()

        assertFailsWith<IllegalStateException> {
            builder.build()
        }
    }

    fun `test builder accumulates options`() {
        val editor = mock<Editor>()
        val option = mock<UiElement.PanelOption>()

        val viewer = Window.OptionsViewer.builder()
            .editor(editor)
            .addOption(option)
            .build()

        assertEquals(1, viewer.options.size)
        assertEquals(option, viewer.options.first())
    }

}