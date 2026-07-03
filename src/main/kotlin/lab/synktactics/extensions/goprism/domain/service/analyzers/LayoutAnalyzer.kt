package lab.synktactics.extensions.goprism.domain.service.analyzers

import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang
import lab.synktactics.extensions.goprism.domain.service.features.OptimalStructLayout
import lab.synktactics.extensions.goprism.domain.service.features.StructLayoutOptimizer
import lab.synktactics.extensions.goprism.stores.GoPrismMemo

object LayoutAnalyzer : GoStructAnalyzer<StructLayoutAnalysis> {

    override fun analyze(ctx: GoPrismMemo): StructLayoutAnalysis {

        val struct = when (val s = Golang.Struct.from(ctx.type)) {
            is Golang.Struct.Valid -> s
            is Golang.Struct.Invalid -> return ErrorLayoutAnalyzes(s)
            is Golang.Struct.Undefined -> return UndefinedLayoutAnalysis(s)
        }

        val padding = struct.fields.sumOf { it.padding }

        val optimal = StructLayoutOptimizer.optimize(struct.fields)

        return ValidStructLayoutAnalysis(
            struct = struct,
            padding = padding,
            optimal = optimal
        )
    }

    private fun computeOptimalSize(fields: List<Golang.Field>): Int {
        val sorted = fields.sortedByDescending { it.align }

        var offset = 0
        var maxAlign = 1

        for (f in sorted) {
            offset = Golang.Field.alignOffset(offset, f.align)
            offset += f.size
            maxAlign = maxOf(maxAlign, f.align)
        }

        return Golang.Field.alignOffset(offset, maxAlign)
    }
}

interface StructLayoutAnalysis : Analysis {
    val struct: Golang.Struct
    val size: Int
    val padding: Int
    val align: Int
    val optimal: OptimalStructLayout
}

data class ValidStructLayoutAnalysis(
    override val struct: Golang.Struct.Valid,
    override val padding: Int,
    override val optimal: OptimalStructLayout
) : StructLayoutAnalysis {
    override val size: Int get() = struct.totalSize
    override val align: Int get() = struct.fields.maxOfOrNull { it.align } ?: 1
}

data class ErrorLayoutAnalyzes(override val struct: Golang.Struct.Invalid) : StructLayoutAnalysis {
    override val padding: Int
        get() = -1
    override val optimal: OptimalStructLayout
        get() = OptimalStructLayout(-1, emptyList())
    override val size: Int
        get() = -1
    override val align: Int
        get() = 1
}

data class UndefinedLayoutAnalysis(override val struct: Golang.Struct.Undefined) : StructLayoutAnalysis {
    override val padding: Int
        get() = -1
    override val optimal: OptimalStructLayout
        get() = OptimalStructLayout(-1, emptyList())
    override val size: Int
        get() = -1
    override val align: Int
        get() = 1
}

fun StructLayoutAnalysis.classifyStruct(): String {
    return when (this) {
        is ErrorLayoutAnalyzes ->
            "invalid: ${struct.reason}"

        is UndefinedLayoutAnalysis ->
            "undefined: ${struct.reason}"  // ← ADICIONE ESTE CASE

        is ValidStructLayoutAnalysis -> {
            when {
                size <= 32 -> "small struct"
                size <= 128 -> "medium struct"
                else -> "large struct"
            }
        }

        else -> "missing struct analysis. this is most likely a bug"
    }
}

fun GoPrismMemo.layoutAnalysis(): StructLayoutAnalysis =
    getOrPut(LayoutAnalyzer) {
        LayoutAnalyzer.analyze(this)
    }

