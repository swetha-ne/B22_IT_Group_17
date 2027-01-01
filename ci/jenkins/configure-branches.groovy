import com.cloudbees.plugins.credentials.SystemCredentialsProvider
import com.cloudbees.plugins.credentials.domains.Domain
import hudson.model.ParametersDefinitionProperty
import hudson.model.StringParameterDefinition
import hudson.triggers.SCMTrigger
import jenkins.branch.BranchSource
import jenkins.branch.DefaultBranchPropertyStrategy
import jenkins.branch.NoTriggerBranchProperty
import jenkins.branch.NoTriggerMultiBranchQueueDecisionHandler.SuppressionStrategy
import jenkins.model.Jenkins
import jenkins.scm.impl.trait.RegexSCMHeadFilterTrait
import org.jenkinsci.plugins.configfiles.GlobalConfigFiles
import org.jenkinsci.plugins.configfiles.groovy.GroovyScript
import org.jenkinsci.plugins.github_branch_source.BranchDiscoveryTrait
import org.jenkinsci.plugins.github_branch_source.GitHubAppCredentials
import org.jenkinsci.plugins.github_branch_source.GitHubSCMSource
import org.jenkinsci.plugins.pipeline.multibranch.defaults.PipelineBranchDefaultsProjectFactory
import org.jenkinsci.plugins.workflow.job.WorkflowJob
import org.jenkinsci.plugins.workflow.job.properties.PipelineTriggersJobProperty
import org.jenkinsci.plugins.workflow.multibranch.WorkflowMultiBranchProject

assert infraSha ==~ /[a-f0-9]{40}/
assert appCredentialId
def jenkins = Jenkins.get()
def store = SystemCredentialsProvider.getInstance().getStore()
assert store.getCredentials(Domain.global()).any { it.id == appCredentialId && it instanceof GitHubAppCredentials }
def names = ['224002L', '224007G', '224047D', '224134R', '224168A', '224222K', 'Group17-dev', 'Group17-main']
def jobs = names.collect { jenkins.getItem(it) }
assert jobs.every { it instanceof WorkflowJob && it.definition.scm.branches.size() == 1 }

def scriptId = 'group17-branch-events-jenkinsfile'
def provider = jenkins.getDescriptorByType(GroovyScript.GroovyConfigProvider)
GlobalConfigFiles.get().save(new GroovyScript(scriptId, 'Group 17 push event routing',
    "Reviewed Git commit ${infraSha}", pipelineText, provider.providerId))
def folder = jenkins.getItem('Group17-branch-events') ?: jenkins.createProject(WorkflowMultiBranchProject, 'Group17-branch-events')
assert folder instanceof WorkflowMultiBranchProject
def factory = new PipelineBranchDefaultsProjectFactory()
factory.setScriptId(scriptId)
factory.setUseSandbox(true)
folder.setProjectFactory(factory)

def source = new GitHubSCMSource('swetha-ne', 'B22_IT_Group_17', 'https://github.com/swetha-ne/B22_IT_Group_17', false)
source.setId('group17-github-branch-source')
source.setCredentialsId(appCredentialId)
source.setTraits([
    new BranchDiscoveryTrait(3),
    new RegexSCMHeadFilterTrait('(?:dev|main|feature/(?:224002l-catalog-details|224007G-user-management|224047D-purchases|224134R-category-management|224168A-sales-management|224222K-plant-management))')
])
def suppressIndexing = new NoTriggerBranchProperty()
suppressIndexing.setTriggeredBranchesRegex('.*')
suppressIndexing.setStrategy(SuppressionStrategy.INDEXING)
def branchSource = new BranchSource(source)
branchSource.setStrategy(new DefaultBranchPropertyStrategy(suppressIndexing))
folder.getSourcesList().replaceBy([branchSource])
folder.setDescription('GitHub push event routing for the six member branches, dev and main. Test evidence remains in the existing jobs.')
folder.save()

// Preserve existing build history and job permissions. Remove scheduled SCM triggers only.
jobs.each { job ->
    job.definition.scm.branches[0].setName(infraSha)
    job.definition.setLightweight(false)
    def parameters = job.getProperty(ParametersDefinitionProperty)
    if (!parameters?.getParameterDefinition('WEBHOOK_COMMIT')) {
        def definitions = (parameters?.parameterDefinitions ?: []) + [new StringParameterDefinition('WEBHOOK_COMMIT', '', 'Leave empty for a manual build of the current branch head')]
        if (parameters) job.removeProperty(ParametersDefinitionProperty)
        job.addProperty(new ParametersDefinitionProperty(definitions))
    }
    def triggers = job.getProperty(PipelineTriggersJobProperty)
    if (triggers?.triggers?.any { it instanceof SCMTrigger }) {
        def retained = triggers.triggers.findAll { !(it instanceof SCMTrigger) }
        job.removeProperty(PipelineTriggersJobProperty)
        if (retained) job.addProperty(new PipelineTriggersJobProperty(retained))
    }
    job.save()
    println("${job.name}: pinned ${infraSha}, triggers=${job.triggers.values()*.class.simpleName}")
}
println('Configured Group17-branch-events; scan once to discover the eight enrolled branches.')
