$ErrorActionPreference = 'Stop'
$project = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$tomcat = Join-Path $project 'local-tools\apache-tomcat-10.1.63'
$maven = 'C:\Users\USER\OneDrive\Documents\apache-maven-3.10.3\bin\mvn.cmd'
$javaHome = Split-Path (Split-Path (Get-Command java -ErrorAction Stop).Source -Parent) -Parent

if (-not (Test-Path (Join-Path $tomcat 'bin\catalina.bat'))) {
    throw "Portable Tomcat folder not found: $tomcat"
}
if (-not (Test-Path $maven)) {
    throw "Maven not found at $maven. Edit the Maven path in this script."
}

$dbUser = Read-Host 'MySQL user (press Enter for root)'
if ([string]::IsNullOrWhiteSpace($dbUser)) { $dbUser = 'root' }
$oldUrl = $env:DB_URL
$oldUser = $env:DB_USER
$oldPassword = $env:DB_PASSWORD
$oldDemoPassword = $env:LOCAL_DEMO_PASSWORD
$oldJavaHome = $env:JAVA_HOME
$oldJreHome = $env:JRE_HOME
$secret = Read-Host 'MySQL password (blank if none)' -AsSecureString
$pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
$demoSecret = Read-Host 'Choose a temporary password for demo accounts (10 characters minimum)' -AsSecureString
$demoPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($demoSecret)
try {
    $env:DB_URL = 'jdbc:mysql://localhost:3306/gestion_maintenance?useSSL=false&serverTimezone=UTC&characterEncoding=UTF-8'
    $env:DB_USER = $dbUser
    $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    $env:LOCAL_DEMO_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($demoPointer)
    $env:JAVA_HOME = $javaHome
    $env:JRE_HOME = $javaHome

    Push-Location $project
    try {
        & $maven -B -ntp package
        if ($LASTEXITCODE -ne 0) { throw 'Maven build failed.' }

        $classes = Join-Path $env:TEMP 'gestion-maintenance-local-demo'
        New-Item -ItemType Directory -Force -Path $classes | Out-Null
        $classpath = (Join-Path $project 'target\maintenance\WEB-INF\classes') + ';' + (Join-Path $project 'target\maintenance\WEB-INF\lib\mysql-connector-j-8.4.0.jar') + ';' + (Join-Path $project 'target\maintenance\WEB-INF\lib\jbcrypt-0.4.jar')
        & javac -cp $classpath -d $classes (Join-Path $project 'scripts\LocalDemoSetup.java')
        if ($LASTEXITCODE -ne 0) { throw 'Could not compile local demo setup.' }
        Write-Host 'Connecting to MySQL and preparing demo data...'
        $setupLog = Join-Path $env:TEMP 'gestion-maintenance-local-setup.log'
        $setupOutput = & java -cp ($classes + ';' + $classpath) LocalDemoSetup 2>&1
        $setupExit = $LASTEXITCODE
        $setupOutput | Out-String | Set-Content -LiteralPath $setupLog
        $setupOutput | ForEach-Object { Write-Host $_ }
        if ($setupExit -ne 0) {
            Write-Host "Setup details saved to $setupLog"
            throw "Local demo setup exited with code $setupExit. See the Java/MySQL error above."
        }

        Copy-Item -LiteralPath (Join-Path $project 'target\maintenance.war') -Destination (Join-Path $tomcat 'webapps\maintenance.war') -Force
        Write-Host 'Open http://localhost:8080/maintenance/login after Tomcat starts.'
        Write-Host 'Press Ctrl+C in this terminal to stop Tomcat.'
        Push-Location (Join-Path $tomcat 'bin')
        try { & .\catalina.bat run }
        finally { Pop-Location }
    } finally { Pop-Location }
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($demoPointer)
    $env:DB_URL = $oldUrl
    $env:DB_USER = $oldUser
    $env:DB_PASSWORD = $oldPassword
    $env:LOCAL_DEMO_PASSWORD = $oldDemoPassword
    $env:JAVA_HOME = $oldJavaHome
    $env:JRE_HOME = $oldJreHome
}
