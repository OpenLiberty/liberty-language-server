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
                        customWorkspace '/jenkins_data/ws/lcls-pr'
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
                                    sh './mvnw clean verify -ntp'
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
                                    sh './mvnw -V clean install --batch-mode --no-transfer-progress --errors -DtrimStackTrace=false -DskipTests'
                                }
                            }
                        }
                        stage('Linux / Build and Test Lemminx Liberty') {
                            steps {
                                sh 'rm -rf ~/.lemminx/cache'
                                dir('lemminx-liberty') {
                                    sh 'chmod +x mvnw'
                                    sh './mvnw clean verify -ntp'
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
                                    bat '.\\mvnw.cmd clean verify -ntp'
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
                                    bat '.\\mvnw.cmd -V clean install --batch-mode --no-transfer-progress --errors -DtrimStackTrace=false -DskipTests'
                                }
                            }
                        }
                        stage('Windows / Build and Test Lemminx Liberty') {
                            steps {
                                bat 'if exist "%USERPROFILE%\\.lemminx\\cache" rmdir /s /q "%USERPROFILE%\\.lemminx\\cache"'
                                dir('lemminx-liberty') {
                                    bat '.\\mvnw.cmd clean verify -ntp'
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
