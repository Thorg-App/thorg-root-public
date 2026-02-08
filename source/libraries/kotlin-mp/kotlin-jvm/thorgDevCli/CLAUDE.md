# Thorg Dev CLI

## Overview

This package allows you to write Kotlin main functions that are automatically wrapped in shell functions, making them
accessible as CLI commands. The shell wrappers are automatically generated during the build process.

## How to Add a New CLI Command

1. Create a new Kotlin file under `src/main/kotlin/com/thorg/devCli/shellWrapped/` with the following naming convention:
    - File must end with `Main.kt`
    - Use PascalCase for the file name
    - You can create it in a subdirectory for organization

   Example locations:
   ```
   src/main/kotlin/com/thorg/devCli/shellWrapped/MyCommandMain.kt
   src/main/kotlin/com/thorg/devCli/shellWrapped/subdir/MyOtherCommandMain.kt
   ```

3. Write your main function in the file:
   ```kotlin
   package com.thorg.devCli.shellWrapped // (or appropriate subpackage)

   fun main(args: Array<String>) {
       // Your command implementation here
   }
   ```

3. Build the project to generate the shell wrappers:
   ```bash
   ./gradlew build
   ```

## Generated Command Names

The shell commands are automatically generated with the following naming convention:

- Prefix: `thorg_dev.`
- If in a subdirectory: subdirectory names are converted to snake_case and added as prefix
- Main file name: converted from PascalCase to snake_case
- Suffix: `.kt`

Examples:

- `MyCommandMain.kt` → `thorg_dev.my_command.kt`
- `subdir/MyOtherCommandMain.kt` → `thorg_dev.subdir.my_other_command.kt`
- `dogAndPony/circus/HiShowMain.kt` → `thorg_dev.dog_and_pony.circus.hi_show.kt`

## Usage

The generated commands will be available in your shell.
