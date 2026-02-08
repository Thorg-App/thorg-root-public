package com.asgard.git.internal

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import org.eclipse.jgit.transport.RemoteRefUpdate

class JGitStatusUtilTest :
  DescribeSpec({
    describe("GIVEN a successful status") {
      val status = RemoteRefUpdate.Status.OK

      it("THEN it should be successful") {
        JGitStatusUtil.isSuccessfulStatus(status) shouldBe true
      }
    }

    describe("GIVEN an up to date status") {
      val status = RemoteRefUpdate.Status.UP_TO_DATE

      it("THEN it should be successful") {
        JGitStatusUtil.isSuccessfulStatus(status) shouldBe true
      }
    }
  })
