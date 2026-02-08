package com.asgard.core.encoding

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.core.shared.encoding.AsgardBase64UrlSpec
import io.kotest.matchers.shouldBe

class AsgardBase64UrlEncoderTest : AsgardDescribeSpec({

    describe("AsgardBase64UrlEncoder") {

        describe("encode") {
            for (vector in AsgardBase64UrlSpec.testVectors) {
                val input = vector[0]
                val expectedBase64Url = vector[1]
                it("encodes [${input}] to [${expectedBase64Url}]") {
                    // WHEN
                    val result = AsgardBase64UrlEncoder.encode(input)

                    // THEN
                    result shouldBe expectedBase64Url
                }
            }
        }

        describe("decode") {
            for (vector in AsgardBase64UrlSpec.testVectors) {
                val input = vector[0]
                val expectedBase64Url = vector[1]
                it("decodes [${expectedBase64Url}] back to [${input}]") {
                    // WHEN
                    val result = AsgardBase64UrlEncoder.decode(expectedBase64Url)

                    // THEN
                    result shouldBe input
                }
            }
        }

        describe("round-trip") {
            for (vector in AsgardBase64UrlSpec.testVectors) {
                val input = vector[0]
                it("round-trips [${input}]") {
                    // WHEN
                    val encoded = AsgardBase64UrlEncoder.encode(input)
                    val decoded = AsgardBase64UrlEncoder.decode(encoded)

                    // THEN
                    decoded shouldBe input
                }
            }
        }
    }
})
