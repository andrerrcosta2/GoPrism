package lab.synktactics.extensions.goprism.domain.service

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.openapi.components.State
import lab.synktactics.extensions.goprism.config.ViewMode
import lab.synktactics.extensions.goprism.config.flowLogger

@Service(Service.Level.APP)
@State(
    name = "GoPrismSettings",
    storages = [Storage("goprism.xml")]
)
class GoPrismSettings :
    PersistentStateComponent<GoPrismSettings.State> {

    init {
        flowLogger.log("SETTINGS SERVICE CREATED")
    }

    data class State(
        var structView: ViewMode = ViewMode.OFFSET
    )

    private var state = State()

    override fun getState(): State {
        flowLogger.log("GET STATE: ${state.structView}")
        return state
    }

    override fun loadState(state: State) {
        flowLogger.log("LOAD STATE CALLED: ${state.structView}")
        this.state = state
    }

    companion object {
        fun instance(): GoPrismSettings = service()
    }
}