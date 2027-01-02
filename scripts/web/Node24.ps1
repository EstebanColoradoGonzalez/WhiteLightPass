# Runs the tools of the web project with the Node.js 24 of this PC, without changing the active version of nvm.

$WebProject = 'WhiteLightPassWeb'

function Find-Node24 {
    $candidates = @((Get-Command node -CommandType Application -ErrorAction Ignore | Select-Object -First 1).Source)
    if ($env:NVM_HOME) {
        $candidates += Get-Item "$env:NVM_HOME\v24.*\node.exe" -ErrorAction Ignore |
            Sort-Object { [version]$_.Directory.Name.Substring(1) } -Descending | ForEach-Object FullName
    }
    return $candidates | Where-Object { $_ -and (& $_ --version) -match '^v24\.' } | Select-Object -First 1
}

# Answers false, and says so, if something is missing. The variables only change in this process.
function Use-Node24 {
    $node = Find-Node24
    if (-not $node) {
        Add-Check 'SIN PROBAR' 'Node.js 24' 'no está en este PC; instálalo con "nvm install 24", que no cambia la versión activa'
        return $false
    }
    if (-not (Test-Path (Join-Path $RepositoryRoot "$WebProject/node_modules"))) {
        Add-Check 'SIN PROBAR' 'Dependencias' "ejecuta npm --prefix $WebProject ci, con Node.js 24"
        return $false
    }
    $script:Node = $node
    $env:Path = "$(Split-Path $node);$env:Path"
    $env:NO_COLOR = '1'
    Write-Log "Node.js: $node"
    return $true
}

# The program is the file that npm would start, so that only one process has to be ended.
function Start-NodeTool([string] $Name, [string] $File, [string[]] $Arguments, [int] $LimitSeconds) {
    return Start-Tool $Name (@("node_modules/$File") + $Arguments) $LimitSeconds -Program $Node -Folder $WebProject
}
