package lab.synktactics.extensions.goprism.ux

import javax.swing.JComponent

sealed interface UxFactory {
    fun interface Panel : UxFactory {
        fun create(): JComponent
    }
}