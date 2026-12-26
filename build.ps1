param([string]$GameJar)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $out = Join-Path 'build' ([guid]::NewGuid().ToString('N'))
    $lib = 'libs/heroes_task_lib-1.0-SNAPSHOT.jar'
    $sources = (Get-ChildItem 'src/programs/*.java').FullName
    javac --release 17 -encoding UTF-8 -cp $lib -d "$out/classes" $sources
    if ($LASTEXITCODE) { throw 'Compilation failed' }
    jar --create --file "$out/obf.jar" -C "$out/classes" programs
    if ($LASTEXITCODE) { throw 'Packaging failed' }
    javac --release 17 -encoding UTF-8 -cp "$lib;$out/obf.jar" -d "$out/test" tests/Checks.java
    if ($LASTEXITCODE) { throw 'Test compilation failed' }
    java -cp "$lib;$out/obf.jar;$out/test" Checks
    if ($LASTEXITCODE) { throw 'Tests failed' }
    if ($GameJar) {
        $game = (Resolve-Path -LiteralPath $GameJar).Path
        javac --release 17 -encoding UTF-8 -cp $game -d "$out/test" tests/GameCheck.java
        if ($LASTEXITCODE) { throw 'Game check compilation failed' }
        New-Item -ItemType Directory "$out/jars" | Out-Null
        Copy-Item "$out/obf.jar" "$out/jars/"
        Push-Location $out
        try {
            java -cp "$game;test" GameCheck
            if ($LASTEXITCODE) { throw 'Game check failed' }
        } finally { Pop-Location }
    }
    Copy-Item "$out/obf.jar" 'obf.jar' -Force
    Write-Output 'Ready: obf.jar'
} finally { Pop-Location }
