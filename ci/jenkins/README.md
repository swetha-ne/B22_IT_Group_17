# Group 17 Linux Jenkins lab

The trusted pipeline is `ci/jenkins/Jenkinsfile`. The AWS bootstrap pins this pipeline to the reviewed infrastructure commit. An administrator updates the pinned commit after reviewing future pipeline changes. Keep Jenkins controller executors at zero. The dedicated `qa-linux` agent has one executor, so member jobs and group builds share the same capacity. Member test code runs in the disposable Docker test environment.

## Local pilot

From the repository root, using the course JAR and configuration outside the repository:

```powershell
python ci/run_lab.py --member 224002L --checkout . --app-jar ../IS4600_Group_Assignment_2026_Task3/qa-training-app.jar --app-config ../IS4600_Group_Assignment_2026_Task3/application.yml --results ci-results/pilot-1
python ci/validate_results.py --member 224002L --results ci-results/pilot-1 --manifest ci/profiles/224002L.json
```

The runner returns Maven's status. The second command returns 0 for a complete pass, 2 if only exact known defects were reproduced, or 1 for an invalid or unexpected result. Use a new results directory for each run. Use Allure 2 CLI to open the resulting report.

```bash
allure generate ci-results/pilot-1/allure-results --clean -o ci-results/pilot-1/report
allure open ci-results/pilot-1/report
```

## AWS launch

The deployment script uses the authenticated AWS CLI, a private staging bucket and an EC2 Systems Manager role. It launches a Singapore t3a.medium with a 30 GB gp3 disk, Standard CPU credits and a 48-hour termination timer. The security group has no inbound rules. Review the exact infrastructure branch and run the pilot before launching.

```powershell
aws sts get-caller-identity
& ./ci/jenkins/deploy.ps1 -AppJar ../IS4600_Group_Assignment_2026_Task3/qa-training-app.jar -AppConfig ../IS4600_Group_Assignment_2026_Task3/application.yml -StateDirectory ../output/aws-lab-state -BudgetEmail YOUR_EMAIL
```

The state directory is outside Git. It contains deployment identifiers and a private copy of the course files used to bootstrap the lab. Treat it as private.

After the instance registers with Systems Manager, open an administrator session and inspect `/var/log/cloud-init-output.log` and `systemctl status group17-agent`. Generated Jenkins credentials are stored on the host at `/opt/group17/secrets/accounts.json`, readable by the administrator. Distribute each individual credential privately. The agent secret is separate.

For Jenkins access, install the AWS Session Manager plugin locally and run:

```powershell
aws ssm start-session --region ap-southeast-1 --target INSTANCE_ID --document-name AWS-StartPortForwardingSession --parameters 'portNumber=8080,localPortNumber=18080'
```

Open `http://127.0.0.1:18080` while the tunnel is active. Each member needs separately authorized SSM access or an administrator-configured private network path. The Jenkins login alone cannot establish an SSM tunnel.

### Optional public HTTPS access

For a short-lived group lab with a public IPv4 address, `public-https.sh` configures Nginx and a trusted Let's Encrypt IP-address certificate on the same EC2 host. Jenkins stays bound to the host loopback interface. The member and administrator roles remain active.

Run the following phases on EC2 through an authorized Systems Manager root session.

```bash
bash ci/jenkins/public-https.sh prepare PUBLIC_IPV4
# Authorize inbound TCP 80 in the lab security group and verify the ACME probe.
bash ci/jenkins/public-https.sh enable PUBLIC_IPV4
bash ci/jenkins/public-https.sh configure-jenkins PUBLIC_IPV4
# Authorize inbound TCP 443 after the certificate and proxy checks succeed.
```

Port 80 redirects ordinary requests to HTTPS and permits ACME validation. Port 443 is the public dashboard. Ports 8080 and the application/database ports stay private. Nginx rate-limits browser login requests. The public certificate is tied to the current EC2 IPv4 address. If the instance is stopped and its address changes, configure a new certificate for the new address.

Check that anonymous job API requests return 401 or 403, member credentials can authenticate, existing job permissions hold, and the Linux agent remains online. The same host, address and disk are used. The certificate is free.

### Optional custom domain

If the lab uses a domain you control, create an A record for the chosen subdomain pointing to the EC2 public IPv4 address. Once it resolves, run the following through the authorized Systems Manager root session on the already configured public HTTPS host.

```bash
bash ci/jenkins/public-domain.sh jenkins.example.com EC2_PUBLIC_IPV4
```

This creates a separate hostname-based Nginx virtual host, obtains a free Let's Encrypt domain certificate, and updates Jenkins's canonical URL after verifying HTTPS. The original IP virtual host remains available. Use the subdomain in the users' browsers. At lab expiry, remove or repoint the subdomain's A record so it cannot point to a released IPv4 address.

Test 224002L first. Run twice with a fresh database and review Allure evidence. Check `free -m`, `docker stats --no-stream`, `df -h` and CPU credits. If sustained swap or OOM prevents reliable execution, stop the instance, resize to t3a.large and restart it.

## Enrolling the other modules

Each member adds tagged Cucumber scenarios (including `@allure.label.owner:STUDENT_ID` at feature level), a fixture named `src/test/resources/data/MODULE/STUDENT_ID_LOWERCASE.sql`, and a manifest named `ci/profiles/STUDENT_ID.json` listing exact expected case IDs. Add known defect signatures only for documented defects. The profile branch names for members who have not created them yet are proposed names in the Jenkinsfile. The maintainer updates them to the actual reviewed branch names before enabling their builds.

The fixture runs in a newly created schema called `qa_g17_student_id_lowercase`. Prefer SQL without a hard-coded `USE` statement. Cases must carry the student ID, their unique case ID, and either `@api` or `@ui`. Additional task-specific tags may be required through the manifest's optional `requiredTags` map. For example:

```json
{
  "caseIds": ["@PLANT-API-001", "@PLANT-UI-001"],
  "requiredTags": {"@PLANT-API-001": ["@api"], "@PLANT-UI-001": ["@ui"]},
  "knownFailures": {}
}
```

Individual jobs run the fixed member tag. Group17-dev and Group17-main run the integrated suites for their corresponding branches. Group17-reviewed-pr is a maintainer-only manual job that requires the reviewed merge SHA and PR number. The group build records missing fixtures or manifests as an incomplete coverage failure.

## Automatic pull request builds (GitHub App and webhook)

The separate `Group17-pull-requests` Multibranch Pipeline discovers origin pull requests and uses GitHub's proposed merge revision. It uses a controller-managed Jenkinsfile pinned to the reviewed infrastructure commit, with the same isolated test runner and group coverage validation. Fork PRs are excluded by the branch source. The pipeline validates the source branch and target (`dev` or `main`) before running tests. PRs targeting a branch that lacks member fixtures/manifests report incomplete coverage.

Both `github-branch-source` and `pipeline-multibranch-defaults` must be installed and active on the controller. The controller Dockerfile installs these for new deployments. On an existing lab, install them from Manage Jenkins / Plugins before configuring the folder.

From a reviewed, committed infrastructure checkout, configure the folder and generate the webhook secret in the private deployment-state directory:

```powershell
python ci/jenkins/configure_pr.py --state ../output/aws-lab-state
```

Use the actual state path if the infrastructure checkout is a separate worktree. Anonymous discovery is available for public-repository testing while app authorization is pending. A repository owner should create or approve a GitHub App installed on `swetha-ne/B22_IT_Group_17`, with Contents and Pull requests read, Metadata read, and Commit statuses read/write. Enable push and pull request events. Use the HTTPS webhook URL `https://jenkins.lakshan.online/github-webhook/` and the saved `github-webhook-secret.txt` value. The webhook secret belongs in the App's webhook secret field, and the App private key belongs in Jenkins Credentials, neither in Git.

Add the App credential in Jenkins as kind GitHub App with its App ID and a Jenkins-compatible private key. Restrict it to the group repository, with read-only access to contents in build contexts. Then select it for the branch source:

```powershell
python ci/jenkins/configure_pr.py --state ../output/aws-lab-state --app-credential-id group17-github-app
```

Scan the multibranch folder initially. Open or update an eligible PR and verify that GitHub reports a successful webhook delivery, a PR child job appears, Jenkins publishes Allure results, and GitHub receives the corresponding commit status.

## Automatic member and integration builds

After installing the App and configuring the signed webhook above, configure the push-event Multibranch Pipeline from a reviewed infrastructure commit:

```powershell
python ci/jenkins/configure_pr.py --state ../output/aws-lab-state --app-credential-id group17-github-app --branch-events
```

Scan `Group17-branch-events` once to discover the eight enrolled branches. Initial indexing is suppressed for test dispatch. A push webhook selects the exact branch and discovered commit, then the controller-managed `branch-events.Jenkinsfile` starts the matching individual, dev or main job. The existing jobs retain their history, permissions and Allure reports. The dispatcher waits for the test result outside the shared Linux executor. Scheduled SCM polling is removed from the eight jobs. For a manual run, select Build with Parameters and leave `WEBHOOK_COMMIT` empty to test the latest branch head. The reviewed-PR job remains manually triggered.

## Closing the lab

Export the Jenkins Allure reports, raw results, JUnit XML, coverage files and relevant logs before the expiry. The cleanup command below terminates the lab and removes the dedicated staging bucket, security group, IAM role/profile and budget using the deployment record. Check the billing dashboard for remaining charges.

```powershell
& ./ci/jenkins/cleanup.ps1 -DeploymentState ../output/aws-lab-state/deployment.json -Confirm
```
