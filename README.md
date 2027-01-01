Study Dashboard

A native Android application built with Kotlin, without external libraries, targeting minSdk 31. It combines a focus timer, task management, PDF library, YouTube playlists, ambient sounds, and two home screen widgets.

Current version: 5.1 ("versionCode 31")

What's New in Version 5.1

- The task dialog (Create / Edit) has been redesigned as a bottom sheet, matching the app's theme colors and using the Cairo font, consistent with the Settings panel.
- PDF selection within tasks now uses the same bottom-sheet design, displaying the subject beneath each file and highlighting the selected file with a border.

Project Structure

- "app/src/main/java/com/study/dashboard/" — All Kotlin source code.
- "app/src/main/res/" — Widget layouts ("layout/"), widget metadata ("xml/"), icons, and drawable resources ("drawable/").
- "app/src/main/assets/" — "lists.html" (playlist interface) and "cairo.ttf".
- "app/src/main/AndroidManifest.xml" — Activities, services, and permissions.
- "tools/" — Build script and signing key.

Source Files

File| Description
Timer| Focus and break cycle logic (pure functions).
Store| Data persistence: tasks, durations, statistics, and theme settings. "look" stores the color of the current session.
Theme| "THEMES" definitions and "BREAK" (break-period color).
MainActivity| Timer screen ("changed"), settings ("drawSettings"), animated wave background ("Liquid"), and task bottom sheets ("sheet", "edit", "pickPdf").
Nav| Four-section navigation bar and "SettingsPage".
Widget| Both widgets, alarms ("schedule"), and button actions.
Notes| Timer notifications and session-change alerts.
Pdf| PDF library ("Library"), internal reader ("Reader"), zoom functionality ("Zoom", horizontal), and page navigation ("Strip", vertical).
Video| YouTube playlists, video player, and link-entry dialog ("askLink").
Sounds / Mixer| Sound interface, sound generation, and playback service.
Full| Full-screen mode, break screen ("announce"), and timer tracking ("follow").
Watch| Refreshes the colors of the currently open screen when the session changes.
Font| Cairo font handling and text-to-image rendering for widgets.
Kustom| Kustom variables and "studydash://" deep links ("toggle", "skip", "reset", "done", "next", "theme", "video", "pdf").

Which Files Should I Edit?

Feature / Modification| Relevant Files
Timer and focus cycles| "Timer", "MainActivity", "Widget"
Task management| "Store", "MainActivity" ("edit", "pickPdf"), "Widget"
Settings and statistics| "MainActivity" ("drawSettings"), "Store"
Colors and break periods| "Theme", "Store" ("look"), "Watch", and "drawable/{bg,hero,soft,cream}N" (number 5 is reserved for breaks).
Widgets| "Widget", "layout/widget.xml", "row.xml", and their "_square" variants, "xml/widget*_info.xml"
PDF functionality| "Pdf"
YouTube playlists| "Video", "assets/lists.html"
Ambient sounds| "Mixer", "Sounds"
Navigation| "Nav", "AndroidManifest"
App logo| "drawable/ic_fg", "ic_back", "ic_mono", "ic", and "mipmap-anydpi-v26/"

Build Instructions

Option 1: Android Studio

- Open the project directory and build the application.
- This build method has not been tested yet.

Option 2: Build Script (Without Gradle)

The "tools/build.sh" script requires the following packages:

- "aapt"
- "dalvik-exchange"
- "zipalign"
- "apksigner"
- "openjdk-17-jdk-headless"

It also downloads Kotlin 2.0.21 from GitHub and requires "android.jar" for API 33 from the Sable/android-platforms repository.

Place the following alongside the project:

- "android.jar"
- "debug.jks"
- The "kotlinc" directory.

Then run:

P=$PWD/StudyDashboard/app/src/main K=$PWD/kotlinc bash build.sh

Important Notes and Constraints

1. DX compatibility: The build script uses "dx". Do not use "compareBy(a, b)", "thenBy", or similar Kotlin sorting utilities, as they have previously caused build failures.

2. Widget limitations: Android widgets do not support "<View>" elements or custom fonts directly. Text requiring the Cairo font must be rendered as an image.

3. Version management: Whenever the app version changes, update the version number in both "app/build.gradle.kts" and "build.sh".

4. App signing: Always use the same "debug.jks" file when signing updates. Using a different signing key will require uninstalling the existing app before installing the new build, which will result in data loss.

5. Device testing: The developer has not tested the application on a physical device. The user performs testing on their own Samsung device, including compatibility with LockStar and Keep Me Out.

Known Issue / Pending Fix

- Widget task-list background color: The task list at the bottom of the widget currently inherits the theme color during break periods. The relevant code is:

val th = s.theme

This behavior still needs to be fixed.
