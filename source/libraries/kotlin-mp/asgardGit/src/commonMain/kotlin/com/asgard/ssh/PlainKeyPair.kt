package com.asgard.ssh

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.util.verify

class PlainKeyPair(
  val publicKeyContent: PublicKeyContent,
  override val privateKeyContent: PrivateKeyContent,
) : IHavePrivateKeyContent {
  init {
    verify(!publicKeyContent.keyString.startsWith("/")) {
      MessageWithValues("Your private key content looks like a file path.")
    }
  }
}
