package com.asgard.git.internal

import com.asgard.AsgardEnvironment
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.ssh.IHavePrivateKeyContent
import com.jcraft.jsch.JSch
import com.jcraft.jsch.JSchException
import com.jcraft.jsch.Session
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.transport.JschConfigSessionFactory
import org.eclipse.jgit.transport.OpenSshConfig
import org.eclipse.jgit.util.FS

class OutJSchLogger(
  val out: Out,
) : com.jcraft.jsch.Logger {
  override fun isEnabled(level: Int): Boolean {
    // TODO:
    //  [Logging Setting to Log Sensitive Values to a File](thorg://notes/k0e9m0iego1f6nv8ufu4afa)
    return false
  }

  override fun log(
    level: Int,
    message: String?,
  ) {
    runBlocking {
      out.log(
        toAsgardLogLevel(level),
        message ?: "No message provided",
      )
    }
  }

  private fun toAsgardLogLevel(jcraftLogLevel: Int): com.asgard.core.out.LogLevel {
        /*
         * package com.jcraft.jsch;
         * public interface Logger {
         *
         *   public final int DEBUG = 0;
         *   public final int INFO = 1;
         *   public final int WARN = 2;
         *   public final int ERROR = 3;
         *   public final int FATAL = 4; */
    return when (jcraftLogLevel) {
      0 -> com.asgard.core.out.LogLevel.DEBUG
      1 -> com.asgard.core.out.LogLevel.INFO
      2 -> com.asgard.core.out.LogLevel.WARN
      3 -> com.asgard.core.out.LogLevel.ERROR
      4 -> com.asgard.core.out.LogLevel.FATAL
      else -> com.asgard.core.out.LogLevel.ERROR
    }
  }
}

/**
 * Based off of implementation in h
 * https://dzone.com/articles/accessing-git-repos-with-java-using-ssh-keys
 *
 * TODO: this lives in Asgard should not be named Thorg.
 */
internal class ThorgJschConfigSessionFactory(
  private val privateKeyHolder: IHavePrivateKeyContent,
  private val outFactory: OutFactory,
) : JschConfigSessionFactory() {
  override fun configure(
    hc: OpenSshConfig.Host,
    session: Session,
  ) {
    session.setConfig("StrictHostKeyChecking", "no")
  }

  @Throws(JSchException::class)
  override fun createDefaultJSch(fs: FS): JSch {
    val jSch = super.createDefaultJSch(fs)

    // Had some trouble with getting the non default SSH key to work.
    //
    // Then noticed under debugger if the default registered SSH key is removed
    // then the non default SSH key works.
    //
    // Hence, removing all the default registered SSH keys, prior to adding the
    // non default SSH key.
    jSch.identityRepository.removeAll()

    // Adding new identity
    jSch.addIdentity(
      "asgard-rsa-identity", // any name you want to give this identity
      privateKeyHolder.privateKeyContent.keyString.toByteArray(), // private key
      null, // public key, can be null
      null, // passphrase, can be null
    )

    // TODO: Refactor to use some sort of configurable setting, to allow users to toggle
    // this value in the release build.
    //
    // [Logging Setting to Log Sensitive Values to a File](thorg://notes/k0e9m0iego1f6nv8ufu4afa)
    if (AsgardEnvironment.buildType.isNonRelease) {
      // OutJSchLogger is going to log all sorts of things to 'Out' without using
      // Val with appropriate user sensitivity.
      JSch.setLogger(OutJSchLogger(outFactory.getOutForClass(OutJSchLogger::class)))
    }

    return jSch
  }
}
