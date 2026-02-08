package com.asgard.git.internal

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.*
import com.asgard.core.file.impl.DirectoryImpl
import com.asgard.core.file.impl.FileImpl
import com.asgard.core.file.impl.FilePathFactory
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.collections.MutableSynchronizedList
import com.asgard.core.util.verify
import com.asgard.git.*
import com.asgard.git.data.Branch
import com.asgard.git.data.GitConflictingFile
import com.asgard.git.data.diff.*
import com.asgard.git.exception.AsgardGitDiffException
import com.asgard.git.exception.AsgardGitException
import kotlinx.coroutines.CancellationException
import org.eclipse.jgit.api.*
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.PushCommand
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.diff.DiffEntry
import org.eclipse.jgit.diff.DiffFormatter
import org.eclipse.jgit.diff.RawTextComparator
import org.eclipse.jgit.lib.FileMode
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.ObjectReader
import org.eclipse.jgit.merge.MergeStrategy
import org.eclipse.jgit.patch.FileHeader
import org.eclipse.jgit.patch.HunkHeader
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import org.eclipse.jgit.transport.RefSpec
import org.eclipse.jgit.treewalk.AbstractTreeIterator
import org.eclipse.jgit.treewalk.CanonicalTreeParser
import org.eclipse.jgit.util.io.DisabledOutputStream
import java.nio.file.Paths
import java.time.Instant
import kotlin.io.path.absolutePathString

/**
 * Constant representing the default name of the remote repository in Git.
 *
 * When you clone a repository from a remote server, Git automatically
 * names it `origin` for you. This name refers to the server from which
 * you originally cloned. It's the default name Git gives to the server
 * you cloned from so later, you can use commands like `git fetch origin`
 * and `git push origin`.
 *
 * While `origin` is the conventional name given to the default remote,
 * users are free to rename it or have multiple remotes with different names.
 */
private const val ORIGIN_REMOTE_NAME = "origin"

/**
 * Constant representing the default directory name used by Git to store
 * metadata for repositories. This directory is usually located at the root
 * of a Git-controlled project and contains all the essential files and
 * directories that define a repository.
 *
 * By convention, the `.git` directory contains the configuration, logs,
 * objects, references, and other essential information about the repository.
 *
 * In the context of Git submodules:
 * - For the top-level repository, the `.git` is typically a directory.
 * - For a submodule, the `.git` is often a file within the submodule directory.
 *   This file usually contains a reference to the actual Git directory for the
 *   submodule, which is located within the `.git/modules` directory of the top-level
 *   repository.
 *
 * Example:
 * A typical Git repository structure with submodules might look something like:
 * ```
 * /project-root
 *     /.git/
 *     /src/
 *     /submodule1/
 *         .git            <-- This is a file pointing to actual Git directory
 *         /some-files/
 *     ...
 * ```
 * In the above structure, the top-level `.git` directory and the submodule's `.git` file
 * are denoted by this constant.
 */
private const val DOT_GIT_FILE_NAME = ".git"

/** Synchronous [LocalRepo] implementation that throws JGit Exceptions
 *  (which also means its JVM only since it uses JGit written in Java).
 *
 *  Envisioned to be further wrapped prior to external usage.*/
class LocalRepoJGitSync(
  private val git: Git,
  private val transportConfigCallbackSetter: TransportConfigCallbackSetter,
  private val outFactory: OutFactory,
  private val localRepoFactory: LocalRepoFactory,
  private val conflictResolver: GitConflictResolver,
) : LocalRepo {
  private val out: Out = outFactory.getOutForClass(LocalRepoJGitSync::class)
  private val submodules = MutableSynchronizedList<LocalRepo>()

  constructor(
    git: Git,
    sshTransportConfigCallback: SshTransportConfigCallback,
    outFactory: OutFactory,
    localRepoFactory: LocalRepoFactory,
    gitConflictResolver: GitConflictResolver,
  ) : this(
    git,
    TransportConfigCallbackSetterImpl(sshTransportConfigCallback),
    outFactory,
    localRepoFactory,
    gitConflictResolver,
  )

  override suspend fun createAndCheckoutNewBranch(branchName: String) {
    git
      .branchCreate()
      .setName(branchName)
      .call()

    out.info("Created new branch", Val(branchName, ValType.GIT_BRANCH_NAME))

    checkoutBranchThatExists(branchName)
  }

  override suspend fun checkoutBranchThatExists(branchName: String) {
    git
      .checkout()
      .setName(branchName)
      .call()

    out.info("Checked out branch", Val(branchName, ValType.GIT_BRANCH_NAME))
  }

  override suspend fun softResetToCommit(commitRevString: String) {
    out.info(
      "Resetting soft to commit rev string",
      Val(commitRevString, ValType.GIT_REV_STRING),
    )

    resetImpl(commitRevString, ResetCommand.ResetType.SOFT)
  }

  override suspend fun hardResetToCommit(commitRevString: String) {
    out.info(
      "Resetting hard to commit rev string",
      Val(commitRevString, ValType.GIT_REV_STRING),
    )

    verify(commitRevString.isNotEmpty()) {
      MessageWithValues(
        "commitRevString cannot be empty",
        Val(commitRevString, ValType.GIT_REV_STRING),
      )
    }

    resetImpl(commitRevString, ResetCommand.ResetType.HARD)
  }

  private fun resetImpl(
    commitHash: String,
    resetType: ResetCommand.ResetType,
  ) {
    val command =
      git
        .reset()
        .setMode(resetType)
        .setRef(commitHash)

    command.call()
  }

  override suspend fun status(): LocalRepoStatus {
    val status = git.status().call()

    return LocalRepoStatus(
      isClean = status.isClean,
      uncommittedFiles = toRepoFilesSet(status.uncommittedChanges),
      untrackedFiles = toRepoFilesSet(status.untracked),
    )
  }

  private fun toRepoFilesSet(relativePaths: Set<String>): Set<DirectoryFile> {
    val directory = asDirectory()

    return relativePaths
      .map { relativePath ->
        DirectoryFile(
          directory,
          relativePath,
        )
      }.toSet()
  }

  override suspend fun initAndUpdateSubmodules() {
    val command = git.submoduleInit()
    command.call()

    val updateCommand =
      git.submoduleUpdate()
    setTransportConfigCallback(updateCommand)

    updateCommand.call()
  }

  override suspend fun getCommitMessageAtCommit(commitRevString: String): String {
    val repository = git.repository
    val commitId = repository.resolve(commitRevString)

    RevWalk(repository).use { revWalk ->
      val commit = revWalk.parseCommit(commitId)

      return commit.fullMessage
    }
  }

  override suspend fun currentBranchName(): String = git.repository.branch

  override suspend fun currentCommitHash(): String = git.repository.resolveGitHEADorThrow().name

  override fun asDirectory(): Directory = DirectoryImpl(absolutePathToRepoRoot())

  override suspend fun addAllToStaging() {
    // We want 'git add .' like behavior. However, The above JGit command doesn't
    // remove the files from staging if they were removed.
    //
    // Here is related stack overflow comment on this:
    // https://stackoverflow.com/questions/32876426/how-can-i-use-jgit-to-add-deleted-files-to-the-index#comment87140453_32876426
    //
    //
    // NOTE: This the following is a bit experimentally derived code, thus far
    // appears to work as expected and hasn't broken any pre-existing tests.
    // By having just a single gitAdd some of the edge cases are not accounted for
    // but with two back to adds with different flags appears to account for
    // edge cases that I have found thus far.

    // not just update existing, but also include new files
    gitAddAllImpl(false)
    // update existing files in the index, and stage removal of deleted files
    gitAddAllImpl(true)

    out.info("Added all files to git staging area")
  }

  private fun gitAddAllImpl(updateFlag: Boolean) {
    git
      .add()
      .addFilepattern(".")
      .setUpdate(updateFlag)
      .call()
  }

  override suspend fun deleteBranchAtOrigin(branchName: String) {
    val refSpec =
      RefSpec()
        .setSource(null)
        .setDestination("refs/heads/$branchName")

    val pushCommand =
      pushCommand()
        .setRefSpecs(refSpec)
        .setRemote(ORIGIN_REMOTE_NAME)

    callPushCommandVerifyNoRejections(pushCommand)

    out.info("Deleted branch at origin name", Val(branchName, ValType.GIT_BRANCH_NAME))
  }

  override suspend fun pushCurrentBranchToOriginRemote(autoMerge: Boolean) {
    if (autoMerge) {
      fetchCurrentBranchFromOrigin()

      mergeCurrentBranchWithOrigin()
    }

    pushImpl()
  }

  private suspend fun mergeCurrentBranchWithOrigin() {
    val mergeResult =
      git
        .merge()
        .include(git.repository.resolve("refs/remotes/origin/${currentBranchName()}"))
        .setStrategy(MergeStrategy.RECURSIVE)
        .call()

    if (mergeResult.mergeStatus.isSuccessful) {
      commitChanges("[SKIP_CI][AUTO_MERGE_SUCCESS][NO_CONFLICTS][${Instant.now()}]")
    } else if (mergeResult.mergeStatus == MergeResult.MergeStatus.CONFLICTING) {
      resolveConflicts(mergeResult.conflicts)
    } else {
      throw Exception("Merge failed: ${mergeResult.mergeStatus}")
    }
  }

  /**
   * From JGit documentation: Map<String, Array<IntArray>>
   * Contains information about the conflicts which occurred during a MergeCommand.
   * The returned value maps the path of a conflicting file to a two-dimensional
   * int-array of line-numbers telling where in the file conflict markers for
   * which merged commit can be found.
   *
   * We currently just pass the file information to conflict resolver. And then
   * split the file up into [[GitConflictingFile]] based on the conflict markers
   * within the file.
   * */
  private suspend fun resolveConflicts(conflicts: Map<String, Array<IntArray>>) {
    out.info("Starting conflict resolution")

    conflicts.forEach { (filePath, _) ->
      val file = java.io.File(git.repository.workTree, filePath)

      val resolvedContent = conflictResolver.resolveConflicts(file(file.path))

      file.writeText(resolvedContent)
      git.add().addFilepattern(filePath).call()
    }

    git
      .commit()
      .setMessage("Executed merge conflict resolution.")
      .call()
  }

  private suspend fun LocalRepoJGitSync.pushImpl() {
    val pushCommand =
      pushCommand()
        .setRemote(ORIGIN_REMOTE_NAME)

    callPushCommandVerifyNoRejections(pushCommand)

    out.info(
      "Pushed changes to remote repo",
      Val(currentBranchName(), ValType.GIT_BRANCH_NAME),
    )
  }

  override suspend fun pullCurrentBranchFromOriginRemote() {
    val pullCommand =
      git
        .pull()
        .setRemote(ORIGIN_REMOTE_NAME)

    setTransportConfigCallback(pullCommand)

    val pullResult = pullCommand.call()

    verifyTrueOrThrow(pullResult.isSuccessful, "Pull failed")

    out.info(
      "Pulled changes from remote repo",
      Val(currentBranchName(), ValType.GIT_BRANCH_NAME),
    )
  }

  override suspend fun fetchCurrentBranchFromOrigin() {
    // For now using simpler method to fetch all later we can optimize.
    fetchAllBranchesFromOrigin()
  }

  /**
   * #mostly_generated: this method is mostly generated by the GPT with some minor modifications.
   *  */
  override suspend fun getBranchesOriginatingFromCommit(revString: String): List<Branch> {
    val commitId = git.repository.resolve(revString) // Resolve the string to a commit ID

    // Retrieve all branch references including remote branches
    val allBranchRefs = git.branchList().setListMode(ListBranchCommand.ListMode.ALL).call()
    val resultBranches = mutableListOf<String>()

    // Using RevWalk to navigate through commit history
    RevWalk(git.repository).use { walk ->
      val targetCommit = walk.parseCommit(commitId) // Parse the commit from the given ID

      for (branchRef in allBranchRefs) {
        val branchCommit = walk.parseCommit(branchRef.objectId) // Parse each branch's head commit

        walk.reset() // Reset the RevWalk for a new traversal
        walk.markStart(branchCommit) // Start from the branch's head commit

        if (walk.any { it.id == targetCommit.id }) {
          resultBranches.add(branchRef.name) // Add branch if it includes the target commit
        }
      }
    }

    // Return the list of branches that originate from the specified commit
    return resultBranches
      .filter {
        it != GitConstants.HEAD // Filter out the HEAD reference
      }.map {
        Branch(it)
      }
  }

  override suspend fun addSubmodule(
    sshUrl: String,
    relativePath: String,
  ) {
    out.debug(
      "Adding submodule",
      values = {
        listOf(
          Val(sshUrl, ValType.GIT_REPO_URL),
          Val(relativePath, ValType.FILE_PATH_STRING, "relative_path"),
        )
      },
    )

    git
      .submoduleAdd()
      .setURI(sshUrl)
      .setPath(relativePath)
      .call()

    val submodulePath = filePath(this.asDirectory().path.absoluteNormalizedPathStr, relativePath)

    registerSubmodule(submodulePath, this)

    out.info(
      "Added submodule",
      Val(sshUrl, ValType.GIT_REPO_URL),
      Val(relativePath, ValType.FILE_PATH_STRING, "relative_path"),
    )
  }

  private suspend fun LocalRepoJGitSync.fetchAllBranchesFromOrigin() {
    val fetchCommand =
      git
        .fetch()
        .setRemote(ORIGIN_REMOTE_NAME)

    setTransportConfigCallback(fetchCommand)
    val fetchResult = fetchCommand.call()
    // TODO: Get better verification of fetch result.

    out.info(
      "Fetched changes from remote repo",
      Val(currentBranchName(), ValType.GIT_BRANCH_NAME),
    )
  }

  override suspend fun initAndUpdateSubmodulesRecursively() {
    updateInitSubmodulesRecurse(this)
  }

  override suspend fun submodules(): List<LocalRepo> {
    verifyActualSubmodulesMatchExpectedPaths()

    return submodules.toList()
  }

  private suspend fun verifyActualSubmodulesMatchExpectedPaths() {
    val expectedPaths =
      git.repository.getSubmodulePaths().map {
        // Resolve the symlinks to be real paths
        filePath(
          Paths.get(it.absoluteNormalizedPathStr).toRealPath().toString(),
        )
      }

    val actualSubmodulePaths = submodules.map { it.pathToRepoRoot() }

    verify(
      expectedPaths == actualSubmodulePaths,
    ) {
      MessageWithValues(
        "Expected submodule paths did not match actual submodule paths",
        Val(expectedPaths.toAbsolutePaths(), ValType.FILE_PATHS_AS_STRING_LIST, "expected_submodule_paths"),
        Val(actualSubmodulePaths.toAbsolutePaths(), ValType.FILE_PATHS_AS_STRING_LIST, "actual_submodule_paths"),
      )
    }
  }

  /**
   *  Using companion object to isolate access to internal state away from functions that
   *  do not need it. And prevent bugs where we accidentally use the state from the wrong
   *  instance while performing recursion.
   */
  companion object {
    private suspend fun updateInitSubmodulesRecurse(currRepo: LocalRepoJGitSync) {
      currRepo.git.submoduleInit().call()
      val submoduleUpdateCmd = currRepo.git.submoduleUpdate()
      currRepo.setTransportConfigCallback(submoduleUpdateCmd)
      submoduleUpdateCmd.call()

      val submodulePaths = currRepo.git.repository.getSubmodulePaths()

      for (submodulePath in submodulePaths) {
        val undecoratedLocalRepoSubmodule = registerSubmodule(submodulePath, currRepo)

        updateInitSubmodulesRecurse(undecoratedLocalRepoSubmodule)
      }
    }

    /**
     * @return undecoratedLocalRepoSubmodule We need the undecorated submodule since
     * recursive instantiation of submodule is JGit Specific, while the factory will
     * create a decorated LocalRepo interface that is not JGit specific.
     * */
    private suspend fun registerSubmodule(
      submodulePath: FilePath,
      currRepo: LocalRepoJGitSync,
    ): LocalRepoJGitSync {
      val submoduleDotGitDir =
        getRealGitDirFromDotGitFile(
          FilePathFactory.addToPath(submodulePath, DOT_GIT_FILE_NAME).toFile(),
        ).toJavaFile()

      val submoduleRepo =
        FileRepositoryBuilder()
          .setGitDir(submoduleDotGitDir)
          .build()

      val undecoratedLocalRepoSubmodule =
        LocalRepoJGitSync(
          Git(submoduleRepo),
          currRepo.transportConfigCallbackSetter,
          currRepo.outFactory,
          currRepo.localRepoFactory,
          currRepo.conflictResolver,
        )

      registerSubmoduleIfNotPresent(
        currRepo,
        currRepo.localRepoFactory.decorate(undecoratedLocalRepoSubmodule),
      )

      return undecoratedLocalRepoSubmodule
    }

    private suspend fun registerSubmoduleIfNotPresent(
      currRepo: LocalRepoJGitSync,
      decoratedSubmodule: LocalRepo,
    ) {
      if (currRepo.submodules.any { it.pathToRepoRoot() == decoratedSubmodule.pathToRepoRoot() }) {
        return
      }
      currRepo.submodules.add(decoratedSubmodule)
    }

    /**
     * Submodules in typical cases will not have the .git directory be located
     * in the submodule and rather .git will a file that has the path to .git directory.
     * .git is also likely to contain a relative path.
     *
     * Example of .git file contents in a submodule:
     * ```
     * mac> pwd
     * /test-data-submodules-top1/submodules/test-data-submodules-sub1
     * mac> cat .git
     * gitdir: ../../.git/modules/submodules/test-data-submodules-sub1
     * ```
     * */
    private fun getRealGitDirFromDotGitFile(dotGit: File): File {
      dotGit.verifyExists()

      if (dotGit.isFile) {
        verify(dotGit.readText().startsWith("gitdir: ")) {
          MessageWithValues(
            "Unexpected .git file contents. Expected submodule .git file to start " +
              "with 'gitdir: ' (when its not a directory)",
            Val(dotGit, ValType.FILE, ".git file"),
            Val(dotGit.readText(), ValType.FILE_CONTENT, ".git file contents"),
          )
        }

        return FileImpl(
          Paths
            .get(dotGit.absoluteNormalizedPathStr)
            .parent
            .resolve(dotGit.readText().substringAfter("gitdir: ").trim())
            .absolutePathString(),
        ).verifyExists()
      } else if (dotGit.isDirectory()) {
        return dotGit
      } else {
        throw createAsgardGitException(
          "Unexpected repository structure .git was neither directory nor file",
          Val(dotGit, ValType.FILE, ".git file"),
        )
      }
    }

    private fun createAsgardGitException(
      msgWithoutValues: String,
      vararg values: Val,
    ): Throwable =
      AsgardGitException(
        msgWithoutValues,
        *values,
      )
  }

  override fun absolutePathToRepoRoot(): String = pathToRepoRoot().absoluteNormalizedPathStr

  override fun pathToRepoRoot(): FilePath = git.repository.getPath()

  private suspend fun callPushCommandVerifyNoRejections(pushCommand: PushCommand) {
    val pushResultArray = pushCommand.call()

    pushResultArray.forEach { pushResult ->
      pushResult.remoteUpdates.forEach { remoteUpdate ->
        verifyTrueOrThrow(
          JGitStatusUtil.isSuccessfulStatus(remoteUpdate.status),
          "Push rejected",
        )
      }
    }
  }

  private suspend fun LocalRepoJGitSync.verifyTrueOrThrow(
    expression: Boolean,
    failureMsg: String,
  ) {
    if (!expression) {
      throw AsgardGitException(
        failureMsg,
        Val(currentBranchName(), ValType.GIT_BRANCH_NAME, "current_branch_name"),
      )
    }
  }

  private fun pushCommand(): PushCommand {
    val pushCommand = git.push()
    setTransportConfigCallback(pushCommand)
    return pushCommand
  }

  override suspend fun commitChanges(commitMsg: String) {
    git
      .commit()
      .setMessage(commitMsg)
      .call()

    out.info(
      "Committed changes to local repo",
      Val(commitMsg, ValType.GIT_COMMIT_MSG),
      Val(currentBranchName(), ValType.GIT_BRANCH_NAME),
    )
  }

  override fun toString(): String =
    String.format(
      "(repo_path=%s origin_url=%s)",
      absolutePathToRepoRoot(),
      tryGetOriginURL(),
    )

  private fun tryGetOriginURL(): String? {
    try {
      return git.repository.config.getString("remote", "origin", "url")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      return null
    }
  }

  private fun setTransportConfigCallback(transportCommand: TransportCommand<*, *>) {
    this.transportConfigCallbackSetter.setTransportConfigCallback(transportCommand)
  }

  @VibedIn(
    LLMModel.Claude_3_7,
    additionalInfo = "Iterated the review through gemeni-2.5",
  )
  override suspend fun getDiffBetweenRevisions(
    oldRevision: String,
    newRevision: String,
    pathFilter: String?,
  ): DiffResult {
    try {
      out.info(
        "Getting diff between revisions",
        Val(oldRevision, ValType.GIT_REV_STRING, "oldRevision"),
        Val(newRevision, ValType.GIT_REV_STRING, "newRevision"),
        Val(pathFilter ?: "", ValType.FILE_PATH_STRING, "pathFilter"),
      )

      val repository = git.repository
      val oldId =
        repository.resolve(oldRevision) ?: throw AsgardGitDiffException(
          "Failed to resolve old revision",
          oldRevision,
          newRevision,
        )
      val newId =
        repository.resolve(newRevision) ?: throw AsgardGitDiffException(
          "Failed to resolve new revision",
          oldRevision,
          newRevision,
        )

      // Prepare tree iterators for the two revisions
      repository.newObjectReader().use { reader ->
        val oldTreeIterator = prepareTreeIterator(reader, oldId)
        val newTreeIterator = prepareTreeIterator(reader, newId)

        // Configure diff command
        val diffCommand =
          git
            .diff()
            .setOldTree(oldTreeIterator)
            .setNewTree(newTreeIterator)
            .setShowNameAndStatusOnly(false)

        // Apply path filter if provided
        if (pathFilter != null) {
          diffCommand.setPathFilter(
            org.eclipse.jgit.treewalk.filter.PathFilter
              .create(pathFilter),
          )
        }

        // Get the diff entries
        val diffEntries = diffCommand.call()

        // Format the diff for detailed information
        DiffFormatter(DisabledOutputStream.INSTANCE).use { formatter ->
          formatter.setRepository(repository)
          formatter.setDiffComparator(RawTextComparator.DEFAULT)
          formatter.setDetectRenames(true)

          val fileChanges =
            diffEntries.map { entry ->
              formatDiffEntry(formatter, entry)
            }

          return DiffResult(
            oldRevision = oldRevision,
            newRevision = newRevision,
            fileChanges = fileChanges,
            pathFilter = pathFilter,
          )
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw AsgardGitDiffException(
        "Failed to get diff between revisions",
        oldRevision,
        newRevision,
        e,
      )
    }
  }

  private fun prepareTreeIterator(
    reader: ObjectReader,
    objectId: ObjectId,
  ): AbstractTreeIterator {
    val parser = CanonicalTreeParser()
    parser.reset(reader, RevWalk(reader).parseTree(objectId))
    return parser
  }

  private fun formatDiffEntry(
    formatter: DiffFormatter,
    entry: DiffEntry,
  ): FileDiff {
    val fileHeader: FileHeader = formatter.toFileHeader(entry)
    val hunks = fileHeader.hunks.map { formatHunk(it) }

    return FileDiff(
      changeType = mapChangeType(entry.changeType),
      oldPath = entry.oldPath.takeIf { it != DiffEntry.DEV_NULL },
      newPath = entry.newPath.takeIf { it != DiffEntry.DEV_NULL },
      hunks = hunks,
      isBinary =
        fileHeader.patchType == FileHeader.PatchType.BINARY ||
          entry.oldId.toObjectId().equals(ObjectId.zeroId()) ||
          entry.newId.toObjectId().equals(ObjectId.zeroId()) ||
          fileHeader.hunks.isEmpty(),
      similarityIndex = if (entry.score >= 0) entry.score else null,
    )
  }

  private fun formatHunk(hunk: HunkHeader): DiffHunk {
    // Get the raw hunk content as a string
    val rawContent = String(hunk.getBuffer())

    // Create and return the DiffHunk with raw content
    return DiffHunk(
      oldStartLine = hunk.getOldImage().getStartLine(),
      oldLineCount = hunk.getOldImage().getLineCount(),
      newStartLine = hunk.getNewStartLine(),
      newLineCount = hunk.getNewLineCount(),
      rawContent = rawContent,
    )
  }

  private fun mapChangeType(jgitChangeType: DiffEntry.ChangeType): ChangeType =
    when (jgitChangeType) {
      DiffEntry.ChangeType.ADD -> ChangeType.ADDED
      DiffEntry.ChangeType.MODIFY -> ChangeType.MODIFIED
      DiffEntry.ChangeType.DELETE -> ChangeType.DELETED
      DiffEntry.ChangeType.RENAME -> ChangeType.RENAMED
      DiffEntry.ChangeType.COPY -> ChangeType.COPIED
    }

  override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> {
    out.info(
      "Listing tracked files",
      Val(pathToRepoRoot().absoluteNormalizedPathStr, ValType.FILE_PATH_STRING, "repo_path"),
      Val(withSubmoduleFiles, ValType.BOOLEAN, "with_submodule_files"),
    )

    val repoPath = pathToRepoRoot()
    val result = mutableListOf<FilePath>()

    // Collect tracked files from this repo's index
    val dirCache = git.repository.readDirCache()

    for (i in 0 until dirCache.entryCount) {
      val entry = dirCache.getEntry(i)

      if (entry.fileMode != FileMode.GITLINK) {
        // Regular file - add absolute path to result
        result.add(FilePathFactory.addToPath(repoPath, entry.pathString))
      }
      // Skip gitlink entries (submodule references) - handled below if withSubmoduleFiles=true
    }

    // Handle submodule files if requested
    if (withSubmoduleFiles) {
      // submodules() validates that all expected submodules are initialized
      // and throws AsgardGitException if not
      val initializedSubmodules = submodules()

      for (submoduleRepo in initializedSubmodules) {
        // Recursive call returns absolute paths within the submodule
        val submoduleFiles = submoduleRepo.listTrackedFiles(withSubmoduleFiles = true)
        result.addAll(submoduleFiles)
      }
    }

    return result
  }
}

private fun List<FilePath>.toAbsolutePaths(): List<String> = this.map { it.absoluteNormalizedPathStr }
