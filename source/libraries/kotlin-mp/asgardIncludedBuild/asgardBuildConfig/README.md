This package holds build configs which are used both in the `buildSrc` subproject (which adds to the buildscript classpath of all subprojects) of `kotlin-mp`, and in `asgard` subproject source code. To support both of these cases, we need a package which both `buildSrc` and other modules can take as a dependency. 

Why can't we just make `asgard` source code depend on `buildSrc`? Because `buildSrc` is a protected Gradle project name which only builds into other **build scripts** of the same project. Source code dependencies require a different project

Why can't we make another package directly in `kotlin-mp` which both `buildSrc` and `asgard` depend on? Because `buildSrc` can't take source dependencies on other packages in the same project. This creates a circular dependency in which the `buildSrc` package needs source code to build the source code of the project.

So, we make a distinct project with an independent Gradle build which can be depended on by both `buildSrc` and `asgard`.
