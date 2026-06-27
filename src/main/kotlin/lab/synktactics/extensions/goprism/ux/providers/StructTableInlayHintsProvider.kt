package lab.synktactics.extensions.goprism.ux.providers

import com.goide.psi.GoStructType
import com.intellij.codeInsight.hints.*
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import lab.synktactics.extensions.goprism.config.Global
import lab.synktactics.extensions.goprism.config.ViewMode
import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang
import lab.synktactics.extensions.goprism.domain.service.renderers.renderHeatmap
import lab.synktactics.extensions.goprism.domain.service.renderers.renderOffset
import lab.synktactics.extensions.goprism.domain.service.renderers.renderRange
import javax.swing.JComponent
import javax.swing.JPanel


@Suppress("UnstableApiUsage")
class StructTableInlayHintsProvider : InlayHintsProvider<NoSettings> {

    override val key = SettingsKey<NoSettings>("goprism.table.hints")

    override val name = "GoPrism Struct Table"

    override val previewText = """
        type Example struct {
            a int8
            b int64
        }
    """.trimIndent()

    override fun createSettings() = NoSettings()

    override fun getCollectorFor(
        file: PsiFile,
        editor: Editor,
        settings: NoSettings,
        sink: InlayHintsSink
    ): InlayHintsCollector? {

        if (file.language.id != "go") return null

        return object : FactoryInlayHintsCollector(editor) {

            override fun collect(
                element: PsiElement,
                editor: Editor,
                sink: InlayHintsSink
            ): Boolean {

                if (element !is GoStructType) return true

                val mode = Global.StructView
                if (mode == ViewMode.RAW) return true

                val struct = Golang.Struct.from(element)
                val valid = struct as? Golang.Struct.Valid ?: return true

                when (mode) {
                    ViewMode.OFFSET -> renderOffset(valid, element, sink)
                    ViewMode.RANGE -> renderRange(valid, element, sink)
                    ViewMode.HEATMAP -> renderHeatmap( valid, element, sink)
                    else -> { return true }
                }

                return true
            }

        } as InlayHintsCollector
    }

    override fun createConfigurable(settings: NoSettings): ImmediateConfigurable =
        object : ImmediateConfigurable {

            override val mainCheckboxText: String
                get() = ""

            override val cases: List<ImmediateConfigurable.Case>
                get() = emptyList()

            override fun createComponent(listener: ChangeListener): JComponent {
                return JPanel()
            }
        }
}