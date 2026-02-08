package com.benchmark.lucene.reading

import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

/**
 * Integration test that runs the Lucene index reading benchmark.
 *
 * Run with:
 * ```
 * export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.benchmark.lucene.reading.LuceneIndexReadingBenchmarkTest"
 * ```
 */
@OptIn(ExperimentalKotest::class)
class LuceneIndexReadingBenchmarkTest :
  AsgardDescribeSpec({

    describe("Lucene Index Reading Benchmark").config(isIntegTestEnabled()) {
      val numberOfNotes = 2000
      val benchmarkIterations = 20
      val expectedCount = numberOfNotes + 1 // +1 for root.md

      println("Creating workspace with $numberOfNotes notes...")

      val kernel =
        ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
          statesToWaitFor = listOf(WorkspaceStateMarker.SearchIsReady),
          howManyNotes = numberOfNotes,
          thorgTestContext = ThorgTestContext.empty(),
        )
      val luceneIndexDir = kernel.workspace().getSearchIndex().directoryLuceneIndex

      println("Workspace created. Lucene index at: ${luceneIndexDir.absoluteNormalizedPathStr}")
      println("Index directory exists: ${luceneIndexDir.exists()}")

      val documentIterationReader = LuceneIndexNoteIdReader_DocumentIteration()
      val termsEnumReader = LuceneIndexNoteIdReader_TermsEnum()

      describe("GIVEN index with $numberOfNotes notes") {

        describe("Document Iteration approach") {
          it("should read all note IDs") {
            val noteIds = documentIterationReader.readAllNoteIds(luceneIndexDir)

            println("Document Iteration - Note IDs read: ${noteIds.size}")
            println("  Sample note IDs: ${noteIds.take(3)}")

            noteIds.size shouldBe expectedCount
            noteIds.shouldNotBeEmpty()
          }

          it("should read all metadata with non-zero timestamps") {
            val metadata = documentIterationReader.readAllNoteMetadata(luceneIndexDir)

            println("Document Iteration - Metadata entries: ${metadata.size}")
            val nonZeroTimestamps = metadata.count { it.updatedMillis > 0 }
            println("  Entries with non-zero updatedMillis: $nonZeroTimestamps")

            // Print sample
            metadata.take(3).forEach {
              println("    - noteId=${it.noteId}, updatedMillis=${it.updatedMillis}")
            }

            metadata.size shouldBe expectedCount
            nonZeroTimestamps shouldBeGreaterThan 0
          }
        }

        describe("TermsEnum approach") {
          it("should read all note IDs") {
            val noteIds = termsEnumReader.readAllNoteIds(luceneIndexDir)

            println("TermsEnum - Note IDs read: ${noteIds.size}")
            println("  Sample note IDs: ${noteIds.take(3)}")

            noteIds.size shouldBe expectedCount
            noteIds.shouldNotBeEmpty()
          }

          it("should read all metadata") {
            val metadata = termsEnumReader.readAllNoteMetadata(luceneIndexDir)

            println("TermsEnum - Metadata entries: ${metadata.size}")

            metadata.size shouldBe expectedCount
          }
        }

        describe("Both approaches should return identical results") {
          it("note IDs should match") {
            val noteIds1 = documentIterationReader.readAllNoteIds(luceneIndexDir)
            val noteIds2 = termsEnumReader.readAllNoteIds(luceneIndexDir)

            noteIds1 shouldBe noteIds2
            println("✓ Both approaches returned ${noteIds1.size} note IDs - MATCH")
          }

          it("metadata should match") {
            val metadata1 = documentIterationReader.readAllNoteMetadata(luceneIndexDir)
            val metadata2 = termsEnumReader.readAllNoteMetadata(luceneIndexDir)

            val map1 = metadata1.associateBy { it.noteId }
            val map2 = metadata2.associateBy { it.noteId }

            map1 shouldBe map2
            println("✓ Both approaches returned ${metadata1.size} metadata entries - MATCH")
          }
        }

        describe("Benchmark: Note IDs only") {
          it("Document Iteration performance") {
            val result =
              BenchMarkerJVM.benchMark(
                iterations = benchmarkIterations,
                warmupIterations = 3,
                description = "Approach 1 (Document Iteration) - Note IDs only",
              ) {
                val noteIds = documentIterationReader.readAllNoteIds(luceneIndexDir)
                noteIds.size shouldBe expectedCount
              }
            result.printFormattedTable()
            println("  (Each iteration read $expectedCount note IDs)")
          }

          it("TermsEnum performance") {
            val result =
              BenchMarkerJVM.benchMark(
                iterations = benchmarkIterations,
                warmupIterations = 3,
                description = "Approach 2 (TermsEnum) - Note IDs only",
              ) {
                val noteIds = termsEnumReader.readAllNoteIds(luceneIndexDir)
                noteIds.size shouldBe expectedCount
              }
            result.printFormattedTable()
            println("  (Each iteration read $expectedCount note IDs)")
          }
        }

        describe("Benchmark: Note IDs + UpdatedMillis") {
          it("Document Iteration performance") {
            val result =
              BenchMarkerJVM.benchMark(
                iterations = benchmarkIterations,
                warmupIterations = 3,
                description = "Approach 1 (Document Iteration) - Note IDs + UpdatedMillis",
              ) {
                val metadata = documentIterationReader.readAllNoteMetadata(luceneIndexDir)
                metadata.size shouldBe expectedCount
              }
            result.printFormattedTable()
            println("  (Each iteration read $expectedCount metadata entries)")
          }

          it("TermsEnum performance") {
            val result =
              BenchMarkerJVM.benchMark(
                iterations = benchmarkIterations,
                warmupIterations = 3,
                description = "Approach 2 (TermsEnum) - Note IDs + UpdatedMillis",
              ) {
                val metadata = termsEnumReader.readAllNoteMetadata(luceneIndexDir)
                metadata.size shouldBe expectedCount
              }
            result.printFormattedTable()
            println("  (Each iteration read $expectedCount metadata entries)")
          }
        }
      }

      afterSpec {
        println("\nCleaning up...")
        kernel.close()
      }
    }
  })
