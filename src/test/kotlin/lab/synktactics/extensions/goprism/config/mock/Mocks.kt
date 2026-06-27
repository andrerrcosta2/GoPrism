package lab.synktactics.extensions.goprism.config.mock

import com.goide.psi.GoType
import com.goide.psi.impl.GoElementFactory
import com.intellij.openapi.project.Project
import lab.synktactics.extensions.goprism.domain.core.lang.go.GoNumber
import lab.synktactics.extensions.goprism.config.helper.TestGoType
import lab.synktactics.extensions.goprism.config.helper.ValueSource

class RandomGoType(val project: Project) {

    @PublishedApi
    internal val testContext by lazy {
        GoElementFactory.createFileFromText(project, "test supplier")
    }


    inline fun <reified T : TestGoType.Numeric<V>, V : GoNumber<X>, X: Comparable<X>> number(
        source: ValueSource.RangeSource<X>
    ): GoType {
        val randomValue = source.range.randomValue()
        return GoElementFactory.createType(project, "$randomValue", testContext)
    }


    inline fun <reified T : TestGoType<*>> array(
        size: Int,
        source: ValueSource.RangeSource<*>
    ): GoType  {
        val elements = List(size) { source.range.randomValue() }
        val typeName = T::class.simpleName
        val text = "[$size]$typeName{${elements.joinToString(", ")}}"
        return GoElementFactory.createType(project, text, testContext)
    }
}

// Helper to handle random for any Comparable/Numeric
fun <V : Comparable<V>> ClosedRange<V>.randomValue(): V {
    return when (this.start) {
        is Int -> (this.start as Int..this.endInclusive as Int).random() as V
        is Double -> (Math.random() * ((this.endInclusive as Double) - (this.start as Double)) + (this.start as Double)) as V
        else -> this.start // Fallback
    }
}
