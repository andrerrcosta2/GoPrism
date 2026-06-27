package lab.synktactics.extensions.goprism.config

import com.goide.psi.GoTypeSpec
import com.goide.psi.impl.GoElementFactory
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.util.siblings
import lab.synktactics.extensions.goprism.config.flowLogger

data class ApiAnnotation(
    val command: String
) {

    fun matches(
        comment: String
    ): Boolean {

        val regex =
            Regex(
                // Accept either:
                //   // goprism:<command>
                // or:
                //   // goprism:<command> reason: <free text>
                //
                // This intentionally rejects arbitrary trailing tokens so malformed annotations like
                // `// goprism:ignore-layout extra` do not apply.
                """(?m)^\s*//\s*goprism:$command(?:\s+reason\s*:\s*.+)?\s*$"""
            )

        return regex.containsMatchIn(
            comment
        )
    }

    override fun toString() =
        "goprism:$command"
}

object Annotations {

    val IGNORE_LAYOUT =
        ApiAnnotation(
            "ignore-layout"
        )
}

fun GoTypeSpec.hasAnnotation(
    ann: ApiAnnotation
): Boolean {

    // The comment annotation is attached to the type *declaration*, not to individual tokens inside the spec.
    // In Go PSI the `GoTypeSpec` sits under a type declaration node, while leading comments are siblings of
    // that declaration in the file.
    val anchor = parent ?: this

    val comments =
        anchor
            .siblings(forward = false, withSelf = false)
            .takeWhile { it is PsiComment || it is PsiWhiteSpace }
            .filterIsInstance<PsiComment>()
            .toList()

    if (java.lang.Boolean.getBoolean("goprism.flowlog")) {
        fun norm(s: String): String = s.replace(Regex("\\s+"), " ").trim()
        flowLogger.log(
            "[ANNOTATION SCAN] ann=$ann anchor=${anchor::class.simpleName}(${norm(anchor.text)}) comments=${comments.map { norm(it.text) }}"
        )
    }

    return comments.any { ann.matches(it.text) }
}

fun GoTypeSpec.getAnnotation(
    ann: ApiAnnotation
): ApiAnnotation? {

    return ann.takeIf {
        hasAnnotation(it)
    }
}

fun GoTypeSpec.removeAnnotation(
    ann: ApiAnnotation
): Boolean {

    val comments =
        siblings(forward = false)
            .filterIsInstance<PsiComment>()

    val target =
        comments.firstOrNull {
            ann.matches(it.text)
        }
            ?: return false

    val newText =
        target.text
            .replace(
                Regex("""\s*//\s*${ann}\s*"""),
                ""
            )
            .trim()

    if (newText.isEmpty()) {

        target.delete()

    } else {

        target.replace(
            GoElementFactory.createComment(
                project,
                newText
            )
        )
    }

    return true
}
