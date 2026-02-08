---
spec: "com.thorg.core.index.searchIndex.impl.analyzer.WhitespaceExactAnalyzerBehaviorTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- WhitespaceExactAnalyzer for exact fields
  - [PASS] WHEN given 'JvmInline Data Class' THEN should tokenize each word separately
  - [PASS] WHEN given 'JvmInline annotation' THEN should tokenize on whitespace and lowercase
  - [PASS] WHEN given 'JvmInline' THEN should return single lowercased token 'jvminline'
  - [PASS] WHEN given 'Understanding JvmInline annotation' THEN each word is a separate token
  - [PASS] WHEN given compound terms with special chars THEN should preserve special chars but lowercase
  - [PASS] WHEN given empty string THEN should return empty list
  - [PASS] WHEN given mixed case THEN should lowercase all tokens
  - [PASS] WHEN given multiple spaces THEN should tokenize correctly
  - [PASS] WHEN given single word with numbers THEN should preserve numbers
