[CmdletBinding()]
param(
    [Parameter(Mandatory)][string] $AppJar,
    [Parameter(Mandatory)][string] $AppConfig,
    [Parameter(Mandatory)][string] $StateDirectory,
    [Parameter(Mandatory)][string] $BudgetEmail,
    [string] $Region = 'ap-southeast-1'
)
$ErrorActionPreference = 'Stop'

function Invoke-Group17Aws {
    param([Parameter(ValueFromRemainingArguments)][string[]] $Arguments)
    $output = & aws --region $Region --no-cli-pager @Arguments
    if ($LASTEXITCODE -ne 0) { throw "AWS command failed: $($Arguments[0]) $($Arguments[1])" }
    return ($output -join "`n")
}

function Write-Group17Json {
    param([string] $Path, $Value)
    [IO.File]::WriteAllText($Path, (ConvertTo-Json -InputObject $Value -Depth 15))
}

$account = (Invoke-Group17Aws sts get-caller-identity --query Account --output text).Trim()
if ($account -notmatch '^\d{12}$') { throw 'AWS CLI authentication failed' }
$statePath = [IO.Path]::GetFullPath($StateDirectory)
if (Test-Path -LiteralPath $statePath) { throw 'Use a new deployment state directory' }
New-Item -ItemType Directory -Path $statePath | Out-Null
$id = "g17-qa-$([Guid]::NewGuid().ToString('N').Substring(0,8))"
$expiry = [DateTime]::UtcNow.AddHours(48).ToString('yyyy-MM-dd HH:mm:ss UTC')
$bucket = "$id-$account"
$stateFile = Join-Path $statePath 'deployment.json'
$state = [ordered]@{ region = $Region; name = $id; bucket = $bucket; expiry = $expiry }
Write-Group17Json $stateFile $state

$vpc = (Invoke-Group17Aws ec2 describe-vpcs --filters 'Name=isDefault,Values=true' --query 'Vpcs[0].VpcId' --output text).Trim()
if ($vpc -eq 'None') { throw 'No default VPC is available in this region' }
$subnet = (Invoke-Group17Aws ec2 describe-subnets --filters "Name=vpc-id,Values=$vpc" 'Name=default-for-az,Values=true' --query 'Subnets[0].SubnetId' --output text).Trim()
if ($subnet -eq 'None') { throw 'No default subnet is available' }
$ami = (Invoke-Group17Aws ssm get-parameter --name /aws/service/canonical/ubuntu/server/24.04/stable/current/amd64/hvm/ebs-gp3/ami-id --query Parameter.Value --output text).Trim()
$rootDevice = (Invoke-Group17Aws ec2 describe-images --image-ids $ami --query 'Images[0].RootDeviceName' --output text).Trim()
$sg = (Invoke-Group17Aws ec2 create-security-group --group-name $id --description 'Group 17 private Jenkins access through SSM' --vpc-id $vpc --query GroupId --output text).Trim()
$state.securityGroup = $sg
Write-Group17Json $stateFile $state

$trustPath = Join-Path $statePath 'trust.json'
Write-Group17Json $trustPath @{Version='2012-10-17'; Statement=@(@{Effect='Allow'; Principal=@{Service='ec2.amazonaws.com'}; Action='sts:AssumeRole'})}
Invoke-Group17Aws iam create-role --role-name $id --assume-role-policy-document "file://$trustPath" | Out-Null
$state.role = $id
Write-Group17Json $stateFile $state
Invoke-Group17Aws iam attach-role-policy --role-name $id --policy-arn arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore | Out-Null
Invoke-Group17Aws iam create-instance-profile --instance-profile-name $id | Out-Null
$state.instanceProfile = $id
Write-Group17Json $stateFile $state
Invoke-Group17Aws iam add-role-to-instance-profile --instance-profile-name $id --role-name $id | Out-Null

$budgetPath = Join-Path $statePath 'budget.json'
$notificationsPath = Join-Path $statePath 'notifications.json'
Write-Group17Json $budgetPath @{BudgetName=$id; BudgetLimit=@{Amount='5'; Unit='USD'}; TimeUnit='MONTHLY'; BudgetType='COST'; CostFilters=@{TagKeyValue=@("user:Project`$$id")}}
Write-Group17Json $notificationsPath @(@{Notification=@{NotificationType='ACTUAL'; ComparisonOperator='GREATER_THAN'; Threshold=80; ThresholdType='PERCENTAGE'}; Subscribers=@(@{SubscriptionType='EMAIL'; Address=$BudgetEmail})})
Invoke-Group17Aws budgets create-budget --account-id $account --budget "file://$budgetPath" --notifications-with-subscribers "file://$notificationsPath" | Out-Null
$state.budget = $id
Write-Group17Json $stateFile $state

$stage = Join-Path $statePath 'package'
New-Item -ItemType Directory -Path (Join-Path $stage 'course'),(Join-Path $stage 'ci') | Out-Null
Copy-Item -LiteralPath (Resolve-Path -LiteralPath $AppJar) -Destination (Join-Path $stage 'course/qa-training-app.jar')
Copy-Item -LiteralPath (Resolve-Path -LiteralPath $AppConfig) -Destination (Join-Path $stage 'course/application.yml')
Copy-Item -LiteralPath $PSScriptRoot -Destination (Join-Path $stage 'ci/jenkins') -Recurse
$repoPath = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$gitPath = $repoPath.Replace('\','/')
$infraSha = (& git -c "safe.directory=$gitPath" -C $repoPath rev-parse HEAD).Trim()
if ($LASTEXITCODE -ne 0 -or $infraSha -notmatch '^[0-9a-f]{40}$') { throw 'Cannot identify the reviewed infrastructure commit' }
[IO.File]::WriteAllText((Join-Path $stage 'infra-ref.txt'), $infraSha)
$package = Join-Path $statePath 'package.tgz'
& tar -czf $package -C $stage course ci infra-ref.txt
if ($LASTEXITCODE -ne 0) { throw 'Package creation failed' }
$hash = (Get-FileHash -LiteralPath $package -Algorithm SHA256).Hash.ToLowerInvariant()
Invoke-Group17Aws s3api create-bucket --bucket $bucket --create-bucket-configuration "LocationConstraint=$Region" | Out-Null
$state.bucketCreated = $true
Write-Group17Json $stateFile $state
Invoke-Group17Aws s3api put-public-access-block --bucket $bucket --public-access-block-configuration 'BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true' | Out-Null
Invoke-Group17Aws s3 cp $package "s3://$bucket/package.tgz" --sse AES256 --only-show-errors | Out-Null
$state.packageUploaded = $true
Write-Group17Json $stateFile $state
$url = (Invoke-Group17Aws s3 presign "s3://$bucket/package.tgz" --expires-in 3600).Trim()
$cloudInit = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'cloud-init.sh') -Raw).Replace('__PACKAGE_URL__',$url).Replace('__PACKAGE_SHA__',$hash).Replace('__EXPIRY__',$expiry).Replace("`r`n","`n")
$userData = Join-Path $statePath 'cloud-init.txt'
[IO.File]::WriteAllText($userData,$cloudInit)
$blockPath = Join-Path $statePath 'block-device.json'
$tagsPath = Join-Path $statePath 'tags.json'
Write-Group17Json $blockPath @(@{DeviceName=$rootDevice; Ebs=@{VolumeSize=30; VolumeType='gp3'; Encrypted=$true; DeleteOnTermination=$true}})
$tags = @(@{Key='Name';Value=$id},@{Key='Project';Value=$id},@{Key='Expires';Value=$expiry})
Write-Group17Json $tagsPath @(@{ResourceType='instance';Tags=$tags},@{ResourceType='volume';Tags=$tags})
Start-Sleep -Seconds 15
$instance = (Invoke-Group17Aws ec2 run-instances --image-id $ami --instance-type t3a.medium --count 1 --network-interfaces "DeviceIndex=0,SubnetId=$subnet,Groups=$sg,AssociatePublicIpAddress=true,DeleteOnTermination=true" --iam-instance-profile "Name=$id" --credit-specification CpuCredits=standard --metadata-options 'HttpTokens=required,HttpPutResponseHopLimit=1,HttpEndpoint=enabled' --block-device-mappings "file://$blockPath" --tag-specifications "file://$tagsPath" --instance-initiated-shutdown-behavior terminate --user-data "file://$userData" --client-token $id --query 'Instances[0].InstanceId' --output text).Trim()
$state.instance = $instance
Write-Group17Json $stateFile $state
Write-Host "Instance $instance launched. Wait for SSM and cloud-init, then verify Jenkins."
Write-Host "Use the deployment file $stateFile to track and clean up lab resources."
