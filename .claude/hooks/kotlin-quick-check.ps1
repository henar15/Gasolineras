# PostToolUse check for GasolinerasKMP: catches the two cheap traps of the verification gate right after an edit,
# instead of at the end of a long Gradle run. Exit code 2 sends the message back to Claude so it fixes it.
#  - Lines over 120 characters (detekt MaxLineLength; comments, package and import lines excluded, as in detekt).
#  - Commas in backtick test names (they break the Kotlin/Native test runner).

$ErrorActionPreference = 'SilentlyContinue'
$raw = [Console]::In.ReadToEnd()
try { $data = $raw | ConvertFrom-Json } catch { exit 0 }
$path = [string]$data.tool_input.file_path
if (-not $path -or $path -notmatch '\.kts?$' -or -not (Test-Path -LiteralPath $path)) { exit 0 }

$problems = @()
$n = 0
foreach ($line in [System.IO.File]::ReadAllLines($path)) {
    $n++
    $t = $line.Trim()
    $isComment = $t.StartsWith('//') -or $t.StartsWith('*') -or $t.StartsWith('/*')
    $isHeader = $t.StartsWith('import ') -or $t.StartsWith('package ')
    if ($line.Length -gt 120 -and -not $isComment -and -not $isHeader) {
        $problems += "linea ${n}: $($line.Length) caracteres (detekt MaxLineLength es 120)"
    }
    if ($path -match 'Test\.kt$' -and $line -match 'fun\s+`[^`]*,[^`]*`') {
        $problems += "linea ${n}: coma en el nombre del test (rompe el runner de Kotlin/Native)"
    }
}

if ($problems.Count -gt 0) {
    $name = [System.IO.Path]::GetFileName($path)
    [Console]::Error.WriteLine("Comprobacion rapida de ${name}:`n" + ($problems -join "`n"))
    exit 2
}
exit 0
