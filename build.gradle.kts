plugins {
    idea
}

idea {
    module {
        // Kotlin MultiPlatform source directories
        val kotlinMpSourceDirs = listOf(
            // asgardCore
            file("source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardCore/src/appleMain/kotlin"),
            // asgardCoreNodeJS
            file("source/libraries/kotlin-mp/asgardCoreNodeJS/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardCoreNodeJS/src/jsMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardCoreNodeJS/src/jvmMain/kotlin"),
            // asgardCoreShared
            file("source/libraries/kotlin-mp/asgardCoreShared/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardCoreShared/src/jsMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardCoreShared/src/jvmMain/kotlin"),
            // asgardGit
            file("source/libraries/kotlin-mp/asgardGit/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardGit/src/jvmMain/kotlin"),
            // asgardGitDrivenTest
            file("source/libraries/kotlin-mp/asgardGitDrivenTest/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardGitDrivenTest/src/jvmMain/kotlin"),
            // asgardIncludedBuild/asgardBuildConfig
            file("source/libraries/kotlin-mp/asgardIncludedBuild/asgardBuildConfig/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardIncludedBuild/asgardBuildConfig/src/jsMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardIncludedBuild/asgardBuildConfig/src/jvmMain/kotlin"),
            // asgardMock
            file("source/libraries/kotlin-mp/asgardMock/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardMock/src/jvmMain/kotlin"),
            // asgardTestTools
            file("source/libraries/kotlin-mp/asgardTestTools/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/asgardTestTools/src/jvmMain/kotlin"),
            // thorgBuildTime
            file("source/libraries/kotlin-mp/thorgBuildTime/src/commonMain/kotlin"),
            // thorgCore
            file("source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin"),
            // thorgCoreNodeJS
            file("source/libraries/kotlin-mp/thorgCoreNodeJS/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/thorgCoreNodeJS/src/jvmMain/kotlin"),
            // thorgCoreShared
            file("source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/thorgCoreShared/src/jsMain/kotlin"),
            file("source/libraries/kotlin-mp/thorgCoreShared/src/jvmMain/kotlin"),
            // thorgCoreTestTools
            file("source/libraries/kotlin-mp/thorgCoreTestTools/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/thorgCoreTestTools/src/jvmMain/kotlin"),
            // thorgSandbox
            file("source/libraries/kotlin-mp/thorgSandbox/src/commonMain/kotlin"),
            file("source/libraries/kotlin-mp/thorgSandbox/src/jvmMain/kotlin"),
        )

        // Kotlin JVM source directories
        val kotlinJvmSourceDirs = listOf(
            file("source/libraries/kotlin-mp/kotlin-jvm/asgardCoreJVM/src/main/kotlin"),
            file("source/libraries/kotlin-mp/kotlin-jvm/thorgDevCli/src/main/kotlin"),
            file("source/libraries/kotlin-mp/kotlin-jvm/thorgOECli/src/main/kotlin"),
            file("source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin"),
        )

        // TypeScript source directories
        val typescriptSourceDirs = listOf(
            file("source/app/thorg-vscode/src"),
            file("source/app/thorg-vscode/thorg-core-ts/src"),
            file("source/app/thorg-vscode/thorg-presentation/src"),
            file("source/app/thorg-vscode/thorg-test-tools-ts/src"),
            file("source/app/thorg-vscode/thorg-vscode-shared-ts/src"),
            // Core shared libs
            file("source/app/thorg-vscode/libs/core-shared/asgard-core-shared-ts/src"),
            file("source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src"),
            file("source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src"),
            // UI libs
            file("source/app/thorg-vscode/libs/ui/thorg-react-primitives/src"),
            file("source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src"),
        )

        // Kotlin MultiPlatform test directories
        val kotlinMpTestDirs = listOf(
            // asgardCore
            file("source/libraries/kotlin-mp/asgardCore/src/commonTest/kotlin"),
            file("source/libraries/kotlin-mp/asgardCore/src/jvmTest/kotlin"),
            // asgardCoreShared
            file("source/libraries/kotlin-mp/asgardCoreShared/src/commonTest/kotlin"),
            file("source/libraries/kotlin-mp/asgardCoreShared/src/jsTest/kotlin"),
            // asgardGit
            file("source/libraries/kotlin-mp/asgardGit/src/commonTest/kotlin"),
            file("source/libraries/kotlin-mp/asgardGit/src/jvmTest/kotlin"),
            // asgardGitDrivenTest
            file("source/libraries/kotlin-mp/asgardGitDrivenTest/src/jvmTest/kotlin"),
            // asgardIncludedBuild/asgardBuildConfig
            file("source/libraries/kotlin-mp/asgardIncludedBuild/asgardBuildConfig/src/commonTest/kotlin"),
            // asgardMock
            file("source/libraries/kotlin-mp/asgardMock/src/commonTest/kotlin"),
            file("source/libraries/kotlin-mp/asgardMock/src/jvmTest/kotlin"),
            // asgardTestTools
            file("source/libraries/kotlin-mp/asgardTestTools/src/commonTest/kotlin"),
            file("source/libraries/kotlin-mp/asgardTestTools/src/jvmTest/kotlin"),
            // thorgBuildTime
            file("source/libraries/kotlin-mp/thorgBuildTime/src/commonTest/kotlin"),
            // thorgCore
            file("source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin"),
            // thorgCoreNodeJS
            file("source/libraries/kotlin-mp/thorgCoreNodeJS/src/commonTest/kotlin"),
            // thorgCoreShared
            file("source/libraries/kotlin-mp/thorgCoreShared/src/commonTest/kotlin"),
            // thorgCoreTestTools
            file("source/libraries/kotlin-mp/thorgCoreTestTools/src/commonTest/kotlin"),
            file("source/libraries/kotlin-mp/thorgCoreTestTools/src/jvmTest/kotlin"),
            // thorgSandbox
            file("source/libraries/kotlin-mp/thorgSandbox/src/jvmTest/kotlin"),
        )

        // Kotlin JVM test directories
        val kotlinJvmTestDirs = listOf(
            file("source/libraries/kotlin-mp/kotlin-jvm/asgardCoreJVM/src/test/kotlin"),
            file("source/libraries/kotlin-mp/kotlin-jvm/thorgDevCli/src/test/kotlin"),
            file("source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin"),
        )

        // TypeScript test directories
        val typescriptTestDirs = listOf(
            file("source/app/thorg-vscode/src/vscode/test"),
            // UI libs
            file("source/app/thorg-vscode/libs/ui/thorg-react-primitives/src/test"),
            file("source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/test"),
        )

        // Configure source directories
        sourceDirs = sourceDirs + kotlinMpSourceDirs + kotlinJvmSourceDirs + typescriptSourceDirs

        // Configure test source directories
        val testSourceDirs =  kotlinMpTestDirs + kotlinJvmTestDirs + typescriptTestDirs

        excludeDirs = excludeDirs + listOf(
            // IDE and tool directories
            file(".idea"),
            file(".ai_out"),

            // VSCode extension
            file("source/app/thorg-vscode/node_modules"),
            file("source/app/thorg-vscode/.vscode-test"),
            file("source/app/thorg-vscode/.idea"),
            file("source/app/thorg-vscode/dist"),
            file("source/app/thorg-vscode/.ai_out"),
            file("source/app/thorg-vscode/build"),
            file("source/app/thorg-vscode/thorg-vscode-shared-ts/dist"),
            file("source/app/thorg-vscode/thorg-test-tools-ts/dist"),
            file("source/app/thorg-vscode/thorg-presentation/dist"),
            file("source/app/thorg-vscode/thorg-core-ts/dist"),

            // Core shared libs - asgard-core-shared-ts
            file("source/app/thorg-vscode/libs/core-shared/asgard-core-shared-ts/.ai_out"),
            file("source/app/thorg-vscode/libs/core-shared/asgard-core-shared-ts/dist"),
            file("source/app/thorg-vscode/libs/core-shared/asgard-core-shared-ts/node_modules"),
            // Core shared libs - thorg-core-data-only-ts
            file("source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/.ai_out"),
            file("source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/dist"),
            file("source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/node_modules"),
            // Core shared libs - thorg-core-shared-ts
            file("source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/.ai_out"),
            file("source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/dist"),
            file("source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/node_modules"),

            // UI libs - thorg-react-primitives
            file("source/app/thorg-vscode/libs/ui/thorg-react-primitives/.ai_out"),
            file("source/app/thorg-vscode/libs/ui/thorg-react-primitives/.tmp"),
            file("source/app/thorg-vscode/libs/ui/thorg-react-primitives/dist"),
            file("source/app/thorg-vscode/libs/ui/thorg-react-primitives/node_modules"),
            file("source/app/thorg-vscode/libs/ui/thorg-react-primitives/out"),
            file("source/app/thorg-vscode/libs/ui/thorg-react-primitives/build"),

            // UI libs - thorg-wysiwyg-editor-ts
            file("source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/.ai_out"),
            file("source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/.tmp"),
            file("source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/dist"),
            file("source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/node_modules"),
            file("source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/out"),
            file("source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/build"),

            // Kotlin MP libraries
            file("source/libraries/kotlin-mp/build"),
            file("source/libraries/kotlin-mp/.idea"),
            file("source/libraries/kotlin-mp/.ai_out"),
            file("source/libraries/kotlin-mp/.serena/cache"),
            file("source/libraries/kotlin-mp/buildSrc/build"),
            file("source/libraries/kotlin-mp/thorgSandbox/build"),
            file("source/libraries/kotlin-mp/build-logic/build"),
            file("source/libraries/kotlin-mp/asgardCoreShared/build"),
            file("source/libraries/kotlin-mp/asgardCoreShared/build/dist"),
            file("source/libraries/kotlin-mp/asgardCoreNodeJS/build"),
            file("source/libraries/kotlin-mp/asgardCore/build"),
            file("source/libraries/kotlin-mp/thorgCoreTestTools/build"),
            file("source/libraries/kotlin-mp/asgardTestTools/build"),
            file("source/libraries/kotlin-mp/thorgCoreShared/build"),
            file("source/libraries/kotlin-mp/thorgCoreShared/build/dist"),
            file("source/libraries/kotlin-mp/asgardMock/build"),
            file("source/libraries/kotlin-mp/asgardIncludedBuild/build"),
            file("source/libraries/kotlin-mp/thorgCoreNodeJS/build"),
            file("source/libraries/kotlin-mp/thorgCore/build"),
            file("source/libraries/kotlin-mp/asgardIncludedBuild/asgardBuildConfig/build"),
            file("source/libraries/kotlin-mp/asgardIncludedBuild/asgardBuildConfig/build/dist"),
            file("source/libraries/kotlin-mp/asgardGitDrivenTest/build"),
            file("source/libraries/kotlin-mp/asgardGit/build"),

            // Kotlin JVM modules
            file("source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build"),
            file("source/libraries/kotlin-mp/kotlin-jvm/thorgServer/.ai_out"),
            file("source/libraries/kotlin-mp/kotlin-jvm/asgardCoreJVM/build"),
            file("source/libraries/kotlin-mp/kotlin-jvm/thorgDevCli/build"),

            // Jenkins tools
            file("source/tools/jenkins/setup/cloudflare/.ai_out"),
            file("source/tools/jenkins/setup/.ai_out"),
            file("source/tools/jenkins/pipeline/.ai_out"),

            // Dendron notes
            file("dendron_notes/thorg-vault/.idea"),
            file("dendron_notes/thorg-vault/.ai_out"),

            // Submodules
            file("submodules/claude-code-docker/.ai_out"),
        )
    }
}
