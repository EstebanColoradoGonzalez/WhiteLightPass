# Runs Gradle with the JDK 21 of this PC, without changing the JAVA_HOME of the user.

$AndroidProject = 'WhiteLightPassMobile'
$AppOutputs = "$AndroidProject/app/build"

function Find-Jdk21 {
    $candidates = @($env:JAVA_HOME) + @(
        Get-Item 'C:\apps\java\jdk-21*', "$env:ProgramFiles\*\jdk-21*", "$env:ProgramFiles\Android\Android Studio\jbr" -ErrorAction Ignore |
            ForEach-Object FullName)
    return $candidates | Where-Object {
        $_ -and (Test-Path "$_\bin\java.exe") -and (Get-Content "$_\release" -Raw -ErrorAction Ignore) -match 'JAVA_VERSION="21\.'
    } | Select-Object -First 1
}

# Answers false, and says so, if there is no JDK 21. The variable only changes in this process.
function Use-Jdk21 {
    $jdk = Find-Jdk21
    if (-not $jdk) {
        Add-Check 'SIN PROBAR' 'JDK 21' 'no está en este PC; instálalo o apunta JAVA_HOME a él'
        return $false
    }
    $env:JAVA_HOME = $jdk
    Write-Log "JDK: $jdk"
    return $true
}

function Start-Gradle([string] $Name, [string[]] $Tasks, [int] $LimitSeconds) {
    # If this starts the Gradle daemon, it goes off two minutes after the last use: it takes 3 GB of memory.
    $arguments = @('-p', $AndroidProject, '--console=plain', '--continue', '-Dorg.gradle.daemon.idletimeout=120000') + $Tasks
    return Start-Tool $Name $arguments $LimitSeconds -Program (Join-Path $RepositoryRoot "$AndroidProject/gradlew.bat")
}

# Gradle lists every task that it reaches. One that is not there was stopped by another.
function Get-TaskResult([string] $Text, [string] $Task) {
    if ($Text -match "(?m)^> Task :app:$Task FAILED\s*$") { return 'FALLA' }
    if ($Text -match "(?m)^> Task :app:$Task\b") { return 'OK' }
    return 'SIN PROBAR'
}

# Adds up the results of a folder of JUnit files.
function Get-TestCount([string] $Folder) {
    $count = [pscustomobject]@{ Files = 0; Passed = 0; Skipped = 0; Failed = 0 }
    foreach ($file in Get-ChildItem (Join-Path $RepositoryRoot $Folder) -Filter 'TEST-*.xml' -Recurse -ErrorAction Ignore) {
        $count.Files++
        foreach ($suite in ([xml](Get-Content -LiteralPath $file.FullName -Raw)).SelectNodes('//testsuite')) {
            $failed = [int]$suite.failures + [int]$suite.errors
            $count.Failed += $failed
            $count.Skipped += [int]$suite.skipped
            $count.Passed += [int]$suite.tests - $failed - [int]$suite.skipped
        }
    }
    return $count
}
