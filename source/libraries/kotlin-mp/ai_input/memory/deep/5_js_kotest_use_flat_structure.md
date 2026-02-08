---
desc: "For Kotlin tests with **Javascript target** use StringSpec flat test structure."
---

### Placement
- Tests should be placed within `commonTest`.

### [Kotest JS: does NOT support nested tests ⚠️ ->  Use flat StringSpec ✅](thorg://notes/xarnujw1n9wca0bo5dsevp5)

Example can be found at: `${THORG_KOTLIN_MP_ROOT:?}/asgardCoreShared/src/commonTest/kotlin/com/asgard/SampleClassTest.kt`

Since we cannot use nested tests to keep tests focused we will split up tests for a single class into multiple test classes.

```kt
@Suppress("ClassName")
class SampleClass__method1__Test : StringSpec({

  "method1 SHOULD ..." {
    val sum = 2 + 2
    sum shouldBe 4
  }

  "some other test name..." {
    val product = 3 * 3
    product shouldBe 9
  }
})

@Suppress("ClassName")
class SampleClass__method2__Test : StringSpec({

  "testing xyz" {
    "xyz" shouldBe "xyz"
  }

  "testing abc" {
    "abc" shouldBe "abc"
  }
})
```

