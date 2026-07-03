package lab.synktactics.extensions.goprism.domain.core.lang.go

import com.goide.psi.GoStructType
import com.goide.psi.GoType
import com.intellij.psi.PsiElement
import lab.synktactics.extensions.goprism.config.flowLogger
import lab.synktactics.extensions.goprism.domain.core.lang.go.type.extensions.TypeResolution
import lab.synktactics.extensions.goprism.domain.core.lang.go.type.extensions.resolveType


sealed class Golang {

    // ===== TIPOS GO =====

    sealed class Type {
        abstract val layout: Layout.Info

        /** Primitivos: int, int8, int16, ..., string, bool, etc. */
        sealed class Primitive : Type() {


            object Int8 : Primitive() {
                override val layout = Layout.Info.INT8
            }

            object Int16 : Primitive() {
                override val layout = Layout.Info.INT16
            }

            object Int32 : Primitive() {
                override val layout = Layout.Info.INT32
            }

            object Int64 : Primitive() {
                override val layout = Layout.Info.INT64
            }

            object Uint8 : Primitive() {
                override val layout = Layout.Info.UINT8
            }

            object Uint16 : Primitive() {
                override val layout = Layout.Info.UINT16
            }

            object Uint32 : Primitive() {
                override val layout = Layout.Info.UINT32
            }

            object Uint64 : Primitive() {
                override val layout = Layout.Info.UINT64
            }

            object Int : Primitive() {
                override val layout = Layout.Info.INT
            }

            object Uint : Primitive() {
                override val layout = Layout.Info.UINT
            }

            object Uintptr : Primitive() {
                override val layout = Layout.Info.UINTPTR
            }

            object Float32 : Primitive() {
                override val layout = Layout.Info.FLOAT32
            }

            object Float64 : Primitive() {
                override val layout = Layout.Info.FLOAT64
            }

            object Bool : Primitive() {
                override val layout = Layout.Info.BOOL
            }

            object String : Primitive() {
                override val layout = Layout.Info.STRING
            }

            object Complex64 : Primitive() {
                override val layout = Layout.Info.COMPLEX64
            }

            object Complex128 : Primitive() {
                override val layout = Layout.Info.COMPLEX128
            }
        }

        /** Ponteiro: *T */
        object Pointer : Type() {
            override val layout = Layout.Info.POINTER
        }

        /** Interface: interface { ... } */
        object Interface : Type() {
            override val layout = Layout.Info.INTERFACE
        }

        /** Map: map[K]V */
        object Map : Type() {
            override val layout = Layout.Info.MAP
        }

        /** Channel: chan T */
        object Channel : Type() {
            override val layout = Layout.Info.CHANNEL
        }

        /** Função: func(...) ... */
        object Function : Type() {
            override val layout = Layout.Info.FUNCTION
        }

        /** Slice: []T */
        object Slice : Type() {
            override val layout = Layout.Info.SLICE
        }

        /** Array: [N]T */
        data class Array(val length: Int, val element: Layout.Info) : Type() {
            override val layout: Layout.Info get() = Layout.Info.array(length, element)
        }

        /** Struct */
        data class Struct(val struct: Golang.Struct) : Type() {
            override val layout: Layout.Info
                get() = when (struct) {
                    is Golang.Struct.Valid -> Layout.Info.Valid(struct.totalSize, struct.align)
                    is Golang.Struct.Invalid -> Layout.Info.Invalid("invalid struct: ${struct.reason}")
                    is Golang.Struct.Undefined -> Layout.Info.Unresolved("Undefined struct: ${struct.reason}")
                }
        }

        /** Parâmetro genérico: T any, S []E, etc. */
        sealed class Generic : Type() {
            override val layout: Layout.Info = Layout.Info
                .Unresolved("generic type without concrete instantiation")

            data class Unbounded(val name: String) : Generic()

            data class Bounded(val name: String, val bound: Type) : Generic() {
                // Agora isso funciona perfeitamente!
                override val layout: Layout.Info get() = bound.layout
            }
        }

        /** Tipo desconhecido/não resolvido */
        data class Unknown(val reason: String) : Type() {
            override val layout = Layout.Info.Unresolved("Unknown type: $reason")
        }
    }

    sealed class Struct {
        data class Valid(
            val name: String? = "Unnamed",
            val fields: List<Field>,
            val totalSize: Int,
            val align: Int,
            val tailPadding: Int
        ) : Struct() {
            data class FieldLayout(
                val size: Int,
                val trailingPadding: Int
            ) {
                val occupied: Int
                    get() = size + trailingPadding
            }

            fun layoutForIndex(index: Int): FieldLayout? {
                val current = fields.getOrNull(index) ?: return null
                val next = fields.getOrNull(index + 1)

                val trailingPadding =
                    if (next != null) {
                        next.offset - current.end
                    } else {
                        totalSize - current.end
                    }

                return FieldLayout(
                    size = current.size,
                    trailingPadding = trailingPadding
                )
            }

            override fun toString(): String {
                return buildString {
                    appendLine("type $name struct {")
                    fields.forEach { appendLine("   $it") }
                    appendLine("}")
                }
            }
        }

        data class Invalid(
            val reason: String
        ) : Struct()

        data class Undefined(
            val reason: String,
            val partialFields: List<Field>? = null
        ) : Struct()


        companion object {
            fun from(
                struct: GoStructType,
                name: String? = "Unnamed",
                visited: MutableSet<PsiElement> = mutableSetOf()
            ): Struct {
                flowLogger.log("STRUCT FROM: ${struct.text}")

                try {

                    var offset = 0
                    val result = mutableListOf<Field>()

                    for (decl in struct.fieldDeclarationList) {
                        flowLogger.log("DECL: ${decl.text}")

                        val goType = decl.type ?: decl.anonymousFieldDefinition?.type
                        ?: return Invalid("Field without type")

                        flowLogger.log("TYPE: ${goType.text}")

                        // Usa o novo resolveType
                        when (val resolution = goType.resolveType(visited)) {
                            is TypeResolution.Invalid -> {
                                return if (resolution.reason.contains("cycle_detected")) {
                                    Invalid("recursive value type (infinite size)")
                                } else {
                                    Invalid("cannot resolve layout for type: ${goType.text}. reason: ${resolution.reason}")
                                }
                            }

                            is TypeResolution.Unresolved -> {
                                return Undefined(resolution.reason)
                            }

                            is TypeResolution.Resolved -> {
                                val golangType = resolution.resolved
                                val layout = golangType.layout

                                if (layout is Layout.Info.Valid) {
                                    val typeText = goType.text ?: "unknown"
                                    val fieldNames = decl.fieldDefinitionList.map { it.name }.ifEmpty {
                                        listOf(typeText)
                                    }

                                    for (name in fieldNames) {
                                        val alignedOffset = Field.alignOffset(offset, layout.align)
                                        val padding = alignedOffset - offset

                                        result.add(
                                            Field(
                                                name = name,
                                                type = goType,
                                                typeText = typeText,
                                                size = layout.size,
                                                align = layout.align,
                                                offset = alignedOffset,
                                                padding = padding
                                            )
                                        )

                                        offset = alignedOffset + layout.size
                                    }
                                } else {
                                    return Invalid("Field type has no valid layout: ${goType.text}")
                                }
                            }
                        }
                    }

                    val structAlign = result.maxOfOrNull { it.align } ?: 1
                    val finalSize = Field.alignOffset(offset, structAlign)
                    val tailPadding = finalSize - offset

                    return Valid(
                        name = name,
                        fields = result,
                        totalSize = finalSize,
                        align = structAlign,
                        tailPadding = tailPadding
                    )
                } finally {
                    visited.remove(struct)
                }
            }
        }
    }

    data class Field(
        val name: String?,
        val type: GoType?,
        val typeText: String,
        val size: Int,
        val align: Int,
        val offset: Int,
        val padding: Int = 0,
    ) {

        companion object {
            fun alignOffset(offset: Int, size: Int): Int =
                if (size == 0) offset else ((offset + size - 1) / size) * size
        }

        val end: Int get() = offset + size

        private val label: String
            get() = "${name ?: "<anon>"} $typeText"

        override fun toString(): String {
            return "$name $typeText"
        }
    }

    sealed class Layout {
        companion object {
            // Word size dynamically based on architecture
            val WORD: Int
                get() = if (System.getProperty("os.arch") == "amd64") 8 else 4

            // Integer types
            const val INT8 = 1
            const val INT16 = 2
            const val INT32 = 4
            const val INT64 = 8
            const val UINT8 = INT8
            const val UINT16 = INT16
            const val UINT32 = INT32
            const val UINT64 = INT64

            val INT: Int get() = WORD
            val UINT: Int get() = WORD
            val UINTPTR: Int get() = WORD

            // Float types
            const val FLOAT32 = 4
            const val FLOAT64 = 8

            // Other primitives
            const val BOOL = 1

            // Composite / Go runtime types
            val POINTER: Int get() = WORD
            val MAP: Int get() = WORD
            val CHANNEL: Int get() = WORD
            val FUNCTION: Int get() = WORD
            val STRING: Int get() = WORD * 2     // ptr + len
            val SLICE: Int get() = WORD * 3      // ptr + len + cap
            val INTERFACE: Int get() = WORD * 2  // type +
            fun ARRAY(size: Int, elementSize: Int): Int {
                return size * elementSize
            }
        }

        sealed class Info {
            abstract val size: Int
            abstract val align: Int

            data class Valid(override val size: Int, override val align: Int) : Info()
            data class Invalid(val reason: String) : Info() {
                override val size: Int get() = -1
                override val align: Int get() = -1
            }

            data class Unresolved(val reason: String) : Info() {
                override val size: Int get() = -1
                override val align: Int get() = -1
            }

            companion object {
                val INT8 get() = Valid(Layout.INT8, Layout.INT8)
                val INT16 get() = Valid(Layout.INT16, Layout.INT16)
                val INT32 get() = Valid(Layout.INT32, Layout.INT32)
                val INT64 get() = Valid(Layout.INT64, Layout.INT64)
                val UINT8 get() = Valid(Layout.UINT8, Layout.UINT8)
                val UINT16 get() = Valid(Layout.UINT16, Layout.UINT16)
                val UINT32 get() = Valid(Layout.UINT32, Layout.UINT32)
                val UINT64 get() = Valid(Layout.UINT64, Layout.UINT64)
                val INT get() = Valid(Layout.INT, Layout.INT)
                val UINT get() = Valid(Layout.UINT, Layout.UINT)
                val UINTPTR get() = Valid(Layout.UINTPTR, Layout.UINTPTR)
                val FLOAT32 get() = Valid(Layout.FLOAT32, Layout.FLOAT32)
                val FLOAT64 get() = Valid(Layout.FLOAT64, Layout.FLOAT64)
                val BOOL get() = Valid(Layout.BOOL, Layout.BOOL)
                val POINTER get() = Valid(Layout.POINTER, Layout.WORD)
                val MAP get() = Valid(Layout.MAP, Layout.MAP)
                val CHANNEL get() = Valid(Layout.CHANNEL, WORD)
                val FUNCTION get() = Valid(Layout.FUNCTION, WORD)
                val STRING get() = Valid(Layout.STRING, WORD)
                val SLICE get() = Valid(Layout.SLICE, WORD)
                val INTERFACE get() = Valid(Layout.INTERFACE, WORD)
                val COMPLEX64 get() = Valid(Layout.FLOAT32 * 2, Layout.FLOAT32)
                val COMPLEX128 get() = Valid(Layout.FLOAT64 * 2, Layout.FLOAT64)

                fun array(size: Int, element: Info): Info {
                    return when (element) {
                        is Valid -> Valid(size * element.size, element.align)
                        is Invalid -> Invalid("Array of invalid type: ${element.reason}")
                        is Unresolved -> Unresolved("Array of unresolved type: ${element.reason}")
                    }
                }
            }
        }
    }
}