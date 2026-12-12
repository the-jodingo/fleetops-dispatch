pipeline {
    agent any

    tools {
        jdk 'JDK-21'
        maven 'Maven-3.9'
    }

    parameters {
        choice(name: 'DEPLOY_ENV', choices: ['dev', 'staging', 'prod'], description: 'Target deployment environment')
        string(name: 'SONAR_SERVER', defaultValue: 'SonarQube-Server', description: 'Jenkins SonarQube server configuration name')
        string(name: 'NEXUS_URL', defaultValue: 'http://nexus:8081', description: 'Sonatype Nexus base URL')
        string(name: 'TOMCAT_URL', defaultValue: 'http://tomcat:8080', description: 'Apache Tomcat base URL')
        string(name: 'DOCKERHUB_REPO', defaultValue: 'tjodingo/fleetops-dispatch', description: 'Docker Hub repository (username/image)')
        booleanParam(name: 'SKIP_SONAR_GATE', defaultValue: false, description: 'Bypass Quality Gate wait only for emergency hotfixes')
    }

    environment {
        APP_NAME           = 'fleetops-dispatch'
        APP_VERSION        = '1.0.0'
        ARTIFACT_WAR       = "target/fleetops-dispatch-1.0.0.war"
        TOMCAT_CONTEXT     = '/fleetops-dispatch'
        NEXUS_CREDS        = 'nexus-credentials'
        TOMCAT_CREDS       = 'tomcat-manager-credentials'
        DOCKERHUB_CREDS    = 'dockerhub-credentials'
    }

    options {
        buildDiscarder(logRotator(numToKeepStr: '20'))
        timestamps()
        timeout(time: 25, unit: 'MINUTES')
        disableConcurrentBuilds()
    }

    stages {
        stage('Checkout & Metadata') {
            steps {
                checkout scm
                script {
                    env.GIT_SHORT_SHA = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                    env.BUILD_TAG_ID  = "${env.BUILD_NUMBER}-${env.GIT_SHORT_SHA}"
                }
                echo "Building ${APP_NAME} | Tag: ${env.BUILD_TAG_ID} | Env: ${params.DEPLOY_ENV}"
            }
        }

        stage('Verify Toolchain') {
            steps {
                sh '''
                    java -version
                    mvn -version
                    docker --version
                '''
            }
        }

        stage('Build, Test & JaCoCo Coverage') {
            steps {
                sh 'mvn -B clean verify'
                sh '''
                    sha256sum "${ARTIFACT_WAR}" > target/artifact.sha256
                    cat target/artifact.sha256
                '''
            }
            post {
                always {
                    junit allowEmptyResults: false, testResults: 'target/surefire-reports/*.xml'
                    archiveArtifacts artifacts: 'target/*.war, target/artifact.sha256', fingerprint: true
                }
            }
        }

        stage('SonarQube Scan') {
            steps {
                withSonarQubeEnv("${params.SONAR_SERVER}") {
                    sh '''
                        mvn -B sonar:sonar \
                            -Dsonar.projectKey=${APP_NAME} \
                            -Dsonar.projectName="${APP_NAME}" \
                            -Dsonar.projectVersion=${APP_VERSION}-${BUILD_TAG_ID}
                    '''
                }
            }
        }

        stage('SonarQube Quality Gate') {
            when {
                expression { return !params.SKIP_SONAR_GATE }
            }
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Publish WAR to Nexus') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: env.NEXUS_CREDS,
                    usernameVariable: 'NEXUS_USER',
                    passwordVariable: 'NEXUS_PASS'
                )]) {
                    sh '''
                        curl --fail --silent --show-error \
                            -u "${NEXUS_USER}:${NEXUS_PASS}" \
                            --upload-file "${ARTIFACT_WAR}" \
                            "${NEXUS_URL}/repository/maven-releases/com/devops/${APP_NAME}/${APP_VERSION}-${BUILD_TAG_ID}/${APP_NAME}-${APP_VERSION}-${BUILD_TAG_ID}.war"

                        curl --fail --silent --show-error \
                            -u "${NEXUS_USER}:${NEXUS_PASS}" \
                            --upload-file "target/artifact.sha256" \
                            "${NEXUS_URL}/repository/maven-releases/com/devops/${APP_NAME}/${APP_VERSION}-${BUILD_TAG_ID}/artifact.sha256"
                    '''
                }
            }
        }

        stage('Deploy WAR to Apache Tomcat') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: env.TOMCAT_CREDS,
                    usernameVariable: 'TOMCAT_USER',
                    passwordVariable: 'TOMCAT_PASS'
                )]) {
                    sh '''
                        echo "Deploying ${ARTIFACT_WAR} to ${TOMCAT_URL}${TOMCAT_CONTEXT}"
                        curl --fail --silent --show-error \
                            -u "${TOMCAT_USER}:${TOMCAT_PASS}" \
                            -T "${ARTIFACT_WAR}" \
                            "${TOMCAT_URL}/manager/text/deploy?path=${TOMCAT_CONTEXT}&update=true"

                        echo "Running post-deploy health check..."
                        sleep 5
                        curl --fail --silent --show-error "${TOMCAT_URL}${TOMCAT_CONTEXT}/api/health"
                    '''
                }
            }
        }

        stage('Build & Push Docker Image to Docker Hub') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: env.DOCKERHUB_CREDS,
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh '''
                        echo "${DOCKER_PASS}" | docker login -u "${DOCKER_USER}" --password-stdin
                        docker build -t "${DOCKERHUB_REPO}:${BUILD_TAG_ID}" -t "${DOCKERHUB_REPO}:latest" .
                        docker push "${DOCKERHUB_REPO}:${BUILD_TAG_ID}"
                        docker push "${DOCKERHUB_REPO}:latest"
                        docker logout
                    '''
                }
            }
        }
    }

    post {
        success {
            echo "SUCCESS: ${APP_NAME} (${env.BUILD_TAG_ID}) passed SonarQube, published to Nexus, deployed to Tomcat, and pushed to Docker Hub."
        }
        failure {
            echo "FAILED: Pipeline failed at build #${env.BUILD_NUMBER}. Review JUnit, SonarQube, and Tomcat logs."
        }
        always {
            cleanWs()
        }
    }
}
