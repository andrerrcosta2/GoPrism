package lab.synktactics.extensions.goprism.config.helper

import com.goide.psi.GoFile
import com.goide.psi.GoStructType
import com.goide.psi.GoType
import com.goide.psi.GoTypeSpec
import com.goide.psi.GoVarSpec
import com.goide.psi.impl.GoElementFactory
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import lab.synktactics.extensions.goprism.domain.core.lang.go.GoNumber

sealed interface TestGoFile {
    companion object {
        fun fromText(
            project: Project,
            vararg declarations: String
        ): GoFile {

            return GoElementFactory.createFileFromText(
                project,
                buildString {
                    appendLine("package test")
                    appendLine()

                    declarations.forEach {
                        appendLine(it)
                    }
                }
            )
        }
    }
}

fun GoFile.findTypeSpec(name: String): GoTypeSpec {
    return PsiTreeUtil.findChildrenOfType(
        this,
        GoTypeSpec::class.java
    ).first {
        it.name == name
    }
}

fun GoFile.findType(name: String): GoType {
    return findTypeSpec(name).specType
}

fun GoFile.findStruct(name: String): GoStructType {
    val spec = findTypeSpec(name)
    return PsiTreeUtil.findChildOfType(
        spec,
        GoStructType::class.java
    ) ?: error("Struct $name not found")
}


sealed interface TestGoType<out X: Any> {
    companion object {
        fun aliasFor(
            project: Project,
            alias: kotlin.String,
            target: TestGoType<*>,
        ): GoType {

            val file =
                GoElementFactory.createFileFromText(
                    project,
                    """
            package test

            type $alias = $target

            var x $alias
            """.trimIndent()
                )

            val varSpec =
                PsiTreeUtil.findChildOfType(
                    file,
                    GoVarSpec::class.java
                ) ?: error("GoVarSpec not found")

            return requireNotNull(varSpec.type)
        }

        fun bool(): Bool {
            return object : Bool {
                override fun toString() = "bool"
            }
        }

        fun string(): String {
            return object : String {
                override fun toString() = "string"
            }
        }

        fun int8(): Int8 {
            return object : Int8 {
                override fun toString() = "int8"
            }
        }

        fun int16(): Int16 {
            return object : Int16 {
                override fun toString() = "int16"
            }
        }

        fun int32(): Int32 {
            return object : Int32 {
                override fun toString() = "int32"
            }
        }

        fun int64(): Int64 {
            return object : Int64 {
                override fun toString() = "int64"
            }
        }

        fun int(): Int {
            return object : Int {
                override fun toString() = "int"
            }
        }

        fun uint8(): Uint8 {
            return object : Uint8 {
                override fun toString() = "uint8"
            }
        }

        fun uint16(): Uint16 {
            return object : Uint16 {
                override fun toString() = "uint16"
            }
        }

        fun uint32(): Uint32 {
            return object : Uint32 {
                override fun toString() = "uint32"
            }
        }

        fun uint64(): Uint64 {
            return object : Uint64 {
                override fun toString() = "uint64"
            }
        }

        fun uint(): Uint {
            return object : Uint {
                override fun toString() = "uint"
            }
        }

        fun float32(): Float32 {
            return object : Float32 {
                override fun toString() = "float32"
            }
        }

        fun float64(): Float64 {
            return object : Float64 {
                override fun toString() = "float64"
            }
        }

        fun complex64(): Complex64 {
            return object : Complex64 {
                override fun toString() = "complex64"
            }
        }

        fun complex128(): Complex128 {
            return object : Complex128 {
                override fun toString() = "complex128"
            }
        }

        fun <T: TestGoType<*>> channel(of: T): Channel<T> {
            return object : Channel<T> {
                override fun toString() = "chan $of"
            }
        }

        fun <V: TestGoType<*>> array(size: Long?, of: V): Array<V> {
            return object : Array<V> {
                override fun toString() = "[$size]$of"
            }
        }

        fun <V: TestGoType<*>> slice(of: V): Slice<V> {
            return object : Slice<V> {
                override fun toString() = "[]$of"
            }
        }

        fun <T: TestGoType<*>> pointer(to: T): Pointer<T> {
            return object : Pointer<T> {
                override fun toString() = "*$to"
            }
        }

        fun function(
            input: List<Decl<*>>,
            output: List<Decl<*>>
        ): Function {
            return object : Function {
                override fun toString(): kotlin.String {
                    val inParams = input.joinToString(", ")
                    val outParams = when (output.size) {
                        0 -> ""
                        1 -> " ${output[0]}"
                        else -> " (${output.joinToString(", ")})"
                    }
                    return "func($inParams)$outParams"
                }
            }
        }

        fun interfaceOf(methods: List<Decl<Function>>): Interface {
            return object : Interface {
                override fun toString(): kotlin.String {
                    val body = methods.joinToString("; ") {
                        require(it.name != null) { "Interface methods must have a name" }
                        it.render()
                    }
                    return "interface { $body }"
                }
            }
        }

        fun struct(fields: List<Decl<*>>): Struct {
            return object : Struct {
                override fun toString(): kotlin.String {
                    val body = fields.joinToString("; ")
                    return "struct { $body }"
                }
            }
        }

        fun <T : TestGoType<*>> decl(name: kotlin.String?, type: T, tag: kotlin.String? = null): Decl<T> {
            return object : Decl<T>() {
                override val name = name
                override val type = type
                override val tag = tag
            }
        }

        fun <K: Comparable<*>,  V : TestGoType<*>> map(key: K, value: V) : Map<K, V> {
            return object: Map<K, V>{
                override fun toString() = "map[$key]$value"
            }
        }

        fun invalid(reason: kotlin.String = "invalid"): Invalid {
            return object : Invalid {
                override fun toString() = reason
            }
        }

        fun invalidStruct(reason: kotlin.String = "invalid"): Struct {
            return object : Struct {
                override fun toString() = reason
            }
        }

        fun unresolved(name: kotlin.String = "UnresolvedType"): Unresolved {
            return object : Unresolved {
                override fun toString() = name
            }
        }
    }

    abstract class Decl<T : TestGoType<*>> {
        abstract val name: kotlin.String?
        abstract val type: T
        open val tag: kotlin.String? = null

        open fun render(): kotlin.String {
            val n = name?.let { "$it " } ?: ""
            val t = type.toString()
            val tg = tag?.let { " `$it`" } ?: ""
            val rendered = when (type) {
                is Function -> {
                    val fn = type.toString().removePrefix("func")
                    "${name ?: ""}$fn"
                }
                else -> {
                    "$n$t"
                }
            }

            return rendered + (tag?.let { " `$it`" } ?: "")
        }

        override fun toString() = render()
    }

    sealed interface Comparable<out V: Any> : TestGoType<V>

    interface Bool : TestGoType<Boolean>, Comparable<Boolean>
    interface String : TestGoType<kotlin.String>, Comparable<kotlin.String>


    sealed interface Numeric<out V : GoNumber<*>> : TestGoType<V>
    sealed interface Integer<out V : GoNumber.Integer<*>> : Numeric<V>
    sealed interface Signed<out V : GoNumber.Signed<*>> : Integer<V>


    interface Int8 : Signed<GoNumber.I8>, Comparable<GoNumber.I8>
    interface Int16 : Signed<GoNumber.I16>, Comparable<GoNumber.I16>
    interface Int32 : Signed<GoNumber.I32>, Comparable<GoNumber.I32>
    interface Int64 : Signed<GoNumber.I64>, Comparable<GoNumber.I64>
    interface Int : Signed<GoNumber.I64>, Comparable<GoNumber.I64>

    sealed interface Unsigned<out V : GoNumber.Unsigned<*>> : Integer<V>

    interface Uint8 : Unsigned<GoNumber.U8>, Comparable<GoNumber.U8>
    interface Uint16 : Unsigned<GoNumber.U16>, Comparable<GoNumber.U16>
    interface Uint32 : Unsigned<GoNumber.U32>, Comparable<GoNumber.U32>
    interface Uint64 : Unsigned<GoNumber.U64>, Comparable<GoNumber.U64>
    interface Uint : Unsigned<GoNumber.U64>, Comparable<GoNumber.U64>

    sealed interface FloatingPoint<out V : GoNumber.Float<*>> : Numeric<V>

    interface Float32 : FloatingPoint<GoNumber.F32>, Comparable<GoNumber.F32>
    interface Float64 : FloatingPoint<GoNumber.F64>, Comparable<GoNumber.F64>

    sealed interface Complex<out V : GoNumber.Complex<*>> : Numeric<V>

    interface Complex64 : Complex<GoNumber.C64>, Comparable<GoNumber.C64>
    interface Complex128 : Complex<GoNumber.C128>, Comparable<GoNumber.C128>


    sealed interface Reference<out V : Any> : TestGoType<V>

    interface Pointer<T : TestGoType<*>> : Reference<T>, Comparable<T>
    interface Channel<T: TestGoType<*>> : Reference<T>, Comparable<T>
    interface UnsafePointer : Reference<Any>
    interface Function : Reference<Nothing>
    interface Interface: Reference<Nothing>
    interface Map<K: Comparable<*>, V: TestGoType<*>> : Reference<Pair<K, V>>
    interface Slice<E : TestGoType<*>> : Reference<List<E>>

    sealed interface Composite<V : Any> : TestGoType<V>

    interface Array<E : TestGoType<*>> : Composite<List<E>>, Comparable<List<E>>
    interface Struct : Composite<List<Any>> {
        abstract class Field<T : TestGoType<*>> {
            abstract val name: String?
            abstract val type: T
            open val tag: String? = null

            override fun toString(): kotlin.String {
                val n = name?.let { "$it " } ?: ""
                val t = type.toString()
                val tg = tag?.let { " `$it`" } ?: ""
                return "$n$t$tg"
            }
        }
    }
    interface Invalid : TestGoType<Nothing>
    interface Unresolved : TestGoType<Nothing>
}

fun TestGoType<*>.asGoType(
    project: Project,
    context: PsiElement?
): GoType {
    return GoElementFactory.createType(project, this.toString(), context)
}

inline fun <reified T: TestGoType<*>> List<T>.joinTypeRepr(separator: String?): String {
    if (isEmpty()) return ""
    val sep = separator ?: ""
    return joinToString(sep) { it.toString() }
}

