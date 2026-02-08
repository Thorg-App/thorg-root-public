package com.asgard.core.testTools.ssh

import com.asgard.core.AsgardConstants.Emojis
import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.file.dev_only.DevPaths
import com.asgard.core.testTools.out.CommonTestFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.net.Socket

class SSHServerIsNotRunningException(
  message: String,
) : AsgardVerifyException(message)

class SSHServerDoesNotHaveExpectedAuthKeyException(
  message: String,
) : AsgardVerifyException(message)

/**
 * [SSHServerValidator](thorg://notes/aw7gtjpc4lpab4hua5mabdg)
 *
 * Checks that SSH local server is running and is configured as expected.
 * This is most applicable for GIT related tests.
 *
 * Use: [[SSHServerValidator.validateOrThrow]]
 *
 * Related documentation:
 * - [SSH Server Setup on Mac](http://www.glassthought.com/notes/0j2yu4gl1fcc03nmqlgq8fq)
 * - [Setup Local GIT SSH Server on Mac](http://www.glassthought.com/notes/ulw9ti13qcwnwjy5vbah4ua)
 * */
// [SSHServerValidator](thorg://notes/aw7gtjpc4lpab4hua5mabdg)
class SSHServerValidator private constructor() {
  companion object {
    /** If it's validated to be running we will quickly exit out. */
    private var isValidated = false
    private const val SSH_PORT = 22

    private val out = CommonTestFactory.outFactory().getOutForClass(SSHServerValidator::class)

    private data class IsRunningValidationResult(
      val isSSHServerRunning: Boolean,
      val message: String,
    )

    private const val RUNNING_MESSAGE =
      "SSH server is running. (For related setup info refer to [SSH Server Setup on Mac](http://www.glassthought.com/notes/0j2yu4gl1fcc03nmqlgq8fq))"

    suspend fun validateOrThrow() {
      if (isValidated) {
        return
      }

      validateSSHServerIsRunning()
      validatePublicKeyAddedToAuthKeys()

      out.info("Passed the GIT SSH Server for tests validation, ${Emojis.THUMB_UP}")

      isValidated = true
    }

    private fun validateSSHServerIsRunning() {
      val isRunningValidationResult = getRunningValidationResult()

      if (!isRunningValidationResult.isSSHServerRunning) {
        throw SSHServerIsNotRunningException(isRunningValidationResult.message)
      }
    }

    private suspend fun validatePublicKeyAddedToAuthKeys() {
      val authorizedKeysPath =
        DevPaths.home().resolveStrictlyPrefixed(".ssh").resolveStrictlyPrefixed("authorized_keys")
      val publicKeyFile = DevPaths.sshPublicKey()

      if (!publicKeyFile.exists()) {
        throw SSHServerDoesNotHaveExpectedAuthKeyException(
          "Expected public key file does not exist. Expected path: $publicKeyFile. The private key file of this public key is used by 'NonMobileDefaultSSHKeyKeyPathProvider' class. For context refer to [Setup Local GIT SSH Server on Mac](http://www.glassthought.com/notes/ulw9ti13qcwnwjy5vbah4ua)",
        )
      }

      if (!DevPaths.sshPrivateKey().exists()) {
        throw SSHServerDoesNotHaveExpectedAuthKeyException(
          "Expected private key file does not exist. Expected path: ${DevPaths.sshPrivateKey()} This is used by 'NonMobileDefaultSSHKeyKeyPathProvider' class. For context refer to [Setup Local GIT SSH Server on Mac](http://www.glassthought.com/notes/ulw9ti13qcwnwjy5vbah4ua)",
        )
      }

      if (!authorizedKeysPath.exists()) {
        throw SSHServerDoesNotHaveExpectedAuthKeyException(
          "Expected authorized_keys file does not exist. Expected path: $authorizedKeysPath. Refer to [Setup Local GIT SSH Server on Mac](http://www.glassthought.com/notes/ulw9ti13qcwnwjy5vbah4ua) for context.",
        )
      }

      if (!authorizedKeysPath.toFile().readText().contains(publicKeyFile.toFile().readText())) {
        throw SSHServerDoesNotHaveExpectedAuthKeyException(
          "Expected public key ($publicKeyFile) content is not added to authorized_keys file. Expected public key content: ${
            publicKeyFile.toFile().readText()
          }. Is not found in authorized keys file: $authorizedKeysPath. Refer to [Setup Local GIT SSH Server on Mac](http://www.glassthought.com/notes/ulw9ti13qcwnwjy5vbah4ua) for context.",
        )
      }

      out.info("Found the expected $publicKeyFile contents in $authorizedKeysPath.")
    }

    private val getRunningValidationResultMutex = Mutex()

    private fun getRunningValidationResult(): IsRunningValidationResult {
      return runBlocking {
        getRunningValidationResultMutex.withLock {
          if (isValidated) {
            return@runBlocking IsRunningValidationResult(true, RUNNING_MESSAGE)
          }

          val result = checkIfServerIsRunning()

          if (result.isSSHServerRunning) {
            out.info(result.toString())
          } else {
            out.error(result.toString())
          }

          return@runBlocking result
        }
      }
    }

    private fun checkIfServerIsRunning() =
      try {
        Socket("localhost", SSH_PORT).use {
          IsRunningValidationResult(true, RUNNING_MESSAGE)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val message =
          "SSH server is not running ${Emojis.RED_CROSS_MARK}. Error: ${e.message}. Look at [SSH Server Setup on Mac](http://www.glassthought.com/notes/0j2yu4gl1fcc03nmqlgq8fq) for setup of SSH server. Mainly the command that you need to run on MAC should be 'sudo systemsetup -setremotelogin on'"
        IsRunningValidationResult(false, message)
      }
  }
}
