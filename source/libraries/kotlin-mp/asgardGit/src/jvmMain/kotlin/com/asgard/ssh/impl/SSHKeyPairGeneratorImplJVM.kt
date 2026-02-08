package com.asgard.ssh.impl

import com.asgard.ssh.PlainKeyPair
import com.asgard.ssh.PrivateKeyContent
import com.asgard.ssh.PublicKeyContent
import com.asgard.ssh.SSHKeyPairGenerator
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.openssl.jcajce.JcaPEMWriter
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.StringWriter
import java.security.*
import java.security.interfaces.RSAPublicKey
import java.util.*

actual class SSHKeyPairGeneratorImpl actual constructor() : SSHKeyPairGenerator {
  private val generator: KeyPairGenerator = initializeKeyPairGenerator()

  actual override fun generateGithubCompatibleKeyPair(): PlainKeyPair {
    val keyPair = generator.generateKeyPair()

    return PlainKeyPair(
      PublicKeyContent(toOpenSSHFormatCompatibleString(keyPair.public as RSAPublicKey)),
      PrivateKeyContent(toString(keyPair.private)),
    )
  }

  companion object {
    private fun initializeKeyPairGenerator(): KeyPairGenerator {
      Security.addProvider(BouncyCastleProvider())

      val generator = KeyPairGenerator.getInstance("RSA")
      generator.initialize(2048, SecureRandom())
      return generator
    }

    private fun toString(privateKey: PrivateKey): String {
      val stringWriter = StringWriter()
      JcaPEMWriter(stringWriter).use { pemWriter -> pemWriter.writeObject(privateKey) }
      return stringWriter.toString()
    }

    /** Places like GITHUB require the key to be formatted in 'OPENSSH' format.  */
    private fun toOpenSSHFormatCompatibleString(publicKey: RSAPublicKey): String {
      val byteOutStream = ByteArrayOutputStream()
      val outStream = DataOutputStream(byteOutStream)
      outStream.writeInt("ssh-rsa".toByteArray().size)
      outStream.write("ssh-rsa".toByteArray())
      outStream.writeInt(publicKey.publicExponent.toByteArray().size)
      outStream.write(publicKey.publicExponent.toByteArray())
      outStream.writeInt(publicKey.modulus.toByteArray().size)
      outStream.write(publicKey.modulus.toByteArray())
      val publicKeyString = Base64.getEncoder().encodeToString(byteOutStream.toByteArray())
      println("THORG PUBLIC KEY STRING: $publicKeyString")
      return "ssh-rsa $publicKeyString"
    }
  }
}
