package lab.synktactics.extensions.goprism.config

import com.intellij.openapi.diagnostic.Logger
import com.intellij.testFramework.fixtures.BasePlatformTestCase

abstract class GoPrismTestCase : BasePlatformTestCase() {
    private val logger = Logger.getInstance("lab.synktactics.extensions.goprism.testcase")

    protected fun enableLogs() {
        System.setProperty(
            "goprism.flowlog",
            "true"
        )
    }

    protected fun disableLogs() {
        System.setProperty(
            "goprism.flowlog",
            "false"
        )
    }

    protected fun debug(vararg items: Any?) {

        items.forEach {
            println("\n\n⚡ [GoPrism-Test] $it")
            logger.debug("$it}")
        }

    }
}