package com.asgard.ssh

import com.asgard.core.file.file
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.processRunner.impl.ProcessRunnerImpl
import com.asgard.ssh.impl.SSHKeyPairGeneratorImpl
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@OptIn(ExperimentalKotest::class)
class SSHKeyPairGeneratorImplUnixyIntegTest :
  AsgardDescribeSpec({

    describe("SSHKeyPairGeneratorImplUnixyIntegTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Unixy,
      ),
    ) {

      val generator = SSHKeyPairGeneratorImpl()

      describe("generateGithubCompatibleKeyPair tests") {
        it("WHEN two keys are generated THEN they should be different") {
          val key1 = generator.generateGithubCompatibleKeyPair()
          val key2 = generator.generateGithubCompatibleKeyPair()

          key1.publicKeyContent shouldNotBe key2.publicKeyContent
          key1.privateKeyContent shouldNotBe key2.privateKeyContent
        }

        describe("WHEN key is generated") {
          val key = generator.generateGithubCompatibleKeyPair()
          it("THEN public key should not be empty") {
            key.publicKeyContent.keyString shouldNotBe ""
          }
          it("THEN private key should not be empty") {
            key.privateKeyContent.keyString shouldNotBe ""
          }
          it("THEN public key should not be equal to private key") {
            key.publicKeyContent.keyString shouldNotBe key.privateKeyContent.keyString
          }
          it("THEN public key should start with ssh-rsa") {
            key.publicKeyContent.keyString.startsWith("ssh-rsa") shouldNotBe false
          }

          it(
            "THEN command line tool 'ssh-keygen' generated public key should match up with our java generated public key (from the same private key)",
          ) {
            val privateKeyFileLocation = "/tmp/test_private_key"

            file(privateKeyFileLocation).writeText(key.privateKeyContent.keyString)

            val shellRunner = ProcessRunnerImpl(outFactory)

            // private key file is required to have more locked down permissions for ssh-keygen
            // tool to be happy, Then what is created by default with File.write().
            // We are writing this out to a file just for the test hence we will modify
            // the permissions within this test as well.
            shellRunner.runProcess("chmod", "600", privateKeyFileLocation)

            val publicKeyGeneratedFromPrivateKeyByCLI =
              shellRunner
                .runProcess(
                  "ssh-keygen",
                  "-y",
                  "-f",
                  privateKeyFileLocation,
                ).removeSuffix("\n")

            key.publicKeyContent.keyString shouldBe publicKeyGeneratedFromPrivateKeyByCLI
          }
        }
      }
    }
  })
