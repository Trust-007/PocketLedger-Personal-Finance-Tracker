# Builds PocketLedger and deploys it, with Prometheus and Grafana, to a local kind cluster.
# Safe to run again: it reuses the cluster, its secrets and its data, and rolls out the new build.
#
#   powershell -ExecutionPolicy Bypass -File scripts\deploy-local.ps1

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$cluster = "pocketledger"
$context = "kind-$cluster"   # always passed explicitly, so no other cluster can be touched
$image = "pocketledger:local"

function Assert-Success([string]$step) {
    if ($LASTEXITCODE -ne 0) { throw "$step failed (exit code $LASTEXITCODE)" }
}

function New-RandomHex([int]$bytes) {
    $buffer = New-Object byte[] $bytes
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($buffer) } finally { $rng.Dispose() }
    return -join ($buffer | ForEach-Object { $_.ToString("x2") })
}

function Test-Resource([string]$namespace, [string]$resource) {
    $found = kubectl --context $context -n $namespace get $resource --ignore-not-found -o name
    Assert-Success "Looking up $resource"
    return [bool]$found
}

# Look where winget puts kind too, for shells opened before it was installed.
$kind = (Get-Command kind -ErrorAction SilentlyContinue).Source
if (-not $kind) {
    $kind = Get-ChildItem "$env:LOCALAPPDATA\Microsoft\WinGet\Packages\Kubernetes.kind*\kind.exe" -ErrorAction SilentlyContinue |
        Select-Object -First 1 -ExpandProperty FullName
}
if (-not $kind) { throw "kind is not installed. Run: winget install Kubernetes.kind" }

docker info --format "Docker {{.ServerVersion}}"
Assert-Success "Connecting to Docker (is Docker Desktop running?)"

Write-Host "==> Cluster"
if ((& $kind get clusters) -contains $cluster) {
    Write-Host "Using the existing '$cluster' cluster"
} else {
    & $kind create cluster --config "$root\k8s\kind-config.yaml" --wait 120s
    Assert-Success "Creating the cluster"
}

Write-Host "==> Image"
docker build -t $image $root
Assert-Success "Building the image"
& $kind load docker-image $image --name $cluster
Assert-Success "Loading the image into the cluster"

Write-Host "==> Secrets"
kubectl --context $context apply -f "$root\k8s\namespaces.yaml"
Assert-Success "Creating the namespaces"
if (-not (Test-Resource "pocketledger" "secret/pocketledger-secrets")) {
    kubectl --context $context -n pocketledger create secret generic pocketledger-secrets `
        "--from-literal=db-password=$(New-RandomHex 24)" "--from-literal=jwt-secret=$(New-RandomHex 32)"
    Assert-Success "Creating the app secrets"
}
if (-not (Test-Resource "monitoring" "secret/grafana-admin")) {
    kubectl --context $context -n monitoring create secret generic grafana-admin "--from-literal=password=$(New-RandomHex 12)"
    Assert-Success "Creating the Grafana secret"
}

Write-Host "==> Deploy"
$redeploy = Test-Resource "pocketledger" "deployment/pocketledger"
kubectl --context $context apply -k "$root\k8s"
Assert-Success "Applying the manifests"
if ($redeploy) {
    # The image tag never changes, so Kubernetes has to be told there is a new build.
    kubectl --context $context -n pocketledger rollout restart deployment/pocketledger
    Assert-Success "Restarting the app"
}
foreach ($target in @("pocketledger statefulset/postgres", "pocketledger deployment/pocketledger",
                      "monitoring deployment/kube-state-metrics", "monitoring deployment/prometheus",
                      "monitoring deployment/grafana")) {
    $namespace, $resource = $target -split " "
    kubectl --context $context -n $namespace rollout status $resource --timeout=300s
    Assert-Success "Waiting for $resource"
}

Write-Host @"

PocketLedger  http://localhost:8090/swagger-ui.html
Grafana       http://localhost:3001   (user: admin)
Prometheus    http://localhost:9090

Show the Grafana password:
  `$p = kubectl --context $context -n monitoring get secret grafana-admin -o jsonpath='{.data.password}'
  [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String(`$p))
"@
