This folder is **not a subproject** of `kotlin-mp`. This folder is its own Gradle project.

This project, `asgardIncludedBuild`, is responsible for holding libraries which are pulled into `kotlin-mp` using a Gradle [composite build (or "included build")](https://docs.gradle.org/current/userguide/composite_builds.html). 

The `kotlin-mp` settings.gradle.kts file is responsible for including this project using the `includeBuild` function. By doing so, this project will automatically build as needed into `kotlin-mp` builds.

Use cases for using included builds may vary per-package. See subproject READMEs for individual details.

