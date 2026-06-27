package lab.synktactics.extensions.goprism.helpers

object TypeHelper {
    fun estimateType(type: String): Pair<Int, Int> {
        return when {
            type == "bool" -> 1 to 1
            type == "int8" || type == "uint8" -> 1 to 1
            type == "int16" || type == "uint16" -> 2 to 2
            type == "int32" || type == "uint32" || type == "float32" -> 4 to 4
            type == "int64" || type == "uint64" || type == "float64" -> 8 to 8
            type == "int" || type == "uint" -> 8 to 8
            type == "string" -> 16 to 8
            type.startsWith("*") -> 8 to 8
            type.startsWith("[]") -> 24 to 8
            type.startsWith("map[") -> 8 to 8
            type.startsWith("chan") -> 8 to 8
            type.startsWith("func") -> 8 to 8
            type.startsWith("[") -> estimateArray(type)
            else -> 8 to 8 // unknown struct/interface
        }
    }

    fun estimateArray(type: String): Pair<Int, Int> {
        val match = Regex("""\[(\d+)](.+)""").find(type) ?: return 8 to 8
        val count = match.groupValues[1].toInt()
        val inner = match.groupValues[2]
        val (size, align) = estimateType(inner)
        return (size * count) to align
    }
}