---
spec: "com.benchmark.lucene.reading.LuceneIndexReadingBenchmarkTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- Lucene Index Reading Benchmark
  - GIVEN index with 2000 notes
    - Benchmark: Note IDs + UpdatedMillis
      - [PASS] Document Iteration performance
      - [PASS] TermsEnum performance
    - Benchmark: Note IDs only
      - [PASS] Document Iteration performance
      - [PASS] TermsEnum performance
    - Both approaches should return identical results
      - [PASS] metadata should match
      - [PASS] note IDs should match
    - Document Iteration approach
      - [PASS] should read all metadata with non-zero timestamps
      - [PASS] should read all note IDs
    - TermsEnum approach
      - [PASS] should read all metadata
      - [PASS] should read all note IDs
