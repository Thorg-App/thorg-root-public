package com.thorg.core.orchestration.file

import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.file.watcher.FileWatcher
import com.asgard.test.mock.Mocker.Companion.clearMocks
import com.asgard.test.mock.Mocker.Companion.coEvery
import com.asgard.test.mock.Mocker.Companion.coVerify
import com.asgard.test.mock.Mocker.Companion.every
import com.asgard.test.mock.Mocker.Companion.mock
import com.asgard.test.mock.Mocker.Companion.slot
import com.asgard.test.mock.Mocker.Companion.spy
import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Vault
import com.thorg.core.exception.VaultAlreadyBeingWatchedException
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.file.impl.FileChangeEventEmitterImpl
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

fun main(args: Array<String>) {
  AsgardKoTestRunner.run(FileChangeEventEmitterTest::class)
}

class FileChangeEventEmitterTest :
  AsgardDescribeSpec({

    val mockFileWatcher = mock<FileWatcher>()

    val mockEventSystem = mock<EventSystem>()

    lateinit var emitterUnderTest: FileChangeEventEmitterImpl

    val vaultA = mock<Vault>()
    val vaultB = mock<Vault>()
    val conflictingVault = mock<Vault>()

    val directoryA = directory("test/vaultA")
    val directoryB = directory("test/vaultB")

    every { vaultA.directory } returns directoryA

    every { vaultB.directory } returns directoryB

    every { conflictingVault.directory } returns directoryA

    beforeEach {
      emitterUnderTest =
        spy(
          FileChangeEventEmitterImpl(
            fileWatcher = mockFileWatcher,
            eventSystem = mockEventSystem,
            outFactory = outFactory,
          ),
        )
      clearMocks(mockFileWatcher)
      coEvery { mockFileWatcher.addToWatchedDirectories(any()) } returns Unit
      coEvery { mockFileWatcher.removeFromWatchedDirectories(any()) } returns Unit
    }

    xdescribe("addVaults") {

      it("adds requested vaults to the file watcher when two are added to empty watcher") {
        emitterUnderTest.addVaults(vaultA, vaultB)

        val directoriesSlot = slot<List<Directory>>()

        coVerify({ mockFileWatcher.addToWatchedDirectories(capture(directoriesSlot)) })

        directoriesSlot.captured.size shouldBe 2
        directoriesSlot.captured.contains(directoryA) shouldBe true
        directoriesSlot.captured.contains(directoryB) shouldBe true
      }

      it("adds each vault to watcher only once when added in separate calls") {

        val captureSlots = mutableListOf<List<Directory>>()

        emitterUnderTest.addVaults(vaultA)
        emitterUnderTest.addVaults(vaultB)

        coVerify({ mockFileWatcher.addToWatchedDirectories(capture(captureSlots)) }, 2)

        captureSlots[0].size shouldBe 1
        captureSlots[0].contains(directoryA) shouldBe true

        captureSlots[1].size shouldBe 1
        captureSlots[1].contains(directoryB) shouldBe true
      }

      it("attempting to add the same vault twice throws exception") {
        emitterUnderTest.addVaults(vaultA)
        shouldThrow<VaultAlreadyBeingWatchedException> {
          emitterUnderTest.addVaults(conflictingVault)
        }
      }

      xit("adding the same vault twice in separate threads throws exception") {
        // TODO: Ask chatGPT how to set this up to run addVaults, block the thread,
        // then call addVaults on a different thread
      }
    }

    xdescribe("removeVaults") {
      it("removes directories as expected from file watcher") {
        emitterUnderTest.addVaults(vaultA, vaultB)
        emitterUnderTest.removeVaults(vaultA, vaultB)

        val directoriesSlot = slot<List<Directory>>()

        coVerify({ mockFileWatcher.removeFromWatchedDirectories(capture(directoriesSlot)) })

        directoriesSlot.captured.size shouldBe 2
        directoriesSlot.captured.contains(directoryA) shouldBe true
        directoriesSlot.captured.contains(directoryB) shouldBe true
      }

      it("completes execution if a request vault is not currently watched") {
        emitterUnderTest.removeVaults(vaultA)

        val directoriesSlot = slot<List<Directory>>()

        coVerify({ mockFileWatcher.removeFromWatchedDirectories(capture(directoriesSlot)) })

        directoriesSlot.captured.size shouldBe 1
        directoriesSlot.captured.contains(directoryA) shouldBe true
      }

      it("if a vault is added in one thread, and removed in another, the vault is not watched") {
        // TODO Ask chatGPT for threading help
      }

      it("if a vault if removed in one thread, and then added in another, the vault is watched") {
        // TODO Ask chatGPT for threading help
      }
    }
  })
