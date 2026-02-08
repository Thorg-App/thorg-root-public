package com.asgard.ssh.impl

import com.asgard.core.file.FilePath
import com.asgard.core.file.encrypt.EncryptedReadWriter
import com.asgard.ssh.EncryptedKeyContentProvider
import com.asgard.ssh.NonMobileDefaultSSHKeyKeyPathProvider
import com.asgard.ssh.SSHKeyContentProviderFactory
import com.asgard.ssh.SSHKeyPathProvider

class SSHKeyContentProviderFactoryImpl : SSHKeyContentProviderFactory {
  override fun createSSHKeyContentProvider(
    privateKeyPath: FilePath,
    encryptedReadWriter: EncryptedReadWriter,
  ): EncryptedKeyContentProvider = SSHKeyPathProvider(privateKeyPath, encryptedReadWriter)

  override fun createSSHKeyContentProvider(): EncryptedKeyContentProvider = NonMobileDefaultSSHKeyKeyPathProvider()
}
