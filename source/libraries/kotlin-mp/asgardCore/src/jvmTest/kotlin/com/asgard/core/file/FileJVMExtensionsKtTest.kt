package com.asgard.core.file

import com.asgard.AsgardEnvironment
import com.asgard.core.file.impl.FilePathFactory
import com.asgard.core.testTools.getTmpDirRootCanonical
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.nio.file.Paths
import kotlin.io.path.absolutePathString

class FileJVMExtensionsKtTest :
  DescribeSpec({

    describe("toJavaFile()") {
      it("should return a Java File") {
        val file = file(FilePathFactory.createPath(getTmpDirRootCanonical(), "a.txt"))

        val javaFile = file.toJavaFile()

        javaFile shouldNotBe null

        javaFile.path shouldBe Paths.get(getTmpDirRootCanonical(), "a.txt").absolutePathString()
      }
    }
  })
