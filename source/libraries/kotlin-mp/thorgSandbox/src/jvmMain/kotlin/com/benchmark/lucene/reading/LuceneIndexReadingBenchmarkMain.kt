package com.benchmark.lucene.reading

import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests

/**
 * POC Benchmark comparing two approaches to read note IDs from Lucene index:
 *
 * **Approach 1 (Document Iteration)**: Iterates through all documents using storedFields + DocValues
 * **Approach 2 (TermsEnum)**: Iterates through the term dictionary for indexed string fields
 *
 * The benchmark uses a prepopulated workspace with 2000 notes to simulate realistic conditions.
 */
suspend fun main() {
  val numberOfNotes = 2000
  val benchmarkIterations = 20

  println("=".repeat(80))
  println("Lucene Index Reading Benchmark")
  println("=".repeat(80))
  println("Creating workspace with $numberOfNotes notes...")

  val kernel = createPrepopulatedKernel(numberOfNotes)
  val luceneIndexDir = kernel.workspace().getSearchIndex().directoryLuceneIndex

  try {
    println("Workspace created. Lucene index at: ${luceneIndexDir.absoluteNormalizedPathStr}")
    println("Index directory exists: ${luceneIndexDir.exists()}")
    println("-".repeat(80))

    // First verify we can actually read data from the index
    verifyIndexHasData(luceneIndexDir, numberOfNotes)

    runBenchmarks(luceneIndexDir, benchmarkIterations, numberOfNotes)

    verifySameResults(luceneIndexDir, numberOfNotes)
  } finally {
    println("\nCleaning up...")
    kernel.close()
  }
}

private suspend fun createPrepopulatedKernel(howManyNotes: Int): ThorgKernelForTests =
  ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
    statesToWaitFor = listOf(WorkspaceStateMarker.SearchIsReady),
    howManyNotes = howManyNotes,
    thorgTestContext = ThorgTestContext.empty(),
  )

/**
 * Verify we can actually read data from the index before running benchmarks.
 */
private fun verifyIndexHasData(
  luceneIndexDir: DirectoryLuceneIndex,
  expectedNotes: Int,
) {
  println("\n### Pre-Benchmark Verification ###\n")

  val documentIterationReader = LuceneIndexNoteIdReader_DocumentIteration()
  val termsEnumReader = LuceneIndexNoteIdReader_TermsEnum()

  // Test Document Iteration approach
  val noteIds1 = documentIterationReader.readAllNoteIds(luceneIndexDir)
  println("Document Iteration - Note IDs read: ${noteIds1.size}")

  // +1 because root.md is always added
  val expectedCount = expectedNotes + 1
  require(noteIds1.size == expectedCount) {
    "Expected $expectedCount note IDs from Document Iteration, but got ${noteIds1.size}"
  }

  // Print sample note IDs
  println("  Sample note IDs: ${noteIds1.take(3)}")

  // Test metadata reading
  val metadata1 = documentIterationReader.readAllNoteMetadata(luceneIndexDir)
  println("Document Iteration - Metadata entries read: ${metadata1.size}")
  require(metadata1.size == expectedCount) {
    "Expected $expectedCount metadata entries from Document Iteration, but got ${metadata1.size}"
  }

  // Verify updatedMillis values are actually populated
  val nonZeroTimestamps = metadata1.count { it.updatedMillis > 0 }
  println("  Entries with non-zero updatedMillis: $nonZeroTimestamps")

  // Print sample metadata
  val sample = metadata1.take(3)
  println("  Sample metadata:")
  sample.forEach { println("    - noteId=${it.noteId}, updatedMillis=${it.updatedMillis}") }

  // Test TermsEnum approach
  val noteIds2 = termsEnumReader.readAllNoteIds(luceneIndexDir)
  println("\nTermsEnum - Note IDs read: ${noteIds2.size}")
  require(noteIds2.size == expectedCount) {
    "Expected $expectedCount note IDs from TermsEnum, but got ${noteIds2.size}"
  }

  val metadata2 = termsEnumReader.readAllNoteMetadata(luceneIndexDir)
  println("TermsEnum - Metadata entries read: ${metadata2.size}")
  require(metadata2.size == expectedCount) {
    "Expected $expectedCount metadata entries from TermsEnum, but got ${metadata2.size}"
  }

  println("\n✓ Index verification PASSED - all readers return expected data")
}

private suspend fun runBenchmarks(
  luceneIndexDir: DirectoryLuceneIndex,
  iterations: Int,
  expectedNotes: Int,
) {
  val documentIterationReader = LuceneIndexNoteIdReader_DocumentIteration()
  val termsEnumReader = LuceneIndexNoteIdReader_TermsEnum()
  val expectedCount = expectedNotes + 1 // +1 for root.md

  println("\n### Benchmark 1: Read Note IDs Only ###\n")

  var lastResultSize = 0
  val result1a =
    BenchMarkerJVM.benchMark(
      iterations = iterations,
      warmupIterations = 3,
      description = "Approach 1 (Document Iteration) - Note IDs only",
    ) {
      val result = documentIterationReader.readAllNoteIds(luceneIndexDir)
      lastResultSize = result.size
      require(result.size == expectedCount) {
        "Benchmark iteration returned wrong count: ${result.size} vs expected $expectedCount"
      }
    }
  result1a.printFormattedTable()
  println("  (Each iteration read $lastResultSize note IDs)")

  val result1b =
    BenchMarkerJVM.benchMark(
      iterations = iterations,
      warmupIterations = 3,
      description = "Approach 2 (TermsEnum) - Note IDs only",
    ) {
      val result = termsEnumReader.readAllNoteIds(luceneIndexDir)
      lastResultSize = result.size
      require(result.size == expectedCount) {
        "Benchmark iteration returned wrong count: ${result.size} vs expected $expectedCount"
      }
    }
  result1b.printFormattedTable()
  println("  (Each iteration read $lastResultSize note IDs)")

  println("\n### Benchmark 2: Read Note IDs + UpdatedMillis ###\n")

  val result2a =
    BenchMarkerJVM.benchMark(
      iterations = iterations,
      warmupIterations = 3,
      description = "Approach 1 (Document Iteration) - Note IDs + UpdatedMillis",
    ) {
      val result = documentIterationReader.readAllNoteMetadata(luceneIndexDir)
      lastResultSize = result.size
      require(result.size == expectedCount) {
        "Benchmark iteration returned wrong count: ${result.size} vs expected $expectedCount"
      }
    }
  result2a.printFormattedTable()
  println("  (Each iteration read $lastResultSize metadata entries)")

  val result2b =
    BenchMarkerJVM.benchMark(
      iterations = iterations,
      warmupIterations = 3,
      description = "Approach 2 (TermsEnum) - Note IDs + UpdatedMillis",
    ) {
      val result = termsEnumReader.readAllNoteMetadata(luceneIndexDir)
      lastResultSize = result.size
      require(result.size == expectedCount) {
        "Benchmark iteration returned wrong count: ${result.size} vs expected $expectedCount"
      }
    }
  result2b.printFormattedTable()
  println("  (Each iteration read $lastResultSize metadata entries)")

  println("\n### Summary ###")
  println("Benchmark 1 (Note IDs only):")
  println("  - Document Iteration P50: ${result1a.getPercentileValue(50)?.inWholeMilliseconds?.let { "$it ms" } ?: "N/A"}")
  println("  - TermsEnum P50:          ${result1b.getPercentileValue(50)?.inWholeMilliseconds?.let { "$it ms" } ?: "N/A"}")

  println("Benchmark 2 (Note IDs + UpdatedMillis):")
  println("  - Document Iteration P50: ${result2a.getPercentileValue(50)?.inWholeMilliseconds?.let { "$it ms" } ?: "N/A"}")
  println("  - TermsEnum P50:          ${result2b.getPercentileValue(50)?.inWholeMilliseconds?.let { "$it ms" } ?: "N/A"}")
}

private fun verifySameResults(
  luceneIndexDir: DirectoryLuceneIndex,
  expectedNotes: Int,
) {
  println("\n### Final Verification: Both approaches return same results ###")

  val documentIterationReader = LuceneIndexNoteIdReader_DocumentIteration()
  val termsEnumReader = LuceneIndexNoteIdReader_TermsEnum()
  val expectedCount = expectedNotes + 1 // +1 for root.md

  val noteIds1 = documentIterationReader.readAllNoteIds(luceneIndexDir)
  val noteIds2 = termsEnumReader.readAllNoteIds(luceneIndexDir)

  if (noteIds1 == noteIds2) {
    println("✓ Both approaches returned ${noteIds1.size} note IDs - MATCH")
  } else {
    println("✗ MISMATCH!")
    println("  Document Iteration: ${noteIds1.size} note IDs")
    println("  TermsEnum:          ${noteIds2.size} note IDs")
    println("  Only in Document Iteration: ${noteIds1 - noteIds2}")
    println("  Only in TermsEnum:          ${noteIds2 - noteIds1}")
    throw AssertionError("Note IDs mismatch between approaches")
  }

  require(noteIds1.size == expectedCount) {
    "Expected $expectedCount note IDs but got ${noteIds1.size}"
  }

  val metadata1 = documentIterationReader.readAllNoteMetadata(luceneIndexDir)
  val metadata2 = termsEnumReader.readAllNoteMetadata(luceneIndexDir)

  val metadata1Map = metadata1.associateBy { it.noteId }
  val metadata2Map = metadata2.associateBy { it.noteId }

  if (metadata1Map == metadata2Map) {
    println("✓ Both approaches returned ${metadata1.size} metadata entries - MATCH")
  } else {
    println("✗ Metadata MISMATCH!")
    println("  Document Iteration: ${metadata1.size} entries")
    println("  TermsEnum:          ${metadata2.size} entries")
    throw AssertionError("Metadata mismatch between approaches")
  }

  println("\n✓ All verifications PASSED")
}
