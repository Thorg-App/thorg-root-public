package com.asgard.git.internal

import org.eclipse.jgit.transport.RemoteRefUpdate

object JGitStatusUtil {
  fun isSuccessfulStatus(status: RemoteRefUpdate.Status): Boolean =
    status == RemoteRefUpdate.Status.OK ||
      status == RemoteRefUpdate.Status.UP_TO_DATE
}
