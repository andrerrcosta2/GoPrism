package lab.synktactics.extensions.goprism.ux

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import javax.swing.JPanel

class UxFactoriesTest : BasePlatformTestCase() {

    fun `test panel factory creates component`() {
        val factory = UxFactory.Panel { JPanel() }

        val component = factory.create()

        assertTrue(component is JPanel)
    }
}
