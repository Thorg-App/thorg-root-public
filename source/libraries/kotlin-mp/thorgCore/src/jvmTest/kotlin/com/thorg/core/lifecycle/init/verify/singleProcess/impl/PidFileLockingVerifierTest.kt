package com.thorg.core.lifecycle.init.verify.singleProcess.impl

import com.asgard.core.exception.surface.AsgardFileLockAlreadyHeldException
import com.asgard.core.file.impl.filePath
import com.asgard.core.file.lock.PidWritingProcessFileLock
import com.asgard.test.mock.Mocker.Companion.mockRelaxed
import com.asgard.test.mock.coEveryImpl
import com.asgard.test.mock.coVerifyImpl
import com.asgard.test.mock.everyImpl
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.exception.PidFileAlreadyHeldByAnotherProcess
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.impl.PidFileLockingVerifier
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

class PidFileLockingVerifierTest :
  AsgardDescribeSpec({

    describe("PidFileLockingVerifier") {

      describe("GIVEN a PidFileLockingVerifier") {
        val mockLock = mockRelaxed<PidWritingProcessFileLock>()
        val verifier = PidFileLockingVerifier(mockLock)

        describe("WHEN verifyRecordSideEffects is called and lock acquisition succeeds") {
          everyImpl { mockLock.isHeld } returns true

          it("THEN should acquire the lock successfully") {
            verifier.verifyRecordSideEffects()

            coVerifyImpl({ mockLock.acquire() }, times = 1)
          }

          it("THEN hasVerified should return true") {
            verifier.hasVerified shouldBe true
          }
        }

        describe("WHEN verifyRecordSideEffects is called and lock acquisition fails") {
          val failingMock = mockRelaxed<PidWritingProcessFileLock>()
          val failingVerifier = PidFileLockingVerifier(failingMock)
          val lockException = AsgardFileLockAlreadyHeldException(filePath("tmp", "test.lock"))

          coEveryImpl { failingMock.acquire() } throws lockException
          everyImpl { failingMock.isHeld } returns false

          it("THEN should throw PidFileAlreadyHeldByAnotherProcess") {
            shouldThrow<PidFileAlreadyHeldByAnotherProcess> {
              failingVerifier.verifyRecordSideEffects()
            }
          }

          it("THEN hasVerified should return false") {
            failingVerifier.hasVerified shouldBe false
          }
        }
      }

      describe("GIVEN hasVerified property") {
        it("THEN should delegate to pidWritingProcessFileLock.isHeld") {
          val mockLock = mockRelaxed<PidWritingProcessFileLock>()
          everyImpl { mockLock.isHeld } returns false
          val verifier = PidFileLockingVerifier(mockLock)

          verifier.hasVerified shouldBe false

          everyImpl { mockLock.isHeld } returns true
          verifier.hasVerified shouldBe true
        }
      }

      describe("GIVEN close is called") {
        it("THEN should delegate to pidWritingProcessFileLock.close") {
          val mockLock = mockRelaxed<PidWritingProcessFileLock>()
          val verifier = PidFileLockingVerifier(mockLock)

          verifier.close()

          coVerifyImpl({ mockLock.close() }, times = 1)
        }
      }
    }
  })
