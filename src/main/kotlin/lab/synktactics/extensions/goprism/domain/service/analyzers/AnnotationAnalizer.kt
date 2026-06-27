package lab.synktactics.extensions.goprism.domain.service.analyzers

import com.goide.psi.GoStructType
import com.goide.psi.GoTypeSpec
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.siblings
import lab.synktactics.extensions.goprism.config.Annotations
import lab.synktactics.extensions.goprism.config.hasAnnotation
import lab.synktactics.extensions.goprism.stores.GoPrismMemo

object AnnotationAnalyzer {

    fun analyze(
        type: GoStructType
    ): AnnotationAnalysis {

        val spec =
            PsiTreeUtil.getParentOfType(type, GoTypeSpec::class.java)
                ?: return AnnotationAnalysis(isLocked = false)

        // The annotation is a line comment immediately above the `type ...` declaration. We also support
        // an optional reason payload:
        //
        //   // goprism:ignore-layout reason: binary compatibility
        //
        // The "locked" signal is the presence of the annotation; reason is best-effort parsed.
        val commentText =
            run {
                val anchor = spec.parent ?: spec
                anchor
                    .siblings(forward = false, withSelf = false)
                    .takeWhile { it is com.intellij.psi.PsiComment || it is com.intellij.psi.PsiWhiteSpace }
                    .filterIsInstance<com.intellij.psi.PsiComment>()
                    .firstOrNull { Annotations.IGNORE_LAYOUT.matches(it.text) }
                    ?.text
            }

        val locked =
            spec.hasAnnotation(
                Annotations.IGNORE_LAYOUT
            )

        return AnnotationAnalysis(
            isLocked = locked,
            reason = commentText?.let(::parseReason)
        )
    }

    private fun parseReason(comment: String): String? {
        // Example:
        //   // goprism:ignore-layout reason: binary compatibility
        // Accept any whitespace around ":" and preserve the rest verbatim.
        val m =
            Regex("""(?m)^\s*//\s*goprism:ignore-layout\s+reason\s*:\s*(.+?)\s*$""")
                .find(comment)
                ?: return null
        return m.groupValues[1].trim().takeIf { it.isNotBlank() }
    }
}

data class AnnotationAnalysis(
    val isLocked: Boolean,
    val reason: String? = null
) : Analysis


fun GoPrismMemo.annotationAnalysis():

        AnnotationAnalysis =

    getOrPut(
        AnnotationAnalysis::class
    ) {

        AnnotationAnalyzer.analyze(
            type
        )
    }
