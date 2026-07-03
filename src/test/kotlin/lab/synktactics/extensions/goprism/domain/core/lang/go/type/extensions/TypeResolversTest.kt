package lab.synktactics.extensions.goprism.domain.core.lang.go.type.extensions;

import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.TestGoFile
import lab.synktactics.extensions.goprism.config.helper.findTypeSpec
import lab.synktactics.extensions.goprism.config.stub.LayoutTestStub

class TypeResolversTest : GolangTestCase() {

    fun `test resolveType parameterized`() {
        enableLogs()

        val file = TestGoFile.fromText(project, LayoutTestStub.TEST_SOURCE)

        var failures = 0
        val results = mutableListOf<String>()

        LayoutTestStub.EXPECTATIONS.forEach { exp ->
            try {
                val typeSpec = file.findTypeSpec(exp.typeName)
                assertNotNull("Type spec ${exp.typeName} not found", typeSpec)

                val type = typeSpec.specType
                val resolution = type.resolveType()

                val resolutionClass = resolution::class.simpleName?.removePrefix("TypeResolution$") ?: "?"
                val details = StringBuilder()
                var passed = true

                // Verifica classe da resolução
                if (resolutionClass != exp.expectedClass) {
                    passed = false
                    details.append("  Class: expected=${exp.expectedClass}, got=$resolutionClass\n")
                }

                when (resolution) {
                    is TypeResolution.Resolved -> {
                        if (exp.expectedLayout != null && resolution.resolved.layout != exp.expectedLayout) {
                            passed = false
                            details.append("  Layout: expected=${exp.expectedLayout}, got=${resolution.resolved.layout}\n")
                        }
                    }
                    is TypeResolution.Unresolved -> {
                        if (exp.expectedReason != null && resolution.reason != exp.expectedReason) {
                            passed = false
                            details.append("  Reason: expected=${exp.expectedReason}, got=${resolution.reason}\n")
                        }
                    }
                    is TypeResolution.Invalid -> {
                        if (exp.expectedReason != null && resolution.reason != exp.expectedReason) {
                            passed = false
                            details.append("  Reason: expected=${exp.expectedReason}, got=${resolution.reason}\n")
                        }
                    }
                }

                if (passed) {
                    results.add("✅ ${exp.typeName}: $resolutionClass")
                } else {
                    failures++
                    results.add("❌ ${exp.typeName}:\n$details")
                }
            } catch (e: Exception) {
                failures++
                results.add("💥 ${exp.typeName}: ${e.javaClass.simpleName}: ${e.message}")
            }
        }

        results.forEach { debug(it) }

        if (failures > 0) {
            fail("$failures/${LayoutTestStub.EXPECTATIONS.size} tests failed")
        }
    }
}

