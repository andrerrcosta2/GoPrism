package lab.synktactics.extensions.goprism.ux

import com.goide.psi.GoStructType
import com.goide.psi.GoTypeSpec
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.Messages
import com.intellij.ui.OnePixelSplitter
import com.intellij.ui.ScrollingUtil
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import lab.synktactics.extensions.goprism.config.Annotations
import lab.synktactics.extensions.goprism.config.flowLogger
import lab.synktactics.extensions.goprism.config.removeAnnotation
import java.awt.CardLayout
import java.awt.Component
import java.awt.Dimension
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.DefaultListCellRenderer
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JPanel

object UnlockDialog {

    fun open(editor: Editor, struct: GoStructType) {

        val spec = struct.parent as? GoTypeSpec ?: return

        val comment = spec.prevSibling?.text ?: "<no comment found>"

        val message = buildString {
            appendLine("This struct is locked with the following annotation:")
            appendLine()
            appendLine(comment)
            appendLine()
            appendLine("Do you want to unlock it?")
        }

        val result = Messages.showYesNoDialog(
            editor.project,
            message,
            "Unlock Struct",
            "Confirm",
            "Cancel",
            null
        )

        if (result != Messages.YES) return

        // IMPORTANT: PSI modification must be in write action
        WriteCommandAction.runWriteCommandAction(editor.project) {
            spec.removeAnnotation(Annotations.IGNORE_LAYOUT)
        }
    }
}

class OptionWindowLayout(private val config : Window.Config,
                         private val options : List<UiElement.PanelOption>) : DialogWrapper(
    config.requireProject(),
    null,
    true,
    IdeModalityType.MODELESS) {

    private val disposablePanels = mutableListOf<Panel.Editor>()

    private var selectedOption: UiElement.PanelOption? = null

    private val env = UiElement.Environment(
        editor = config.editor,
        project = config.requireProject()
    )

    init {
        init()
    }

    override fun createCenterPanel(): JComponent {
        flowLogger.log("OptionsViewer.createCenterPanel start title=${config.title}")
        val list = JBList(options).apply {
            cellRenderer = object : DefaultListCellRenderer() {
                override fun getListCellRendererComponent(
                    list: JList<*>?, value: Any?, index: Int,
                    isSelected: Boolean, cellHasFocus: Boolean
                ): Component {
                    val label = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus) as JLabel
                    val option = value as UiElement.PanelOption
                    label.text = option.name
                    label.icon = option.icon
                    label.border = JBUI.Borders.empty(5, 12)
                    return label
                }
            }
        }
        ScrollingUtil.installActions(list)

        // --- Preview container ---
        val previewContainer = JPanel(CardLayout())

        options.forEach { option ->
            flowLogger.log("OptionsViewer.bind option=${option.name}")
            val panelFactory = try {
                option.bind(this.env)
            } catch (t: Throwable) {
                flowLogger.log("OptionsViewer.bind failed option=${option.name}", t)
                throw t
            }
            val panel = try {
                panelFactory.create()
            } catch (t: Throwable) {
                flowLogger.log("OptionsViewer.panel create failed option=${option.name}", t)
                throw t
            }

            if (panel is Panel.Editor) {
                disposablePanels.add(panel)
                flowLogger.log("OptionsViewer.panel editor created option=${option.name}")
            } else {
                flowLogger.log("OptionsViewer.panel created option=${option.name} type=${panel::class.java.name}")
            }

            previewContainer.add(panel, option.name)
            flowLogger.log("OptionsViewer.preview added option=${option.name}")
        }

        list.addListSelectionListener {
            val option = list.selectedValue ?: return@addListSelectionListener
            selectedOption = option

            flowLogger.log(
                "OptionsViewer.selection option=${option.name} adjusting=${list.valueIsAdjusting}"
            )

            (previewContainer.layout as CardLayout)
                .show(previewContainer, option.name)
        }
        if (options.isNotEmpty()) {
            list.selectedIndex = 0
            selectedOption = options.first()
            flowLogger.log("OptionsViewer.default selection option=${options.first().name}")
        } else {
            flowLogger.log("OptionsViewer has no options to select")
        }

        // --- Splitter ---
        return OnePixelSplitter(false, 0.25f).apply {
            firstComponent = JBScrollPane(list).apply {
                border = JBUI.Borders.empty()
                minimumSize = Dimension(150, 0)
            }
            secondComponent = previewContainer
            setHonorComponentsMinimumSize(true)
        }
    }

    // Dispose all EditorPanels safely
    override fun dispose() {
        flowLogger.log("OptionsViewer.dispose start panels=${disposablePanels.size} title=${config.title}")
        disposablePanels.forEach { panel ->
            try {
                panel.dispose()
            } catch (t: Throwable) {
                flowLogger.log("OptionsViewer.dispose panel failed title=${config.title}", t)
            }
        }
        super.dispose()
        flowLogger.log("OptionsViewer.dispose complete title=${config.title}")
    }

    override fun createSouthPanel(): JComponent {
        flowLogger.log("OptionsViewer.createSouthPanel title=${config.title}")
        val confirmButton = JButton("Confirm")
        val cancelButton = JButton("Cancel")

        confirmButton.addActionListener {
            flowLogger.log("OptionsViewer.confirm clicked title=${config.title}")
            selectedOption?.onConfirm?.invoke(env)
            close(OK_EXIT_CODE)
        }
        cancelButton.addActionListener {
            flowLogger.log("OptionsViewer.cancel clicked title=${config.title}")
            close(CANCEL_EXIT_CODE)
        }

        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            border = JBUI.Borders.empty(10)
            add(Box.createHorizontalGlue())
            add(confirmButton)
            add(Box.createHorizontalStrut(8))
            add(cancelButton)
        }
    }
}
