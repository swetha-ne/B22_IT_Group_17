import com.cloudbees.plugins.credentials.CredentialsScope
import com.cloudbees.plugins.credentials.SystemCredentialsProvider
import com.cloudbees.plugins.credentials.domains.Domain
import hudson.util.Secret
import jenkins.branch.BranchSource
import jenkins.model.Jenkins
import jenkins.scm.api.mixin.ChangeRequestCheckoutStrategy
import jenkins.scm.impl.trait.RegexSCMHeadFilterTrait
import org.jenkinsci.plugins.configfiles.GlobalConfigFiles
import org.jenkinsci.plugins.configfiles.groovy.GroovyScript
import org.jenkinsci.plugins.github.config.GitHubPluginConfig
import org.jenkinsci.plugins.github.config.HookSecretConfig
import org.jenkinsci.plugins.github_branch_source.GitHubAppCredentials
import org.jenkinsci.plugins.github_branch_source.GitHubSCMSource
import org.jenkinsci.plugins.github_branch_source.OriginPullRequestDiscoveryTrait
import org.jenkinsci.plugins.pipeline.multibranch.defaults.PipelineBranchDefaultsProjectFactory
import org.jenkinsci.plugins.plaincredentials.impl.StringCredentialsImpl
import org.jenkinsci.plugins.workflow.multibranch.WorkflowMultiBranchProject

// The administrator provides these bindings using configure_pr.py.
assert infraSha ==~ /[a-f0-9]{40}/
assert pipelineText.contains('__GROUP17_PR_INFRA_SHA__')
assert webhookSecret.size() >= 32

def jenkins = Jenkins.get()
def folderName = 'Group17-pull-requests'
def scriptId = 'group17-pr-managed-jenkinsfile'
def hookCredentialId = 'group17-github-webhook-secret'
def store = SystemCredentialsProvider.getInstance().getStore()
if (appCredentialId && !store.getCredentials(Domain.global()).any {
        it.id == appCredentialId && it instanceof GitHubAppCredentials
    }) {
    throw new IllegalStateException('The authorized GitHub App credential must exist in the global store.')
}
def existing = store.getCredentials(Domain.global()).find { it.id == hookCredentialId }
def credential = new StringCredentialsImpl(CredentialsScope.SYSTEM, hookCredentialId,
    'Group 17 GitHub webhook signature', Secret.fromString(webhookSecret))
if (existing) {
    if (existing.secret.plainText != webhookSecret) {
        throw new IllegalStateException('Hook secret mismatch. Use the saved deployment secret.')
    }
} else {
    assert store.addCredentials(Domain.global(), credential)
}

def github = jenkins.getDescriptorByType(GitHubPluginConfig)
def hooks = github.getHookSecretConfigs().findAll { it.credentialsId != hookCredentialId }
github.setHookSecretConfigs(hooks + [new HookSecretConfig(hookCredentialId, 'SHA256')])
github.save()

def script = pipelineText.replace('__GROUP17_PR_INFRA_SHA__', infraSha)
def provider = jenkins.getDescriptorByType(GroovyScript.GroovyConfigProvider)
def managed = new GroovyScript(scriptId, 'Group 17 automatic PR pipeline',
    "Reviewed Git commit ${infraSha}", script, provider.providerId)
GlobalConfigFiles.get().save(managed)

def folder = jenkins.getItem(folderName)
if (folder == null) {
    folder = jenkins.createProject(WorkflowMultiBranchProject, folderName)
}
assert folder instanceof WorkflowMultiBranchProject
def factory = new PipelineBranchDefaultsProjectFactory()
factory.setScriptId(scriptId)
factory.setUseSandbox(true)
folder.setProjectFactory(factory)

def source = new GitHubSCMSource('swetha-ne', 'B22_IT_Group_17',
    'https://github.com/swetha-ne/B22_IT_Group_17', false)
source.setId('group17-github-pr-source')
if (appCredentialId) {
    source.setCredentialsId(appCredentialId)
}
source.setTraits([
    new OriginPullRequestDiscoveryTrait([ChangeRequestCheckoutStrategy.MERGE] as Set),
    new RegexSCMHeadFilterTrait('PR-[0-9]+')
])
folder.getSourcesList().replaceBy([new BranchSource(source)])
folder.setDescription('Automatic origin pull request validation using a reviewed controller-managed Jenkinsfile. Combined suites, isolated Docker environment and Allure results.')
folder.save()
println("Configured ${folder.fullName} with ${source.traits*.class.simpleName}, infrastructure ${infraSha}.")
println(appCredentialId ? 'GitHub App scan credential selected.' : 'Anonymous public-repository discovery; GitHub App installation pending.')
