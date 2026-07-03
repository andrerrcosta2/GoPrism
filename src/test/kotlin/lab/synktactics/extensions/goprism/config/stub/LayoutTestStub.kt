package lab.synktactics.extensions.goprism.config.stub

import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang

object LayoutTestStub {

    data class TypeExpectation(
        val typeName: String,
        val expectedClass: String,           // "Resolved", "Unresolved", "Invalid"
        val expectedTypeClass: String? = null, // classe do Golang.Type (ex: "Primitive.Int32")
        val expectedLayout: Golang.Layout.Info? = null,
        val expectedReason: String? = null    // para Unresolved/Invalid
    )

    val TEST_SOURCE = """
        package test
        
        type IntType int
        type Int8Type int8
        type Int16Type int16
        type Int32Type int32
        type Int64Type int64
        type UintType uint
        type Uint8Type uint8
        type Uint16Type uint16
        type Uint32Type uint32
        type Uint64Type uint64
        type Float32Type float32
        type Float64Type float64
        type StringType string
        type BoolType bool
        type Complex64Type complex64
        type Complex128Type complex128
        type ByteType byte
        type RuneType rune
        type UintptrType uintptr
        
        type PtrType *int32
        type SliceType []int32
        type ArrayType [5]int32
        type MapType map[string]int32
        type ChanType chan int32
        type FuncType func(int32) string
        
        type Source interface { Push(any); Next() any }
        type Timed Source
        
        type SimpleStruct struct { A int8; B int32 }
        type StructWithEmbedded struct { int32; string }
        type MultiFieldStruct struct { A, B int32 }
        type EmptyStruct struct {}
        
        type Duration int64
        type MyDuration Duration
        type StructWithAlias struct { D MyDuration }
        type StructWithInterface struct { T Timed }
        
        type PtrToStruct *SimpleStruct
        type PtrToInterface *Source
        type PtrToPrimitive *int32
        
        type ArrayOfStruct [3]SimpleStruct
        type SliceOfStruct []SimpleStruct
        type MapOfStruct map[string]SimpleStruct
        
        type UnsafePtrType unsafe.Pointer
        type UnresolvedAlias UnresolvedType
        
        type GenericStruct[T any] struct { Value T }
        type GenericStructWithExtra[T any] struct { Name string; Value T }
        type SliceConstraint[S []E, E any] struct { Items S }
        type TildeSliceConstraint[S ~[]E, E any] struct { Items S }
        
        type KnownInterface interface { Method() int32 }
        type InterfaceConstraint[T KnownInterface] struct { Item T }
        type ConcreteBound[T SimpleStruct] struct { Item T }
        
        type NonGenericWithBoundedField struct { 
            Item SliceConstraint[[]int32, int32] 
        }
        
        type MultiBound[T interface { int32 | int64 }] struct { Value T }
        // Bug do Intellij - type PointerConstraint[T *int32] struct { Ptr T }
    """.trimIndent()

    val EXPECTATIONS = listOf(
        // Primitives
        TypeExpectation("IntType", "Resolved",
            "Primitive.Int", Golang.Layout.Info.INT),
        TypeExpectation("Int8Type", "Resolved",
            "Primitive.Int8", Golang.Layout.Info.INT8),
        TypeExpectation("Int16Type", "Resolved",
            "Primitive.Int16", Golang.Layout.Info.INT16),
        TypeExpectation("Int32Type", "Resolved",
            "Primitive.Int32", Golang.Layout.Info.INT32),
        TypeExpectation("Int64Type", "Resolved",
            "Primitive.Int64", Golang.Layout.Info.INT64),
        TypeExpectation("UintType", "Resolved",
            "Primitive.Uint", Golang.Layout.Info.UINT),
        TypeExpectation("Uint8Type", "Resolved",
            "Primitive.Uint8", Golang.Layout.Info.UINT8),
        TypeExpectation("Uint16Type", "Resolved",
            "Primitive.Uint16", Golang.Layout.Info.UINT16),
        TypeExpectation("Uint32Type", "Resolved",
            "Primitive.Uint32", Golang.Layout.Info.UINT32),
        TypeExpectation("Uint64Type", "Resolved",
            "Primitive.Uint64", Golang.Layout.Info.UINT64),
        TypeExpectation("Float32Type", "Resolved",
            "Primitive.Float32", Golang.Layout.Info.FLOAT32),
        TypeExpectation("Float64Type", "Resolved",
            "Primitive.Float64", Golang.Layout.Info.FLOAT64),
        TypeExpectation("StringType", "Resolved",
            "Primitive.String", Golang.Layout.Info.STRING),
        TypeExpectation("BoolType", "Resolved",
            "Primitive.Bool", Golang.Layout.Info.BOOL),
        TypeExpectation("Complex64Type", "Resolved",
            "Primitive.Complex64", Golang.Layout.Info.COMPLEX64),
        TypeExpectation("Complex128Type", "Resolved",
            "Primitive.Complex128", Golang.Layout.Info.COMPLEX128),
        TypeExpectation("ByteType", "Resolved",
            "Primitive.Uint8", Golang.Layout.Info.UINT8),
        TypeExpectation("RuneType", "Resolved",
            "Primitive.Int32", Golang.Layout.Info.INT32),
        TypeExpectation("UintptrType", "Resolved",
            "Primitive.Uintptr", Golang.Layout.Info.UINTPTR),

        // Compostos
        TypeExpectation("PtrType", "Resolved",
            "Pointer", Golang.Layout.Info.POINTER),
        TypeExpectation("SliceType", "Resolved",
            "Slice", Golang.Layout.Info.SLICE),
        TypeExpectation("ArrayType", "Resolved",
            "Array", Golang.Layout.Info.Valid(20, 4)),
        TypeExpectation("MapType", "Resolved",
            "Map", Golang.Layout.Info.MAP),
        TypeExpectation("ChanType", "Resolved",
            "Channel", Golang.Layout.Info.CHANNEL),
        TypeExpectation("FuncType", "Resolved",
            "Function", Golang.Layout.Info.FUNCTION),

        // Interface e alias
        TypeExpectation("Source", "Resolved",
            "Interface", Golang.Layout.Info.INTERFACE),
        TypeExpectation("Timed", "Resolved",
            "Interface", Golang.Layout.Info.INTERFACE),

        // Structs
        TypeExpectation("SimpleStruct", "Resolved",
            "Struct", Golang.Layout.Info.Valid(8, 4)),
        TypeExpectation("StructWithEmbedded", "Resolved",
            "Struct", Golang.Layout.Info.Valid(24, 8)),
        TypeExpectation("MultiFieldStruct", "Resolved",
            "Struct", Golang.Layout.Info.Valid(8, 4)),
        TypeExpectation("EmptyStruct", "Resolved",
            "Struct", Golang.Layout.Info.Valid(0, 1)),

        // Alias aninhados
        TypeExpectation("Duration", "Resolved",
            "Primitive.Int64", Golang.Layout.Info.INT64),
        TypeExpectation("MyDuration", "Resolved",
            "Primitive.Int64", Golang.Layout.Info.INT64),
        TypeExpectation("StructWithAlias", "Resolved",
            "Struct", Golang.Layout.Info.Valid(8, 8)),
        TypeExpectation("StructWithInterface", "Resolved",
            "Struct", Golang.Layout.Info.Valid(16, 8)),

        // Ponteiros
        TypeExpectation("PtrToStruct", "Resolved",
            "Pointer", Golang.Layout.Info.POINTER),
        TypeExpectation("PtrToInterface", "Resolved",
            "Pointer", Golang.Layout.Info.POINTER),
        TypeExpectation("PtrToPrimitive", "Resolved",
            "Pointer", Golang.Layout.Info.POINTER),

        // Arrays e slices
        TypeExpectation("ArrayOfStruct", "Resolved",
            "Array", Golang.Layout.Info.Valid(24, 4)),
        TypeExpectation("SliceOfStruct", "Resolved",
            "Slice", Golang.Layout.Info.SLICE),
        TypeExpectation("MapOfStruct", "Resolved",
            "Map", Golang.Layout.Info.MAP),

        // Unsafe pointer
        TypeExpectation("UnsafePtrType", "Resolved",
            "Primitive.Int", Golang.Layout.Info.POINTER), // unsafe.Pointer

        // Não resolvidos
        TypeExpectation("UnresolvedAlias", "Unresolved",
            expectedReason = "cannot resolve reference: UnresolvedType"),

        // Genéricos não solúveis
        TypeExpectation(
            "GenericStruct",
            "Unresolved",
            expectedReason = "generic parameter without known constraint: T"
        ),
        TypeExpectation(
            "GenericStructWithExtra",
            "Unresolved",
            expectedReason = "generic parameter without known constraint: T"
        ),

        // Genéricos solúveis
        TypeExpectation("SliceConstraint", "Resolved",
            "Slice", Golang.Layout.Info.SLICE),
        TypeExpectation("TildeSliceConstraint", "Resolved",
            "Slice", Golang.Layout.Info.SLICE),
        TypeExpectation("InterfaceConstraint", "Resolved",
            "Interface", Golang.Layout.Info.INTERFACE),
        TypeExpectation("ConcreteBound", "Resolved",
            "Struct", Golang.Layout.Info.Valid(8, 4)),
        TypeExpectation("NonGenericWithBoundedField", "Resolved",
            "Struct", Golang.Layout.Info.Valid(24, 8)),
        TypeExpectation("MultiBound", "Resolved",
            "interface", Golang.Layout.Info.INTERFACE),
//        Intellij Bug no parser: TypeExpectation("PointerConstraint", "Resolved",
//            "Pointer", Golang.Layout.Info.POINTER),
    )
}
