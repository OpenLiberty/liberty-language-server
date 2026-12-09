pipeline {
    agent none
    parameters {
        string(name: 'CI_COMMON_URL',
               defaultValue: 'https://github.com/OpenLiberty/ci.common.git',
               description: 'ci.common repository URL')
        string(name: 'CI_COMMON_BRANCH',
               defaultValue: 'main',
               description: 'ci.common branch to build against')
        booleanParam(name: 'RUN_WINDOWS',
                     defaultValue: false,
                     description: 'Run Windows build and tests')
    }
    options {
        timeout(time: 90, unit: 'MINUTES')
        disableConcurrentBuilds()
    }
    environment {
        LT_ARTIFACTORY_USERNAME = credentials('wasdev.artifactory.username')
        LT_ARTIFACTORY_PASSWORD = credentials('wasdev.artifactory.password')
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
                                dir('liberty-ls') {
                                    sh 'chmod +x mvnw'
                                    withArtifactory { sh './mvnw clean verify -ntp -s "$LT_ARTIFACTORY_SETTINGS_FILE"' }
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
                                dir('ci.common') {
                                    sh 'chmod +x mvnw'
                                    withArtifactory { sh './mvnw -V clean install --batch-mode --no-transfer-progress --errors -DtrimStackTrace=false -DskipTests -s "$LT_ARTIFACTORY_SETTINGS_FILE"' }
                                }
                            }
                        }
                        stage('Linux / Build and Test Lemminx Liberty') {
                            steps {
                                sh 'rm -rf ~/.lemminx/cache'
                                dir('lemminx-liberty') {
                                    sh 'chmod +x mvnw'
                                    withArtifactory { sh './mvnw clean verify -ntp -s "$LT_ARTIFACTORY_SETTINGS_FILE"' }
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
                stage('Windows') {
                    when {
                        beforeAgent true
                        expression { return params.RUN_WINDOWS }
                    }
                    agent {
                        label 'windows'
                    }
                    stages {
                        stage('Windows / Checkout') {
                            steps {
                                checkout scm
                            }
                        }
                        stage('Windows / Build and Test LCLS') {
                            steps {
                                dir('liberty-ls') {
                                    withArtifactory { bat '.\\mvnw.cmd clean verify -ntp -s "%LT_ARTIFACTORY_SETTINGS_FILE%"' }
                                }
                            }
                            post {
                                always {
                                    bat 'for %f in (liberty-ls\\target\\surefire-reports\\TEST-*.xml) do ren "%f" "%~nf-windows.xml"'
                                    junit allowEmptyResults: true,
                                          testResults: 'liberty-ls/target/surefire-reports/*-windows.xml',
                                          checksName: 'Windows / LCLS Tests'
                                }
                            }
                        }
                        stage('Windows / Checkout ci.common') {
                            steps {
                                dir('ci.common') {
                                    git url: params.CI_COMMON_URL, branch: params.CI_COMMON_BRANCH
                                }
                            }
                        }
                        stage('Windows / Build ci.common') {
                            steps {
                                dir('ci.common') {
                                    withArtifactory { bat '.\\mvnw.cmd -V clean install --batch-mode --no-transfer-progress --errors -DtrimStackTrace=false -DskipTests -s "%LT_ARTIFACTORY_SETTINGS_FILE%"' }
                                }
                            }
                        }
                        stage('Windows / Build and Test Lemminx Liberty') {
                            steps {
                                bat 'if exist "%USERPROFILE%\\.lemminx\\cache" rmdir /s /q "%USERPROFILE%\\.lemminx\\cache"'
                                dir('lemminx-liberty') {
                                    withArtifactory { bat '.\\mvnw.cmd clean verify -ntp -s "%LT_ARTIFACTORY_SETTINGS_FILE%"' }
                                }
                            }
                            post {
                                always {
                                    bat 'for %f in (lemminx-liberty\\target\\surefire-reports\\TEST-*.xml) do ren "%f" "%~nf-windows.xml"'
                                    bat 'for %f in (lemminx-liberty\\target\\failsafe-reports\\TEST-*.xml) do ren "%f" "%~nf-windows.xml"'
                                    bat 'for /r lemminx-liberty\\target\\it %f in (TEST-*.xml) do ren "%f" "%~nf-windows.xml"'
                                    junit allowEmptyResults: true,
                                          testResults: 'lemminx-liberty/target/surefire-reports/TEST-*-windows.xml, lemminx-liberty/target/failsafe-reports/TEST-*-windows.xml, lemminx-liberty/target/it/**/TEST-*-windows.xml',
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

// Runs the body with the Liberty Tools Artifactory mirror settings.xml available as
// LT_ARTIFACTORY_SETTINGS_FILE (credentials come from the pipeline environment block).
def withArtifactory(Closure body) {
    configFileProvider([
        configFile(fileId: 'liberty.tools.artifactory.settings.xml', variable: 'LT_ARTIFACTORY_SETTINGS_FILE')
    ]) {
        body()
    }
}
