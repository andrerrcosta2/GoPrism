package lab.synktactics.extensions.goprism.ux.providers

import com.goide.psi.GoStructType
import com.goide.psi.GoTypeSpec
import com.intellij.codeInsight.codeVision.CodeVisionAnchorKind
import com.intellij.codeInsight.codeVision.CodeVisionEntry
import com.intellij.codeInsight.codeVision.CodeVisionRelativeOrdering
import com.intellij.codeInsight.codeVision.ui.model.ClickableTextCodeVisionEntry
import com.intellij.codeInsight.hints.codeVision.DaemonBoundCodeVisionProvider
import com.intellij.icons.AllIcons
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.DumbService
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import lab.synktactics.extensions.goprism.config.flowLogger
import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang
import lab.synktactics.extensions.goprism.domain.service.analyzers.AnnotationAnalysis
import lab.synktactics.extensions.goprism.domain.service.analyzers.annotationAnalysis
import lab.synktactics.extensions.goprism.domain.service.features.ProjectFeatures
import lab.synktactics.extensions.goprism.domain.service.features.applyOptimization
import lab.synktactics.extensions.goprism.domain.service.views.StructView
import lab.synktactics.extensions.goprism.stores.GoPrismMemo
import lab.synktactics.extensions.goprism.stores.uxState
import lab.synktactics.extensions.goprism.ux.Panel
import lab.synktactics.extensions.goprism.ux.UiElement
import lab.synktactics.extensions.goprism.ux.UxFactory
import lab.synktactics.extensions.goprism.ux.Window
import java.awt.BorderLayout
import java.awt.Dimension
import javax.swing.*

class OptionsProvider : DaemonBoundCodeVisionProvider {

    override val id = "goprism.options"
    override val groupId = "goprism.struct_above"
    override val name = "Struct Options"
    override val defaultAnchor = CodeVisionAnchorKind.Top

    override val relativeOrderings = listOf(
        CodeVisionRelativeOrdering.CodeVisionRelativeOrderingAfter("goprism.layout")
    )

    override fun computeForEditor(editor: Editor,file: PsiFile): List<Pair<TextRange, CodeVisionEntry>> {
        if (file.language.id != "go") return emptyList()

        flowLogger.log("computeForEditor start provider=${this.hashCode()} file=${file.name}")

        val entries = mutableListOf<Pair<TextRange, CodeVisionEntry>>()
        val specs = PsiTreeUtil.findChildrenOfType(file, GoTypeSpec::class.java)

        flowLogger.log("computeForEditor found ${specs.size} type specs in ${file.name}")

        for (typeSpec in specs) {
            val type = PsiTreeUtil.findChildOfType(typeSpec, GoStructType::class.java)
                ?: continue

            val range = TextRange(typeSpec.textRange.startOffset, typeSpec.textRange.startOffset)

            val entry = ClickableTextCodeVisionEntry(
                "options",
                id,
                { _, _ ->
                    val project = editor.project
                    if (project == null) {
                        flowLogger.log("options click ignored because editor.project is null for struct=${typeSpec.name}")
                        return@ClickableTextCodeVisionEntry
                    }
                    val structName = typeSpec.name ?: "Unnamed"
                    val struct = Golang.Struct.from(type, structName)
                    flowLogger.log("options click received for struct=${structName}")
                    val ctx = GoPrismMemo(type)
                    val annotation = ctx.annotationAnalysis()
                    flowLogger.log("annotation click received for annotation=${structName}")
                    safeShow(project) {
                        flowLogger.log("building options viewer for struct=${structName}")
                        Window.OptionsViewer.builder()
                            .editor(editor)
                            .title("GoPrism | $structName")
                            .addOption(tableOption(struct))
                            .addOption(rangeOption(struct))
                            .addOption(heatmapOption(struct))
                            .addOption(rawStructOption(struct))
                            .addOption(optimizeOption(struct, type))
                            .apply {

                                if (ctx.uxState().lock.locked)
                                    addOption(unlockStructOption(type, annotation))
                                else
                                    addOption(lockStructOption(type))
                            }
                            .size(600, 450)
                            .build()
                            .show()
                    }
                },
                AllIcons.Actions.Properties,
                "Struct Options",
                "Open struct tools"
            )

            entries += range to entry
        }

        return entries
    }
}

fun tableOption(struct: Golang.Struct) = UiElement.PanelOption(
    UiElement.Priority.HIGH,
    "Show offset table",
    "Displays field offsets and padding",
    AllIcons.Nodes.DataTables,
    bind = { env ->
        UxFactory.Panel {
            Panel.Editor(env.project, StructView.table(struct, demoStruct()))
        }
    },
    onConfirm = { env ->
        flowLogger.log("TABLE CONFIRM EXECUTED")
        StructView.Applier.showTableHints(env.project)
    }
)

fun rangeOption(struct: Golang.Struct) = UiElement.PanelOption(
    UiElement.Priority.HIGH,
    "Show range view",
    "Shows memory ranges",
    AllIcons.Actions.Minimap,
    bind = { env ->
        UxFactory.Panel {
            Panel.Editor(env.project, StructView.range(struct, demoStruct()))
        }
    },
    onConfirm = { env ->
        flowLogger.log("RANGE EXECUTED")
        StructView.Applier.showRangeHints(env.project)
    }
)

fun heatmapOption(struct: Golang.Struct) = UiElement.PanelOption(
    UiElement.Priority.HIGH,
    "Show heatmap",
    "Visualizes struct memory density",
    AllIcons.Diff.Compare4MiddleBottom,
    bind = { env ->
        UxFactory.Panel {
            Panel.Editor(env.project, StructView.heatmap(struct, demoStruct()))
        }
    },
    onConfirm = { env ->
        flowLogger.log("HEATMAP EXECUTED")
        StructView.Applier.showHeatmapHints(env.project)
    }
)

fun rawStructOption(struct: Golang.Struct) = UiElement.PanelOption(
    UiElement.Priority.HIGH,
    "Hide field information",
    "Shows struct as-is without inline info",
    AllIcons.Actions.Unshare,
    bind = { env ->
        UxFactory.Panel {
            Panel.Editor(env.project, struct.toString())
        }
    },
    onConfirm = { env ->
        flowLogger.log("RAW STRUCT EXECUTED")
        StructView.Applier.showRawHints(env.project)
    }
)

fun optimizeOption(
    struct: Golang.Struct,
    type: GoStructType
) = UiElement.PanelOption(
    UiElement.Priority.HIGH,
    "Optimize padding",
    "Suggests field reordering",
    AllIcons.Actions.RealIntentionBulb,
    bind = { env ->
        UxFactory.Panel {
            Panel.Editor(env.project, StructView.optimized(struct, demoStruct()))
        }
    },
    onConfirm = { env ->
        flowLogger.log("Optimized field reordering EXECUTED")
        applyOptimization(env, type)
    }
)

fun lockStructOption(
    type: GoStructType
) = UiElement.PanelOption(

    UiElement.Priority.HIGH,

    "Lock struct",

    "Prevent automatic refactoring",

    AllIcons.Nodes.Padlock,

    bind = { env ->

        UxFactory.Panel {

            val root =
                JPanel(BorderLayout())

            val content =
                JPanel().apply {
                    layout =
                        BoxLayout(
                            this,
                            BoxLayout.Y_AXIS
                        )

                    border =
                        JBUI.Borders.empty(16)
                }

            val description =
                JTextArea(
                    """
                    Locked structs are ignored by:

                    • optimization suggestions
                    • automatic refactoring
                    • padding reordering

                    Add an optional reason:
                    """.trimIndent()
                ).apply {

                    isEditable = false
                    lineWrap = true
                    wrapStyleWord = true
                    isOpaque = false
                    border = null
                    alignmentX = 0f
                }

            val input =
                JBTextField().apply {

                    emptyText.text =
                        "binary compatibility..."

                    maximumSize =
                        Dimension(
                            Int.MAX_VALUE,
                            preferredSize.height
                        )

                    alignmentX = 0f
                }

            env.memory["lock.reason"] =
                input

            content.add(description)
            content.add(Box.createVerticalStrut(12))
            content.add(input)

            root.add(
                content,
                BorderLayout.NORTH
            )

            root
        }
    },

    onConfirm = { env ->

        val reason =
            (env.memory["lock.reason"] as? JBTextField)
                ?.text
                ?.trim()
                .orEmpty()

        ProjectFeatures.lockStruct(
            env.project,
            type,
            reason
        )
    }
)

fun unlockStructOption(
    type: GoStructType,
    analysis: AnnotationAnalysis
) = UiElement.PanelOption(

    UiElement.Priority.HIGH,

    "Unlock struct",

    "Allow optimization and automatic refactoring",

    AllIcons.Nodes.Padlock,

    bind = { _ ->

        UxFactory.Panel {

            val root =
                JPanel(BorderLayout())

            val content =
                JPanel().apply {

                    layout =
                        BoxLayout(
                            this,
                            BoxLayout.Y_AXIS
                        )

                    border =
                        JBUI.Borders.empty(16)
                }

            val info =
                JTextArea(
                    """
                    This struct is locked.

                    Unlocking enables:

                    • optimization suggestions
                    • automatic refactoring
                    • padding reordering
                    """.trimIndent()
                ).apply {

                    isEditable = false
                    isOpaque = false
                    border = null
                    lineWrap = true
                    wrapStyleWord = true
                }

            content.add(info)

            analysis.reason
                ?.takeIf { it.isNotBlank() }
                ?.let { reason ->

                    content.add(
                        Box.createVerticalStrut(12)
                    )

                    content.add(
                        JLabel(
                            "Reason:"
                        )
                    )

                    content.add(
                        JTextArea(reason).apply {

                            isEditable = false
                            border =
                                JBUI.Borders.compound(
                                    JBUI.Borders.customLine(
                                        JBColor.border()
                                    ),
                                    JBUI.Borders.empty(8)
                                )

                            background = UIUtil.getPanelBackground()

                            maximumSize =
                                Dimension(
                                    Int.MAX_VALUE,
                                    60
                                )
                        }
                    )
                }

            root.add(
                content,
                BorderLayout.NORTH
            )

            root
        }
    },
        onConfirm = { env -> ProjectFeatures.unlockStruct(env.project, type)
    }
)

private fun demoStruct(): Golang.Struct.Valid {
    return Golang.Struct.Valid(
        fields = listOf(
            Golang.Field("a", null, "int8", 1, 1, 0, 0),
            Golang.Field("b", null, "int64", 8, 8, 8, 7),
            Golang.Field("c", null, "int16", 2, 2, 16, 0)
        ),
        totalSize = 24,
        align = 8,
        tailPadding = 0
    )
}

fun safeShow(project: Project, action: () -> Unit) {
    flowLogger.log("safeShow scheduled project=${project.name}")
    DumbService.getInstance(project).runWhenSmart {
        flowLogger.log("safeShow runWhenSmart project=${project.name}")
        ApplicationManager.getApplication().invokeLater {
            flowLogger.log("safeShow invokeLater project=${project.name}")
            try {
                action()
                flowLogger.log("safeShow action completed project=${project.name}")
            } catch (t: Throwable) {
                flowLogger.log("safeShow action failed project=${project.name}", t)
                throw t
            }
        }
    }
}
