# home-screen.ps1 - makes Glass Home the TV's home screen, or puts Google TV back
#   -Mode make      asks first, tests the undo, switches, checks, and undoes itself if the check fails
#   -Mode restore   puts the Google TV home screen back
# It never uninstalls anything. Google's two apps are only turned off, and stay on the TV.
param([ValidateSet("make","restore")][string]$Mode = "restore", [string]$Tv = "")
$ErrorActionPreference = "Continue"
$Glass = "app.glasshome.tv"; $GlassHome = "$Glass/$Glass.HomeActivity"
$Google = "com.google.android.apps.tv.launcherx"; $GoogleHome = "$Google/$Google.home.HomeActivity"   # Google TV
$Setup = "com.google.android.tungsten.setupwraith"
function Stop-Here($t) { Write-Host ""; Write-Host $t -ForegroundColor Yellow; exit 1 }
function Good($t) { Write-Host $t -ForegroundColor Green }

$Adb = "$HOME\Downloads\platform-tools\adb.exe"
if (-not (Test-Path $Adb)) { $c = Get-Command adb -ErrorAction SilentlyContinue | Select-Object -First 1; if ($c) { $Adb = $c.Source } else { Stop-Here "ADB was not found in Downloads\platform-tools." } }
$Memo = Join-Path $PSScriptRoot "tv-address.txt"
if (-not $Tv) {
    $Last = ""; if (Test-Path $Memo) { $Last = ("" + (Get-Content $Memo -TotalCount 1)).Trim() }
    Write-Host "On the TV: Settings > System > Developer options > Wireless debugging (turn it on)."
    if ($Last) { Write-Host "Press Enter to use the last address: $Last" }
    $Tv = (Read-Host "Type the 'IP address & Port' shown there").Trim(); if (-not $Tv) { $Tv = $Last }
}
if ($Tv -notmatch "^[A-Za-z0-9.\-]+:\d{1,5}$") { Stop-Here "'$Tv' needs to look like 192.168.1.20:40123" }
& $Adb connect $Tv 2>&1 | ForEach-Object { Write-Host "$_" }
function Tv-Run([string]$c) { (& $Adb -s $Tv shell $c 2>&1 | Out-String).Trim() }
if ((& $Adb -s $Tv get-state 2>&1 | Out-String).Trim() -ne "device") { Stop-Here "Could not reach the TV. Check the address; the port changes. Nothing was changed." }
Set-Content -Path $Memo -Value $Tv
$Log = Join-Path $PSScriptRoot "home-screen-log.txt"
function Note($t) { Add-Content -Path $Log -Value ((Get-Date -Format "yyyy-MM-dd HH:mm:ss") + "  " + $t) }

function Has([string]$p) { return (((Tv-Run "pm list packages --user 0 $p") -split "\r?\n") | ForEach-Object { $_.Trim() }) -contains "package:$p" }
if (-not (Has $Google) -and (Has "com.google.android.tvlauncher")) { $Google = "com.google.android.tvlauncher"; $GoogleHome = "$Google/$Google.MainActivity" }   # older Android TV
if (-not (Has $Google)) { Stop-Here "This TV does not use a Google home screen that this script knows. Nothing was changed." }
$HasSetup = Has $Setup
function Is-On([string]$p) { return (((Tv-Run "pm list packages --user 0 -e $p") -split "\r?\n") | ForEach-Object { $_.Trim() }) -contains "package:$p" }
function Turn-On([string]$p) { $r = Tv-Run "pm enable --user 0 $p"; Note "enable $p -> $r"; return (Is-On $p) }
function Turn-Off([string]$p) { $r = Tv-Run "pm disable-user --user 0 $p"; Note "disable $p -> $r"; return (-not (Is-On $p)) }
# Opens TV settings, presses Home, and reports which app came to the front
function Press-Home {
    Tv-Run "am start -a android.settings.SETTINGS" | Out-Null; Start-Sleep -Seconds 3
    Tv-Run "input keyevent KEYCODE_HOME" | Out-Null
    $front = ""
    for ($i = 0; $i -lt 5; $i++) {
        Start-Sleep -Seconds 2
        $front = (((Tv-Run "dumpsys activity activities") -split "\r?\n") | Where-Object { $_ -match "ResumedActivity" }) -join " "
        if ($front -match [regex]::Escape($Glass)) { Note "Home opened Glass Home"; return "glass" }
        if ($front -match [regex]::Escape($Google)) { Note "Home opened Google TV"; return "google" }
    }
    Note "Home opened something else: $front"; return "other"
}
function Put-Back {
    $a = Turn-On $Google; $b = $true; if ($HasSetup) { $b = Turn-On $Setup }
    Note ("set-home google -> " + (Tv-Run "cmd package set-home-activity --user 0 $GoogleHome"))
    return ($a -and $b)
}

if ($Mode -eq "restore") {
    if ((Read-Host "Put the Google TV home screen back? (y/n)") -notmatch "^[yY]") { Stop-Here "Stopped. Nothing was changed." }
    $ok = Put-Back; $where = Press-Home
    if ($ok -and $where -eq "google") { Good "Done. The Home button opens Google TV again. Glass Home is still in your apps." }
    elseif ($ok) { Write-Host "Google TV is turned on again. Restart the TV, then press Home." -ForegroundColor Yellow }
    else { Stop-Here "Google TV could not be turned on. On the TV, try Settings > Apps > See all apps > Google TV Home > Enable." }
    exit 0
}

# ---- make Glass Home the home screen
$Apk = Join-Path $PSScriptRoot "GlassHome.apk"
Write-Host ""
Write-Host "This will:"
Write-Host "  1. Update Glass Home to the version in this folder"
Write-Host "  2. Make the Home button open Glass Home"
Write-Host "  3. Only if needed, turn off two Google apps: the Google TV home screen and its setup app"
Write-Host "  4. Press Home to check, and put everything back if the check fails"
Write-Host "To undo it later, double-click 'Restore Google TV'."
Write-Host ""
if ((Read-Host "Make Glass Home your home screen? (y/n)") -notmatch "^[yY]") { Stop-Here "Stopped. Nothing was changed." }
if (-not (Test-Path $Apk)) { Stop-Here "GlassHome.apk is missing from this folder. Nothing was changed." }
$r = (& $Adb -s $Tv install -r $Apk 2>&1 | Out-String).Trim(); Note "install -> $r"
if ($r -notmatch "Success") { Stop-Here "Glass Home could not be updated, so nothing else was changed:`n$r" }

# Glass Home must open and keep running before it is trusted with the Home button
Tv-Run "am start -n $GlassHome" | Out-Null; Start-Sleep -Seconds 12
$first = Tv-Run "pidof $Glass"; Start-Sleep -Seconds 3; $second = Tv-Run "pidof $Glass"
if ($first -notmatch "^\d+$" -or $first -ne $second -or (Tv-Run "dumpsys activity $GlassHome") -match "SAFE SCREEN") { Note "Glass Home not steady: $first / $second"; Stop-Here "Glass Home did not run steadily, so the home screen was not changed." }
Good "Glass Home is running steadily."
if (-not (Put-Back)) { Stop-Here "The undo step did not pass its test, so nothing was changed." }
Good "The undo step works."

Note ("set-home glass -> " + (Tv-Run "cmd package set-home-activity --user 0 $GlassHome"))
$where = Press-Home
if ($where -ne "glass") {
    Write-Host "The TV still prefers Google's home screen, so that is being turned off now."
    $a = $true; if ($HasSetup) { $a = Turn-Off $Setup }; $b = Turn-Off $Google
    Tv-Run "cmd package set-home-activity --user 0 $GlassHome" | Out-Null
    if ($a -and $b) { $where = Press-Home }
}
if ($where -ne "glass") {
    Write-Host "The Home button did not open Glass Home. Putting everything back." -ForegroundColor Yellow
    $ok = Put-Back; $after = Press-Home
    if ($ok) { Stop-Here "Google TV is your home screen again. The log in this folder shows what happened." }
    Stop-Here "Please double-click 'Restore Google TV' now."
}
Note "DONE"
Write-Host ""
Good "Glass Home is now your home screen."
Write-Host "Last check: restart the TV and press Home. Glass Home should open by itself."
Write-Host "Leave Wireless debugging on until you have done that."
