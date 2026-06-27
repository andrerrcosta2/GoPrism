package lab.synktactics.extensions.goprism.domain.core.lang.go


sealed interface GoNumber<T: Comparable<T>> {

    sealed interface Scalar<T: Comparable<T>> : GoNumber<T> {
        val value: T?
    }

    sealed interface Integer<T: Comparable<T>> : Scalar<T>
    sealed interface Signed<T: Comparable<T>> : Integer<T>

    data class I8(override val value: Byte?)   : Signed<Byte>
    data class I16(override val value: Short?) : Signed<Short>
    data class I32(override val value: Int?)   : Signed<Int>
    data class I64(override val value: Long?)  : Signed<Long>

    sealed interface Unsigned<T: Comparable<T>> : Integer<T>
    data class U8(override val value: UByte?)   : Unsigned<UByte>
    data class U16(override val value: UShort?) : Unsigned<UShort>
    data class U32(override val value: UInt?)   : Unsigned<UInt>
    data class U64(override val value: ULong?)  : Unsigned<ULong>

    sealed interface Float<T: Comparable<T>> : Scalar<T>
    data class F32(override val value: kotlin.Float?)  : Float<kotlin.Float>
    data class F64(override val value: Double?) : Float<Double>

    sealed interface Complex<T: Comparable<T>> : GoNumber<T> {
        val real: T?
        val imag: T?
    }
    data class C64(override val real: kotlin.Float?, override val imag: kotlin.Float?) : Complex<kotlin.Float>
    data class C128(override val real: Double?, override val imag: Double?) : Complex<Double>
}

