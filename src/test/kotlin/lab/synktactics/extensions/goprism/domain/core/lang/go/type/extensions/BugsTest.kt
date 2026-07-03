package lab.synktactics.extensions.goprism.domain.core.lang.go.type.extensions

import com.goide.psi.GoArrayOrSliceType
import com.goide.psi.GoPointerType
import com.goide.psi.GoStructType
import com.goide.psi.GoTypeParamDefinition
import com.intellij.psi.util.PsiTreeUtil
import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.TestGoFile
import lab.synktactics.extensions.goprism.config.helper.findTypeSpec

class BugsTest : GolangTestCase() {
    fun `test inspect PointerConstraint PSI tree`() {
        enableLogs()

        val file = TestGoFile.fromText(
            project, """
            type PointerConstraint[T *int32] struct { Ptr T }
        """.trimIndent()
        )

        val typeSpec = file.findTypeSpec("PointerConstraint")

        debug("=== GoTypeSpec ===")
        debug("  text: ${typeSpec.text}")
        debug("  name: ${typeSpec.name}")

        val specType = typeSpec.specType
        debug("\n=== GoSpecType ===")
        debug("  text: ${specType.text}")
        debug("  class: ${specType.javaClass.name}")

        // Verifica o tipo interno
        val innerType = specType.type
        debug("\n=== Inner type (specType.type) ===")
        debug("  text: ${innerType?.text}")
        debug("  class: ${innerType?.javaClass?.name}")

        // Verifica se é ponteiro ou array/slice
        when (innerType) {
            is GoPointerType -> {
                debug("  >> It IS a GoPointerType!")
                debug("  >> Target type: ${innerType.type?.text}")
            }

            is GoArrayOrSliceType -> {
                debug("  >> It IS a GoArrayOrSliceType!")
                debug("  >> expression: ${innerType.expression?.text}")
                debug("  >> element type: ${innerType.type.text}")
            }

            else -> {
                debug("  >> Other type: ${innerType?.javaClass?.simpleName}")
            }
        }

        // Procura a struct dentro do specType
        val structType = PsiTreeUtil.findChildOfType(specType, GoStructType::class.java)
        debug("\n=== Struct ===")
        debug("  text: ${structType?.text}")
        structType?.fieldDeclarationList?.forEach { field ->
            debug("  field: ${field.text}")
        }

        // Procura os type params
        val typeParams = PsiTreeUtil.findChildrenOfType(typeSpec, GoTypeParamDefinition::class.java)
        debug("\n=== Type Params ===")
        typeParams.forEach { param ->
            debug("  param: ${param.text} -> bound: ${param.findTypeBound()?.text}")
        }

        // Agora tenta resolver o tipo
        debug("\n=== Resolving specType ===")
        when (val resolution = specType.resolveType()) {
            is TypeResolution.Resolved -> {
                debug("  Resolved: ${resolution.resolved}")
                debug("  Layout: ${resolution.resolved.layout}")
            }

            is TypeResolution.Unresolved -> debug("  Unresolved: ${resolution.reason}")
            is TypeResolution.Invalid -> debug("  Invalid: ${resolution.reason}")
        }
    }
}