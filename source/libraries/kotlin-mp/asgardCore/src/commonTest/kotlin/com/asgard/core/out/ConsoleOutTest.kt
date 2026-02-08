package com.asgard.core.out

import com.asgard.core.out.impl.console.impl.Color
import com.asgard.core.out.impl.console.impl.ConsoleOutputUtil
import io.kotest.core.spec.style.DescribeSpec

class ConsoleOutTest :
  DescribeSpec({

    describe("standard()") {
      describe("print") {
        it("should not recursively loop") {
          ConsoleOutputUtil.print("Hello World")
        }

        it("should not recursively loop with color") {
          ConsoleOutputUtil.print("Hello World", Color.GREEN)
        }
      }

      describe("println") {
        it("should not recursively loop") {
          ConsoleOutputUtil.println("Hello World")
        }

        it("should not recursively loop with color") {
          ConsoleOutputUtil.println("Hello World", Color.GREEN)
        }
      }
    }
  })
