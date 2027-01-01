# install-glass-home.ps1 - puts Glass Home on the TV as an ordinary app, for testing
#
# It asks before installing, and does not change the home screen. One optional
# permission is asked about separately. Add -Report to photograph every screen.
#
#   powershell -ExecutionPolicy Bypass -File "$HOME\Downloads\install-glass-home.ps1"
#   Remove it again:  add  -Remove  to the end of that line

param([string]$Tv = "", [switch]$Remove, [switch]$Report)
$ErrorActionPreference = "Continue"
$Pkg = "app.glasshome.tv"
$Listener = "$Pkg/$Pkg.MusicAccess"
$Helper = "$Pkg/$Pkg.Buttons"
function Stop-Here($t) { Write-Host ""; Write-Host $t -ForegroundColor Yellow; exit 1 }

$Adb = "$HOME\Downloads\platform-tools\adb.exe"
if (-not (Test-Path $Adb)) {
    $c = Get-Command adb -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($c) { $Adb = $c.Source } else { Stop-Here "ADB was not found in Downloads\platform-tools." }
}

if (-not $Tv) {
    $Memo = Join-Path $PSScriptRoot "tv-address.txt"
    $Last = ""; if (Test-Path $Memo) { $Last = ("" + (Get-Content $Memo -TotalCount 1)).Trim() }
    if ($Last) { Write-Host "Press Enter to use the last address: $Last" }
    Write-Host "On the TV: Settings > System > Developer options > Wireless debugging."
    $Tv = (Read-Host "Type the 'IP address & Port' shown there").Trim()
    if (-not $Tv) { $Tv = $Last }
}
if ($Tv -notmatch "^[A-Za-z0-9.\-]+:\d{1,5}$") { Stop-Here "'$Tv' needs to look like 192.168.1.20:40123" }
& $Adb connect $Tv 2>&1 | ForEach-Object { Write-Host "$_" }
$state = (& $Adb -s $Tv get-state 2>&1 | Out-String).Trim()
if ($state -ne "device") { Stop-Here "Could not reach the TV ($state). Check the address on the TV; the port changes. Nothing was changed." }
Set-Content -Path (Join-Path $PSScriptRoot "tv-address.txt") -Value $Tv
$model = (& $Adb -s $Tv shell getprop ro.product.manufacturer 2>&1 | Out-String).Trim() + " " + (& $Adb -s $Tv shell getprop ro.product.model 2>&1 | Out-String).Trim()

if ($Remove) {
    if ((Read-Host "Remove Glass Home from $model? (y/n)") -notmatch "^[yY]") { Stop-Here "Stopped. Nothing was changed." }
    # The TV must have a home screen before this one is removed
    foreach ($g in "com.google.android.apps.tv.launcherx","com.google.android.tungsten.setupwraith") { & $Adb -s $Tv shell pm enable --user 0 $g 2>&1 | Out-Null }
    $on = (& $Adb -s $Tv shell pm list packages --user 0 -e com.google.android.apps.tv.launcherx 2>&1 | Out-String)
    if ($on -notmatch "launcherx") { Stop-Here "Google TV could not be turned back on, so Glass Home was kept." }
    $now = (& $Adb -s $Tv shell settings get secure enabled_accessibility_services 2>&1 | Out-String).Trim()
    if ($now -match [regex]::Escape($Pkg)) {
        $keep = @($now -split ":" | Where-Object { $_ -and $_ -ne "null" -and -not $_.StartsWith("$Pkg/") })
        if ($keep.Count) { & $Adb -s $Tv shell settings put secure enabled_accessibility_services ($keep -join ":") 2>&1 | Out-Null }
        else { & $Adb -s $Tv shell settings delete secure enabled_accessibility_services 2>&1 | Out-Null; & $Adb -s $Tv shell settings put secure accessibility_enabled 0 2>&1 | Out-Null }
    }
    & $Adb -s $Tv uninstall $Pkg 2>&1 | ForEach-Object { Write-Host "$_" }
    exit 0
}

$Apk = Join-Path $PSScriptRoot "GlassHome.apk"
if (-not (Test-Path $Apk)) { Stop-Here "GlassHome.apk must be in the same folder as this script ($PSScriptRoot)." }
if ((Read-Host "Install Glass Home on $model as a normal app? (y/n)") -notmatch "^[yY]") { Stop-Here "Stopped. Nothing was changed." }
$result = (& $Adb -s $Tv install -r $Apk 2>&1 | Out-String).Trim()
Write-Host $result
if ($result -notmatch "Success") { Stop-Here "It was not installed. The message above says why." }

$allowed = (& $Adb -s $Tv shell settings get secure enabled_notification_listeners 2>&1 | Out-String)
if ($allowed -notmatch [regex]::Escape($Pkg)) {
    Write-Host ""
    Write-Host "Optional: the 'Now playing' card needs notification access. Android grants that"
    Write-Host "access as a whole; this app uses it only to see and pause what is playing."
    if ((Read-Host "Allow it? (y/n)") -match "^[yY]") {
        & $Adb -s $Tv shell cmd notification allow_listener $Listener 2>&1 | ForEach-Object { Write-Host "$_" }
    }
}

# The Settings and Live TV buttons can stop working once Google's home screen is off
$was = (& $Adb -s $Tv shell settings get secure enabled_accessibility_services 2>&1 | Out-String).Trim()
if ($was -match "error|exception") { Write-Host "Could not read the accessibility setting, so the button helper was skipped." -ForegroundColor Yellow }
elseif ($was -notmatch [regex]::Escape("$Pkg/")) {
    Write-Host ""
    Write-Host "Remote buttons: with Google's home screen off, the Settings and Live TV buttons"
    Write-Host "can stop working. Glass Home's button helper fixes that in every app. It uses"
    Write-Host "Android's Accessibility access, sees button presses only, and cannot read the screen."
    if ((Read-Host "Turn on the button helper? (y/n)") -match "^[yY]") {
        $new = $Helper; if ($was -and $was -ne "null") { $new = "${was}:$Helper" }
        & $Adb -s $Tv shell settings put secure enabled_accessibility_services $new 2>&1 | Out-Null
        & $Adb -s $Tv shell settings put secure accessibility_enabled 1 2>&1 | Out-Null
        # TCL only: lets the helper start with the TV. Other makes ignore this.
        & $Adb -s $Tv shell cmd appops set $Pkg AUTO_START allow 2>&1 | Out-Null
        $check = (& $Adb -s $Tv shell settings get secure enabled_accessibility_services 2>&1 | Out-String)
        if ($check -match [regex]::Escape($Helper)) { Write-Host "The button helper is on." } else { Write-Host "The TV did not keep it. Turn it on in Settings > System > Accessibility." -ForegroundColor Yellow }
    }
}

# Copy the person's own pictures into the app's private folder on the TV
$Files = "/sdcard/Android/data/$Pkg/files"
function Send-Photos([string]$from, [string]$to, [bool]$keepNames) {
    $dir = Join-Path $PSScriptRoot $from
    if (-not (Test-Path $dir)) { return }
    $pics = @(Get-ChildItem -LiteralPath $dir -File | Where-Object { $_.Extension -match "^\.(jpg|jpeg|png|webp)$" } | Sort-Object Name | Select-Object -First 40)
    $other = @(Get-ChildItem -LiteralPath $dir -File | Where-Object { $_.Extension -match "^\.(heic|heif|gif|bmp|tif|tiff)$" })
    if ($other.Count) { Write-Host "Skipped $($other.Count) file(s) in '$from': use JPG or PNG." -ForegroundColor Yellow }
    if (-not $pics.Count) { return }
    & $Adb -s $Tv shell "rm -f $Files/$to/*" 2>&1 | Out-Null
    $n = 0; $good = 0
    foreach ($f in $pics) {
        $n++
        $name = "photo{0:d2}{1}" -f $n, $f.Extension.ToLower()
        if ($keepNames) { $name = ($f.BaseName -replace "[^A-Za-z0-9]", "") + $f.Extension.ToLower() }
        $r = (& $Adb -s $Tv push $f.FullName "$Files/$to/$name" 2>&1 | Out-String)
        if ($r -match "pushed") { $good++ } else { Write-Host $r.Trim() -ForegroundColor Yellow }
    }
    Write-Host "Copied $good of $($pics.Count) picture(s) from '$from'."
}
& $Adb -s $Tv shell am start -n "$Pkg/.HomeActivity" 2>&1 | Out-Null
Start-Sleep -Seconds 4
Send-Photos "Profile photos" "people" $true
Send-Photos "My wallpapers" "wallpapers" $false

if (-not $Report) {
    & $Adb -s $Tv shell am start -n "$Pkg/.HomeActivity" --es screen home 2>&1 | Out-Null
    Write-Host ""; Write-Host "Glass Home is installed and open on the TV." -ForegroundColor Green
    exit 0
}
# -Report: photograph each screen and save a test report
$Out = Join-Path $HOME ("TV-Audit\glass-home-test_" + (Get-Date -Format "yyyy-MM-dd_HHmmss"))
New-Item -ItemType Directory -Force -Path $Out | Out-Null
Write-Host "Taking a picture of each screen. Please do not press the remote for about a minute."
$first = $true
foreach ($screen in "home","apps","look","quick","profiles","search","settings","dock","buttons","inputs","pick:news","pick:sport","saver","home") {
    & $Adb -s $Tv shell am start -n "$Pkg/.HomeActivity" --es screen $screen 2>&1 | Out-Null
    if ($first) { Start-Sleep -Seconds 12 } else { Start-Sleep -Seconds 3 }
    $name = $screen.Replace(":", "-"); if ($screen -eq "home" -and -not $first) { $name = "home-later" }
    $first = $false
    & $Adb -s $Tv shell screencap -p /data/local/tmp/glass-home.png 2>&1 | Out-Null
    & $Adb -s $Tv pull /data/local/tmp/glass-home.png (Join-Path $Out "$name.png") 2>&1 | Out-Null
    Write-Host "  $name"
}
& $Adb -s $Tv shell rm /data/local/tmp/glass-home.png 2>&1 | Out-Null
# Try the two remote buttons for real and write down what the TV did
$lines = @()
foreach ($b in "Settings","Live TV / local channels") {
    Write-Host ""
    Read-Host "Press the $b button on the TV remote, wait two seconds, then press Enter here" | Out-Null
    $top = (& $Adb -s $Tv shell dumpsys activity activities 2>&1 | Out-String) -split "`n" | Where-Object { $_ -match "ResumedActivity" } | Select-Object -First 2
    $lines += "== $b"; $lines += $top
    $lines += (& $Adb -s $Tv logcat -d -t 1500 2>&1 | Out-String) -split "`n" | Where-Object { $_ -match "KEYCODE_|keycode|GlobalKey|HotKey|Buttons" } | Select-Object -Last 25
}
$lines += "== helper"; $lines += (& $Adb -s $Tv shell dumpsys activity service "$Pkg/.Buttons" 2>&1 | Out-String)
$lines | Out-File -Encoding utf8 (Join-Path $Out "buttons.txt")
& $Adb -s $Tv shell am start -n "$Pkg/.HomeActivity" --es screen home 2>&1 | Out-Null
& $Adb -s $Tv shell dumpsys activity "$Pkg/.HomeActivity" 2>&1 | Out-File -Encoding utf8 (Join-Path $Out "status.txt")
& $Adb -s $Tv shell dumpsys meminfo $Pkg 2>&1 | Out-File -Encoding utf8 (Join-Path $Out "memory.txt")
& $Adb -s $Tv logcat -d -t 3000 -s "AndroidRuntime:E" "GlassHome:V" 2>&1 | Out-File -Encoding utf8 (Join-Path $Out "messages.txt")
$running = (& $Adb -s $Tv shell pidof $Pkg 2>&1 | Out-String).Trim()

Write-Host ""
if ($running -match "^\d+") { Write-Host "Glass Home is running." -ForegroundColor Green }
else { Write-Host "Glass Home closed by itself. The report will show why." -ForegroundColor Yellow }
Write-Host "Report saved to: $Out"
