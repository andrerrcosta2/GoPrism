package lab.synktactics.extensions.goprism.domain.service.analyzers

import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.TestGoFile
import lab.synktactics.extensions.goprism.config.helper.findStruct


class AnnotationAnalyzerTest: GolangTestCase() {

    fun `test should detect lock with reason`() {

        val file =
            TestGoFile.fromText(
                project,
                """
            // goprism:ignore-layout reason: binary compatibility
            type MyData struct {}
            """
            )

        val struct =
            file.findStruct("MyData")

        val analysis =
            AnnotationAnalyzer.analyze(struct)

        assertTrue(analysis.isLocked)

        assertEquals(
            "binary compatibility",
            analysis.reason
        )
    }

}