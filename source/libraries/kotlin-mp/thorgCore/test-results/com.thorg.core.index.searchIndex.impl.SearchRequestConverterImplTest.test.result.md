---
spec: "com.thorg.core.index.searchIndex.impl.SearchRequestConverterImplTest"
status: PASSED
total: 27
passed: 27
failed: 0
skipped: 0
---

- SearchRequestConverter
  - convertLookupRequest
    - [PASS] should convert *test to [*test*] ())
    - [PASS] should convert *test*test to [*test*test*] ())
    - [PASS] should convert *test*test* to [*test*test*] ())
    - [PASS] should convert AAA BBB CCC to [*aaa*, *bbb*, *ccc*] (Multi-string with all upper-case letters))
    - [PASS] should convert Ab*Cd ^eF*gh iJ*kL$ to [*ab*cd*, ef*gh*, *ij*kl] (Multi-string with some upper-case letters))
    - [PASS] should convert ^test* to [test*] ())
    - [PASS] should convert ab*cd ^ef*gh ij*kl$ to [*ab*cd*, ef*gh*, *ij*kl] (Multi string, with multi spaces.))
    - [PASS] should convert test to [*test*] ())
    - [PASS] should convert test$ to [*test] ())
    - [PASS] should convert test* to [*test*] ())
    - [PASS] should convert test*test to [*test*test*] ())
    - [PASS] should convert test*test* to [*test*test*] ())
    - [PASS] should convert test*test*test to [*test*test*test*] ())
    - [PASS] should convert test.* to [*test.*] ())
  - convertToSimpleSearchRequest
    - [PASS] fuzziness pass through
    - simple search request string conversion
      - [PASS] (1) Should convert ab bc to [ab, bc] ())
      - [PASS] (1) Should convert test to [test] ())
      - [PASS] (2) Should convert ab bc to [ab, bc] ())
      - [PASS] (2) Should convert test to [test] ())
      - [PASS] (3) Should convert test to [test] ())
      - [PASS] (4) Should convert test to [test] ())
      - [PASS] Should convert "a b c to [a b c] (Missing end quote, one string))
      - [PASS] Should convert "a b" "b c to [a b, b c] (Missing end quote, two strings))
      - [PASS] Should convert "a b" "b c" to [a b, b c] ())
      - [PASS] Should convert "a b" bc to [a b, bc] ())
      - [PASS] Should convert ab bc to [ab, bc] ())
      - [PASS] Should convert test to [test] ())
