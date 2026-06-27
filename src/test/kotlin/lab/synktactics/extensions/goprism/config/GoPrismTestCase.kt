package lab.synktactics.extensions.goprism.config

import com.intellij.testFramework.fixtures.BasePlatformTestCase

abstract class GoPrismTestCase: BasePlatformTestCase() {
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
}