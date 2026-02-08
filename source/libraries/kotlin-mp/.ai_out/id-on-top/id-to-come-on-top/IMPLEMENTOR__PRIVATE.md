# IMPLEMENTOR PRIVATE - id-to-come-on-top

## State

Task complete. Both code change and test added and verified.

## Files Modified

1. `thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/newNote/impl/NewNoteFactoryImpl.kt` - Swapped `id`/`title` order in `generateFrontMatterFromFormattedMetadata()`
2. `thorgCore/src/jvmTest/kotlin/com/thorg/core/mutate/impl/NewNoteFactoryImplTest.kt` - Added import for `InternalYamlLiteral`, added test for frontmatter key ordering
