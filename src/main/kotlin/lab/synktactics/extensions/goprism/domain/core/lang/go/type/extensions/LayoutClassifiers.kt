package lab.synktactics.extensions.goprism.domain.core.lang.go.type.extensions;
//
//import com.goide.psi.*
//import com.intellij.psi.PsiElement
//import lab.synktactics.extensions.goprism.config.flowLogger
//import lab.synktactics.extensions.goprism.domain.core.lang.psi.element.extensions.describeNode
//import lab.synktactics.extensions.goprism.domain.core.lang.psi.element.extensions.describeProcessingSet
//import lab.synktactics.extensions.goprism.domain.core.lang.psi.element.extensions.dump
//
//data class GoTypeClass(val layout: LayoutResolution, val reason: String)
//
//enum class LayoutResolution {
//    VALID,
//    UNRESOLVABLE,
//    INVALID
//}
//
///**
// * Checks if a type is resolvable without infinite recursion.
// * @param processing The set of type names or specs currently being evaluated in the stack.
// */
//fun GoType.classifyLayout(processing: MutableSet<PsiElement> = mutableSetOf()): GoTypeClass {
//
//    flowLogger.log(
//        "[ENTER] text='${text}' type=${this::class.simpleName} processing=${processing.describeProcessingSet()}"
//    )
//
//    if (java.lang.Boolean.getBoolean("goprism.flowlog")) {
//        dump()
//    }
//
//    if (!isValid) {
//        flowLogger.log("[INVALID PSI] $text")
//        return GoTypeClass(LayoutResolution.INVALID, "$text")
//    }
//
//    val resolution = resolveType(processing)
//    val resolved = when (resolution) {
//        is TypeResolution.Unresolved -> return GoTypeClass(resolution.layout, resolution.reason)
//        is TypeResolution.Resolved -> resolution
//    }
//
//
//        flowLogger.log(
//            "[CHECK] original=${resolved.original.describeNode()} " +
//                    "resolved=${resolved.resolved.describeNode()} " +
//                    "pushed=${resolved.pushed?.describeNode() ?: "none"} " +
//                    "processing=${processing.describeProcessingSet()}"
//        )
//
//
//
//    val result =
//        try {
//            resolved.resolved.checkLayout(processing)
//        } finally {
//            // Pop whatever we pushed for this resolution (by PSI identity), not based on the caller node kind.
//            resolved.pushed?.let { pushed ->
//                processing.remove(pushed)
//                flowLogger.log(
//                    "[POP] node=${resolved.original.describeNode()} popped=${pushed.describeNode()} processing=${processing.describeProcessingSet()}"
//                )
//            }
//        }
//
//    flowLogger.log(
//        "[RETURN] '${text}' -> $result processing=${processing.describeProcessingSet()}"
//    )
//
//    return result
//}
//
//
//private fun GoType.checkLayout(processing: MutableSet<PsiElement>): GoTypeClass {
//    return when (this) {
//        is GoStructType ->
//            checkStructLayout(processing)
//
//        is GoArrayOrSliceType ->
//            checkArrayLayout(processing)
//
//        is GoPointerType -> {
//            flowLogger.log("[POINTER BREAKS CYCLE]")
//            GoTypeClass(LayoutResolution.VALID, "Pointers have fixed size layout")
//        }
//
//        is GoMapType,
//        is GoChannelType,
//        is GoFunctionType,
//        is GoInterfaceType -> {
//            flowLogger.log("[REFERENCE BREAKS CYCLE]")
//            GoTypeClass(LayoutResolution.VALID, "Reference/dynamic types have fixed size descriptor layouts")
//        }
//
//        // Tipo genérico puro sem restrições mapeadas diretamente no nó
//        is GoTypeParamDefinition -> {
//            flowLogger.log("[GENERIC TYPE PARAM] $text")
//            GoTypeClass(LayoutResolution.UNRESOLVABLE, "Generic type parameter layout is indeterminate: $text")
//        }
//
//        // Um named type spec (ex: `B struct{...}`) não é um primitivo; desembrulha para o tipo subjacente.
//        // Peça chave para detectar structs mutuamente recursivas.
//        is GoSpecType -> {
//            val underlyingType = type
//            if (underlyingType == null) {
//                flowLogger.log("[SPEC TYPE FAILED] missing underlying type for $text")
//                GoTypeClass(LayoutResolution.INVALID, "Spec type missing underlying definition: $text")
//            } else {
//                underlyingType.classifyLayout(processing).also {
//                    flowLogger.log("[SPEC TYPE] ${text} -> underlying='${underlyingType.text}' result=$it")
//                }
//            }
//        }
//
//        else -> {
//            flowLogger.log("[PRIMITIVE] $text")
//            GoTypeClass(LayoutResolution.VALID, "Primitive or builtin literal layout is always valid")
//        }
//    }
//}
//
//private fun GoArrayOrSliceType.checkArrayLayout(
//    processing: MutableSet<PsiElement>
//): GoTypeClass {
//
//    flowLogger.log("[ARRAY/SLICE] $text")
//
//    return if (expression != null) {
//        // É um Array fixo (ex: [4]MyStruct). O layout depende da validade do tipo interno.
//        type.classifyLayout(processing)
//    } else {
//        // É um Slice (ex: []MyStruct). O layout do cabeçalho do slice é sempre conhecido e fixo.
//        GoTypeClass(LayoutResolution.VALID, "Slice layout is always valid/fixed")
//    }
//}
//
//private fun GoStructType.checkStructLayout(
//    processing: MutableSet<PsiElement>
//): GoTypeClass {
//
//    flowLogger.log("[STRUCT] $text")
//
//    // Começamos assumindo que a struct é válida.
//    // Vamos rebaixando o status conforme inspecionamos os campos.
//    var currentWorstClass = LayoutResolution.VALID
//    var currentReason = "Struct layout is valid"
//
//    for (decl in fieldDeclarationList) {
//        val fieldType = decl.type ?: decl.anonymousFieldDefinition?.type
//
//        flowLogger.log("[FIELD] ${decl.text} -> ${fieldType?.text}")
//
//        // Se o campo não tem tipo definido sintaticamente, tratamos como inválido
//        if (fieldType == null) {
//            return GoTypeClass(LayoutResolution.INVALID, "Field without type definition in struct: ${decl.text}")
//        }
//
//        // Classifica o layout do campo atual
//        val fieldClassResult = fieldType.classifyLayout(processing)
//
//        when (fieldClassResult.layout) {
//            LayoutResolution.INVALID -> {
//                // Curto-circuito: Se qualquer campo for estritamente INVÁLIDO,
//                // a struct morre aqui. Não precisamos olhar o resto.
//                flowLogger.log("[STRUCT-FAILED] Field ${decl.text} is INVALID: ${fieldClassResult.reason}")
//                return fieldClassResult
//            }
//            LayoutResolution.UNRESOLVABLE -> {
//                // Se for UNRESOLVABLE (ex: generic unbounded), a struct se torna no mínimo UNRESOLVABLE.
//                // Mas continuamos o loop, porque um campo posterior ainda pode ser INVALID (que é pior).
//                currentWorstClass = LayoutResolution.UNRESOLVABLE
//                currentReason = "Field ${decl.text} is unresolvable: ${fieldClassResult.reason}"
//            }
//            LayoutResolution.VALID -> {
//                // Não faz nada, mantém o estado atual
//            }
//        }
//    }
//
//    return GoTypeClass(currentWorstClass, currentReason)
//}