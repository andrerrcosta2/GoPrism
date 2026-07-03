package lab.synktactics.extensions.goprism.domain.core.lang.go.type.extensions


import lab.synktactics.extensions.goprism.config.GolangTestCase
import lab.synktactics.extensions.goprism.config.helper.TestGoFile
import lab.synktactics.extensions.goprism.config.helper.findTypeSpec
import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang

class GenericTypeResolutionTest : GolangTestCase() {

    fun `test UnresolvedAlias`() {
        enableLogs()
        val file = TestGoFile.fromText(project, """
            package test
            type UnresolvedAlias UnresolvedType
        """.trimIndent())

        val type = file.findTypeSpec("UnresolvedAlias").specType
        val resolution = type.resolveType()

        debug("Resolution: ${resolution::class.simpleName}")
        if (resolution is TypeResolution.Unresolved) {
            debug("Reason: ${resolution.reason}")
        }

        assertTrue(resolution is TypeResolution.Unresolved)
    }

    fun `test GenericStruct with T any`() {
        enableLogs()
        val file = TestGoFile.fromText(project, """
            package test
            type GenericStruct[T any] struct { Value T }
        """.trimIndent())

        val type = file.findTypeSpec("GenericStruct").specType
        val resolution = type.resolveType()

        debug("Resolution: ${resolution::class.simpleName}")
        if (resolution is TypeResolution.Unresolved) {
            debug("Reason: ${resolution.reason}")
        }

        // Deve ser Unresolved porque T não tem bound
        assertTrue(resolution is TypeResolution.Unresolved)
    }

    fun `test SliceConstraint with S slice of E`() {
        enableLogs()
        val file = TestGoFile.fromText(project, """
            package test
            type SliceConstraint[S []E, E any] struct { Items S }
        """.trimIndent())

        val type = file.findTypeSpec("SliceConstraint").specType
        val resolution = type.resolveType()

        debug("Resolution: ${resolution::class.simpleName}")
        when (resolution) {
            is TypeResolution.Resolved -> {
                debug("Resolved type: ${resolution.resolved::class.simpleName}")
                debug("Layout: ${resolution.resolved.layout}")
            }
            is TypeResolution.Unresolved -> {
                debug("Reason: ${resolution.reason}")
            }
            is TypeResolution.Invalid -> {
                debug("Reason: ${resolution.reason}")
            }
        }

        // Deve ser Resolved porque S tem bound []E (slice)
        assertTrue("Expected Resolved but got ${resolution::class.simpleName}",
            resolution is TypeResolution.Resolved)
        val resolved = resolution as TypeResolution.Resolved
        assertEquals(Golang.Layout.Info.SLICE, resolved.resolved.layout)
    }

    fun `test TildeSliceConstraint with S tilde slice of E`() {
        enableLogs()
        val file = TestGoFile.fromText(project, """
            package test
            type TildeSliceConstraint[S ~[]E, E any] struct { Items S }
        """.trimIndent())

        val type = file.findTypeSpec("TildeSliceConstraint").specType
        val resolution = type.resolveType()

        debug("Resolution: ${resolution::class.simpleName}")
        when (resolution) {
            is TypeResolution.Resolved -> {
                debug("Resolved type: ${resolution.resolved::class.simpleName}")
                debug("Layout: ${resolution.resolved.layout}")
            }
            is TypeResolution.Unresolved -> debug("Reason: ${resolution.reason}")
            is TypeResolution.Invalid -> debug("Reason: ${resolution.reason}")
        }

        assertTrue("Expected Resolved but got ${resolution::class.simpleName}",
            resolution is TypeResolution.Resolved)
    }

    fun `test InterfaceConstraint with T KnownInterface`() {
        enableLogs()
        val file = TestGoFile.fromText(project, """
            package test
            type KnownInterface interface { Method() int32 }
            type InterfaceConstraint[T KnownInterface] struct { Item T }
        """.trimIndent())

        val type = file.findTypeSpec("InterfaceConstraint").specType
        val resolution = type.resolveType()

        debug("Resolution: ${resolution::class.simpleName}")
        when (resolution) {
            is TypeResolution.Resolved -> {
                debug("Resolved type: ${resolution.resolved::class.simpleName}")
                debug("Layout: ${resolution.resolved.layout}")
            }
            is TypeResolution.Unresolved -> debug("Reason: ${resolution.reason}")
            is TypeResolution.Invalid -> debug("Reason: ${resolution.reason}")
        }

        assertTrue("Expected Resolved but got ${resolution::class.simpleName}",
            resolution is TypeResolution.Resolved)
    }

    fun `test ConcreteBound with T SimpleStruct`() {
        enableLogs()
        val file = TestGoFile.fromText(project, """
            package test
            type SimpleStruct struct { A int8; B int32 }
            type ConcreteBound[T SimpleStruct] struct { Item T }
        """.trimIndent())

        val type = file.findTypeSpec("ConcreteBound").specType
        val resolution = type.resolveType()

        debug("Resolution: ${resolution::class.simpleName}")
        when (resolution) {
            is TypeResolution.Resolved -> {
                debug("Resolved type: ${resolution.resolved::class.simpleName}")
                debug("Layout: ${resolution.resolved.layout}")
            }
            is TypeResolution.Unresolved -> debug("Reason: ${resolution.reason}")
            is TypeResolution.Invalid -> debug("Reason: ${resolution.reason}")
        }

        assertTrue("Expected Resolved but got ${resolution::class.simpleName}",
            resolution is TypeResolution.Resolved)
    }
}