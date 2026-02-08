package com.asgard.ssh.impl

import com.asgard.ssh.PlainKeyPair
import com.asgard.ssh.SSHKeyPairGenerator

/**
 * See interface [SSHKeyPairGenerator] for documentation.
 */
expect class SSHKeyPairGeneratorImpl() : SSHKeyPairGenerator {
  override fun generateGithubCompatibleKeyPair(): PlainKeyPair
}
