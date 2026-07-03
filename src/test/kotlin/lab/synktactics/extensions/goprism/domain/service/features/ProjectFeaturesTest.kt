package lab.synktactics.extensions.goprism.domain.service.features

import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.TestGoFile
import lab.synktactics.extensions.goprism.config.helper.findStruct
import lab.synktactics.extensions.goprism.config.helper.findTypeSpec

class ProjectFeaturesTest: GolangTestCase() {

    fun `test debug psi tree`() {

        val file =
            TestGoFile.fromText(
                project,
                """
            type MyData struct {
                A int
            }
            """
            )

        val spec =
            file.findTypeSpec("MyData")

        println(spec.parent)
        println(spec.parent.parent)

        println("-----")

        spec.parent.children.forEach {
            println("${it::class.simpleName}: '${it.text}'")
        }
    }

    fun `test should insert lock comment above declaration`() {

        val file =
            TestGoFile.fromText(
                project,

                """
                type MyData struct {
                    A int
                    B string
                }
                """.trimIndent()
            )

        val struct =
            file.findStruct("MyData")

        ProjectFeatures.lockStruct(
            project,
            struct,
            "binary compatibility"
        )

        val result =
            file.text

        assertEquals(
            """
            package test

            // goprism:ignore-layout reason: binary compatibility
            type MyData struct {
                A int
                B string
            }
            """.trimIndent(),
            result.trim()
        )
    }

    fun `test should remove lock comment`() {

        val file =
            TestGoFile.fromText(
                project,
                """
                // goprism:ignore-layout reason: binary compatibility
                type MyData struct {
                    A int
                }
                """.trimIndent()
            )

        val struct =
            file.findStruct("MyData")

        ProjectFeatures.unlockStruct(
            project,
            struct
        )

        assertEquals(
            """
            package test

            type MyData struct {
                A int
            }
            """.trimIndent(),
            file.text.trim()
        )
    }

}
