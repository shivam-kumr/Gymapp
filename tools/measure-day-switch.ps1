# Repeatable Train day-switch stutter check for dishé (Windows PowerShell, phone on adb).
#
#   powershell -ExecutionPolicy Bypass -File tools\measure-day-switch.ps1            # warm run
#   powershell -ExecutionPolicy Bypass -File tools\measure-day-switch.ps1 -Cold      # restart the app first
#
# It opens Train, finds the day pills (Stretch, Pull, Push, Legs & Peach, Cardio) on screen, taps
# through them a few times with a pause between taps, then prints the frame summary from gfxinfo.
# Goal: on a 60 Hz phone, Janky frames near 0% and the 99th percentile under about 20 ms.
#
# Run it on the test phone only, never on hers: tapping a day pill saves that day as today's plan,
# so it ends with today set to the last pill it tapped.

param(
    [switch]$Cold,
    [int]$Rounds = 4,
    [int]$PauseMs = 900
)

$pkg = "com.sculptflow.app"

if ($Cold) {
    adb shell am force-stop $pkg | Out-Null
}
adb shell am start -n "$pkg/.MainActivity" | Out-Null
Start-Sleep -Seconds 4

# Find the pills by their text in a layout dump.
adb shell uiautomator dump /sdcard/dishe_ui.xml | Out-Null
[xml]$ui = adb shell cat /sdcard/dishe_ui.xml
$labels = @("Stretch", "Pull", "Push", "Legs & Peach", "Cardio")
$targets = @()
foreach ($label in $labels) {
    $node = $ui.SelectNodes("//node") | Where-Object { $_.text -eq $label } | Select-Object -First 1
    if ($node -ne $null -and $node.bounds -match "\[(\d+),(\d+)\]\[(\d+),(\d+)\]") {
        $x = ([int]$Matches[1] + [int]$Matches[3]) / 2
        $y = ([int]$Matches[2] + [int]$Matches[4]) / 2
        $targets += [pscustomobject]@{ Label = $label; X = [int]$x; Y = [int]$y }
    }
}
if ($targets.Count -lt 2) {
    Write-Host "Couldn't find the day pills on screen. Open Train (Today) and run again."
    exit 1
}
Write-Host ("Pills found: " + (($targets | ForEach-Object { $_.Label }) -join ", "))

adb shell dumpsys gfxinfo $pkg reset | Out-Null
for ($r = 0; $r -lt $Rounds; $r++) {
    foreach ($t in $targets) {
        adb shell input tap $t.X $t.Y | Out-Null
        Start-Sleep -Milliseconds $PauseMs
    }
}

$out = adb shell dumpsys gfxinfo $pkg
$out | Select-String -Pattern "Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile|Number Missed Vsync|Number Slow UI thread|Number Slow bitmap uploads|Number Slow issue draw commands|50th gpu percentile|90th gpu percentile" | ForEach-Object { $_.Line.Trim() }
