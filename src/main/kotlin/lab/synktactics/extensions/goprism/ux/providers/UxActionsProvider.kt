package lab.synktactics.extensions.goprism.ux.providers

import com.goide.psi.GoStructType
import com.goide.psi.GoTypeSpec
import com.intellij.codeInsight.codeVision.CodeVisionAnchorKind
import com.intellij.codeInsight.codeVision.CodeVisionEntry
import com.intellij.codeInsight.codeVision.CodeVisionRelativeOrdering
import com.intellij.codeInsight.codeVision.ui.model.ClickableTextCodeVisionEntry
import com.intellij.codeInsight.hints.codeVision.DaemonBoundCodeVisionProvider
import com.intellij.icons.AllIcons
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import lab.synktactics.extensions.goprism.domain.core.model.LayoutState
import lab.synktactics.extensions.goprism.domain.service.features.applyOptimization
import lab.synktactics.extensions.goprism.stores.GoPrismMemo
import lab.synktactics.extensions.goprism.stores.uxState
import lab.synktactics.extensions.goprism.ux.UiElement

class UxActionsProvider :
    DaemonBoundCodeVisionProvider {

    override val id = "goprism.actions"

    override val groupId = "goprism.struct_above"

    override val name = "Struct Actions"

    override val defaultAnchor = CodeVisionAnchorKind.Top

    override val relativeOrderings = listOf(CodeVisionRelativeOrdering.CodeVisionRelativeOrderingFirst)

    override fun computeForEditor(editor: Editor, file: PsiFile): List<Pair<TextRange, CodeVisionEntry>> {

        val entries = mutableListOf<Pair<TextRange, CodeVisionEntry>>()

        val specs = PsiTreeUtil.findChildrenOfType(file,GoTypeSpec::class.java)

        for (spec in specs) {
            val struct = PsiTreeUtil.findChildOfType(spec,GoStructType::class.java)
                    ?: continue

            val ctx = GoPrismMemo(struct)

            val state = ctx.uxState()

            val range =
                TextRange(
                    spec.textRange.startOffset,
                    spec.textRange.startOffset
                )

            when {
                !state.lock.locked && state.layout == LayoutState.SUBOPTIMIZED -> {

                    entries +=
                        range to

                                ClickableTextCodeVisionEntry(

                                    "optimize",

                                    id,

                                    { _, _ ->

                                        applyOptimization(

                                            UiElement.Environment(
                                                editor = editor,
                                                project = struct.project
                                            ),

                                            struct
                                        )
                                    },

                                    AllIcons.Actions.RealIntentionBulb
                                )
                }
            }
        }

        return entries
    }
}

