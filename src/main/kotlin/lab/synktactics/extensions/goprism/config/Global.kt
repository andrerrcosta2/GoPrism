package lab.synktactics.extensions.goprism.config

import lab.synktactics.extensions.goprism.domain.service.GoPrismSettings

object Global {
    var StructView: ViewMode
        get() {
            val saved = GoPrismSettings.instance().state.structView
            return saved ?: ViewMode.OFFSET
        }
        set(value) {
            GoPrismSettings.instance().state.structView = value
        }
}

enum class ViewMode {
    RAW,
    OFFSET,
    RANGE,
    HEATMAP
}