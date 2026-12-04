# YourIslam Android app

A lightweight Android WebView wrapper for https://www.yourislam.co.uk/.

## Configuration
- Application ID: `co.uk.yourislam.app`
- Minimum Android: 8.0 Oreo (API 26)
- Compile / target SDK: 35
- Language: Kotlin
- Website content is loaded live; website content updates do not require an app update.

## Open and build
1. Install the latest stable Android Studio.
2. Open this folder (`YourIslamAndroid`) as an existing project.
3. Allow Android Studio to install Android SDK Platform 35 and sync Gradle.
4. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Android Studio will show the generated APK location, normally `app/build/outputs/apk/debug/app-debug.apk`.
6. Copy the APK to your phone and install it. You may need to allow installation from your file manager/browser.

For a signed release APK, use **Build > Generate Signed Bundle / APK**.

## Notes and limitations
- Requires an internet connection; the website supplies the content.
- Cookies and local storage are enabled to support normal website behaviour.
- The app hides navigation items labelled exactly “Admin” and blocks common `/admin`, `/administrator`, and `/wp-admin` URL paths.
- This is an in-app convenience restriction, **not server-side security**. It does not disable Admin in a normal browser or protect the website backend. The site owner must enforce admin permissions on the server.
- External HTTP/HTTPS links open in the device browser. Internal navigation stays in the app.
- File chooser, camera upload, push notifications, and offline caching are not implemented in this first version.
- The available website snapshot exposed only footer text, so the actual page layout and Admin link behaviour still need testing on a device. If the site uses a different Admin route or embedded third-party content, adjust the rules after testing.

Website: `https://www.yourislam.co.uk/`


## v1.0.1 fixes
- Applies Android system-bar insets so the website header and menu are not obscured by the phone status bar, including Android 15 edge-to-edge behaviour.
- Makes pull-to-refresh aware of the WebView's actual scroll position, so normal upward scrolling is not mistaken for a refresh gesture.


## YourIslam Emerald Edition (v1.1.0)
This Android-only refresh injects a restrained emerald/ivory/gold CSS theme into the live website inside WebView. The website itself is not modified; it continues to provide its original content, prayer times, calculations, navigation and forms. Styling targets common navigation, Bootstrap buttons/panels/forms/tables and modal elements. Page markup and JavaScript behaviour are not replaced.

The website may use custom selectors not identifiable from the available rendered screenshot. Test on-device; if specific sections retain their original styling, share a screenshot so selectors can be refined. The website remains unchanged in a normal browser.


## YourIslam Emerald Edition v1.1.1 – contrast refinement
- Avoids applying emerald fills to entire Bootstrap panels; panel bodies and content sections remain ivory/white.
- Restricts emerald to navigation, selected panel headings and primary buttons.
- Forces dark readable text in timetable table cells, including nested spans, and uses subtle alternating row backgrounds.
- Ensures headings and labels inside green panel headings remain white.
- Keeps the website's existing markup, JavaScript, prayer calculations, images and interactions intact.

This remains a generic CSS refinement because the website's source HTML/CSS is not available. Some site-specific components may require another screenshot-led adjustment.


## YourIslam Emerald Edition v1.1.2
Follow-up CSS refinement based on device screenshots:
- Lightens Bootstrap list-group and success/info result surfaces.
- Targets image-led masjid search-result links to ensure readable dark labels.
- Removes coloured backgrounds from empty spacer elements.
- Preserves the website's original page structure, images, links, forms, prayer calculations and JavaScript.


## YourIslam Emerald Edition v1.1.3
Screenshot-driven refinement:
- Adds runtime contrast correction for text on dark/light inline-coloured backgrounds, including masjid search results.
- Re-runs contrast correction when dynamic result content changes.
- Restores common Bootstrap hamburger icon bars.
- Makes empty dark spacer panels transparent without collapsing their layout.
- Does not replace website markup, prayer calculations, links, forms or existing site event handlers.


## YourIslam Emerald Edition v1.1.4
Refinement based on latest phone screenshots:
- Adds right-side inset for hamburger/menu toggle controls.
- Forces expanded navigation text and nested labels to ivory on emerald, including hover states.
- Hides large, genuinely empty dark spacer blocks in page content while protecting header/navigation and interactive content.
- Preserves prayer clocks, prayer calculations, masjid selection, links and forms.


## YourIslam Emerald Edition v1.1.5
- Targets the blank dark-green reserved panel above the prayer clocks for removal.
- Adds an emerald/ivory prayer-clock card treatment while preserving the original clock artwork, prayer labels and displayed times.
- Keeps the hamburger/menu refinements and Admin-link hiding.
- Updates the GitHub Actions workflow to publish `YourIslam-v1.1.5.apk` in an artifact named `YourIslam-v1.1.5-APK`.
- App version: 1.1.5 (versionCode 6).


## YourIslam Android v2.0.0 — Native prayer clock board
Major Android-wrapper-only visual overhaul:
- Reads the currently rendered prayer names and times from the live website DOM.
- Builds a new responsive two-column prayer board using app-injected HTML and SVG.
- Draws scalable clock faces, clock hands calculated from the displayed time, Arabic prayer labels, English names and digital times.
- Hides the original clock image cards only after at least four distinct prayer names and times are confidently detected; otherwise leaves the original website content untouched.
- Attempts to remove the empty emerald spacer immediately before the detected clock region without touching controls or meaningful content.
- The website remains the source of truth for masjid selection and prayer timings; no prayer calculation logic is duplicated.
- App version: 2.0.0 (versionCode 7).
- GitHub Actions publishes `YourIslam-v2.0.0.apk` as artifact `YourIslam-v2.0.0-APK`.


## YourIslam Android v2.0.1
- Adds a subtle fixed version chip in the bottom-right corner of the app.
- The chip reads the installed package versionName, so it updates automatically on future releases.
- App version: 2.0.1 (versionCode 8).
- GitHub Actions publishes `YourIslam-v2.0.1.apk` as artifact `YourIslam-v2.0.1-APK`.


## YourIslam Android v2.0.5
- Refines mosque search cards so city and distance appear as smaller, lighter, italic supporting text.
- Highlights the current navigation destination with a restrained muted-gold treatment.
- Reinforces the timetable's top-left Date/Day header as the highest-priority sticky cell, above the frozen prayer headings and first column.
- Preserves the existing emerald/gold theme, prayer-clock board, timetable highlights and two-axis scrolling.
- App version: 2.0.5 (versionCode 12).
- GitHub Actions publishes `YourIslam-v2.0.5.apk` as artifact `YourIslam-v2.0.5-APK`.


## YourIslam Android v2.0.6
- Fixes mosque-card supporting location/distance typography: smaller, regular-weight italic muted gold, distinct from the bold gold mosque name.
- Preserves the existing prayer clocks, emerald/gold theme, highlighted timetable columns, sticky headers and two-axis scrolling.
- App version: 2.0.6 (versionCode 13).
- GitHub Actions publishes `YourIslam-v2.0.6.apk` as artifact `YourIslam-v2.0.6-APK`.


## v2.0.7
- Fix mosque search cards so the city and distance are isolated from the mosque title and rendered smaller, lighter, and italic.


## v2.0.8
- Make mosque city/distance styling resilient when the website splits the location text across nested HTML elements; apply the supporting typography directly to the isolated phrase.


## v2.0.9
- Correct regex escaping in the Kotlin-embedded JavaScript so mosque location/distance labels can actually be detected and styled.


## v2.1.0
- Restrict mosque metadata styling to the city/distance line, preserve the mosque title, and keep city plus distance inline.


## v2.1.1
- Keep the city and distance on one line by making nested location elements inline and suppressing embedded line breaks.


## v2.2.0
- Add a native Royal Emerald splash experience with an animated gold mihrab, geometric detailing, minaret emblem and YourIslam wordmark. The splash fades into the existing WebView after the first page load.


## YourIslam Android v2.3.0 — Static Royal Emerald splash
- Replaces the earlier animated, programmatically drawn splash with the approved full-screen static Royal Emerald artwork stored locally in the app.
- Displays the splash for at least 4 seconds and keeps it visible until the first website page load completes; then fades into the existing WebView.
- The splash asset is bundled in the APK, so it displays immediately without waiting for a network image.
- Website content and behaviour remain unchanged.
- App version: 2.3.0 (versionCode 20).
- GitHub Actions publishes `YourIslam-v2.3.0.apk` as artifact `YourIslam-v2.3.0-APK`.
