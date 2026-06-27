package lab.synktactics.extensions.goprism.domain.core.lang.go

import com.goide.psi.GoStructType
import com.goide.psi.GoType
import lab.synktactics.extensions.goprism.config.flowLogger


sealed class Golang {
    sealed class Struct {
        data class Valid(
            val name: String? = "Unnamed",
            val fields: List<Field>,
            val totalSize: Int,
            val align: Int,
            val tailPadding: Int
        ) : Struct()  {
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


            companion object {
                fun from(struct: GoStructType, name: String? = "Unnamed"): Struct {
                    flowLogger.log("STRUCT FROM: ${struct.text}")

                    if (!struct.isLayoutResolvable()) {
                        return Invalid("Recursive value type (infinite size)")
                    }

                    var offset = 0
                    val result = mutableListOf<Field>()

                    struct.fieldDeclarationList.forEach { decl ->
                        flowLogger.log("DECL: ${decl.text}")

                        val goType = decl.type ?: decl.anonymousFieldDefinition?.type
                        ?: return Invalid("Field without type")

                        flowLogger.log("TYPE: ${goType.text}")

                        val info = goType.layoutInfo()

                        flowLogger.log("INFO: $info")

                        if (info == null) {
                            return Invalid("Cannot resolve layout for type: ${goType.text}")
                        }


                        val typeText = goType.text ?: "unknown"


                        val fieldNames = decl.fieldDefinitionList.map { it.name }.ifEmpty {
                            listOf(typeText)
                        }

                        fieldNames.forEach { name ->
                            val alignedOffset = Field.alignOffset(offset, info.align)
                            val padding = alignedOffset - offset

                            result.add(
                                Field(
                                    name = name,
                                    type = goType,
                                    typeText = typeText,
                                    size = info.size,
                                    align = info.align,
                                    offset = alignedOffset,
                                    padding = padding
                                )
                            )

                            offset = alignedOffset + info.size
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
        data class Info(val size: Int, val align: Int) {
            fun Equals(info: Info): Boolean {
                return size == info.size && align == info.align
            }

            companion object {
                val INT8 get() = Info(Layout.INT8, Layout.INT8)
                val INT16 get() = Info(Layout.INT16, Layout.INT16)
                val INT32 get() = Info(Layout.INT32, Layout.INT32)
                val INT64 get() = Info(Layout.INT64, Layout.INT64)
                val UINT8 get() = Info(Layout.UINT8, Layout.UINT8)
                val UINT16 get() = Info(Layout.UINT16, Layout.UINT16)
                val UINT32 get() = Info(Layout.UINT32, Layout.UINT32)
                val UINT64 get() = Info(Layout.UINT64, Layout.UINT64)
                val INT get() = Info(Layout.INT, Layout.INT)
                val UINT get() = Info(Layout.UINT, Layout.UINT)
                val UINTPTR get() = Info(Layout.UINTPTR, Layout.UINTPTR)
                val FLOAT32 get() = Info(Layout.FLOAT32, Layout.FLOAT32)
                val FLOAT64 get() = Info(Layout.FLOAT64, Layout.FLOAT64)
                val BOOL get() = Info(Layout.BOOL, Layout.BOOL)
                val POINTER get() = Info(Layout.POINTER, Layout.POINTER)
                val MAP get() = Info(Layout.MAP, Layout.MAP)
                val CHANNEL get() = Info(Layout.CHANNEL, WORD)
                val FUNCTION get() = Info(Layout.FUNCTION, WORD)
                val STRING get() = Info(Layout.STRING, WORD)
                fun array(size: Int, element: Info) = Info(
                    size = size * element.size,
                    align = element.align
                )
                val SLICE get() = Info(Layout.SLICE, WORD)
                val INTERFACE get() = Info(Layout.INTERFACE, WORD)
                val COMPLEX64 get() = Info(Layout.FLOAT32 * 2, Layout.FLOAT32)   // 2*float32
                val COMPLEX128 get() = Info(Layout.FLOAT64 * 2, Layout.FLOAT64)  // 2*float64
            }
        }
    }
}