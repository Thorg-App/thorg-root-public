# Public Context: refactor-test-out-manager

## Feature Summary

Refactoring `TestOutManager` to move logic from static companion object to instance-based implementation while maintaining backward compatibility.

## Key Decisions

1. **Instance held by static**: `TestOutManagerStatic` will hold a single `TestOutManagerImpl` instance and delegate to it
2. **Backward compatible**: All existing code using `TestOutManagerStatic` will continue to work unchanged
3. **TestOutManagerStaticWrapImpl stays**: Will be removed in a future task, not this one

## Files to Create/Modify

### New Files
- `asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/impl/TestOutManagerImpl.kt`
- `asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/AsgardDescribeSpec__AutoFailOnError__Test.kt`

### Modified Files
- `asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/TestOutManagerStatic.kt`

## Implementation Order

1. Create `TestOutManagerImpl` with logic from `TestOutManagerStatic`
2. Refactor `TestOutManagerStatic` to delegate to held instance
3. Create auto-fail-on-error test
4. Verify all tests pass

## Related Files (Reference)

- Interface: `asgardCore/.../testout/TestOutManager.kt`
- Current static wrapper: `asgardCore/.../testout/impl/TestOutManagerStaticWrapImpl.kt`
- Test pattern reference: `asgardTestTools/.../AsgardDescribeSpecInActionIntegTest.kt`
- Config: `asgardTestTools/.../AsgardDescribeSpecConfig.kt`
