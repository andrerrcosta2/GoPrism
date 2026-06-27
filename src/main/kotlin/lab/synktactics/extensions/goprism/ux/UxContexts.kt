package lab.synktactics.extensions.goprism.ux

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project



interface UxContext {
    fun <T : Any> get(type: Class<T>): T
}

interface UxElementContext<T: Any> {
    fun editor(): Editor
    fun project(): Project
    fun config(): T
}