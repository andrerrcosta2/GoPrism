package lab.synktactics.extensions.goprism.ux

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.components.JBScrollPane
import lab.synktactics.extensions.goprism.config.flowLogger
import javax.swing.BorderFactory
import javax.swing.JComponent
import javax.swing.JTextArea

sealed class Window {
    data class Config(
        val title: String,
        val width: Int,
        val height: Int,
        val editor: Editor,
    ) {
        fun requireProject(): Project {
            return editor.project ?: throw IllegalStateException("Project is not set")
        }
    }

    class OptionsViewer private constructor(val config: Config, val options: List<UiElement.PanelOption>) : Window() {
        companion object {
            fun builder() = Builder()
        }

        class Builder {
            private var editor: Editor? = null
            private var title: String = ""
            private var width: Int = 800
            private var height: Int = 600
            private val options = mutableListOf<UiElement.PanelOption>()

            fun editor(editor: Editor) = apply {
                this.editor = editor
            }

            fun size(width: Int, height: Int) = apply {
                this.width = width
                this.height = height
            }

            fun title(title: String) = apply {
                this.title = title
            }


            fun addOption(option: UiElement.PanelOption) = apply {
                this.options.add(option)
            }

            fun options(options: List<UiElement.PanelOption>) = apply {
                this.options.addAll(options)
            }

            fun build(): OptionsViewer {
                val editor = this.editor ?: error("Editor is required")
                return OptionsViewer(Config(this.title, this.width, this.height, editor), this.options.toList())
            }
        }

        fun show() {
            flowLogger.log("OptionsViewer.show start title=${config.title} size=${config.width}x${config.height} options=${options.size}")
            val dialog = try {
                this.createDialog()
            } catch (t: Throwable) {
                flowLogger.log("OptionsViewer.createDialog failed title=${config.title}", t)
                throw t
            }
            dialog.setSize(config.width, config.height)
            dialog.title = config.title
            dialog.isResizable = false
            try {
                flowLogger.log("OptionsViewer.show dialog.show title=${config.title}")
                dialog.show()
                flowLogger.log("OptionsViewer.show dialog closed title=${config.title} exitCode=${dialog.exitCode}")
            } catch (t: Throwable) {
                flowLogger.log("OptionsViewer.show dialog.show failed title=${config.title}", t)
                throw t
            }
        }

        private fun createDialog(): DialogWrapper {
            flowLogger.log("OptionsViewer.createDialog start title=${config.title}")
            return OptionWindowLayout(config, options)
        }
    }
}


// --- StructOption + helpers ---


fun descriptionPanel(text: String): JComponent {
    val area = JTextArea(text)
    area.isEditable = false
    area.lineWrap = true
    area.wrapStyleWord = true
    area.border = BorderFactory.createEmptyBorder(10, 10, 10, 10)
    return JBScrollPane(area)
}

