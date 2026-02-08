package com.asgard.core.misc

import io.kotest.core.spec.style.DescribeSpec
import org.junit.jupiter.api.assertThrows

class TodoKtTest :
  DescribeSpec({

    describe("TODO_IOS_IMPL") {

      it("Should throw NotImplementedError") {

        assertThrows<NotImplementedError> {
          TODO_IOS_IMPL()
        }
      }
    }
  })
