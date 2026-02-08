// This is jenkins file that is used by https://jenkins-windows.thorg.app
pipeline {
    agent any
    options {
        disableConcurrentBuilds()
    }
    environment {
        THORG_ROOT = "${WORKSPACE}"
        THORG_KOTLIN_MP_ROOT = "${WORKSPACE}/source/libraries/kotlin-mp"
        THORG_VSCODE_ROOT = "${WORKSPACE}/source/app/thorg-vscode"
        // Needed for execution of browser tests (ChromeHeadless uses CHROME_BIN, ChromiumHeadless uses CHROMIUM_BIN)
        CHROMIUM_BIN = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
        CHROME_BIN = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Initialize Repository') {
            steps {
                powershell '''
                    & "$env:THORG_ROOT/source/tools/jenkins_windows/pipeline/repo_init/Initialize-Repository.ps1"
                    if ($LASTEXITCODE -ne 0) { throw "Initialize-Repository.ps1 failed with exit code $LASTEXITCODE" }
                '''
            }
        }

        stage("Build Kotlin-MP - Integ & Load Tests - No Endurance, No Clean") {
            environment {
                ASGARD_RUN_INTEG_TESTS = 'true'
                ASGARD_RUN_LOAD_INTEG_TESTS = 'true'
            }
            steps {
                dir("${THORG_KOTLIN_MP_ROOT}") {
                    powershell '''
                        ./gradlew.bat build --parallel --no-daemon
                        if ($LASTEXITCODE -ne 0) { throw "Gradle build failed with exit code $LASTEXITCODE" }
                    '''
                }
            }
        }

        stage("Build VSCode Extension") {
            steps {
                dir("${THORG_VSCODE_ROOT}") {
                    powershell '''
                        ./build.ps1
                        if ($LASTEXITCODE -ne 0) { throw "build.ps1 failed with exit code $LASTEXITCODE" }
                    '''
                }
            }
        }
        
        stage("Clean box hard") {
            steps {
                powershell '''
                    & "$env:THORG_ROOT/source/tools/jenkins_windows/pipeline/clean_hard.ps1"
                    if ($LASTEXITCODE -ne 0) { throw "clean_hard.ps1 failed with exit code $LASTEXITCODE" }
                '''
            }
        }
    }
}
