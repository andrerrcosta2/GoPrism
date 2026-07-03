package lab.synktactics.extensions.goprism.ux.providers

import com.goide.psi.GoStructType
import com.goide.psi.GoTypeSpec
import com.intellij.codeInsight.codeVision.CodeVisionAnchorKind
import com.intellij.codeInsight.codeVision.CodeVisionEntry
import com.intellij.codeInsight.codeVision.CodeVisionRelativeOrdering
import com.intellij.codeInsight.codeVision.ui.model.RichTextCodeVisionEntry
import com.intellij.codeInsight.codeVision.ui.model.richText.RichText
import com.intellij.codeInsight.hints.codeVision.DaemonBoundCodeVisionProvider
import com.intellij.icons.AllIcons
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.ui.SimpleTextAttributes
import lab.synktactics.extensions.goprism.config.flowLogger
import lab.synktactics.extensions.goprism.domain.core.model.LayoutState
import lab.synktactics.extensions.goprism.domain.service.analyzers.classifyStruct
import lab.synktactics.extensions.goprism.domain.service.analyzers.layoutAnalysis
import lab.synktactics.extensions.goprism.stores.GoPrismMemo
import lab.synktactics.extensions.goprism.stores.uxState
import lab.synktactics.extensions.goprism.ux.UiThemes

class UxLayoutProvider : DaemonBoundCodeVisionProvider {

    override val id: String = "goprism.layout"
    override val groupId = "goprism.struct_above"
    override val name: String = "Go Struct Layout"
    override val defaultAnchor: CodeVisionAnchorKind = CodeVisionAnchorKind.Top
    override val relativeOrderings: List<CodeVisionRelativeOrdering> = listOf(
        CodeVisionRelativeOrdering.CodeVisionRelativeOrderingAfter("goprism.lock")
    )

    override fun computeForEditor(
        editor: Editor,
        file: PsiFile
    ): List<Pair<TextRange, CodeVisionEntry>> {
        if (file.language.id != "go") return emptyList()

        flowLogger.log("LOADING LAYOUT LABELS " + this.hashCode())

        val entries = mutableListOf<Pair<TextRange, CodeVisionEntry>>()

        val specs = PsiTreeUtil.findChildrenOfType(file, GoTypeSpec::class.java)

        for (typeSpec in specs) {

            flowLogger.log("TYPE SPEC: ${typeSpec.text}")

            val type = PsiTreeUtil.findChildOfType(typeSpec, GoStructType::class.java)

            if (type == null) {
                flowLogger.log("NO STRUCT TYPE FOUND")
                continue
            }

            flowLogger.log("STRUCT FOUND")

            val range = TextRange(
                typeSpec.textRange.startOffset,
                typeSpec.textRange.startOffset
            )

            val ctx = GoPrismMemo(type)

            val analysis = ctx.layoutAnalysis()

            flowLogger.log("ANALYSIS: $analysis")

            val state = ctx.uxState()

            flowLogger.log("STATE: $state")

            val richText = RichText()

            val color = when {
                state.lock.locked ->
                    UiThemes.COLORS_LOCKED

                state.layout == LayoutState.OPTIMIZED ->
                    UiThemes.COLORS_OPTIMAL

                state.layout == LayoutState.UNDEFINED ->
                    UiThemes.COLORS_NEUTRAL

                else ->
                    UiThemes.COLORS_SUBOPTIMAL
            }


            // Colored style
            val coloredStyle = SimpleTextAttributes(SimpleTextAttributes.STYLE_PLAIN, color)

            richText.append(" ${analysis.classifyStruct()} ", coloredStyle)
            richText.append(" ∣ size: ${analysis.size} ", coloredStyle)
            richText.append(" ∣ align: ${analysis.align}", coloredStyle)

            val icon =
                if (state.lock.locked)
                    AllIcons.Nodes.Padlock
                else
                    AllIcons.Json.Object

            val entry = RichTextCodeVisionEntry(
                id,
                richText,
                icon
            )

            entries += range to entry
        }

        return entries
    }
}