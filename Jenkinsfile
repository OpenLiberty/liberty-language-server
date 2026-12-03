pipeline {
    agent none
    parameters {
        string(name: 'CI_COMMON_URL',
               defaultValue: 'https://github.com/OpenLiberty/ci.common.git',
               description: 'ci.common repository URL')
        string(name: 'CI_COMMON_BRANCH',
               defaultValue: 'main',
               description: 'ci.common branch to build against')
    }
    tools {
        jdk 'jdk-17'
        maven 'maven-3.9.6'
    }
    stages {
        stage('PR Verification') {
            parallel {
                stage('Linux') {
                    agent {
                        label 'linux'
                    }
                    stages {
                        stage('Linux / Checkout') {
                            steps {
                                checkout scm
                            }
                        }
                        stage('Linux / Tests') {
                            parallel {
                                stage('Linux / LCLS') {
                                    steps {
                                        cache(maxCacheSize: 512, caches: [
                                            arbitraryFileCache(path: "${env.HOME}/.m2/repository", cacheValidityDecidingFile: 'liberty-ls/pom.xml')
                                        ]) {
                                            dir('liberty-ls') {
                                                sh 'chmod +x mvnw'
                                                sh './mvnw clean verify -ntp'
                                            }
                                        }
                                    }
                                    post {
                                        always {
                                            sh 'for f in liberty-ls/target/surefire-reports/*.xml; do mv "$f" "${f%.xml}-linux.xml"; done || true'
                                            junit allowEmptyResults: true,
                                                 testResults: 'liberty-ls/target/surefire-reports/*-linux.xml',
                                                 checksName: 'Linux / LCLS Tests'
                                        }
                                    }
                                }
                                stage('Linux / Lemminx Liberty') {
                                    stages {
                                        stage('Linux / Checkout ci.common') {
                                            steps {
                                                dir('ci.common') {
                                                    git url: params.CI_COMMON_URL, branch: params.CI_COMMON_BRANCH
                                                }
                                            }
                                        }
                                        stage('Linux / Build ci.common') {
                                            steps {
                                                cache(maxCacheSize: 512, caches: [
                                                    arbitraryFileCache(path: "${env.HOME}/.m2/repository", cacheValidityDecidingFile: 'ci.common/pom.xml')
                                                ]) {
                                                    dir('ci.common') {
                                                        sh 'chmod +x mvnw'
                                                        sh './mvnw -V clean install --batch-mode --no-transfer-progress --errors -DtrimStackTrace=false -DskipTests'
                                                    }
                                                }
                                            }
                                        }
                                        stage('Linux / Build and Test Lemminx Liberty') {
                                            steps {
                                                sh 'rm -rf ~/.lemminx/cache'
                                                cache(maxCacheSize: 1024, caches: [
                                                    arbitraryFileCache(path: "${env.HOME}/.m2/repository", cacheValidityDecidingFile: 'lemminx-liberty/pom.xml')
                                                ]) {
                                                    dir('lemminx-liberty') {
                                                        sh 'chmod +x mvnw'
                                                        sh './mvnw clean verify -ntp'
                                                    }
                                                }
                                            }
                                            post {
                                                always {
                                                    sh 'for f in lemminx-liberty/target/surefire-reports/*.xml; do mv "$f" "${f%.xml}-linux.xml"; done || true'
                                                    sh 'for f in lemminx-liberty/target/failsafe-reports/*.xml; do mv "$f" "${f%.xml}-linux.xml"; done || true'
                                                    junit allowEmptyResults: true,
                                                          testResults: 'lemminx-liberty/target/surefire-reports/*-linux.xml, lemminx-liberty/target/failsafe-reports/*-linux.xml',
                                                          checksName: 'Linux / Lemminx Liberty Tests'
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                stage('Windows') {
                    agent {
                        label 'windows'
                    }
                    stages {
                        stage('Windows / Checkout') {
                            steps {
                                checkout scm
                            }
                        }
                        stage('Windows / Tests') {
                            parallel {
                                stage('Windows / LCLS') {
                                    steps {
                                        cache(maxCacheSize: 512, caches: [
                                            arbitraryFileCache(path: "${env.USERPROFILE}\\.m2\\repository", cacheValidityDecidingFile: 'liberty-ls/pom.xml')
                                        ]) {
                                            dir('liberty-ls') {
                                                bat '.\\mvnw.cmd clean verify -ntp'
                                            }
                                        }
                                    }
                                    post {
                                        always {
                                            bat 'for %f in (liberty-ls\\target\\surefire-reports\\*.xml) do ren "%f" "%~nf-windows.xml"'
                                            junit allowEmptyResults: true,
                                                  testResults: 'liberty-ls/target/surefire-reports/*-windows.xml',
                                                  checksName: 'Windows / LCLS Tests'
                                        }
                                    }
                                }
                                stage('Windows / Lemminx Liberty') {
                                    stages {
                                        stage('Windows / Checkout ci.common') {
                                            steps {
                                                dir('ci.common') {
                                                    git url: params.CI_COMMON_URL, branch: params.CI_COMMON_BRANCH
                                                }
                                            }
                                        }
                                        stage('Windows / Build ci.common') {
                                            steps {
                                                cache(maxCacheSize: 512, caches: [
                                                    arbitraryFileCache(path: "${env.USERPROFILE}\\.m2\\repository", cacheValidityDecidingFile: 'ci.common/pom.xml')
                                                ]) {
                                                    dir('ci.common') {
                                                        bat '.\\mvnw.cmd -V clean install --batch-mode --no-transfer-progress --errors -DtrimStackTrace=false -DskipTests'
                                                    }
                                                }
                                            }
                                        }
                                        stage('Windows / Build and Test Lemminx Liberty') {
                                            steps {
                                                bat 'if exist "%USERPROFILE%\\.lemminx\\cache" rmdir /s /q "%USERPROFILE%\\.lemminx\\cache"'
                                                cache(maxCacheSize: 1024, caches: [
                                                    arbitraryFileCache(path: "${env.USERPROFILE}\\.m2\\repository", cacheValidityDecidingFile: 'lemminx-liberty/pom.xml')
                                                ]) {
                                                    dir('lemminx-liberty') {
                                                        bat '.\\mvnw.cmd clean verify -ntp'
                                                    }
                                                }
                                            }
                                            post {
                                                always {
                                                    bat 'for %f in (lemminx-liberty\\target\\surefire-reports\\*.xml) do ren "%f" "%~nf-windows.xml"'
                                                    bat 'for %f in (lemminx-liberty\\target\\failsafe-reports\\*.xml) do ren "%f" "%~nf-windows.xml"'
                                                    junit allowEmptyResults: true,
                                                          testResults: 'lemminx-liberty/target/surefire-reports/*-windows.xml, lemminx-liberty/target/failsafe-reports/*-windows.xml',
                                                          checksName: 'Windows / Lemminx Liberty Tests'
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    post {
        success {
            publishChecks name: 'jenkins/pr-verification',
                          status: 'COMPLETED',
                          conclusion: 'SUCCESS',
                          summary: 'PR verification passed'
        }
        failure {
            publishChecks name: 'jenkins/pr-verification',
                          status: 'COMPLETED',
                          conclusion: 'FAILURE',
                          summary: 'PR verification failed'
        }
    }
}
