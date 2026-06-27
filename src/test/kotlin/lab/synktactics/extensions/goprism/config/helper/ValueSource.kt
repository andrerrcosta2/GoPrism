package lab.synktactics.extensions.goprism.config.helper

sealed interface ValueSource<V : Any> {
    data class RangeSource<V : Comparable<V>>(
        val range: ClosedRange<V>
    ) : ValueSource<V>

    data class GeneratorSource<V : Any>(
        val generator: () -> V
    ) : ValueSource<V>

    data class PairSource<A : Any, B : Any>(
        val first: ValueSource<A>,
        val second: ValueSource<B>
    ) : ValueSource<Pair<A, B>>
}

// Extension to make 0..10.asSource() easy
fun <V : Comparable<V>> ClosedRange<V>.asSource(): ValueSource.RangeSource<V> =
    ValueSource.RangeSource(this)

