package lab.synktactics.extensions.goprism.config

import com.intellij.openapi.diagnostic.Logger

val flowLogger: FlowLogger
    get() =
        if (java.lang.Boolean.getBoolean(
                "goprism.flowlog"
            )
        )
            EnabledFlowLogger()
        else
            NoOpFlowLogger

interface FlowLogger {
    fun log(message: String, error: Throwable? = null)
}

class EnabledFlowLogger : FlowLogger {
    private val logger = Logger.getInstance("lab.synktactics.extensions.goprism.flowlog")

    override fun log(message: String, error: Throwable?) {
        val line = "[GoPrism.Flow] $message"
        if (error == null) {
            logger.warn(line)
        } else {
            logger.warn(line, error)
        }
    }
}

object NoOpFlowLogger : FlowLogger {
    override fun log(message: String, error: Throwable?) = Unit
}