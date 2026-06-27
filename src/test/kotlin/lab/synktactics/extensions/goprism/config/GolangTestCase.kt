package lab.synktactics.extensions.goprism.config

import com.intellij.psi.PsiFile
import com.intellij.testFramework.fixtures.BasePlatformTestCase

abstract class GolangTestCase : GoPrismTestCase() {

    override fun getTestDataPath(): String = "src/test/testData"

    protected fun givenGoFile(code: String, name: String = "a.go"): PsiFile {
        val fileName = if (name.endsWith(".go")) name else "$name.go"
        return myFixture.configureByText(fileName, code)
    }

    protected fun useMainFile(code: String = """
            package main

            func main() {}
            """.trimIndent()): PsiFile {
        return givenGoFile(code, "main.go"
        )
    }
}