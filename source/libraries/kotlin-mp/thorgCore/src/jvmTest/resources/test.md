---
id: v39ros7fs0llk7r17iss4xt
title: integration-test
desc: ''
updated: 1702146394803
created: 1702146374647
---

Example usage:

```kotlin
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.testsetup.ThorgDescribeSpec
import io.kotest.matchers.shouldBe

class EmptyClassForThorgGitToBuildTest : ThorgDescribeSpec({
    describe("hi-suite").config(enabledIf = { isIntegTestEnabled() }) {
        it("hi-1") {

        }

        it("hi-2"){

        }

        describe("hi inner describe"){
            it("hi-3"){

            }
        }
    }

})
```

[Merge request](https://gitlab.com/vintrin/thorg-root/-/merge_requests/222)
