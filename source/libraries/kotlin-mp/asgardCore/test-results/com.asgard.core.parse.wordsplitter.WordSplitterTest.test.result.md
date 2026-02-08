---
spec: "com.asgard.core.parse.wordsplitter.WordSplitterTest"
status: PASSED
total: 51
passed: 51
failed: 0
skipped: 0
---

- GIVEN a standard WordSplitter
  - WHEN handling edge cases
    - [PASS] THEN it should correctly split a string of only delimiters
    - [PASS] THEN it should handle consecutive uppercase letters at the end
    - [PASS] THEN it should handle mixed delimiters and case changes
    - [PASS] THEN it should handle single characters
    - [PASS] THEN it should handle strings starting or ending with a delimiter
    - [PASS] THEN it should return an empty list for an empty string
  - WHEN splitting complex, realistic strings from examples
    - [PASS] THEN it should correctly split the first example
    - [PASS] THEN it should correctly split the fourth example
    - [PASS] THEN it should handle complex camelCase with delimiters
  - WHEN splitting strings based on case changes
    - [PASS] THEN it should correctly identify acronyms
    - [PASS] THEN it should handle mixed case with acronyms correctly
    - [PASS] THEN it should handle single lowercase words
    - [PASS] THEN it should handle single uppercase words
    - [PASS] THEN it should split PascalCase strings
    - [PASS] THEN it should split camelCase strings
  - WHEN splitting strings with Unicode (foreign language) words
    - AND combined with various delimiters
      - [PASS] THEN it should correctly tokenize words separated by the ' ' delimiter
      - [PASS] THEN it should correctly tokenize words separated by the '-' delimiter
      - [PASS] THEN it should correctly tokenize words separated by the '.' delimiter
      - [PASS] THEN it should correctly tokenize words separated by the '<' delimiter
      - [PASS] THEN it should correctly tokenize words separated by the '>' delimiter
      - [PASS] THEN it should correctly tokenize words separated by the '[' delimiter
      - [PASS] THEN it should correctly tokenize words separated by the ']' delimiter
      - [PASS] THEN it should correctly tokenize words separated by the '_' delimiter
    - [PASS] THEN it should treat the AR word 'مرحبا' as a single token
    - [PASS] THEN it should treat the BN word 'নমস্কার' as a single token
    - [PASS] THEN it should treat the DE word 'hallo' as a single token
    - [PASS] THEN it should treat the EN word 'hello' as a single token
    - [PASS] THEN it should treat the ES word 'hola' as a single token
    - [PASS] THEN it should treat the FR word 'bonjour' as a single token
    - [PASS] THEN it should treat the HI word 'नमस्ते' as a single token
    - [PASS] THEN it should treat the ID word 'halo' as a single token
    - [PASS] THEN it should treat the JA word 'こんにちは' as a single token
    - [PASS] THEN it should treat the PT word 'olá' as a single token
    - [PASS] THEN it should treat the RU word 'здравствуйте' as a single token
    - [PASS] THEN it should treat the SW word 'jambo' as a single token
    - [PASS] THEN it should treat the TR word 'merhaba' as a single token
    - [PASS] THEN it should treat the UR word 'سلام' as a single token
    - [PASS] THEN it should treat the ZH word '你好' as a single token
  - WHEN splitting strings with basic delimiters
    - [PASS] Sanity check international
    - [PASS] THEN it should handle all delimiters from the specification
    - [PASS] THEN it should handle spaces as delimiters
    - [PASS] THEN it should handle various delimiters
    - [PASS] THEN it should not produce empty strings for consecutive delimiters
    - [PASS] THEN it should separate words and dots
  - WHEN splitting strings with number boundaries
    - [PASS] THEN it should handle multiple numbers
    - [PASS] THEN it should handle numbers at the beginning
    - [PASS] THEN it should handle numbers at the end of a word
    - [PASS] THEN it should handle only numbers
    - [PASS] THEN it should separate numbers from text
  - WHEN testing token type classification
    - [PASS] THEN it should classify all specified delimiters correctly
    - [PASS] THEN it should correctly classify words and delimiters
