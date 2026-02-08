package com.thorg.devCli.shellWrapped.postBuild.packager.vsc.impl

import com.asgard.core.out.OutFactory
import com.asgard.core.util.envDirectory
import com.asgardjvm.core.AsgardJson
import com.asgard.core.util.envNullabe
// You might not need JsonGenerator or IOException anymore if not used elsewhere
import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.internal.util.extensions.readAsJsonObjectNode
import com.thorg.devCli.internal.util.extensions.readJson
import com.thorg.devCli.shellWrapped.postBuild.packager.vsc.impl.data.PackageInfo
import com.thorg.devCli.shellWrapped.postBuild.packager.vsc.impl.data.ParsedVersion

// import java.io.IOException // Might not be needed

// --- Ensure the NoSpaceAfterColonPrettyPrinter class definition is DELETED ---

class VSCodeVersionManipulator(
  outFactory: OutFactory = DevCliFactory.outFactory,
) {
  fun incrementVSThorgPatchVersion() {
    val fullJson = packageInfoFile().readAsJsonObjectNode()

    fullJson.put(
      "version",
      getCurrentVSThorgVersion()
        .revPatch(
          envNullabe("BUILD_NUMBER"),
        ).toVersionString(),
    )

    packageInfoFile()
      .writeText(AsgardJson.toPrettyJson(fullJson))
  }

  fun getCurrentVSThorgVersion(): ParsedVersion =
    packageInfoFile()
      .readJson(PackageInfo::class.java)
      .getParsedVersion()

  private fun packageInfoFile() =
    envDirectory("THORG_VSCODE_ROOT")
      .resolve("package.json")
      .verifyExists()
}
