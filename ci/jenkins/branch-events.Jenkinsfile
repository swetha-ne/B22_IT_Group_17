// Controller-managed pipeline: only enrolled GitHub branch events reach this job.
def jobs = [
    'feature/224002l-catalog-details': '224002L',
    'feature/224007G-user-management': '224007G',
    'feature/224047D-purchases': '224047D',
    'feature/224134R-category-management': '224134R',
    'feature/224168A-sales-management': '224168A',
    'feature/224222K-plant-management': '224222K',
    'dev': 'Group17-dev',
    'main': 'Group17-main'
]

def target = jobs[env.BRANCH_NAME]
if (!target) {
    error('Unenrolled branch.')
}
// The GitHub Branch Source also emits branch-discovery events when a PR closes.
// Restrict downstream dispatch to the actual branch-push cause.
def pushCause = currentBuild.getBuildCauses('jenkins.branch.BranchEventCause').any {
    it.shortDescription == "Push event to branch ${env.BRANCH_NAME}"
}
if (!pushCause) {
    echo 'Branch discovery only. A GitHub push event is required to dispatch tests.'
    currentBuild.result = 'NOT_BUILT'
    return
}
def commit
// Obtain the revision selected by GitHub Branch Source without executing branch code.
node('qa-linux') {
    deleteDir()
    try {
        commit = checkout(scm: scm, poll: false, changelog: false).GIT_COMMIT
    } finally {
        deleteDir()
    }
}
if (!(commit ==~ /[a-f0-9]{40}/)) {
    error('Missing discovered GitHub commit SHA.')
}
echo "Dispatch ${env.BRANCH_NAME} at ${commit} to ${target}"
// Wait outside the agent so the existing test job can use the only executor.
build job: "/${target}", parameters: [string(name: 'WEBHOOK_COMMIT', value: commit)], wait: true, propagate: true
