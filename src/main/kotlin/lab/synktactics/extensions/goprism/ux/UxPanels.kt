package lab.synktactics.extensions.goprism.ux

import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.project.Project
import com.intellij.openapi.editor.highlighter.EditorHighlighterFactory
import com.intellij.testFramework.LightVirtualFile
import com.goide.GoFileType
import com.intellij.util.ui.JBUI
import javax.swing.JPanel
import java.awt.BorderLayout

sealed class Panel {
    data class Context(val editor: Editor) : Panel()

    class Editor(
        project: Project,
        code: String
    ) : JPanel(BorderLayout()) {

        private val editor: EditorEx

        init {
            val factory = EditorFactory.getInstance()
            val document = factory.createDocument(code)
            editor = factory.createViewer(document, project) as EditorEx

            val file = LightVirtualFile("preview.go", GoFileType.INSTANCE, code)
            val highlighter = EditorHighlighterFactory.getInstance()
                .createEditorHighlighter(project, file)
            editor.highlighter = highlighter

            editor.settings.apply {
                isLineNumbersShown = false
                isFoldingOutlineShown = false
                isLineMarkerAreaShown = false
                isIndentGuidesShown = false
                isCaretRowShown = false
            }

            editor.isViewer = true

            val panel = JPanel(BorderLayout())
            panel.border = JBUI.Borders.emptyTop(10)
            panel.add(editor.component, BorderLayout.CENTER)
            add(panel, BorderLayout.CENTER)
        }

        fun dispose() {
            EditorFactory.getInstance().releaseEditor(editor)
        }
    }
}