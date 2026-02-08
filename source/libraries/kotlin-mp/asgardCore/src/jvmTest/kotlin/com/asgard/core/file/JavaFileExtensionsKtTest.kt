package com.asgard.core.file

import com.asgard.core.file.impl.FileImpl
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.beInstanceOf
import java.io.File as JavaFile

class JavaFileExtensionsKtTest :
  DescribeSpec({

    describe("JavaFileExtensionsKtTest") {
      it("toAsgardFile should create a FileImpl from a JavaFile") {

        val file = JavaFile("test.txt").toAsgardFile()

        file.name shouldBe "test.txt"
        file should beInstanceOf<FileImpl>()
      }
    }
  })
