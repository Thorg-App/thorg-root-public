package com.thorg.core.data.config.backendConfig.section

import com.asgard.core.annotation.AnchorPoint
import kotlinx.serialization.Serializable

@Serializable
data class StartupConfig(
  /** Path to the Thorg workspace directory. */
  val workspacePath: String,
  /** Thorg username for this user. [Thorg Username](thorg://notes/oymhwzewnffkk0stcymyssy) */
  val thorgUsername: String,
  /** Machine name that is unique under your chosen username. Used to disambiguate changes made on different machines to prevent Git merge conflicts. [Machine Name](thorg://notes/e2utao7fadssxpunp5tqy7m) */
  @AnchorPoint("anchor_point.QXC2lB3w3RQEIggplGBIfWFq")
  val machineName: String,
  /**
   * Whether to wait for kernel initialization (including Lucene indexing) before
   * completing server wire-up.
   *
   * When false (default), the server writes the port file immediately after Micronaut
   * is ready and clients should poll PingController to check if the server has achieved
   * the desired state (SearchIsReady, DirectoriesAreBeingMonitored).
   *
   * When true, the server blocks until initialization is complete. This is useful for
   * tests where we need the search index to be ready before running test assertions.
   */
  val waitForInitialization: Boolean = false,
) {
  fun validateSanityCheck() {
    require(workspacePath.isNotEmpty())
    require(thorgUsername.isNotEmpty())
    require(machineName.isNotEmpty())
  }
}
