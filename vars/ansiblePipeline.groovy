def call(Map config) {

    stage('Clone') {
        git branch: config.branch,
            url: config.repoUrl
    }

    if (config.KEEP_APPROVAL_STAGE.toBoolean()) {

        stage('User Approval') {

            input(
                message: "Approve deployment to ${config.ENVIRONMENT}?"
            )
        }
    }

    stage('Playbook Execution') {

        sh """
        cd ${config.CODE_BASE_PATH}

        ansible-playbook site.yml
        """
    }

    stage('Notification') {

        slackSend(
            channel: "#${config.SLACK_CHANNEL_NAME}",
            message: "${config.ACTION_MESSAGE}"
        )
    }
}
