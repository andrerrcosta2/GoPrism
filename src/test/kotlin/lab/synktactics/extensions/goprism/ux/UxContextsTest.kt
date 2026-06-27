package lab.synktactics.extensions.goprism.ux

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import org.mockito.kotlin.mock
import kotlin.test.assertFailsWith

class UxContextsTest : BasePlatformTestCase() {

    private class SimpleContext(private val values: Map<Class<*>, Any>) : UxContext {
        @Suppress("UNCHECKED_CAST")
        override fun <T : Any> get(type: Class<T>): T {
            return values[type] as? T ?: throw IllegalArgumentException("No value for ${type.name}")
        }
    }

    private class SimpleElementContext<T : Any>(
        private val editor: Editor,
        private val project: Project,
        private val config: T
    ) : UxElementContext<T> {
        override fun editor(): Editor = editor
        override fun project(): Project = project
        override fun config(): T = config
    }

    fun `test ux context returns value by type`() {
        val context = SimpleContext(mapOf(String::class.java to "value"))

        val value = context.get(String::class.java)

        assertEquals("value", value)
    }

    fun `test ux context missing value throws`() {
        val context = SimpleContext(emptyMap())

        assertFailsWith<IllegalArgumentException> {
            context.get(String::class.java)
        }
    }

    fun `test ux element context returns components`() {
        val editor = mock<Editor>()
        val config = "config"
        val context = SimpleElementContext(editor, project, config)

        assertEquals(editor, context.editor())
        assertEquals(project, context.project())
        assertEquals(config, context.config())
    }
}
