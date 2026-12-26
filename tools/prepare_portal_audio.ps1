# Recreate the archived opening separately from the current sound set.
$projectRoot = Split-Path -Parent $PSScriptRoot
$sourceAudio = Join-Path $projectRoot 'assets/audio/portal-source.mp3'
$legacy = New-Item -ItemType Directory -Force -Path (Join-Path $projectRoot 'build/legacy-sounds')
$gameAudio = Join-Path $legacy.FullName 'portal_open.ogg'
& ffmpeg -hide_banner -loglevel error -y -i $sourceAudio -t 10 -ac 1 -af 'afade=t=out:st=8:d=2' -c:a libvorbis -q:a 4 $gameAudio
if ($LASTEXITCODE -ne 0) { throw 'Portal audio conversion failed' }
