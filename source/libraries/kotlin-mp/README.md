Directory that ties in multiple gradle kotlin sub-projects.

For more details, see
[MultiPlatform Libs (kotlin-mp)](thorg://notes/2eb07n669fkx9r6uehl78ey)

## Working with existing libraries
Its is recommended to open intellij in this directory when working on the kotlin multi-platform libraries.

```bash 
cd $THORG_ROOT/source/libraries/kotlin-mp && idea . &
```

To build a single library in CLI you can use below syntax
```bash
cd $THORG_ROOT/source/libraries/kotlin-mp && gradle asgardGit:build
```

## Creating new library
To create a new library you can use below syntax
```bash
./create_new_kotlin_multi_platform_lib.sh <library_name>
```

## Gradle naming conventions
For our build.gradle.kts subproject files, we follow the convention:
```
- rootDir
  - rootDir.build.gradle.kts
  - settings.gradle.kts
  - subA
    - subA.build.gradle.kts
  - subB
    - subB.build.gradle.kts
```
This convention make is easier to search for build scripts in Intellij by differentiating the file
names. This way, I can find a build script for a package in IntelliJ by searching directly for that package name.

As far as we know, `settings.gradle.kts` files cannot be renamed.

## Building libraries
To build the libraries, use the following command:
```shell
$THORG_ROOT/source/libraries/kotlin-mp/build.sh
```
