[CmdletBinding(SupportsShouldProcess)]
param([Parameter(Mandatory)][string] $DeploymentState)
$ErrorActionPreference = 'Stop'
$state = Get-Content -LiteralPath $DeploymentState -Raw | ConvertFrom-Json
if ($state.name -notmatch '^g17-qa-[a-f0-9]{8}$' -or $state.bucket -notmatch "^$($state.name)-[0-9]{12}$") {
    throw 'The deployment record does not describe a Group 17 lab'
}
$region = $state.region
function Invoke-Group17Cleanup {
    param([Parameter(ValueFromRemainingArguments)][string[]] $Arguments)
    & aws --region $region --no-cli-pager @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Cleanup command failed: $($Arguments[0]) $($Arguments[1])" }
}
$account = (Invoke-Group17Cleanup sts get-caller-identity --query Account --output text).Trim()
if ($state.bucket -ne "$($state.name)-$account") { throw 'The AWS account does not match the deployment' }
if (-not $PSCmdlet.ShouldProcess($state.name, 'Terminate the lab and remove its dedicated AWS resources')) { return }
if ($state.instance) {
    $name = (Invoke-Group17Cleanup ec2 describe-instances --instance-ids $state.instance --query "Reservations[0].Instances[0].Tags[?Key=='Name'].Value | [0]" --output text)
    if ($name -ne $state.name) { throw 'Instance name tag does not match the deployment' }
    Invoke-Group17Cleanup ec2 terminate-instances --instance-ids $state.instance | Out-Null
    Invoke-Group17Cleanup ec2 wait instance-terminated --instance-ids $state.instance
}
if ($state.packageUploaded) {
    Invoke-Group17Cleanup s3api delete-object --bucket $state.bucket --key package.tgz | Out-Null
}
if ($state.bucketCreated) {
    Invoke-Group17Cleanup s3api delete-bucket --bucket $state.bucket
}
if ($state.securityGroup) {
    Invoke-Group17Cleanup ec2 delete-security-group --group-id $state.securityGroup
}
if ($state.instanceProfile) {
    Invoke-Group17Cleanup iam remove-role-from-instance-profile --instance-profile-name $state.instanceProfile --role-name $state.role
    Invoke-Group17Cleanup iam delete-instance-profile --instance-profile-name $state.instanceProfile
}
if ($state.role) {
    Invoke-Group17Cleanup iam detach-role-policy --role-name $state.role --policy-arn arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore
    Invoke-Group17Cleanup iam delete-role --role-name $state.role
}
if ($state.budget) {
    Invoke-Group17Cleanup budgets delete-budget --account-id $account --budget-name $state.budget
}
Write-Host 'Group 17 lab resources removed. Verify the AWS bill and exported evidence.'
