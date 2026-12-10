// Shared build logic for Jenkinsfile.linux and Jenkinsfile.windows. The Jenkinsfiles only choose the
// agent, tools and timeout; everything that builds and tests the projects lives here.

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
// suited to the agent OS.
def mvnw(String args) {
    withArtifactory {
        if (isUnix()) {
            sh 'chmod +x mvnw'
            sh './mvnw ' + args + ' -s "$LT_ARTIFACTORY_SETTINGS_FILE"'
        } else {
            bat '.\\mvnw.cmd ' + args + ' -s "%LT_ARTIFACTORY_SETTINGS_FILE%"'
        }
    }
}

// Appends the platform to the names of the report files matching dir/glob so the Linux and Windows
// results are reported separately. dir uses forward slashes.
def tagReports(String dir, String glob, String platform) {
    if (isUnix()) {
        sh 'for f in ' + dir + '/' + glob + '; do mv "$f" "${f%.xml}-' + platform + '.xml"; done || true'
    } else {
        bat 'for %f in (' + dir.replace('/', '\\') + '\\' + glob + ') do ren "%f" "%~nf-' + platform + '.xml"'
    }
}

// Same as tagReports, for the report files nested anywhere under dir.
def tagReportsRecursive(String dir, String glob, String platform) {
    if (isUnix()) {
        sh 'find ' + dir + ' -name "' + glob + '" | while read f; do mv "$f" "${f%.xml}-' + platform + '.xml"; done || true'
    } else {
        bat 'for /r ' + dir.replace('/', '\\') + ' %f in (' + glob + ') do ren "%f" "%~nf-' + platform + '.xml"'
    }
}

def run(Map config) {

    def platform = config.platform
    def label = platform.capitalize()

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
                mvnw('clean verify -ntp')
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
}

return this
