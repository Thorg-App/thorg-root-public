package com.asgard.git.internal

import com.asgard.core.out.OutFactory
import com.asgard.ssh.IHavePrivateKeyContent
import org.eclipse.jgit.api.TransportConfigCallback
import org.eclipse.jgit.transport.SshSessionFactory
import org.eclipse.jgit.transport.SshTransport
import org.eclipse.jgit.transport.Transport

/**
 * Basing usage of TransportConfigCallback off of
 * https://dzone.com/articles/accessing-git-repos-with-java-using-ssh-keys
 *
 *
 * More about JGit authentication:
 * With setTransportConfigCallback(), a TransportConfigCallback interface
 * can be specified to intercept the connection process. Its sole method – named configure()
 * – is called just before a connection is established. It is passed a parameter of
 * type Transport which will be used to copy objects between the local and the remote
 * repository. For each protocol, there is a distinct subclass of Transport
 * that handles the respective details of that protocol.
 * - https://www.codeaffine.com/2014/12/09/jgit-authentication/
 */
class SshTransportConfigCallback(
  privateKeyContent: IHavePrivateKeyContent,
  outFactory: OutFactory,
) : TransportConfigCallback {
  private val sshSessionFactory: SshSessionFactory

  init {
    sshSessionFactory = ThorgJschConfigSessionFactory(privateKeyContent, outFactory)
  }

  override fun configure(transport: Transport) {
    val sshTransport = transport as SshTransport
    sshTransport.sshSessionFactory = sshSessionFactory
  }
}
