// Shared build logic for Jenkinsfile.linux and Jenkinsfile.windows. The Jenkinsfiles only choose the
// agent, tools and timeout; everything that builds and tests the projects lives here.

// Posts a per-platform commit status. account/repo/credentialsId/sha are intentionally omitted so the
// step infers them from the job's GitHub branch source (the same credentials used for the SCM
// checkout). A notification problem must never fail the build.
def notifyGithub(String context, String status, String description) {
    try {
        githubNotify(
            context: context,
            status: status,
            description: description
        )
    } catch (Throwable e) {
        echo "WARNING: could not post GitHub status '${context}' (${status}): ${e.message}"
    }
}

// Runs the body with the Liberty Tools Artifactory mirror configured for Maven. The settings.xml
// path is exposed as LT_ARTIFACTORY_SETTINGS_FILE and the credentials as env vars read by that file.
def withArtifactory(Closure body) {
    withCredentials([
        string(credentialsId: 'wasdev.artifactory.username', variable: 'LT_ARTIFACTORY_USERNAME'),
        string(credentialsId: 'wasdev.artifactory.password', variable: 'LT_ARTIFACTORY_PASSWORD')
    ]) {
        configFileProvider([
            configFile(fileId: 'liberty.tools.artifactory.settings.xml', variable: 'LT_ARTIFACTORY_SETTINGS_FILE')
        ]) {
            body()
        }
    }
}

// Runs the Maven wrapper of the current directory through the Artifactory mirror, using a shell
// suited to the agent OS. On Windows the agent's shared ~/.m2 is also used by other jobs, which
// causes AccessDeniedException when installing artifacts, so each build uses its own local
// repository inside the workspace (shared by all the stages of the build, so ci.common installed
// by one stage is found by the next).
def mvnw(String args) {
    withArtifactory {
        if (isUnix()) {
            sh 'chmod +x mvnw'
            sh './mvnw ' + args + ' -s "$LT_ARTIFACTORY_SETTINGS_FILE"'
        } else {
            bat '.\\mvnw.cmd ' + args + ' -s "%LT_ARTIFACTORY_SETTINGS_FILE%" -Dmaven.repo.local="%WORKSPACE%\\.m2\\repository"'
        }
    }
}

// Appends the platform to the names of the report files matching dir/glob so the Linux and Windows
// results are reported separately. dir uses forward slashes.
def tagReports(String dir, String glob, String platform) {
    if (isUnix()) {
        sh 'for f in ' + dir + '/' + glob + '; do mv "$f" "${f%.xml}-' + platform + '.xml"; done || true'
    } else {
        // bat steps run as a batch file, so the for variable needs %% (a single % only works interactively)
        bat 'for %%f in (' + dir.replace('/', '\\') + '\\' + glob + ') do ren "%%f" "%%~nf-' + platform + '.xml"'
    }
}

// Same as tagReports, for the report files nested anywhere under dir.
def tagReportsRecursive(String dir, String glob, String platform) {
    if (isUnix()) {
        sh 'find ' + dir + ' -name "' + glob + '" | while read f; do mv "$f" "${f%.xml}-' + platform + '.xml"; done || true'
    } else {
        bat 'for /r ' + dir.replace('/', '\\') + ' %%f in (' + glob + ') do ren "%%f" "%%~nf-' + platform + '.xml"'
    }
}

def run(Map config) {

    def platform = config.platform
    def label = platform.capitalize()
    def statusContext = "liberty-language-server/${platform}"
    def finalStatus = 'SUCCESS'

    notifyGithub(statusContext, 'PENDING', 'Build started')

    try {

        stage("${label} / Build and Test LCLS") {
            try {
                dir('liberty-ls') {
                    mvnw('clean verify -ntp')
                }
            } finally {
                tagReports('liberty-ls/target/surefire-reports', 'TEST-*.xml', platform)
                junit allowEmptyResults: true,
                      testResults: "liberty-ls/target/surefire-reports/*-${platform}.xml",
                      checksName: "${label} / LCLS Tests"
            }
        }

        stage("${label} / Checkout ci.common") {
            def cfg = readYaml file: 'jenkins/ci-config.yaml'
            dir('ci.common') {
                git url: cfg.ciCommon.url, branch: cfg.ciCommon.branch
            }
        }

        stage("${label} / Build ci.common") {
            dir('ci.common') {
                mvnw('-V clean install --batch-mode --no-transfer-progress --errors -DtrimStackTrace=false -DskipTests')
            }
        }

        stage("${label} / Build and Test Lemminx Liberty") {
            if (isUnix()) {
                sh 'rm -rf ~/.lemminx/cache'
            } else {
                bat 'if exist "%USERPROFILE%\\.lemminx\\cache" rmdir /s /q "%USERPROFILE%\\.lemminx\\cache"'
            }
            try {
                dir('lemminx-liberty') {
                    // The ws-schemagen/ws-featurelist tools for 25.x runtimes take ~30s on the CI agents, which
                    // exceeds the 30s default and makes the ITs fall back to a cached schema/feature list. The
                    // ITs run in forked JVMs, so pass the longer timeout through JAVA_TOOL_OPTIONS.
                    withEnv(['JAVA_TOOL_OPTIONS=-Dliberty.ls.generation.timeout.seconds=120']) {
                        mvnw('clean verify -ntp')
                    }
                }
            } finally {
                tagReports('lemminx-liberty/target/surefire-reports', 'TEST-*.xml', platform)
                tagReports('lemminx-liberty/target/failsafe-reports', 'TEST-*.xml', platform)
                tagReportsRecursive('lemminx-liberty/target/it', 'TEST-*.xml', platform)
                junit allowEmptyResults: true,
                      testResults: "lemminx-liberty/target/surefire-reports/TEST-*-${platform}.xml, " +
                                   "lemminx-liberty/target/failsafe-reports/TEST-*-${platform}.xml, " +
                                   "lemminx-liberty/target/it/**/TEST-*-${platform}.xml",
                      checksName: "${label} / Lemminx Liberty Tests"
            }
        }

    } catch (org.jenkinsci.plugins.workflow.steps.FlowInterruptedException e) {
        // Aborted or timed out.
        finalStatus = 'ERROR'
        throw e
    } catch (Throwable e) {
        finalStatus = 'FAILURE'
        throw e
    } finally {
        // UNSTABLE is not a failure of the build itself, so it must not turn the GitHub status red.
        if (finalStatus == 'SUCCESS' && !(currentBuild.currentResult in ['SUCCESS', 'UNSTABLE'])) {
            finalStatus = 'FAILURE'
        }

        notifyGithub(
            statusContext,
            finalStatus,
            finalStatus == 'SUCCESS' ? 'Build succeeded' : "Build ${finalStatus.toLowerCase()}"
        )
    }
}

return this
