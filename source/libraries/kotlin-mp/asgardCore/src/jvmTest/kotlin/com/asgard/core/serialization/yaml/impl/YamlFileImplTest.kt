package com.asgard.core.serialization.yaml.impl

import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.FileExtension
import com.asgard.core.file.file
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.core.testTools.tmpFile
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class YamlFileImplTest :
  DescribeSpec({
    val yamlMapper: YamlMapper = yamlMapper() // change this to your actual implementation

    describe("getOrThrow") {
      describe("GIVEN parsed file") {
        val file = tmpFile(FileExtension.YAML)
        file.writeText(
          """
          simple_string: string-val
          simple_value: 123
          nested_val_1:
              nested_val_2:
                  nested_val_3: 111
          """.trimIndent(),
        )

        val yamlFile = yamlMapper.fromYamlFile(file)

        it("get simple value") {
          yamlFile.getOrThrow("simple_value") shouldBe InternalYamlLiteral("123")
        }

        it("get nested value") {
          yamlFile.getOrThrow(
            "nested_val_1",
            "nested_val_2",
            "nested_val_3",
          ) shouldBe InternalYamlLiteral("111")
        }

        it("get simple string") {
          yamlFile.getOrThrow("simple_string") shouldBe InternalYamlLiteral("string-val")
        }

        it("throw when path not found: key does not exist") {
          val exception =
            shouldThrow<AsgardBaseException> {
              yamlFile.getOrThrow("nested_val_1", "not_there")
            }

          val pathValue = exception.values.filter { it.valType == ValType.PATH_IN_YAML }.first()

          // cast to list
          (pathValue.value as List<String>) shouldBe listOf("nested_val_1", "not_there")
        }

        it("throw when path is empty") {
          val exception =
            shouldThrow<AsgardBaseException> {
              yamlFile.getOrThrow()
            }

          val pathValue = exception.values.filter { it.valType == ValType.PATH_IN_YAML }.first()

          // cast to list
          (pathValue.value as List<String>) shouldBe listOf()
        }
      }
    }
  })
