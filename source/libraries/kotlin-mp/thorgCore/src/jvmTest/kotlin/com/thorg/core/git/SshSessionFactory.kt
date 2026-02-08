package com.thorg.core.git

import com.asgard.core.file.impl.filePath
import com.asgard.core.util.UUIDFactoryJVM
import com.asgard.git.internal.OutJSchLogger
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.thorg.core.testutil.TF
import kotlinx.coroutines.CancellationException
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.transport.JschConfigSessionFactory
import org.eclipse.jgit.transport.OpenSshConfig
import org.eclipse.jgit.util.FS
import java.io.File

object SshSessionFactory : JschConfigSessionFactory() {
  override fun configure(
    host: OpenSshConfig.Host?,
    session: Session?,
  ) {
    session?.setConfig("StrictHostKeyChecking", "no")
  }

  override fun createDefaultJSch(fs: FS?): JSch {
    val jsch = super.createDefaultJSch(fs)

    // Load the SSH key
    val userHome = System.getProperty("user.home")
    val sshKeyPath = filePath(userHome).resolveStrictlyPrefixed(filePath(".ssh", "id_rsa")).absoluteNormalizedPathStr
    jsch.addIdentity(sshKeyPath)

    // Enable SSH logging
    JSch.setLogger(OutJSchLogger(TF.outFactory.getOutForClass(SshSessionFactory::class)))

    return jsch
  }
}

fun cloneRepository(
  repoUrl: String,
  cloneDirectory: String,
) {
  try {
    Git
      .cloneRepository()
      .setURI(repoUrl)
      .setDirectory(File(cloneDirectory))
      .setTransportConfigCallback { transport ->
        (transport as? org.eclipse.jgit.transport.SshTransport)?.sshSessionFactory = SshSessionFactory
      }.call()
    println("Repository cloned successfully.")
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    e.printStackTrace()
  }
}
