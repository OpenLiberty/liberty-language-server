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
                        label 'jenkins'
                    }
                    stages {
                        stage('Checkout') {
                            steps {
                                checkout scm
                            }
                        }
                        stage('Build and Test LCLS') {
                            steps {
                                dir('liberty-ls') {
                                    sh 'chmod +x mvnw'
                                    sh './mvnw clean package -ntp -DskipTests'
                                    sh './mvnw verify -ntp'
                                }
                            }
                            post {
                                always {
                                    junit allowEmptyResults: true,
                                         testResults: 'liberty-ls/target/surefire-reports/*.xml',
                                         checksName: 'Linux / LCLS Tests'
                                }
                            }
                        }
                        stage('Checkout ci.common') {
                            steps {
                                dir('ci.common') {
                                    git url: params.CI_COMMON_URL, branch: params.CI_COMMON_BRANCH
                                }
                            }
                        }
                        stage('Build ci.common') {
                            steps {
                                dir('ci.common') {
                                    sh 'chmod +x mvnw'
                                    sh './mvnw -V clean install --batch-mode --no-transfer-progress --errors -DtrimStackTrace=false -DskipTests'
                                }
                            }
                        }
                        stage('Build and Test Lemminx Liberty') {
                            steps {
                                sh 'rm -rf ~/.lemminx/cache'
                                dir('lemminx-liberty') {
                                    sh 'chmod +x mvnw'
                                    sh './mvnw clean package -ntp -DskipTests'
                                    sh './mvnw verify -ntp'
                                }
                            }
                            post {
                                always {
                                    junit allowEmptyResults: true,
                                          testResults: 'lemminx-liberty/target/surefire-reports/*.xml, lemminx-liberty/target/failsafe-reports/*.xml',
                                          checksName: 'Linux / Lemminx Liberty Tests'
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
                        stage('Checkout') {
                            steps {
                                checkout scm
                            }
                        }
                        stage('Build and Test LCLS') {
                            steps {
                                dir('liberty-ls') {
                                    bat '.\\mvnw.cmd clean package -ntp -DskipTests'
                                    bat '.\\mvnw.cmd verify -ntp'
                                }
                            }
                            post {
                                always {
                                    junit allowEmptyResults: true,
                                          testResults: 'liberty-ls/target/surefire-reports/*.xml',
                                          checksName: 'Windows / LCLS Tests'
                                }
                            }
                        }
                        stage('Checkout ci.common') {
                            steps {
                                dir('ci.common') {
                                    git url: params.CI_COMMON_URL, branch: params.CI_COMMON_BRANCH
                                }
                            }
                        }
                        stage('Build ci.common') {
                            steps {
                                dir('ci.common') {
                                    bat '.\\mvnw.cmd -V clean install --batch-mode --no-transfer-progress --errors -DtrimStackTrace=false -DskipTests'
                                }
                            }
                        }
                        stage('Build and Test Lemminx Liberty') {
                            steps {
                                bat 'if exist "%USERPROFILE%\\.lemminx\\cache" rmdir /s /q "%USERPROFILE%\\.lemminx\\cache"'
                                dir('lemminx-liberty') {
                                    bat '.\\mvnw.cmd clean package -ntp -DskipTests'
                                    bat '.\\mvnw.cmd verify -ntp'
                                }
                            }
                            post {
                                always {
                                    junit allowEmptyResults: true,
                                          testResults: 'lemminx-liberty/target/surefire-reports/*.xml, lemminx-liberty/target/failsafe-reports/*.xml',
                                          checksName: 'Windows / Lemminx Liberty Tests'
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
