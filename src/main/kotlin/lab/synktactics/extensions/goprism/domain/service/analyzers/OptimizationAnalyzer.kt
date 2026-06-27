package lab.synktactics.extensions.goprism.domain.service.analyzers

//import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang
//import lab.synktactics.extensions.goprism.models.layouts.FieldLayout
//import lab.synktactics.extensions.goprism.stores.GoPrismMemo
//
//object LayoutOptimizationAnalyzer: GoStructAnalyzer {
//
//    override fun analyze(ctx: GoPrismMemo): LayoutOptimizationAnalysis {
//        fields.sortedByDescending { it.align }
//
//    }
//
//    private fun findOptimal(fields: List<FieldLayout>): List<FieldLayout> {
//        var bestSize = Int.MAX_VALUE
//        var bestOrder: List<FieldLayout> = emptyList()
//
//        fun dfs(current: List<FieldLayout>, remaining: List<FieldLayout>, offset: Int, maxAlign: Int) {
//
//            // --- PRUNE ---
//            if (offset >= bestSize) return
//
//            if (remaining.isEmpty()) {
//                val finalSize = alignTo(offset, maxAlign)
//                if (finalSize < bestSize) {
//                    bestSize = finalSize
//                    bestOrder = current.toList()
//                }
//                return
//            }
//
//            for (i in remaining.indices) {
//                val field = remaining[i]
//
//                val alignedOffset = alignTo(offset, field.align)
//                val newOffset = alignedOffset + field.size
//                val newMaxAlign = maxOf(maxAlign, field.align)
//
//                val nextRemaining = remaining.toMutableList().apply { removeAt(i) }
//
//                dfs(
//                    current + field,
//                    nextRemaining,
//                    newOffset,
//                    newMaxAlign
//                )
//            }
//        }
//
//        dfs(emptyList(), fields, 0, 1)
//
//        return bestOrder
//    }
//}
//
//fun Golang.Struct.Valid.optimizePadding(): Transformation {
//    val sorted = fields.sortedByDescending { it.align }
//
//    val rebuilt = rebuild(sorted) // reuse your layout logic
//
//    return Transformation(
//        name = "Optimize Padding",
//        before = this,
//        after = rebuilt
//    )
//}
//
//private fun rebuild(fields: List<Golang.Field>): Golang.Struct.Valid {
//    var offset = 0
//    val result = mutableListOf<Golang.Field>()
//
//    fields.forEach { field ->
//        val alignedOffset = Golang.Field.alignOffset(offset, field.align)
//        val padding = alignedOffset - offset
//
//        result.add(field.copy(
//            offset = alignedOffset,
//            padding = padding
//        ))
//
//        offset = alignedOffset + field.size
//    }
//
//    val structAlign = result.maxOfOrNull { it.align } ?: 1
//    val total = Golang.Field.alignOffset(offset, structAlign)
//
//    return Golang.Struct.Valid(result, total)
//}