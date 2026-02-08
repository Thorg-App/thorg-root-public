# Completed: Require thorgTestContext Parameter in ThorgKernelTestSetup

## Summary

Refactored `ThorgKernelTestSetup` to make `thorgTestContext` parameter required (removed default values) across all relevant methods. This ensures callers explicitly pass the test context rather than silently using an empty context, improving test infrastructure robustness.

## What was done

- Made `thorgTestContext` a required parameter (no default value) in these methods:
  - `ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(statesToWaitFor, howManyNotes, ...)`
  - `ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(desiredStatesToMeet, filterToNotesThatStartWith, ...)`
  - `ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(desiredStatesToMeet, testIdentifyingPrefixString, ...)`
  - `ThorgKernelTestSetup.startKernelForWorkspaceDir(...)`
  - `ThorgKernelTestSetup.startKernelWaitFor(workspaceDir, ...)`
  - `ThorgKernelTestSetup.startKernelWaitFor(testDataCommit, ...)`
- Updated all callers across the codebase to explicitly pass the test context
- Refactored `ThorgKernelForTestsFactory` methods to properly use lambda parameter for context
- Updated `ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated()` to store context in returned config

## Files modified

### Core Test Infrastructure
- `/thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/ThorgKernelTestSetup.kt` - Made thorgTestContext required in all overloaded methods
- `/thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/kernelForTest/ThorgKernelForTestsFactory.kt` - Removed thorgTestContext param from method signatures, now uses lambda parameter
- `/thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/describeSpec/ThorgKernelDescribeSpecConfig.kt` - Preserved thorgTestContext param but stores it in config, not passed to factory

### Test Files Updated (thorgCore)
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/kernelLifeCycle/close/ThorgKernelCloseIntegTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/kernelLifeCycle/close/ThorgKernelCloseLoadTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/kernelLifeCycle/close/NotesUpdatedWhileThorgWasClosedIntegTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/kernelLifeCycle/close/NotesDeletedWhileThorgWasClosedIntegTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/integ/visitHistoryService/close/VisitHistoryService_Close_IntegTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/impl/thorg_kernel_impl/ThorgKernelImplWithAtLeastHierarchyIsReadyTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/impl/thorg_kernel_impl/ThorgKernelImplToAtLeastHierarchyIsReadyScenario2IntegTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/data/impl/AbstractNoteTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/SearchIndexImplTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/RecentlyUsedNotesIntegTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorDuplicateEventProcessingIntegTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/noteUpdatesTest/load/percentileBased/ThorgStartupTimeToSearchReadyPercentileLoadTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/noteUpdatesTest/integ/NoteUpdatesSanityCheckIntegTest.kt`

### Test Files Updated (thorgSandbox)
- `/thorgSandbox/src/jvmMain/kotlin/com/benchmark/lucene/reading/LuceneIndexReadingBenchmarkMain.kt`
- `/thorgSandbox/src/jvmTest/kotlin/com/benchmark/lucene/reading/LuceneIndexReadingBenchmarkTest.kt`

## Tests

Build verification: `./gradlew buildLibs` passed successfully.

## Notes

- Tests that already had custom `ThorgTestContext` (e.g., `IndexChangeRequestEventIntegTest`, `FileWatcherDevOptionIntegTest`) were already passing context via `it` lambda parameter and required no changes
- CLI tools in `kotlin-jvm/thorgDevCli` already had proper explicit context passing and required no changes
- For tests that don't need custom context, `ThorgTestContext.empty()` is passed explicitly to make the intent clear
