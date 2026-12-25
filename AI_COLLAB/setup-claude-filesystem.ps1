$ErrorActionPreference = "Stop"

# Run this script from the repository clone. Only this repository root is exposed to Claude.
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$configDir = Join-Path $env:APPDATA "Claude"
$configPath = Join-Path $configDir "claude_desktop_config.json"

if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
    throw "Node.js is not installed or not on PATH. Install the current Node.js LTS, reopen PowerShell, then run this script again."
}
$nodeMajor = [int](& node -p "Number(process.versions.node.split('.')[0])")
if ($nodeMajor -lt 24) {
    throw "Node.js 24 or later is required by the current Filesystem MCP server. Installed major version: $nodeMajor. Install Node.js 24 LTS, reopen PowerShell, then run this script again."
}
if (-not (Get-Command npx -ErrorAction SilentlyContinue)) {
    throw "npx is not available. Repair/reinstall Node.js 24 LTS with npm, reopen PowerShell, then run this script again."
}

New-Item -ItemType Directory -Force -Path $configDir | Out-Null

$config = [ordered]@{}
if (Test-Path $configPath) {
    $raw = Get-Content -Raw -Path $configPath
    if (-not [string]::IsNullOrWhiteSpace($raw)) {
        try {
            $parsed = $raw | ConvertFrom-Json
            foreach ($property in $parsed.PSObject.Properties) {
                $config[$property.Name] = $property.Value
            }
        }
        catch { throw "Existing Claude config is not valid JSON. No changes made. Fix it first: $configPath" }
    }
    $backup = "$configPath.backup-$(Get-Date -Format 'yyyyMMdd-HHmmss')"
    Copy-Item -LiteralPath $configPath -Destination $backup
    Write-Host "Backup created: $backup"
}

if (-not $config.Contains("mcpServers") -or $null -eq $config["mcpServers"]) {
    $config["mcpServers"] = [ordered]@{}
}
elseif ($config["mcpServers"] -isnot [System.Collections.IDictionary]) {
    $servers = [ordered]@{}
    foreach ($property in $config["mcpServers"].PSObject.Properties) {
        $servers[$property.Name] = $property.Value
    }
    $config["mcpServers"] = $servers
}

$config["mcpServers"]["city-awakening-workspace"] = [ordered]@{
    command = "npx"
    args = @(
        "-y",
        "@modelcontextprotocol/server-filesystem@2.4.1",
        $repoRoot
    )
}

$json = $config | ConvertTo-Json -Depth 30
Set-Content -LiteralPath $configPath -Value $json -Encoding UTF8

Write-Host ""
Write-Host "Claude Filesystem MCP configured."
Write-Host "Allowed folder: $repoRoot"
Write-Host "Config: $configPath"
Write-Host "Next: fully quit Claude Desktop and start it again."
Write-Host "In Claude, open + > Connectors and confirm city-awakening-workspace tools are listed."
Write-Host "Do not grant additional folders unless you explicitly intend to share them."
