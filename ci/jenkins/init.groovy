import groovy.json.JsonSlurper
import hudson.model.Item
import hudson.model.Node
import hudson.security.HudsonPrivateSecurityRealm
import hudson.slaves.DumbSlave
import hudson.slaves.JNLPLauncher
import hudson.triggers.SCMTrigger
import hudson.plugins.git.GitSCM
import hudson.plugins.git.BranchSpec
import hudson.plugins.git.UserRemoteConfig
import java.util.regex.Pattern
import jenkins.model.Jenkins
import org.jenkinsci.plugins.workflow.cps.CpsScmFlowDefinition
import org.jenkinsci.plugins.workflow.job.WorkflowJob
import org.jenkinsci.plugins.workflow.job.properties.PipelineTriggersJobProperty
import com.synopsys.arc.jenkins.plugins.rolestrategy.RoleType
import com.michelin.cio.hudson.plugins.rolestrategy.RoleBasedAuthorizationStrategy
import com.michelin.cio.hudson.plugins.rolestrategy.Role
import com.michelin.cio.hudson.plugins.rolestrategy.PermissionEntry
import org.allurereport.jenkins.tools.AllureCommandlineInstallation
import hudson.model.ParametersDefinitionProperty
import hudson.model.StringParameterDefinition

def jenkins = Jenkins.get()
def members = ['224002L', '224134R', '224222K', '224168A', '224007G', '224047D']
def accountFile = new File('/run/group17/accounts.json')
def credentials = new JsonSlurper().parse(accountFile)
def realm = new HudsonPrivateSecurityRealm(false)
(['admin'] + members).each { name ->
    if (realm.getUser(name) == null) {
        realm.createAccount(name, credentials[name] as String)
    }
}
jenkins.setSecurityRealm(realm)
def authorization = new RoleBasedAuthorizationStrategy()
def admin = new Role('administrator', Pattern.compile('.*'), [Jenkins.ADMINISTER] as Set, 'Lab administrator')
def reader = new Role('team-reader', Pattern.compile('.*'), [Jenkins.READ, Item.READ] as Set, 'Read team reports')
def globalRoles = authorization.getRoleMap(RoleType.Global)
def itemRoles = authorization.getRoleMap(RoleType.Project)
globalRoles.addRole(admin)
globalRoles.addRole(reader)
globalRoles.assignRole(admin, PermissionEntry.user('admin'))
members.each { member ->
    globalRoles.assignRole(reader, PermissionEntry.user(member))
    def role = new Role("build-${member}", Pattern.compile('^' + Pattern.quote(member) + '$'), [Item.BUILD, Item.CANCEL] as Set, 'Own member job')
    itemRoles.addRole(role)
    itemRoles.assignRole(role, PermissionEntry.user(member))
}
jenkins.setAuthorizationStrategy(authorization)
jenkins.setNumExecutors(0)
jenkins.setSlaveAgentPort(-1)

if (!jenkins.getNode('qa-linux')) {
    def node = new DumbSlave('qa-linux', '/opt/group17/agent', new JNLPLauncher())
    node.setNumExecutors(1)
    node.setMode(Node.Mode.EXCLUSIVE)
    node.setLabelString('qa-linux')
    jenkins.addNode(node)
}
jenkins.save()
new File('/run/group17-agent/secret').text = jenkins.getNode('qa-linux').toComputer().getJnlpMac()

def allureTool = jenkins.getDescriptorByType(AllureCommandlineInstallation.DescriptorImpl)
allureTool.setInstallations(new AllureCommandlineInstallation('allure-2', '/opt/group17/allure', []))
allureTool.save()

def repo = 'https://github.com/swetha-ne/B22_IT_Group_17.git'
def infraRef = System.getenv('GROUP17_INFRA_REF') ?: '*/feature/jenkins-infra'
def jobs = members + ['Group17-dev', 'Group17-main', 'Group17-reviewed-pr']
jobs.each { name ->
    if (jenkins.getItem(name) == null) {
        def job = jenkins.createProject(WorkflowJob, name)
        def scm = new GitSCM([new UserRemoteConfig(repo, null, null, null)],
                             [new BranchSpec(infraRef)], null, null, [])
        def definition = new CpsScmFlowDefinition(scm, 'ci/jenkins/Jenkinsfile')
        definition.setLightweight(!infraRef.matches('[0-9a-f]{40}'))
        job.setDefinition(definition)
        if (name == 'Group17-reviewed-pr') {
            job.addProperty(new ParametersDefinitionProperty([
                new StringParameterDefinition('PR_NUMBER', '', 'Reviewed PR number'),
                new StringParameterDefinition('REVIEWED_MERGE_SHA', '', 'Exact reviewed merge commit')
            ]))
        } else {
            job.addProperty(new PipelineTriggersJobProperty([new SCMTrigger('H/5 * * * *')]))
        }
        job.save()
    }
}
jenkins.save()
