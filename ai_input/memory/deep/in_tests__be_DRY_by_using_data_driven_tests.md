---
desc: In tests DRY by using data-driven tests to eliminate code duplication.
---

WHEN you have tests that are testing different data input outputs but the same logic

THEN use data-driven tests to avoid duplicating test logic for each data case.

For example in test you can simply for loop over test data and have `it` blocks inside the loop.

```kotlin
data class TestCase(val input: String, val expected: Int)

val testCases = listOf(
  TestCase("one", 1),
  TestCase("two", 2),
  TestCase("three", 3)
)
for (testCase in testCases) {
  it("converts ${testCase.input} to ${testCase.expected}") {
    val result = convertStringToInt(testCase.input)
    result shouldBe testCase.expected
  }
}
```

