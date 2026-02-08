package com.asgard.git

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.git.data.Branch
import com.asgard.git.data.diff.DiffResult

/**
 *  Interface which represents a local git repository.
 *
 *  In most cases it will be a clone of remote. However,
 *  it could also be just a local git repository with no remote
 *  (In which case the commands that expect origin to exist are expected to fail).
 *
 *  Currently, Decorator Design Pattern https://refactoring.guru/design-patterns/decorator
 *  is used for implementing this interface.
 *  */
interface LocalRepo {
  /** Creates and checks out new branch.
   *
   *  If the branch with the given name already exists exception will be thrown.
   *
   *  Alike:
   *  ```sh
   *  git checkout -b $branchName && git checkout $branchName || return 1
   *  ```
   *  */
  suspend fun createAndCheckoutNewBranch(branchName: String)

  /** Gets the current branch name. */
  suspend fun currentBranchName(): String

  /** Gets the current (HEAD) commit hash.
   *
   *  Alike:
   *  ```sh
   *  git rev-parse HEAD
   *  ```
   *  */
  suspend fun currentCommitHash(): String

  /** Full file path of repository on the local file system.
   *
   *  Note: Consider using strongly typed [[pathToRepoRoot]] instead. */
  fun absolutePathToRepoRoot(): String

  fun pathToRepoRoot(): FilePath

  fun asDirectory(): Directory

  /**
   * Adds all files to git staging area.
   *
   * Alike:
   * ```sh
   * git add . || return 1
   * ```
   * */
  suspend fun addAllToStaging()

  /** Deletes the branch with the given name at origin. */
  suspend fun deleteBranchAtOrigin(branchName: String)

  /**
   * Pushes current branch to remote origin.
   *
   * Alike:
   * ```sh
   * git push origin $currentBranchName || return 1
   * ```
   * */
  suspend fun pushCurrentBranchToOriginRemote(autoMerge: Boolean = false)

  /** Commits the changes locally
   *
   * Alike:
   * ```sh
   * git commit -m $commitMsg || return 1
   * ```
   *  */
  suspend fun commitChanges(commitMsg: String)

  /** Checks out branch with the given name (branch is expected to exist already).
   *
   * Alike:
   * ```sh
   * git checkout $branchName || return 1
   * ```
   **/
  suspend fun checkoutBranchThatExists(branchName: String)

  /** Perform soft reset to specified commit hash. */
  suspend fun softResetToCommit(commitRevString: String)

  /** Perform hard reset to specified commit hash. */
  suspend fun hardResetToCommit(commitRevString: String)

  /** Get the current status of local repository */
  suspend fun status(): LocalRepoStatus

  /**
   * NOTE: Are you sure you don't want to use [[initAndUpdateSubmodulesRecursively]]?
   *
   * Initializes and updates the Git submodules.
   *
   * To initialize and fetch all the data from the project that the submodules point to,
   * one can run the following command in a Git terminal:
   *
   * ```sh
   * git submodule update --init
   * ```
   * This function is equivalent to running the above command.
   *
   * When using this function consider the potential for recursive submodules.
   * And look at [[initAndUpdateSubmodulesRecursively]].
   */
  suspend fun initAndUpdateSubmodules()

  /**
   * Initializes and updates all submodules of the current repository,
   * as well as any nested submodules within those.
   *
   * This method is analogous to the Git command:
   * ```sh
   * git submodule update --init --recursive
   * ```
   *
   * More specifically, the behavior can be described as:
   * 1. It initializes any uninitialized submodules, preparing them to be used.
   * 2. It updates the content of initialized submodules to match
   *    the submodule commit stored in the super-project.
   * 3. It performs the above two steps recursively for all levels of nested submodules,
   *    ensuring the entire submodule tree is fully initialized and updated.
   *
   * Note: when you do run initialize/update submodule method, even if a branch was checked
   * out the submodule is going to be in detached HEAD state.
   */
  suspend fun initAndUpdateSubmodulesRecursively()

  /**
   * Get a list of submodules.
   *
   * By default, the submodules have been expected have been initialized and updated
   * prior to calling this method. If there is mismatch of the submodules that have
   * been expected to be initialized&updated and what is actually there, then
   * exception will be thrown.
   *
   * To initialize submodules prior to calling this method, use:
   * [[initAndUpdateSubmodulesRecursively]]] (or [[initAndUpdateSubmodules]]).
   *  */
  suspend fun submodules(): List<LocalRepo>

  /** Retrieve commit message at commitHash. */
  suspend fun getCommitMessageAtCommit(commitRevString: String): String

  /** Retrieve commit message at current HEAD. */
  suspend fun getCommitMessageAtHEAD(): String = getCommitMessageAtCommit("HEAD")

  /**
   * On success, pull changes from remote to local.
   *
   * On failure, @throws an [AsgardGitException] with details of the Git failure in error message.
   */
  suspend fun pullCurrentBranchFromOriginRemote()

  suspend fun fetchCurrentBranchFromOrigin()

  /**
   * This method retrieves all the branches that originate from the given commit hash.
   *
   * For example in the following:
   *
   * ```
   * * be01e2a - (10 seconds ago) msg-5 - nk (origin/branch-4)
   * | * 1bbc629 - (40 seconds ago) msg-4 - nk (origin/branch-3)
   * |/
   * * 4bd1e93 - (10 minutes ago) msg-3 - nk (origin/branch-2)
   * | * 6f27878 - (10 minutes ago) msg-2 - nk (origin/branch-1)
   * |/
   * * f2f9413 - (15 minutes ago) msg-1 - nk
   * ```
   *
   * If we call with commit hash '4bd1e93' we would get
   * [origin/branch-2, origin/branch-3, origin/branch-4]
   *
   * But we would NOT get 'origin/branch-1' as it does not originate from '4bd1e93'.
   *
   * Related use case: [Approach Fast Forward Submodules](thorg://notes/iibxs4yvp8u60wdx16m10cz)
   *
   * @param revString The commit hash to get the branches from, or a symbolic name like HEAD.
   * */
  suspend fun getBranchesOriginatingFromCommit(revString: String): List<Branch>

  /** Add submodule specified by ssh URL at the relative path. */
  suspend fun addSubmodule(
    sshUrl: String,
    relativePath: String,
  )

  /**
   * Get the differences between two revisions in a structured format.
   *
   * This method returns a [DiffResult] containing detailed information about what
   * has changed between the old revision and the new revision.
   *
   * Alike:
   * ```sh
   * git diff $oldRevision $newRevision
   * ```
   *
   * @param oldRevision The base revision for the diff (can be a commit hash, branch name, or special ref like HEAD~1)
   * @param newRevision The target revision for the diff (can be a commit hash, branch name, or special ref like HEAD)
   * @param pathFilter Optional path to limit the diff to specific files or directories
   * @return A structured representation of the differences between revisions
   */
  @VibedIn(
    LLMModel.Claude_3_7,
    additionalInfo = "Iterated the review through gemeni-2.5",
  )
  suspend fun getDiffBetweenRevisions(
    oldRevision: String,
    newRevision: String,
    pathFilter: String? = null,
  ): DiffResult

  /**
   * Returns a list of all tracked files in this repository's index.
   *
   * Returns absolute [FilePath] objects. When [withSubmoduleFiles] is true, recursively
   * includes files from all initialized submodules. Throws [AsgardGitException] if any
   * submodule in the index is not initialized.
   *
   * @param withSubmoduleFiles If true, recursively includes files from all initialized submodules.
   * @return List of absolute file paths for all tracked files
   */
  suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath>
}
