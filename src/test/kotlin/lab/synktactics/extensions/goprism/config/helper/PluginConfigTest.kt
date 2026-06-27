package lab.synktactics.extensions.goprism.config.helper

import com.goide.psi.GoFile
import com.goide.psi.impl.GoElementFactory
import com.intellij.ide.plugins.PluginManagerCore
import com.intellij.psi.PsiFileFactory
import lab.synktactics.extensions.goprism.config.GolangTestCase

class PluginConfigTest : GolangTestCase() {

    fun `test should create go element`() {
        val file = PsiFileFactory.getInstance(project)
            .createFileFromText(
                "dummy.go",
                com.goide.GoFileType.INSTANCE,
                "package main\n\nfunc main() {}"
            )

        println(file::class)
        println(file.language.id)

        val type = GoElementFactory.createType(project, "bool", file)

        println(type.text)
    }

    fun `test dummy go file`() {
        val file = GoElementFactory.createFileFromText(project, "package test; func main() {}") as GoFile
        println(file::class)
        println(file.language.id)
        println(file.text)
    }

    fun `test parser definitions`() {
        val parserDef = com.intellij.lang.LanguageParserDefinitions.INSTANCE
            .forLanguage(com.goide.GoLanguage.INSTANCE)

        assertNotNull("parser definitions for Go shouldn't be null", parserDef)
        println(parserDef)
    }

    fun `test plugin loaded and enabled`() {
        PluginManagerCore.plugins.forEach {
            if (it.pluginId.idString.contains("go")) {
                println("${it.pluginId} enabled=${it.isEnabled}")
            }
        }
    }
}