# Glass Home

A clean, ad-free home screen for Android TV and Google TV, with real photo backgrounds and a glass look. It is written in plain Android code with no libraries, and used about 95 MB of memory on a TV with 1 GB of RAM.

![Home](screenshots/home.jpg)

| Change the look | Sport | Inputs |
|---|---|---|
| ![Look](screenshots/look.jpg) | ![Sport](screenshots/sport.jpg) | ![Inputs](screenshots/inputs.jpg) |

## What it does
- A dock for up to nine apps, and a grid of the rest. Hold OK on an app to move or hide it.
- Weather, headlines that change every minute, football and basketball scores, and what is playing now
- 16 landscape photos that follow the time of day, or your own photos
- Clear, frosted, tinted or solid glass. Tinted glass tints the app icons too.
- Quick controls, search, profiles, HDMI inputs and a screensaver clock
- A button helper that keeps the remote's Settings and Live TV buttons working
- A plain safety screen if the app ever fails three times in a row

## What you need
- A TV or box with Android 8 or newer. **It has only been tested on one TV so far**, a TCL with Android 14, so reports from other models are welcome.
- A Windows PC on the same Wi-Fi, with Google's [SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) unzipped in your Downloads folder

## Install
1. Download the latest zip from **Releases** and unzip it.
2. On the TV, open Settings > System > About and press OK on the build number seven times. Then turn on **Wireless debugging** in Developer options.
3. If this PC has never connected to the TV, pair it once. Choose "Pair device with pairing code" on the TV, then run this in PowerShell with the address and code shown:
   ```powershell
   & "$HOME\Downloads\platform-tools\adb.exe" pair IP:PORT CODE
   ```
4. Double-click **Install Glass Home** and type the address on the main Wireless debugging screen. Its port is different from the pairing one.

Glass Home is now a normal app. Your old home screen is unchanged. To update later, download the new zip and run **Install Glass Home** again.

### Remote buttons
With Google's home screen turned off, the remote's Settings and Live TV buttons can stop working. The installer offers to turn on a button helper that fixes this in every app. If a button still does nothing, open Glass Home's Settings > Remote, choose it, then press it on the remote to teach it. If you bring Google TV back, the helper leaves the buttons to it.

## Make it your home screen (optional)
Double-click **Make Glass Home my home screen**. It checks that Glass Home runs steadily, switches, presses Home to test it, and puts everything back if the test fails. If the TV insists on its own home screen, the script turns off Google's home screen and setup app. It does not uninstall them.

**To undo it,** double-click **Restore Google TV**. Without a PC, use the TV's Settings > Apps > See all apps > Google TV Home > Enable.

Do not uninstall Glass Home while it is your home screen. Restore Google TV first. You use these scripts at your own risk.

Turn off Wireless debugging when you have finished.

## Privacy
Glass Home has no account, ads or tracking. It contacts Open-Meteo for weather and city search, BBC News for headlines, and TheSportsDB for matches. Your TV's time zone is used to guess your city. Now playing needs notification access, which Android grants as a whole; the app uses it only to see and control what is playing. The optional button helper uses Android's Accessibility access. It sees button presses only, cannot read the screen and sends nothing anywhere.

## Known limits
- Live scores come from a free service, so they can be late or missing.
- Wi-Fi, Bluetooth, Picture and Sound open the TV's own settings pages.
- The open Google account's photo is not available to apps, so profile photos are added from the PC.

## Build it yourself
On Ubuntu 24.04, install the packages named at the top of `build.sh`, then run `bash build.sh`. It makes your own signing key on the first run. **Keep that key private.** An app signed with a different key cannot update one from Releases.

## Licence
The code is under the [MIT licence](LICENSE). Photos, typeface and information sources have their own terms; see [CREDITS](CREDITS.md).

Made with Claude. Not connected with or endorsed by Google, Apple, TCL, the BBC or any app shown.
