package lab.synktactics.extensions.goprism.stores

import com.goide.psi.GoStructType
import lab.synktactics.extensions.goprism.config.ViewMode
import com.intellij.openapi.util.Key

object ApplicationStateContext {

    private val KEY = Key.create<ViewMode>("goprism.viewmode")

    fun get(type: GoStructType): ViewMode {
        return type.getUserData(KEY) ?: ViewMode.OFFSET
    }

    fun set(type: GoStructType, mode: ViewMode) {
        type.putUserData(KEY, mode)
    }
}