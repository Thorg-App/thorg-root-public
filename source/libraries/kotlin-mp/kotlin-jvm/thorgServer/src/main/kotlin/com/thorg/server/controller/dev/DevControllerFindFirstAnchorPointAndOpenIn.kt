package com.thorg.server.controller.dev

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.processRunner.ProcessRunner
import com.asgard.core.util.envNullabe
import com.thorg.server.ServerConstants.KNOWN_CODE_AND_TEXT_EDITABLE_FILE_EXTENSIONS
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.dev.opener.FileWithLine
import com.thorg.server.controller.dev.opener.impl.IntelliJOpener
import com.thorg.server.controller.dev.opener.impl.VSCodeOpener
import com.thorg.server.exception.BadRequestException
import com.thorg.server.exception.ServerErrorException
import io.micronaut.http.HttpResponse
import io.micronaut.http.MutableHttpResponse
import io.micronaut.http.annotation.*
import kotlinx.coroutines.CancellationException
import java.util.*

/** Controller to find a file containing a string and open it in an editor.
 *
 *  Created to power [Anchor Point](thorg://notes/2qsy1nd578d1e9np9wmptxe)
 *
 *  GPT Chat including original prompt:
 *  https://chatgpt.com/share/67153c58-ac60-800d-bccc-eb4f58d5e84e
 **/
@Controller(com.thorg.serverInterface.ThorgServerConstants.UrlPath.Dev.DevControllerFindFirstAnchorPointAndOpenIn.PATH)
class DevControllerFindFirstAnchorPointAndOpenIn(
  outFactory: OutFactory,
) {
  private val out: Out = outFactory.getOutForClass(DevControllerFindFirstAnchorPointAndOpenIn::class)
  private val processRunner: ProcessRunner = ProcessRunner.standard(outFactory)

  /** Supported editors */
  private val editorsMap =
    mapOf(
      "intellij" to IntelliJOpener(processRunner),
      "vscode" to VSCodeOpener(processRunner),
    )

  /** Default fallback directories. */
  private val fallbackDirs: List<Directory?> =
    listOf(
      // This would be the MONO repo root directory, or directory that contains other repositories.
      nullableDirFromEnvVariable("CODE_ROOT_DIR"),
      // Additionally added to be able to search in environment directory.
      nullableDirFromEnvVariable("MY_ENV_DIR"),
    )

  private fun nullableDirFromEnvVariable(envVar: String): Directory? {
    val envVal = envNullabe(envVar)
    if (envVal != null) {
      return directory(envVal)
    } else {
      return null
    }
  }

  companion object {
    /** Default directories to exclude when performing searches.
     *
     *  Additionally hidden directories (those that start with .) will be excluded. */
    private val EXCLUDE_DIRS =
      setOf(
        "tmp",
        "out",
        "dendron_notes",
        "build",
        // Node modules is a common offender of slowing down file based searches.
        "node_modules",
        // Distribution folders commonly used in frontend projects.
        "dist",
        "bin",
        "logs",
        // Maven and other build tools use this directory for build outputs.
        "target",
        // Specific to Thorg Dev Team & THORG_ROOT: For now excluding 'submodules'.
        "submodules",
        // Specific to Thorg Dev Team & THORG_ROOT: For now excluding 'dendron_notes'.
        "dendron_notes",
      )
  }

  @Get("/{editorParam}")
  suspend fun findAndOpen(
    @PathVariable editorParam: String,
    @QueryValue("searchString") searchStringParam: String,
    @QueryValue("dir") dirParamRaw: Optional<String>,
    @QueryValue("fileTypes") fileTypesParam: Optional<String>,
  ): HttpResponse<String> =
    withRequestContext(out) {
      val stampStartMillis = System.currentTimeMillis()

      try {
        impl(editorParam, dirParamRaw, fileTypesParam, searchStringParam)
      } catch (exc: BadRequestException) {
        out.info("Bad request: ${exc.message}")
        HttpResponse.badRequest(exc.message)
      } catch (exc: ServerErrorException) {
        out.error("Server error: ${exc.message}")
        HttpResponse.serverError(exc.message)
      } finally {
        val stampEndMillis = System.currentTimeMillis()
        val millisTaken = stampEndMillis - stampStartMillis
        out.info(
          "DevControllerFindFirstAnchorPointAndOpenIn finished (success or error)",
          Val(millisTaken, ValType.METRIC_MILLIS, "time_taken"),
        )
      }
    }

  private suspend fun impl(
    editorParam: String,
    dirParamRaw: Optional<String>,
    fileTypesParam: Optional<String>,
    searchStringParam: String,
  ): HttpResponse<String> {
    val directoriesToSearch = getDirectoriesToSearch(dirParamRaw)

    val extensions = getExtensions(fileTypesParam)

    val result = searchForStringInDirectories(searchStringParam, directoriesToSearch, extensions)

    if (result != null) {
      return openFile(result, editorParam)
    } else {
      return HttpResponse.ok("No file found containing '$searchStringParam'")
    }
  }

  private suspend fun openFile(
    fileWithLine: FileWithLine,
    editorParam: String,
  ): MutableHttpResponse<String> {
    out.info("Opening $fileWithLine in editor [$editorParam]")

    try {
      getOpener(editorParam).openFileAtLine(fileWithLine)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw ServerErrorException("Failed to open file: ${e.message}")
    }

    return HttpResponse.ok("Opened $fileWithLine in $editorParam")
  }

  private fun getExtensions(fileTypes: Optional<String>) =
    if (fileTypes.isPresent && fileTypes.get().isNotBlank()) {
      fileTypes
        .get()
        .split(",")
        .map { it.trim().lowercase() }
        .toSet()
    } else {
      KNOWN_CODE_AND_TEXT_EDITABLE_FILE_EXTENSIONS
    }

  private fun getOpener(editor: String) =
    (
      editorsMap[editor.lowercase()]
        ?: throw BadRequestException("Editor '$editor' not supported")
    )

  private fun getDirectoriesToSearch(dirParamRaw: Optional<String>): MutableList<Directory> {
    val directoriesToSearch = mutableListOf<Directory>()

    if (dirParamRaw.isPresent) {
      val dir = dirParamRaw.get()
      val dirParam = directory(dir)
      if (!dirParam.exists()) {
        throw BadRequestException("Directory [$dirParam] does NOT exist.")
      } else {
        directoriesToSearch.add(dirParam)
      }
    } else {
      if (fallbackDirs.isEmpty()) {
        throw ServerErrorException("No fallback directories configured.")
      } else if (fallbackDirs.filterNotNull().all { !it.exists() }) {
        throw ServerErrorException("All fallback directories do NOT exist. fallbackDirs=$fallbackDirs")
      } else {
        directoriesToSearch.addAll(fallbackDirs.filterNotNull())
      }
    }
    return directoriesToSearch
  }

  private fun searchForStringInDirectories(
    searchStringParam: String,
    directories: List<Directory>,
    extensions: Set<String>,
  ): FileWithLine? {
    try {
      val visitedDirs = mutableSetOf<String>()
      for (dir in directories) {
        if (!dir.exists()) continue
        val result = searchInDirectoryRecursive(dir, searchStringParam, extensions, visitedDirs)
        if (result != null) return result
      }
      return null
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw ServerErrorException("Failed to search for string in directories: ${e.message}")
    }
  }

  private fun searchInDirectoryRecursive(
    dir: Directory,
    searchString: String,
    extensions: Set<String>,
    visitedDirs: MutableSet<String>,
  ): FileWithLine? {
    if (dir.absoluteNormalizedPathStr in visitedDirs) return null
    visitedDirs.add(dir.absoluteNormalizedPathStr)

    // Exclude hidden and specified directories, to keep the performance in mind.
    if (dir.name.startsWith(".") || EXCLUDE_DIRS.contains(dir.name)) return null

    for (file in dir.listFiles()) {
      if (file.isDirectory()) {
        val result = searchInDirectoryRecursive(file.toDirectory(), searchString, extensions, visitedDirs)

        if (result != null) return result
      } else {
        if (extensions.contains(file.extension.lowercase())) {
          val lines = file.readLines()

          for ((index, line) in lines.withIndex()) {
            if (line.contains(searchString)) {
              return FileWithLine(file, index + 1)
            }
          }
        }
      }
    }
    return null
  }
}
