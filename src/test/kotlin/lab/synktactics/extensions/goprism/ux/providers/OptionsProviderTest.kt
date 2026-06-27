package lab.synktactics.extensions.goprism.ux.providers

import com.goide.psi.GoFile
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.UIUtil
import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.findStruct
import lab.synktactics.extensions.goprism.ux.UiElement

class OptionsProviderTest: GolangTestCase() {

    fun `test lock panel stores reason`() {

        // Use the fixture to create an editor-backed file; this test needs `myFixture.editor`.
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

        val struct =
            file.findStruct("MyData")

        val env =
            UiElement.Environment(
                editor = myFixture.editor,
                project = project
            )

        val option =
            lockStructOption(struct)

        val panel =
            option.bind(env)
                .create()

        val input =
            UIUtil.findComponentOfType(
                panel,
                JBTextField::class.java
            )!!

        input.text =
            "binary compatibility"

        assertEquals(
            "binary compatibility",
            (env.memory["lock.reason"] as JBTextField).text
        )
    }

}
