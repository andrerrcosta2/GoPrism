package lab.synktactics.extensions.goprism.domain.core.lang.go

import com.goide.psi.*
import com.goide.psi.impl.GoTypeUtil
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import lab.synktactics.extensions.goprism.config.flowLogger

/**
 * Checks if a type is resolvable without infinite recursion.
 * @param processing The set of type names or specs currently being evaluated in the stack.
 */
fun GoType.isLayoutResolvable(
    processing: MutableSet<PsiElement> = mutableSetOf()
): Boolean {

    flowLogger.log(
        "[ENTER] text='${text}' type=${this::class.simpleName} processing=${processing.describeProcessingSet()}"
    )

    if (java.lang.Boolean.getBoolean("goprism.flowlog")) {
        dump()
    }

    if (!isValidPsi()) {
        return false
    }

    val resolved = resolveType(processing) ?: return false

    flowLogger.log(
        "[CHECK] original=${resolved.original.describeNode()} resolved=${resolved.resolved.describeNode()} pushed=${resolved.pushed?.describeNode() ?: "none"} processing=${processing.describeProcessingSet()}"
    )

    val result =
        try {
            resolved.resolved.checkLayout(processing)
        } finally {
            // Pop whatever we pushed for this resolution (by PSI identity), not based on the caller node kind.
            resolved.pushed?.let { pushed ->
                processing.remove(pushed)
                flowLogger.log(
                    "[POP] node=${resolved.original.describeNode()} popped=${pushed.describeNode()} processing=${processing.describeProcessingSet()}"
                )
            }
        }

    flowLogger.log(
        "[RETURN] '${text}' -> $result processing=${processing.describeProcessingSet()}"
    )

    return result
}

private fun GoType.isValidPsi(): Boolean {
    if (!isValid) {
        flowLogger.log("[INVALID PSI] $text")
        return false
    }

    return true
}

private fun GoType.resolveType(
    processing: MutableSet<PsiElement>
): ResolvedType? {

    // Only resolve named-type references for "atomic" types.
    // For composite/container types (`*A`, `[]A`, `map[K]V`, `chan T`, etc) we must not eagerly resolve
    // inner references here, otherwise we defeat cycle-breaker semantics.
    if (this is GoStructType ||
        this is GoPointerType ||
        this is GoArrayOrSliceType ||
        this is GoMapType ||
        this is GoChannelType ||
        this is GoFunctionType ||
        this is GoInterfaceType
    ) {
        flowLogger.log("[NO REF] composite/container: ${describeNode()}")
        return ResolvedType(
            original = this,
            resolved = this,
            pushed = null
        )
    }

    val ref: GoTypeReferenceExpression? =
        when (this) {
            is GoTypeReferenceExpression -> this
            else -> PsiTreeUtil.findChildOfType(this, GoTypeReferenceExpression::class.java)
        }

    if (ref == null) {
        flowLogger.log("[NO REF] primitive or builtin: $text")
        return ResolvedType(
            original = this,
            resolved = this,
            pushed = null
        )
    }

    val target =
        ref.reference?.resolve()
            ?: run {
                // Builtin/predeclared types often do not resolve to a PSI declaration in tests,
                // but they are still layout-resolvable and must not poison recursion checks.
                //
                // Prefer PSI-aware builtin detection, but fall back to our primitive table
                // (used by layoutInfo) so recursion checks don't reject primitives.
                if (GoTypeUtil.isBuiltinType(this, ref) || resolvePrimitive(text) != null) {
                    flowLogger.log("[UNRESOLVED-BUILTIN] ${describeNode()} ref='${ref.text}'")
                    return ResolvedType(
                        original = this,
                        resolved = this,
                        pushed = null
                    )
                }

                // A non-builtin name that doesn't resolve is not a recursion problem; treat it as
                // "layout-unknown" and let layoutInfo() fail later. This keeps isLayoutResolvable()
                // focused on cycle/infinite-size detection.
                flowLogger.log("[UNRESOLVED-NAMED] ${ref.text} node=${describeNode()}")
                return ResolvedType(
                    original = this,
                    resolved = this,
                    pushed = null
                )
            }

    flowLogger.log(
        "[RESOLVED] ref='${ref.text}' -> ${target.describeNode()} processing=${processing.describeProcessingSet()}"
    )

    if (!processing.add(target)) {
        flowLogger.log(
            "[CYCLE DETECTED] ref='${ref.text}' target=${target.describeNode()} processing=${processing.describeProcessingSet()}"
        )
        return null
    }

    flowLogger.log(
        "[PUSH] ref='${ref.text}' pushed=${target.describeNode()} processing=${processing.describeProcessingSet()}"
    )

    val resolved =
        when (target) {
            is GoTypeSpec -> resolveTypeSpecToUnderlyingType(target)
            is GoType -> target
            else -> null
        } ?: return null

    return ResolvedType(
        original = this,
        resolved = resolved,
        pushed = target
    )
}

private fun GoType.checkLayout(
    processing: MutableSet<PsiElement>
): Boolean {

    return when (this) {

        is GoStructType ->
            checkStructLayout(processing)

        is GoArrayOrSliceType ->
            checkArrayLayout(processing)

        is GoPointerType ->
            true.also {
                flowLogger.log("[POINTER BREAKS CYCLE]")
            }

        is GoMapType,
        is GoChannelType,
        is GoFunctionType,
        is GoInterfaceType ->
            true.also {
                flowLogger.log("[REFERENCE BREAKS CYCLE]")
            }

        // A named type spec (example: `B struct{...}`) is not a primitive; unwrap to its underlying type.
        // This is the key piece that makes mutually-recursive structs detectable.
        is GoSpecType ->
            (type ?: return false).isLayoutResolvable(processing).also {
                flowLogger.log("[SPEC TYPE] ${text} -> underlying='${type?.text}' result=$it")
            }

        else ->
            true.also {
                flowLogger.log("[PRIMITIVE] $text")
            }
    }
}

private fun GoArrayOrSliceType.checkArrayLayout(
    processing: MutableSet<PsiElement>
): Boolean {

    flowLogger.log("[ARRAY] $text")

    return if (expression != null)
        type.isLayoutResolvable(processing)
    else
        true
}

private fun GoStructType.checkStructLayout(
    processing: MutableSet<PsiElement>
): Boolean {

    flowLogger.log("[STRUCT] $text")

    return fieldDeclarationList.all { decl ->

        val fieldType =
            decl.type
                ?: decl.anonymousFieldDefinition?.type

        flowLogger.log(
            "[FIELD] ${decl.text} -> ${fieldType?.text}"
        )

        fieldType?.isLayoutResolvable(processing)
            ?: false
    }
}

fun GoType.layoutInfo(): Golang.Layout.Info? {
    return layoutInfo(this, mutableSetOf())
}

private fun layoutInfo(
    type: GoType,
    visited: MutableSet<PsiElement>
): Golang.Layout.Info? {

    val resolvedType = type.resolveType(visited)?.resolved ?: return null

    return when (resolvedType) {

        is GoMapType ->
            Golang.Layout.Info.MAP

        is GoChannelType ->
            Golang.Layout.Info.CHANNEL

        is GoFunctionType ->
            Golang.Layout.Info.FUNCTION

        is GoInterfaceType ->
            Golang.Layout.Info.INTERFACE

        is GoPointerType ->
            Golang.Layout.Info.POINTER

        is GoArrayOrSliceType -> {

            val length = resolvedType.expression?.text?.toIntOrNull()

            when {
                length == null ->
                    Golang.Layout.Info.SLICE

                length >= 0 -> {
                    val elementInfo =
                        layoutInfo(resolvedType.type, visited)
                            ?: return null

                    Golang.Layout.Info(
                        size = elementInfo.size * length,
                        align = elementInfo.align
                    )
                }

                else -> null
            }
        }

        is GoStructType -> {
            val struct = Golang.Struct.from(resolvedType)

            when (struct) {
                is Golang.Struct.Valid ->
                    Golang.Layout.Info(
                        size = struct.totalSize,
                        align = struct.fields.maxOfOrNull { it.align } ?: 1
                    )

                else -> null
            }
        }

        else -> resolvePrimitive(resolvedType.text)
    }
}

private fun resolvePrimitive(typeText: String): Golang.Layout.Info? = when (typeText.trim()) {
    "int", "uint", "uintptr" -> Golang.Layout.Info.INT
    "int64", "uint64", "float64" -> Golang.Layout.Info.INT64
    "int32", "uint32", "rune", "float32" -> Golang.Layout.Info.INT32
    "int16", "uint16" -> Golang.Layout.Info.INT16
    "int8", "uint8", "byte", "bool" -> Golang.Layout.Info.INT8
    "string" -> Golang.Layout.Info.STRING
    "complex64" -> Golang.Layout.Info.COMPLEX64
    "complex128" -> Golang.Layout.Info.COMPLEX128
    "unsafe.Pointer" -> Golang.Layout.Info.POINTER
    else -> null
}

fun PsiElement.dump(indent: Int = 0) {
    println("${" ".repeat(indent)}${javaClass.simpleName}: '$text'")
    children.forEach { it.dump(indent + 2) }
}

private fun GoType.resolvedReference(): PsiElement? {
    val ref =
        when (this) {
            is GoTypeReferenceExpression -> this
            else -> children
                .filterIsInstance<GoTypeReferenceExpression>()
                .firstOrNull()
        }

    return ref?.reference?.resolve()
}

private data class ResolvedType(
    val original: GoType,
    val resolved: GoType,
    val pushed: PsiElement?
)

private fun resolveTypeSpecToUnderlyingType(spec: GoTypeSpec): GoType? {
    // `getGoTypeInner` yields a GoSpecType (e.g. `B struct{...}`) which wraps the actual underlying type.
    // For layout resolution we need the underlying type (`struct{...}`, alias target, etc).
    val inner = spec.getGoTypeInner(null) ?: return null
    return when (inner) {
        is GoSpecType -> inner.type ?: inner
        else -> inner
    }
}

private fun PsiElement.describeNode(): String {
    val cls = this::class.simpleName ?: javaClass.simpleName
    val t = text.replace(Regex("\\s+"), " ").trim()
    val short = if (t.length <= 80) t else t.take(77) + "..."
    return "$cls('$short')"
}

private fun MutableSet<PsiElement>.describeProcessingSet(): String {
    if (isEmpty()) return "[]"
    return joinToString(prefix = "[", postfix = "]") { it.describeNode() }
}
