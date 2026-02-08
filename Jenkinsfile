// Related documentation:
// - [format-Jenkinsfile](http://www.glassthought.com/notes/k3jqi9wde8o1wkialqvl53h)
//
// Global variable declaration
//
// Use for powering [[SKIP_CI]](thorg://notes/crtb66srskb6d9zpk79xauq)
//
// For windows jenkins file see [windows.Jenkinsfile]
def skipBuild = false

pipeline {
    agent any
    options {
        disableConcurrentBuilds()
    }
    environment {
        THORG_ROOT = "${WORKSPACE}"
        TERM = 'xterm-256color'
        BASH_PATH = '/opt/homebrew/bin/bash'
        PATH = "/opt/homebrew/bin:/opt/homebrew/sbin:/opt/homebrew/anaconda3/bin/:${env.PATH}"
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Initialize Repository') {
            steps {
                sh '''
                    # check that brew is installed
                    if ! command -v brew &> /dev/null; then
                        echo "Error: brew is not installed." >&2
                        exit 1
                    fi

                    # Initialize repository (submodules etc.)
                    ${BASH_PATH} -c 'export THORG_ROOT="${WORKSPACE}" && \
                    ${THORG_ROOT:?}/source/tools/jenkins/pipeline/repo_init/jenkins_init_repository.sh'
                '''
            }
        }

        // [[SKIP_CI]](thorg://notes/crtb66srskb6d9zpk79xauq)
        //
        // @AnchorPoint("anchor_point.AWlvaciHDEQAceWerj7FJrc0")
        stage('Check for CI Skip') {
            steps {
                script {
                    // Collect all commit items ...
                    def allItems = currentBuild.changeSets.collectMany { changeSet -> changeSet.items }

                    // Check if skip tag is present ...
                    def shouldSkip = !allItems.isEmpty() && allItems.every { item ->
                        echo "Checking commit message: ${item.msg}"
                        // Implementation detail just 'Merge commits' are skipped as well.
                        // What is being merged should trigger the CI build if
                        item.msg != null && (item.msg.contains('[SKIP_CI]') || item.msg.contains('Merge commit'))
                    }

                    echo "Should skip is ${shouldSkip}."
                    if (shouldSkip) {
                        echo 'Setting currentBuild.result to SUCCESS.'
                        currentBuild.result = 'SUCCESS'
                        echo 'Setting skipBuild variable to true.'
                        // *** Set the variable ***
                        skipBuild = true
                        // *** No file operations needed here anymore ***
                        echo 'SKIP_CI determination finished successfully.'
                    } else {
                        echo "Not all commit messages contain '[SKIP_CI]' or no relevant commits found. Proceeding with CI stages."
                    // skipBuild remains false
                    }
                }
            }
        } // End of 'Check for CI Skip' stage

        stage('CLEANUP BOX') {
            steps {
                script {
                    if (!skipBuild) {
                        sh '''
                            ${BASH_PATH} -c 'export THORG_ROOT="${WORKSPACE}" && \
                            ${THORG_ROOT:?}/source/tools/jenkins/pipeline/jenkins_clean_up_box.sh'
                        '''
                    } else {
                        echo 'Skipping CLEANUP BOX stage due to [SKIP_CI] flag'
                    }
                }
            }
        }

        stage('SANITY CHECK') {
            steps {
                script {
                    if (!skipBuild) {
                        sh '''
                            ${BASH_PATH} -c 'export THORG_ROOT="${WORKSPACE}" && \
                            ${THORG_ROOT:?}/source/tools/jenkins/pipeline/jenkins_execute_sanity_check.sh'
                        '''
                    } else {
                        echo 'Skipping SANITY_CHECK stage due to [SKIP_CI] flag'
                    }
                }
            }
        }

        stage('CLEAN') {
            steps {
                script {
                    if (!skipBuild) {
                        sh '''
                            ${BASH_PATH} -c 'export THORG_ROOT="${WORKSPACE}" && \
                            ${THORG_ROOT:?}/source/tools/jenkins/pipeline/jenkins_execute_clean.sh'
                        '''
                    } else {
                        echo 'Skipping CLEAN_1 stage due to [SKIP_CI] flag'
                    }
                }
            }
        }

        stage('BUILD Kotlin with INTEG TESTS') {
            steps {
                script {
                    if (!skipBuild) {
                        sh '''
                            ${BASH_PATH} -c 'export THORG_ROOT="${WORKSPACE}" && \
                            ${THORG_ROOT:?}/source/tools/jenkins/pipeline/jenkins_execute_build_kotlin.sh'
                        '''
                    } else {
                        echo 'Skipping BUILD stage due to [SKIP_CI] flag'
                    }
                }
            }
        }

        // Note VSC Typescript build needs to come after Kotlin build has succeeded, as VSC integration
        // tests depend on JVM kotlin build artifacts.
        stage('BUILD VSC Typescript - WITH Integ Tests - NO Load Tests') {
            steps {
                script {
                    if (!skipBuild) {
                        sh '''
                            ${BASH_PATH} -c 'export THORG_ROOT="${WORKSPACE}" && \
                            ${THORG_ROOT:?}/source/tools/jenkins/pipeline/jenkins_execute_build_vsc_typescript.sh'
                        '''
                    } else {
                        echo 'Skipping BUILD stage due to [SKIP_CI] flag'
                    }
                }
            }
        }

        stage('PERCENTILE TESTS') {
            steps {
                script {
                    if (!skipBuild) {
                        sh '''
                             ${BASH_PATH} -c 'export THORG_ROOT="${WORKSPACE}" && \
                             ${THORG_ROOT:?}/source/tools/jenkins/pipeline/jenkins_execute_percentile_tests.sh'
                         '''
                     } else {
                        echo 'Skipping PERCENTILE_TESTS stage due to [SKIP_CI] flag'
                    }
                }
            }
        }

        stage('RELEASE') {
            steps {
                script {
                    if (!skipBuild) {
                        sh '''
                             ${BASH_PATH} -c 'export THORG_ROOT="${WORKSPACE}" && \
                             ${THORG_ROOT:?}/source/tools/jenkins/pipeline/jenkins_execute_release.sh'
                         '''
                     } else {
                        echo 'Skipping RELEASE stage due to [SKIP_CI] flag'
                    }
                }
            }
        }

        stage('CLEANUP BOX HARD') {
            steps {
                script {
                    if (!skipBuild) {
                        sh '''
                            ${BASH_PATH} -c 'export THORG_ROOT="${WORKSPACE}" && \
                            ${THORG_ROOT:?}/source/tools/jenkins/pipeline/jenkins_clean_up_box_hard.sh'
                        '''
                    } else {
                        echo 'Skipping CLEANUP BOX HARD stage due to [SKIP_CI] flag'
                    }
                }
            }
        }
    } // End of stages
    post {
        success {
            script {
                if (skipBuild) {
                    echo "Pipeline processing skipped successfully after 'Check for CI Skip' stage due to '[SKIP_CI]' flag (and/or 'Merge commit')."
                    // Optionally set the build description for clarity in the UI
                    currentBuild.description = "Skipped CI via [SKIP_CI] flag for build ${BUILD_NUMBER}"
                    // Even though skipped, mark as success as the skip itself was successful.
                    currentBuild.result = 'SUCCESS'
                } else {
                    echo 'Pipeline executed successfully!'
                    // Ensure result is success if no skipping occurred and no failures happened.
                    currentBuild.result = 'SUCCESS'
                }
            }
        }
        failure {
            echo 'Pipeline execution failed!'
        // Jenkins automatically sets the build result to FAILURE.
        // Add any specific failure notifications or cleanup here if needed.
        }
    // 'unstable', 'aborted', 'changed' blocks could also be added if needed.
    } // End of post
} // End of pipeline
