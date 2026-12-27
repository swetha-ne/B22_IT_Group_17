pipeline {
    agent { label 'qa-windows' }

    options {
        disableConcurrentBuilds()
        timeout(time: 25, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '15'))
    }

    parameters {
        choice(name: 'BROWSER', choices: ['edge', 'chrome'], description: 'Browser installed on the agent')
        string(name: 'QA_APP_URL', defaultValue: 'http://127.0.0.1:8187',
               description: 'UI-enabled Task 3 app connected to the dedicated 224002L fixture')
    }

    environment {
        QA_BASE_URL = "${params.QA_APP_URL ?: 'http://127.0.0.1:8187'}"
        QA_BROWSER = "${params.BROWSER ?: 'edge'}"
    }

    stages {
        stage('Check application') {
            steps {
                powershell '''
                    $health = Invoke-RestMethod "$env:QA_BASE_URL/api/health" -TimeoutSec 10
                    if ($health.data.status -ne 'UP' -or $health.data.database -ne 'UP') {
                        throw 'QA Training App or database is unavailable'
                    }
                '''
            }
        }

        stage('Run 224002L cases') {
            steps {
                withCredentials([
                    usernamePassword(credentialsId: 'qa-224002l-client',
                        usernameVariable: 'QA_CLIENT_USERNAME', passwordVariable: 'QA_CLIENT_PASSWORD'),
                    usernamePassword(credentialsId: 'qa-224002l-admin',
                        usernameVariable: 'QA_ADMIN_USERNAME', passwordVariable: 'QA_ADMIN_PASSWORD')
                ]) {
                    bat 'mvn -B clean test -Dcucumber.filter.tags=@224002L -Dheadless=true -Dbrowser=%QA_BROWSER% -Dmaven.test.failure.ignore=true'
                }
                script {
                    def outcome = powershell(returnStatus: true, script: '& ./ci/check-results.ps1')
                    if (outcome == 2) {
                        unstable('Known BUG-006 assertion failed. See the Cucumber evidence.')
                    } else if (outcome != 0) {
                        error('Incomplete run or unexpected failure. See the Cucumber evidence.')
                    }
                }
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml'
                    archiveArtifacts artifacts: 'target/cucumber.html,target/cucumber.json'
                }
            }
        }
    }
}
