package com.thorg.core.data.core

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.testutil.TF
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class FrontMatterAnchorPointTest :
  AsgardDescribeSpec({

    describe("FrontMatter.getSingleAnchorPointOrNull") {
      it("WHEN basic anchor point") {
        val frontMatter =
          createFrontMatter(
            """
              ap: basic-anchor-val
            """,
          )

        frontMatter.getSingleAnchorPointOrNull() shouldBe "basic-anchor-val"
      }

      it("WHEN map THEN return value that is alphabetically first key testing with 'a'") {
        val frontMatter =
          createFrontMatter(
            """
              ap:
                key2: key2-val2
                a_key1: a_key1-val
            """,
          )

        frontMatter.getSingleAnchorPointOrNull() shouldNotBe null
        frontMatter.getSingleAnchorPointOrNull() shouldBe "a_key1-val"
      }

      it("WHEN map THEN return value that is alphabetically first key testing with '_'") {
        val frontMatter =
          createFrontMatter(
            """
              ap:
                key2: key2-val2
                a_key1: a_key1-val
                _key3: _key3-val3
            """,
          )

        frontMatter.getSingleAnchorPointOrNull() shouldNotBe null
        frontMatter.getSingleAnchorPointOrNull() shouldBe "_key3-val3"
      }
    }
  })

private fun createFrontMatter(frontmatterRaw: String): FrontMatter =
  FrontMatter(
    TF.yamlMapper.fromYamlString(
      frontmatterRaw.trimIndent(),
    ),
  )
