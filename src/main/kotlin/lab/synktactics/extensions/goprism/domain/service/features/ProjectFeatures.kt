package lab.synktactics.extensions.goprism.domain.service.features

import com.goide.psi.GoStructType
import com.goide.psi.GoTypeDeclaration
import com.goide.psi.GoTypeSpec
import com.goide.psi.impl.GoElementFactory
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiParserFacade
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.util.PsiTreeUtil

object ProjectFeatures {
    fun lockStruct(project: Project, type: GoStructType, reason: String) {
        WriteCommandAction.runWriteCommandAction(project) {

            val spec =
                PsiTreeUtil.getParentOfType(
                    type,
                    GoTypeSpec::class.java
                )
                    ?: return@runWriteCommandAction

            // A Go type spec (ex: `MyData struct {}`) lives inside a type declaration (`type MyData ...`).
            // Inserting a comment as a sibling of the spec will place it between the `type` keyword and the
            // type name, corrupting formatting/PSI. We need to insert as a sibling of the whole declaration.
            val typeDecl =
                PsiTreeUtil.getParentOfType(
                    spec,
                    GoTypeDeclaration::class.java
                ) ?: return@runWriteCommandAction

            val comment =
                if (reason.isBlank())
                    "// goprism:ignore-layout"
                else
                    "// goprism:ignore-layout reason: $reason"

            val psiComment =
                GoElementFactory.createComment(
                    project,
                    comment
                )

            val newline =
                PsiParserFacade
                    .getInstance(project)
                    .createWhiteSpaceFromText("\n")

            val parent = typeDecl.parent ?: return@runWriteCommandAction

            // Order matters: add the comment, then insert the newline immediately before the declaration.
            parent.addBefore(psiComment, typeDecl)
            parent.addBefore(newline, typeDecl)
        }
    }


    fun unlockStruct(project: Project, type: GoStructType) {

        WriteCommandAction.runWriteCommandAction(project) {

            val spec =
                PsiTreeUtil.getParentOfType(
                    type,
                    GoTypeSpec::class.java
                ) ?: return@runWriteCommandAction

            val declaration =
                PsiTreeUtil.getParentOfType(
                    spec,
                    GoTypeDeclaration::class.java
                ) ?: return@runWriteCommandAction

            // The comment inserted by lockStruct is a sibling of the GoTypeDeclaration in its parent
            // (typically the GoFile). The immediate prevSibling of the declaration is usually PsiWhiteSpace
            // (the newline between comment and `type ...`), so we must skip whitespace backwards.
            val prevNonWs =
                PsiTreeUtil.skipWhitespacesBackward(declaration)
                    ?: return@runWriteCommandAction

            if (!prevNonWs.text.contains("goprism:ignore-layout"))
                return@runWriteCommandAction

            // Remove whitespace between the comment and the declaration (usually the single "\n" we inserted).
            generateSequence(prevNonWs.nextSibling) { it.nextSibling }
                .takeWhile { it != declaration }
                .filterIsInstance<PsiWhiteSpace>()
                .toList()
                .forEach { it.delete() }

            prevNonWs.delete()
        }
    }
}
