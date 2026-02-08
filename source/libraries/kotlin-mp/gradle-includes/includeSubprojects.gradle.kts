/**
 *
 * [script includeSubprojects](thorg://notes/4jm0j2pbd6mitijw84d8lci)
 *
 * For our build.gradle.kts subproject files, we follow the convention:
 *  - rootDir
 *      - rootDir.build.gradle.kts
 *      - settings.gradle.kts
 *      - subA
 *          - subA.build.gradle.kts
 *      - subB
 *          - subB.build.gradle.kts
 *
 * The below code snippet scans the root directory for subprojects and includes them in the build
 * if and only if:
 *  - The subproject has a build.gradle.kts file with the above convention
 *  - The subproject is not a root project (does not contain its own settings.gradle.kts file)
 *
 *  Apply this script to any settings.gradle.kts file of a project following this convention.
 *
 *  @AnchorPoint("anchor_point.7TVrSl3Vu79sZSHCyTehdeH6")
 */
file(settings.rootProject.projectDir).listFiles { file ->
    file.isDirectory
}?.forEach { dir ->
    val buildFile = File(dir, "${dir.name}.build.gradle.kts")
    val settingsFile = File(dir, "settings.gradle.kts")
    val isRootProject = settingsFile.exists()
    if (buildFile.exists() && !isRootProject) {
        include(dir.name)
        project(":${dir.name}").projectDir = dir
        project(":${dir.name}").buildFileName = "${dir.name}.build.gradle.kts"
    }
}