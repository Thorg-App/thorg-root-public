package com.thorg.core.index.searchIndex.impl

import com.asgard.core.testTools.tmpTestDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldNotBe

class IndexWriterFactoryTest :
  AsgardDescribeSpec({

    describe("WHEN getting an index writer") {

      val dir1 = tmpTestDir()
      val dir2 = tmpTestDir()

      val indexWriter1 = IndexWriterFactory.getInstance().getIndexWriter(dir1)
      val indexWriter2 = IndexWriterFactory.getInstance().getIndexWriter(dir2)

      it("should create different index writer per directory") {
        indexWriter1 shouldNotBe indexWriter2
      }
    }
  })
