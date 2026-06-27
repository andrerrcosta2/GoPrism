package lab.synktactics.extensions.goprism.ux

import com.google.common.base.Strings
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import javax.swing.Icon


sealed class UiElement(open val priority: Priority) {
    data class Environment(
        val editor: Editor,
        val project: Project,
        // simple data bind
        val memory: MutableMap<String, Any?> = mutableMapOf()
    )

    data class PanelOption(
        override val priority: Priority,
        val name: String,
        val description: String,
        val icon: Icon,
        val bind: (Environment) -> UxFactory.Panel,
        // confirm action for this panel option
        val onConfirm: ((Environment) -> Unit)? = null
    ): UiElement(priority) {
        override fun toString() = name
    }

    data class Action(
        override val priority: Priority,
        val label: String,
        val action: UiAction,
    ) : UiElement(priority) {
        override fun toString() = label
    }

    data class Label(
        override val priority: Priority,
        val label: String,
        val values: List<Any> = emptyList()
    ) : UiElement(priority) {

        constructor(priority: Priority, label: String, vararg values: Any) :
                this(priority, label, values.toList())

        override fun toString(): String {
            if (values.isEmpty()) return label
            return "${label}: ${values.joinToString(", ")}"
        }
    }

    data class Separator(val size: Int): UiElement(Priority.HIGH) {
        override fun toString() = Strings.repeat("─",size)
    }

    data class Toggle(
        val label: String,
        val enabled: Boolean,
        val action: UiAction
    )

    enum class Priority {
        HIGHEST,
        HIGH,
        MEDIUM,
        LOW,
        LOWEST
    }
}


