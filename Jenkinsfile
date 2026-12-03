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
    options {
        timeout(time: 90, unit: 'MINUTES')
        disableConcurrentBuilds()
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
                        label 'jenkins'
                    }
                    stages {
                        stage('Linux / Checkout') {
                            steps {
                                checkout scm
                            }
                        }
                        stage('Linux / Build and Test LCLS') {
                            steps {
                                cache(maxCacheSize: 2048, caches: [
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
                        stage('Linux / Checkout ci.common') {
                            steps {
                                dir('ci.common') {
                                    git url: params.CI_COMMON_URL, branch: params.CI_COMMON_BRANCH
                                }
                            }
                        }
                        stage('Linux / Build ci.common') {
                            steps {
                                cache(maxCacheSize: 2048, caches: [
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
                                cache(maxCacheSize: 2048, caches: [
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
                                    sh 'for f in lemminx-liberty/target/surefire-reports/TEST-*.xml; do mv "$f" "${f%.xml}-linux.xml"; done || true'
                                    sh 'for f in lemminx-liberty/target/failsafe-reports/TEST-*.xml; do mv "$f" "${f%.xml}-linux.xml"; done || true'
                                    sh 'find lemminx-liberty/target/it -name "TEST-*.xml" | while read f; do mv "$f" "${f%.xml}-linux.xml"; done || true'
                                    junit allowEmptyResults: true,
                                          testResults: 'lemminx-liberty/target/surefire-reports/TEST-*-linux.xml, lemminx-liberty/target/failsafe-reports/TEST-*-linux.xml, lemminx-liberty/target/it/**/TEST-*-linux.xml',
                                          checksName: 'Linux / Lemminx Liberty Tests'
                                }
                            }
                        }
                    }
                }
                // Windows stage - disabled until Linux is stable
                // stage('Windows') { ... }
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
        aborted {
            publishChecks name: 'jenkins/pr-verification',
                          status: 'COMPLETED',
                          conclusion: 'FAILURE',
                          summary: 'PR verification was aborted'
        }
    }
}
