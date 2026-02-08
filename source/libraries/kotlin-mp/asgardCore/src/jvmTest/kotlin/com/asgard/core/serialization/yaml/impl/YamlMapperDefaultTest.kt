package com.asgard.core.serialization.yaml.impl

import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException
import com.asgard.core.file.file
import com.asgard.core.serialization.yaml.InternalYamlList
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.InternalYamlNull
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.core.testTools.tmpFileYaml
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import org.yaml.snakeyaml.Yaml
import java.io.IOException
import kotlin.reflect.cast
import kotlin.test.assertNotNull

class YamlMapperDefaultTest :
  DescribeSpec({
    val yamlMapper: YamlMapper = yamlMapper() // change this to your actual implementation

    describe("toYamlString function") {
      it("should serialize valid map") {
        val testObject =
          InternalYamlMap(
            mapOf(
              InternalYamlLiteral("name") to InternalYamlLiteral("test"),
              InternalYamlLiteral("value") to InternalYamlLiteral("123"),
            ),
          )

        val yaml = yamlMapper.toYamlString(testObject)
        yaml shouldNotBe null
        // Numbers are serialized as numbers (unquoted) for Dendron frontmatter compatibility
        // No trailing newline - callers add their own as needed
        yaml shouldBe "name: test\nvalue: 123"
      }

      it("should serialize & deserialize list of values") {
        val testObject =
          InternalYamlMap(
            mapOf(
              InternalYamlLiteral("name") to InternalYamlLiteral("test"),
              InternalYamlLiteral("values") to
                InternalYamlList(
                  listOf(InternalYamlLiteral("1"), InternalYamlLiteral("2"), InternalYamlLiteral("3")),
                ),
            ),
          )

        val yaml = yamlMapper.toYamlString(testObject)
        yaml shouldNotBe null
        // Numbers are serialized as numbers (unquoted) for Dendron frontmatter compatibility
        // No trailing newline - callers add their own as needed
        yaml shouldBe "name: test\nvalues:\n- 1\n- 2\n- 3"

        val deserializedMap = yamlMapper.fromYamlString(yaml)
        (deserializedMap.value[InternalYamlLiteral("name")] as InternalYamlLiteral).value shouldBe "test"
        val deserializedList = deserializedMap.value[InternalYamlLiteral("values")] as InternalYamlList
        deserializedList.value shouldBe
          listOf(InternalYamlLiteral("1"), InternalYamlLiteral("2"), InternalYamlLiteral("3"))
      }

      it("WHEN serialization throws THEN rethrow as Asgard Exception") {

        val yamlMock = mockk<Yaml>(relaxed = true)

        // make mock throw
        every { yamlMock.dump(any<Any>()) } throws IOException("Failed to convert object to YAML")
        val yamlMapper = YamlMapperDefault { yamlMock }

        val exception =
          shouldThrow<NonRetryableException> {
            yamlMapper.toYamlString(
              InternalYamlMap(
                mapOf(InternalYamlLiteral("name") to InternalYamlLiteral("test")),
              ),
            )
          }
        exception.message shouldContain "Failed to convert object to YAML"
      }

      it("should trim trailing Windows line endings (CRLF)") {
        val yamlMock = mockk<Yaml>(relaxed = true)
        // Mock returning YAML with Windows line endings
        every { yamlMock.dump(any<Any>()) } returns "name: test\r\n"

        val yamlMapperWithMock = YamlMapperDefault { yamlMock }
        val testObject =
          InternalYamlMap(
            mapOf(InternalYamlLiteral("name") to InternalYamlLiteral("test")),
          )

        val yaml = yamlMapperWithMock.toYamlString(testObject)
        yaml shouldBe "name: test"
      }

      it("should trim multiple trailing Windows line endings") {
        val yamlMock = mockk<Yaml>(relaxed = true)
        // Mock returning YAML with multiple trailing CRLF sequences
        every { yamlMock.dump(any<Any>()) } returns "name: test\r\n\r\n"

        val yamlMapperWithMock = YamlMapperDefault { yamlMock }
        val testObject =
          InternalYamlMap(
            mapOf(InternalYamlLiteral("name") to InternalYamlLiteral("test")),
          )

        val yaml = yamlMapperWithMock.toYamlString(testObject)
        yaml shouldBe "name: test"
      }
    }

    describe("fromYamlString") {
      it("should deserialize a YAML string to a map") {
        val yaml =
          """
          name: test
          value: 123
          """.trimIndent()

        val testMap = yamlMapper.fromYamlString(yaml)
        (testMap.value[InternalYamlLiteral("name")] as InternalYamlLiteral).value shouldBe "test"
        (testMap.value[InternalYamlLiteral("value")] as InternalYamlLiteral).value shouldBe "123"
      }

      it("should deserialize YAML that has colon in it") {
        val yaml =
          """
workspace:
    vaults:
        -
            fsPath: dependencies/github.com/djradon/public-notes
            remote:
                type: git
                url: git@github.com:djradon/public-notes.git
            name: public-notes
          """.trimIndent()

        val testMap = yamlMapper.fromYamlString(yaml)
      }

      it("should deserialize YAML with list") {
        val yaml =
          """
          name: test
          values:
            - 1
            - 2
            - 3
          """.trimIndent()

        val testMap = yamlMapper.fromYamlString(yaml)
        (testMap.value[InternalYamlLiteral("name")] as InternalYamlLiteral).value shouldBe "test"
        val list = testMap.value[InternalYamlLiteral("values")] as InternalYamlList
        list.value shouldBe listOf(InternalYamlLiteral("1"), InternalYamlLiteral("2"), InternalYamlLiteral("3"))
      }

      it("should deserialize YAML that has list of lists of values") {
        val yaml =
          """
          name: test
          values:
            - 
              - 1
              - 2
              - 3
            - [4,5,6]
            - [7,8,9]
          """.trimIndent()

        val testMap = yamlMapper.fromYamlString(yaml)
        (testMap.value[InternalYamlLiteral("name")] as InternalYamlLiteral).value shouldBe "test"
        val outerList = testMap.value[InternalYamlLiteral("values")] as InternalYamlList
        outerList.value.size shouldBe 3
        val expectedInnerList1 =
          InternalYamlList(listOf(InternalYamlLiteral("1"), InternalYamlLiteral("2"), InternalYamlLiteral("3")))
        val expectedInnerList2 =
          InternalYamlList(listOf(InternalYamlLiteral("4"), InternalYamlLiteral("5"), InternalYamlLiteral("6")))
        val expectedInnerList3 =
          InternalYamlList(listOf(InternalYamlLiteral("7"), InternalYamlLiteral("8"), InternalYamlLiteral("9")))

        // Cast inner elements to InternalYamlList for comparison
        val actualInnerList1 = InternalYamlList::class.cast(outerList.value[0])
        val actualInnerList2 = InternalYamlList::class.cast(outerList.value[1])
        val actualInnerList3 = InternalYamlList::class.cast(outerList.value[2])

        actualInnerList1 shouldBe expectedInnerList1
        actualInnerList2 shouldBe expectedInnerList2
        actualInnerList3 shouldBe expectedInnerList3
      }

      it("should parse when yaml has empty string") {
        val yaml =
          """
          name: test
          value: ''
          """.trimIndent()

        val testMap = yamlMapper.fromYamlString(yaml)
        (testMap.value[InternalYamlLiteral("name")] as InternalYamlLiteral).value shouldBe "test"
        (testMap.value[InternalYamlLiteral("value")] as InternalYamlLiteral).value shouldBe ""
      }

      it("should throw a NonRetryableException when YAML string is not valid") {
        val invalidYaml =
          """
          not a valid yaml
          """.trimIndent()
        shouldThrow<NonRetryableException> {
          yamlMapper.fromYamlString(invalidYaml)
        }
      }

      it("should throw a NonRetryableException when YAML string is not valid") {
        val invalidYaml =
          """
          notValidYaml
          """.trimIndent()
        shouldThrow<NonRetryableException> {
          yamlMapper.fromYamlString(invalidYaml)
        }
      }

      it("should throw when formatting is off") {
        val yaml = """
name: test
 value: 123
            """

        shouldThrow<NonRetryableException> {
          yamlMapper.fromYamlString(yaml)
        }
      }

      it("should parse null when value is missing") {
        val yaml =
          """
          name:
          """.trimIndent()

        // SnakeYAML treats missing values as null, which is valid YAML
        val testMap = yamlMapper.fromYamlString(yaml)
        testMap.value[InternalYamlLiteral("name")] shouldBe InternalYamlNull
      }

      it("should throw when YAML string is empty") {
        val emptyYaml = ""
        shouldThrow<NonRetryableException> {
          yamlMapper.fromYamlString(emptyYaml)
        }
      }
    }

    describe("fromYamlFile() test") {

      it("when valid YAML containing file") {
        val file = tmpFileYaml()
        file.writeText(
          """
          simple_string: string-val
          simple_value: 123
          """.trimIndent(),
        )

        val yamlFile = yamlMapper.fromYamlFile(file)

        assertNotNull(yamlFile)

        (yamlFile.getOrThrow("simple_string") as InternalYamlLiteral).value shouldBe "string-val"
      }

      it("when invalid YAML containing file") {
        val file = tmpFileYaml()
        file.writeText(
          """
          simple_string string-val
          simple_value: 123
          """.trimIndent(),
        )

        val exception =
          shouldThrow<NonRetryableException> {
            yamlMapper.fromYamlFile(file)
          }

        exception.values.filter { it.valType == ValType.FILE }[0].value shouldBe file
      }
    }
  })
