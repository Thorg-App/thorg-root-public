package com.thorg.core.git

import com.asgard.core.file.Directory
import com.asgard.git.LocalRepo

/**
 * Higher level interface on top of [[LocalRepo]] this interface is envisioned to provide
 * a more batteries included APIs customized for ThorgApp functionality for clients
 * primarily focusing on solving:
 * - Handling git submodules for clients.
 * - Handling commit messaging for clients.
 *
 * Doc note: [ThorgLocalRepo](thorg://notes/tav0p5pwmxy6fzj2wo1wtqk)
 *
 * UNLESS Specified this interface implementation is aiming to work recursively
 * on all submodules.
 * */
// Doc note: [ThorgLocalRepo](thorg://notes/tav0p5pwmxy6fzj2wo1wtqk)
interface ThorgLocalRepo {
  val directory: Directory

  /**
   * For main repository and its submodules:
   * - Adds all changes.
   * - Commits all changes with automated message.
   *
   * Does NOT push changes to remote. (all modifications are local, without network activity,
   * hence safe to use while offline).
   * */
  suspend fun addAllAndCommit(): ThorgLocalRepo

  /** When we push the changes we want them to merge to the main tip. */
  suspend fun pushMergeToMainTip(): ThorgLocalRepo

  /**
   * We will want to have a separate branch than working directly on repo's main
   * branch such that creating a merge commits is part of natural flow when we need
   * to create merge commits. */
  suspend fun checkoutThorgMainAndMoveItTowardsMainTip()

  val asgardLocalRepo: LocalRepo
}
