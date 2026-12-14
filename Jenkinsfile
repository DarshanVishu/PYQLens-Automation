pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '15'))
    }

    parameters {
        string(
            name: 'SUITE_XML',
            defaultValue: 'smoke-suite.xml',
            description: 'TestNG suite file under src/test/resources/suites'
        )
        string(
            name: 'BASE_URL',
            defaultValue: 'http://192.168.1.23:3000',
            description: 'Target PYQLens web application URL'
        )
        string(
            name: 'SUPABASE_URL',
            defaultValue: 'http://127.0.0.1:54321',
            description: 'Target Supabase PostgREST / Auth URL'
        )
        choice(
            name: 'BROWSER',
            choices: ['chromium', 'firefox', 'webkit'],
            description: 'Playwright browser engine'
        )
        booleanParam(
            name: 'HEADLESS',
            defaultValue: true,
            description: 'Run browser in headless mode'
        )
    }

    tools {
            jdk 'JDK-17'
            maven 'Maven-3'
        }

    environment {
        CI = 'true'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Compile & Install Playwright Browser') {
            steps {
                bat 'mvn -B test-compile'
                bat "mvn -B exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args=\"install ${params.BROWSER}\" -Dexec.classpathScope=test"
            }
        }

        stage('Execute TestNG Suite') {
            steps {
                withCredentials([
                    string(credentialsId: 'pyqlens-supabase-anon-key', variable: 'SUPABASE_ANON_KEY')
                ]) {
                    bat "mvn -B test -DsuiteXml=\"${params.SUITE_XML}\" -DbaseUrl=\"${params.BASE_URL}\" -DsupabaseUrl=\"${params.SUPABASE_URL}\" -DsupabaseAnonKey=\"%SUPABASE_ANON_KEY%\" -Dbrowser=\"${params.BROWSER}\" -Dheadless=${params.HEADLESS}"
                }
            }
        }
    }

    post {
        always {
            junit allowEmptyResults: true, testResults: 'target/surefire-reports/junitreports/*.xml'
            archiveArtifacts artifacts: 'target/allure-results/**, target/screenshots/**, target/artifacts/**', allowEmptyArchive: true
        }
    }
}
