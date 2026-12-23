$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$version = ((Get-Content gradle.properties | Select-String '^mod_version=').Line -split '=')[1]
$jar = [IO.Compression.ZipFile]::OpenRead((Get-Item "build/libs/agartha-$version.jar").FullName)
try {
    $json = @{}
    foreach ($entry in $jar.Entries) {
        if ($entry.Name.EndsWith('.json')) {
            $reader = [IO.StreamReader]::new($entry.Open())
            try { $json[$entry.FullName] = $reader.ReadToEnd() | ConvertFrom-Json } finally { $reader.Dispose() }
        }
        if ($entry.FullName -match 'routeqa/') { throw 'QA bundled' }
    }
    $goal = $json['data/agartha/advancement/archive/people.json']
    if ($goal.requirements.Count -ne 3) { throw 'requirements' }
    foreach ($role in 'guide','healer','seer') {
        $path = "assets/agartha/textures/entity/$role.png"
        $stream = $jar.GetEntry($path).Open()
        try {
            $hash = (Get-FileHash -InputStream $stream).Hash
            if ($hash -ne (Get-FileHash "src/main/resources/$path").Hash) { throw $role }
        } finally { $stream.Dispose() }
        if ($goal.criteria.$role.conditions.entity.type -ne "agartha:$role") { throw $role }
        foreach ($lang in 'ru_ru','en_us') {
            $dict = $json["assets/agartha/lang/$lang.json"]
            foreach ($key in "entity.agartha.$role","talk.agartha.$role","talk.agartha.$role.hint") {
                if (!$dict.$key) { throw $key }
            }
        }
    }
    $layout = Get-Content src/main/java/com/agartha/worldgen/WinterQuarter.java -Raw
    $points = [regex]::Matches($layout,'Resident\.settle\(level,clip,\s*(-?\d+),(-?\d+),')
    if ($points.Count -ne 33) { throw 'spawn count' }
    foreach ($p in $points) {
        $cx = [math]::Floor([int]$p.Groups[1].Value/16)
        $cz = [math]::Floor([int]$p.Groups[2].Value/16)
        $owners = @(-16,0,16 | Where-Object { [math]::Abs($_-$cz) -le 8 -and [math]::Abs($cx) -le 8 })
        if ($owners.Count -ne 1) { throw $p.Value }
    }
    Write-Output "OK $($json.Count) JSON, 3 skins, 2 languages, 33 single-owner spawn locations"
} finally { $jar.Dispose() }
