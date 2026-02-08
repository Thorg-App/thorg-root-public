package validation

import com.asgard.AsgardEnvironment
import org.gradle.api.DefaultTask
import org.gradle.api.tasks.TaskAction
import validation.exception.IllegalDevClassInReleaseBuildException
import java.io.File

/**
 * Checks that classes marked as dev-only (see [DevOnlyClassConventions]) are not imported into a release build. Such
 * dev-only files are allowed to live inside of the `thorg-root` repository so long as they meet the conventions
 * enforced by [DevOnlyClassConventions], and are not imported into any files used in a release build.
 *
 * If the [AsgardEnvironment.buildType] does not include `shouldAllowDevOnlyFilesInBuild`, this task will scan all Kotlin
 * source files in all subprojects for illegal dev-only imports. If the build type enables dev-only files, this task will
 * do nothing.
 *
 * Expected to take <300 ms to execute for all kotlin-mp>.
 *
 * Note reference link: [Custom Imports Task](thorg://notes/l3magq1kqw58mrialsjl9ui)
 *
 * Diagram: [dev_only](thorg://notes/ev3z4v8v2rcy9geqbx0ke68)
 */
open class CheckNoDevImportsTask : DefaultTask() {
  private val platformsWithKotlinSource =
    listOf(
      "jvm",
      "common",
    )

  @TaskAction
  fun checkNoDevImportsIfNotDebugBuild() {
    val buildType = AsgardEnvironment.buildType
    if (!buildType.shouldAllowDevOnlyFilesInBuild) {
      scanFilesForDevImportsThrowIfFound()
    }
  }

  private fun scanFilesForDevImportsThrowIfFound() {
    val kotlinFiles = getAllKotlinSourceInProject()
    for (file in kotlinFiles) {
      if (isFileInDevFolder(file.path)) {
        // Dev files can import one another as much as they like, so long as none are allowed into
        // the release world. We don't need to scan dev files here.
        continue
      } else {
        confirmFileHasNoDevImportsOrThrow(file)
      }
    }
  }

  private fun getAllKotlinSourceInProject(): Set<File> {
    val kotlinFiles = mutableSetOf<File>()
    for (platform in platformsWithKotlinSource) {
      kotlinFiles.addAll(getKotlinSourceOfGivenPlatform(platform))
    }
    return kotlinFiles
  }

  private fun isFileInDevFolder(filePath: String): Boolean = filePath.contains(DevOnlyClassConventions.devOnlySubDir)

  private fun confirmFileHasNoDevImportsOrThrow(file: File) {
    val lines = file.readLines()
    for (line in lines) {
      throwIfLineContainsDevImport(file.path, line)
    }
  }

  private fun getKotlinSourceOfGivenPlatform(platform: String): Set<File> {
    val kotlinFiles =
      project.fileTree("src/${platform}Main").matching {
        include("**/*.kt")
      }
    return kotlinFiles.files
  }

  private fun throwIfLineContainsDevImport(
    filePath: String,
    line: String,
  ) {
    val debugImportRegex = Regex("import " + DevOnlyClassConventions.devOnlyPackageRegex.pattern)
    if (doesLineContainRegex(line, debugImportRegex)) {
      throw IllegalDevClassInReleaseBuildException(filePath, line)
    }
  }

  private fun doesLineContainRegex(
    line: String,
    regex: Regex,
  ): Boolean = regex.containsMatchIn(line)
}
