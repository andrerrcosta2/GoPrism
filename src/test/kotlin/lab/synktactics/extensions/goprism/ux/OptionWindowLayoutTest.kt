package lab.synktactics.extensions.goprism.ux

import com.goide.psi.GoFile
import com.intellij.icons.AllIcons
import com.intellij.testFramework.runInEdtAndWait
import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.findStruct
import lab.synktactics.extensions.goprism.ux.providers.lockStructOption
import javax.swing.JButton
import javax.swing.JPanel
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OptionWindowLayoutTest : GolangTestCase() {

    fun `test bind and confirm receive same Environment`() {
        var bindEnv: UiElement.Environment? = null
        var confirmEnv: UiElement.Environment? = null

        val option =
            UiElement.PanelOption(
                priority = UiElement.Priority.HIGH,
                name = "Test Option",
                description = "desc",
                icon = AllIcons.Actions.Properties,
                bind = { env ->
                    bindEnv = env
                    UxFactory.Panel { JPanel() }
                },
                onConfirm = { env ->
                    confirmEnv = env
                }
            )

        runInEdtAndWait {
            myFixture.configureByText(
                "test.go",
                """
                package test
                """.trimIndent()
            )
            val layout =
                OptionWindowLayout(
                    Window.Config(
                        title = "t",
                        width = 200,
                        height = 100,
                        editor = myFixture.editor,
                    ),
                    listOf(option)
                )

            // DialogWrapper APIs are protected; call through reflection to force panel creation + click confirm.
            val center =
                OptionWindowLayout::class.java
                    .getDeclaredMethod("createCenterPanel")
                    .apply { isAccessible = true }
                    .invoke(layout) as javax.swing.JComponent
            assertNotNull(center) // forces evaluation

            val south =
                OptionWindowLayout::class.java
                    .getDeclaredMethod("createSouthPanel")
                    .apply { isAccessible = true }
                    .invoke(layout) as javax.swing.JComponent

            val confirmButton =
                south.components
                    .filterIsInstance<JButton>()
                    .firstOrNull { it.text == "Confirm" }
                    ?: error("Confirm button not found")

            confirmButton.doClick()
        }

        assertNotNull(bindEnv)
        assertNotNull(confirmEnv)
        assertTrue(bindEnv === confirmEnv, "bind() and onConfirm() must receive the same Environment instance")
        assertTrue(bindEnv!!.memory === confirmEnv!!.memory, "memory map must be the same instance")
    }

    fun `test lock option confirm uses stored reason`() {
        val file =
            myFixture.configureByText(
                "test.go",
                """
                package test

                type MyData struct {
                    A int
                }
                """.trimIndent()
            ) as GoFile

        val struct = file.findStruct("MyData")

        runInEdtAndWait {
            val env =
                UiElement.Environment(
                    editor = myFixture.editor,
                    project = project
                )

            val option = lockStructOption(struct)
            val panel = option.bind(env).create()

            // This test relies on lockStructOption binding storing the input in env.memory["lock.reason"].
            val input =
                (env.memory["lock.reason"] as? com.intellij.ui.components.JBTextField)
                    ?: error("lock.reason was not stored as JBTextField")
            input.text = "binary compatibility"

            option.onConfirm!!.invoke(env)
        }

        assertEquals(
            """
            package test

            // goprism:ignore-layout reason: binary compatibility
            type MyData struct {
                A int
            }
            """.trimIndent(),
            file.text.trim()
        )
    }
}
