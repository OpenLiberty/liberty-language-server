pipeline {
    agent none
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
                                          testResults: 'liberty-ls/target/surefire-reports/*.xml'
                                }
                            }
                        }
                        stage('Checkout ci.common') {
                            steps {
                                dir('ci.common') {
                                    git url: 'https://github.com/OpenLiberty/ci.common.git', branch: 'main'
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
                                dir('lemminx-liberty') {
                                    sh 'chmod +x mvnw'
                                    sh './mvnw clean package -ntp -DskipTests'
                                    sh './mvnw verify -ntp'
                                }
                            }
                            post {
                                always {
                                    junit allowEmptyResults: true,
                                          testResults: 'lemminx-liberty/target/surefire-reports/*.xml, lemminx-liberty/target/failsafe-reports/*.xml'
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
                                          testResults: 'liberty-ls/target/surefire-reports/*.xml'
                                }
                            }
                        }
                        stage('Checkout ci.common') {
                            steps {
                                dir('ci.common') {
                                    git url: 'https://github.com/OpenLiberty/ci.common.git', branch: 'main'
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
                                dir('lemminx-liberty') {
                                    bat '.\\mvnw.cmd clean package -ntp -DskipTests'
                                    bat '.\\mvnw.cmd verify -ntp'
                                }
                            }
                            post {
                                always {
                                    junit allowEmptyResults: true,
                                          testResults: 'lemminx-liberty/target/surefire-reports/*.xml, lemminx-liberty/target/failsafe-reports/*.xml'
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
            githubNotify status: 'SUCCESS',
                         description: 'PR verification passed',
                         context: 'jenkins/pr-verification'
        }
        failure {
            githubNotify status: 'FAILURE',
                         description: 'PR verification failed',
                         context: 'jenkins/pr-verification'
        }
    }
}
