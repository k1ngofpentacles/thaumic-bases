$ErrorActionPreference = 'Continue'
$ws = 'C:\Users\wease\moving-castle-dev'
$src = Join-Path $ws 'mods\thaumic-bases-p2\packtest-staging\BasesU4Tests.java'
$dst = Join-Path $ws 'tools\pack-test\src\main\java\dev\movingcastle\packtest\BasesU4Tests.java'
Copy-Item $src $dst -Force
Set-Location $ws
try {
    python -I tools/pack-test/run.py --module-root mods/thaumic-bases-p2 --run-dir tools/pack-test/run-u4 --batch bases_u3_,bases_u4_ > pt-u4-p4.log 2>&1
} finally {
    Remove-Item $dst -Force -ErrorAction SilentlyContinue
}
