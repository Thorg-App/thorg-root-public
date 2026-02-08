package com.thorg.core.orchestration

import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.core.file.watcher.RealFileWatcherFactory
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.kernelForTest.firstVault
import io.kotest.common.ExperimentalKotest

/**
 * Integration test verifying that ThorgKernel can be created with different
 * file watcher factory implementations (FakeFileWatcherFactory vs RealFileWatcherFactory).
 *
 * This tests the plumbing that would be used when disableFileWatcher config option is set.
 */
@OptIn(ExperimentalKotest::class)
class FileWatcherDevOptionIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(FileWatcherDevOptionIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {
        it("SHOULD create kernel successfully with FakeFileWatcherFactory") {
          val testKernel =
            ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
              listOf(WorkspaceStateMarker.SearchIsReady),
              "file-watcher-fake-test-${System.currentTimeMillis()}",
              thorgTestContext =
                ThorgTestContext(
                  fileWatcherFactory = FakeFileWatcherFactory(),
                ),
            )

          try {
            // Verify kernel is functional by ensuring it processes events
            testKernel.awaitZeroOutstandingEventsWithoutDelay()

            // Basic test: kernel was created successfully (if we get here, it worked)
            assert(true)
          } finally {
            testKernel.close()
          }
        }

        it("SHOULD create kernel successfully with RealFileWatcherFactory") {
          val testKernel =
            ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
              listOf(WorkspaceStateMarker.SearchIsReady),
              "file-watcher-real-test-${System.currentTimeMillis()}",
              thorgTestContext =
                ThorgTestContext(
                  fileWatcherFactory = RealFileWatcherFactory(),
                ),
            )

          try {
            // Verify kernel is functional by ensuring it processes events
            testKernel.awaitZeroOutstandingEventsWithoutDelay()

            // Basic test: kernel was created successfully (if we get here, it worked)
            assert(true)
          } finally {
            testKernel.close()
          }
        }

        it("SHOULD allow creating notes when using FakeFileWatcherFactory") {
          val testKernel =
            ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
              listOf(WorkspaceStateMarker.SearchIsReady),
              "file-watcher-note-test-${System.currentTimeMillis()}",
              thorgTestContext =
                ThorgTestContext(
                  fileWatcherFactory = FakeFileWatcherFactory(),
                ),
            )

          try {
            val vault = testKernel.firstVault()

            // Create a note to verify kernel is fully functional
            val note =
              testKernel.createNewNote(
                noteName = "test.file.watcher.note",
                noteContent = "Test content for file watcher config",
                vault = vault,
              )

            testKernel.awaitZeroOutstandingEventsWithoutDelay()

            // Verify note was created (simple assertion that it's not null and has the right name)
            assert(note.noteNameOriginalCase == "test.file.watcher.note")
          } finally {
            testKernel.close()
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
