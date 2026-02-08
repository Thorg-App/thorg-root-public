package com.asgard.core.testTools.out

import com.asgard.testTools.describe_spec.AsgardDescribeSpec

class ConsoleOutJVMTest :
  AsgardDescribeSpec({

    describe("printlnColored() tests") {
      it("should not throw when printing in color.") {
        // Manually verify that color is there in the console.
        consoleOut().printlnColored("test", ConsoleColor.BLUE)
      }
    }
  })
