def call(Map config = [:]) {

    def props = loadConfig(config.envFile ?: "config-prod.properties")

    pipeline {
        agent any

        stages {

            stage('Clone Repo') {
                steps {
                    echo "Cloning repo from ${config.repoUrl}"
                    git url: config.repoUrl, branch: config.branch ?: "main"
                }
            }

            stage('User Approval') {
                when {
                    expression { props.KEEP_APPROVAL_STAGE == "true" }
                }
                steps {
                    input message: "Approve Kafka deployment for ${props.ENVIRONMENT}?"
                }
            }

            stage('Run Ansible Playbook') {
                steps {
                    echo "Running Ansible for Kafka..."

                    sh """
                    ansible-playbook -i ${props.CODE_BASE_PATH}/inventory \
                    ${props.CODE_BASE_PATH}/kafka-playbook.yml \
                    -e env=${props.ENVIRONMENT}
                    """
                }
            }

        }

        post {
            success {
                slackNotify("SUCCESS", props)
            }

            failure {
                slackNotify("FAILED", props)
            }
        }
    }
}


/* ---------------- HELPERS ---------------- */

def loadConfig(fileName) {
    def props = new Properties()
    def file = libraryResource "config-prod.properties"
    props.load(new StringReader(file))
    return props
}

def slackNotify(status, props) {
    def color = status == "SUCCESS" ? "good" : "danger"

    slackSend(
        channel: props.SLACK_CHANNEL_NAME,
        message: "${props.ACTION_MESSAGE} | ENV: ${props.ENVIRONMENT} | STATUS: ${status}",
        color: color
    )
}
