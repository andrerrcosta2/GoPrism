package lab.synktactics.extensions.goprism.ux

import com.intellij.openapi.editor.Editor
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import org.mockito.kotlin.mock

class UxActionsTest : BasePlatformTestCase() {

    fun `test ui action executes`() {
        val editor = mock<Editor>()
        var executed = false

        val action = UiAction { executed = true }
        action.execute(editor)

        assertTrue(executed)
    }
}
