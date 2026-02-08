package validation.exception

import com.asgard.AsgardEnvironment
import org.gradle.api.GradleException
import validation.DevOnlyClassConventions

class IllegalDevClassInReleaseBuildException(
  illegalFile: String,
  illegalLineContent: String,
) : GradleException() {
  private val buildType = AsgardEnvironment.buildType
  private val devRegex = DevOnlyClassConventions.devOnlyPackageRegex

  override val message =
    "Illegal dev class import found in $buildType build: $illegalFile. " +
      "Class contains dev package name: $illegalLineContent. In a $buildType build, " +
      "classes in a package matching the regex $devRegex must only be used for development, " +
      "and are not allowed in release builds (determined by the `AsgardEnvironment.buildType` setting."
}
