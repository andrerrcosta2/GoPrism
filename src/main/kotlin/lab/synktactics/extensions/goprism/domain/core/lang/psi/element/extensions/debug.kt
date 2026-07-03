package lab.synktactics.extensions.goprism.domain.core.lang.psi.element.extensions

import com.intellij.psi.PsiElement

fun PsiElement.dump(indent: Int = 0) {
    println("${" ".repeat(indent)}${javaClass.simpleName}: '$text'")
    children.forEach { it.dump(indent + 2) }
}

fun PsiElement.describeNode(): String {
    val cls = this::class.simpleName ?: javaClass.simpleName
    val t = text.replace(Regex("\\s+"), " ").trim()
    val short = if (t.length <= 80) t else t.take(77) + "..."
    return "$cls('$short')"
}

fun MutableSet<PsiElement>.describeProcessingSet(): String {
    if (isEmpty()) return "[]"
    return joinToString(prefix = "[", postfix = "]") { it.describeNode() }
}