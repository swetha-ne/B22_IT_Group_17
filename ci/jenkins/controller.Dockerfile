FROM jenkins/jenkins:lts-jdk21
RUN jenkins-plugin-cli --plugins workflow-aggregator git pipeline-utility-steps junit role-strategy allure-jenkins-plugin github-branch-source pipeline-multibranch-defaults
ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false -Xmx512m"
COPY init.groovy /usr/share/jenkins/ref/init.groovy.d/10-group17.groovy
