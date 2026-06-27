package lab.synktactics.extensions.goprism.ux

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import lab.synktactics.extensions.goprism.config.ViewMode

class UxElementsTest : BasePlatformTestCase() {

    fun `test panel option to string uses name`() {
        val option = UiElement.PanelOption(
            priority = UiElement.Priority.HIGH,
            name = "Option",
            description = "desc",
            icon = com.intellij.icons.AllIcons.General.Information,
            bind = { _ -> UxFactory.Panel { javax.swing.JPanel() } }
        )

        assertEquals("Option", option.toString())
    }

    fun `test action to string uses label`() {
        val action = UiElement.Action(
            priority = UiElement.Priority.MEDIUM,
            label = "Run",
            action = UiAction { }
        )

        assertEquals("Run", action.toString())
    }

    fun `test label to string without values`() {
        val label = UiElement.Label(UiElement.Priority.LOW, "Size")

        assertEquals("Size", label.toString())
    }

    fun `test label to string with values`() {
        val label = UiElement.Label(UiElement.Priority.LOW, "Size", 4, "bytes")

        assertEquals("Size: 4, bytes", label.toString())
    }

    fun `test separator repeats glyph`() {
        val separator = UiElement.Separator(3)
        val text = separator.toString()

        assertEquals(3, text.length)
        assertEquals(1, text.toSet().size)
    }

    fun `test view mode values`() {
        assertEquals(listOf(ViewMode.RAW, ViewMode.OFFSET, ViewMode.RANGE, ViewMode.HEATMAP), ViewMode.entries)
    }
}
