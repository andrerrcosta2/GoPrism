package lab.synktactics.extensions.goprism.ux

import com.intellij.openapi.editor.Editor

fun interface UiAction {
    fun execute(editor: Editor)
}