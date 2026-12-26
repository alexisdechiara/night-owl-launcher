<p align="center"><b>English</b> · <a href="docs/README.fr.md">Français</a> · <a href="docs/README.es.md">Español</a> · <a href="docs/README.pt-BR.md">Português (Brasil)</a> · <a href="docs/README.hi.md">हिन्दी</a> · <a href="docs/README.id.md">Bahasa Indonesia</a> · <a href="docs/README.ru.md">Русский</a> · <a href="docs/README.zh-CN.md">简体中文</a></p>

<p align="center"><img src="publication/logo/night-owl-512.png" width="144" alt="Night Owl Launcher logo: an owl with one eye drawn as a play button and the other one closed"></p>

<h1 align="center">Night Owl Launcher</h1>

<p align="center">An Android home screen for watching videos in bed, on a tablet.</p>

Night Owl Launcher replaces your tablet's home screen with a page made for choosing what to watch: a large image, your streaming apps, then what is trending on each platform. In the evening it stops the video at the time you choose, and it can ask whether you are still watching.

It was designed for a Pixel C running LineageOS 22.2 (Android 15). This is a personal project, not affiliated with any of the platforms mentioned.

## What it does

**Choosing what to watch**

- A large image of your choice: a recommendation, the last thing you watched, a sky whose colours follow the time of day, or an animated illustration (seaside, cities, nature, space, dreams). Each illustration has a day version and a night version, and switches between them with the sun in your city.
- Three styles for that image: blended into the page, Material with rounded bottom corners, or as a card.
- Your streaming apps, fitted to the screen width or at a fixed size. Only the installed ones appear.
- Rows of trending titles for Netflix, Disney+, Prime Video, Crunchyroll, Canal+, HBO Max, TF1+ and France TV, and also ARTE, M6+, Apple TV, Paramount+, MUBI, Pluto TV, Rakuten TV and Plex if you install them.
- Your Twitch channels, live ones first, with their picture. Just type their name. They open in the app set as default in Android, Twitch or Xtra.
- "Continue watching", "My list" and "For you". Suggestions are computed on the tablet.
- Touching a movie or a series opens it in its app: a movie starts, a series shows its page so you can resume it, or an episode on the platforms that offer nothing better. Links are remembered. Without one, you get a search for the title, or simply the app. Hold a title to see its details, or choose in "Customize" what a touch does.
- Twitch, YouTube, Kick and Jellyfin have a tile, without a row of trending titles. So do Molotov and Free TV, but only if you add them.
- Any streaming app can be removed from the home screen, then put back, without uninstalling it.
- Any other app can become a platform. If it is not in the catalogs it simply opens, without recommendations.
- So can a web app: install a site from your browser with "Add to Home screen", and it joins your platforms with its icon. If the site is built for it (PWA), it opens full screen, like an app. With Firefox, your extensions work there too, including uBlock Origin.
- The "Services" tab suggests services you have not installed yet and opens their page in your app store.

**Showing it on Discord**

- Discord Rich Presence, off by default: your friends see the app you are using and the device ("Twitch via Xtra on tablet", for example), a tablet or phone badge and, if you want, the title, its poster and the progress. Without a poster, the platform's logo takes its place. The shortcut shows the logo of the app being shown, or Discord's, and opens the settings.
- The display can be customized with a preview: the platform or the video as the title, the text of each line, the logo or the poster, the badge and the time.
- Videos played in Firefox too, if you turn it on: a tab or a web app, with the name of the site when the page title gives it. The title of a private tab is never shown.
- You choose which apps to show. Private apps, excluded titles and private mode are never shown.
- Your online friends, if you turn it on: a list with their picture and status, a shortcut for one friend of your choice, and a double button that stacks the pictures of those online. Touching it opens a bubble with their name, username, status and, if they use Night Owl too, what they are watching. It is display only, with no messages or calls. Discord shows you as online while the home screen is visible. It does not share the rest of their activity (their game, their music) with other apps.

**Organizing your apps**

- A bar at the bottom that looks like Android's taskbar, with your pinned apps.
- A drawer with all your apps, and drag and drop to move, pin or hide them.
- Another name and another icon for any app, in this home screen only. Icons found on the service's website and in your icon packs are suggested, and an image from the tablet works too.
- Icon packs made for Nova or ADW, chosen in "Customize", tab "Apps and rows". An app missing from the pack keeps its own icon.
- "Private" apps, hidden from the drawer. They open from "Customize" with the tablet's code.

**In bed**

- Android's Night Light within reach, to warm up the whole screen, videos included.
- A timer that pauses the video at the time chosen on Android's clock, or in 15 minutes, 30 minutes, 1 hour or 2 hours.
- "Still watching?": at the chosen time, the question appears on top of the video. With no answer within a minute, the video pauses and the screen turns off. This option is off by default.
- A clock you open with a tap from the home screen, also available as a screen saver. It gets very dark at night.
- A relax mode with eight ambient sounds (rain, waves, wind, campfire, brown, pink and white noise, fan), an automatic stop and a filter that removes a chosen frequency, for tinnitus. It is not a treatment. The sounds are computed on the tablet, with no audio file and no connection.
- Crunchyroll and Prime Video do not share the name of the series: if you allow it, the home screen reads it in their video player.
- Netflix does not say which series is playing. With the same permission, the home screen reads its name on the details page or the play button, then recognizes the series by its image. Without it, you can type the name once.
- The eye at the top right opens the watch history settings, in beta. It is coloured when titles are recorded and crossed out in private mode: the history is then hidden and nothing is recorded.
- The same panel shows the history: where you stopped, and a name, an image and an episode you can correct. Corrections are remembered when the title comes back.

**Customizing**

- Eight languages: English, French, Spanish, Portuguese, Hindi, Indonesian, Russian and simplified Chinese. The app follows the tablet's language, and Android 13 or later lets you pick one for this app only. The translations were made by an AI and have not been reviewed by native speakers: corrections are welcome.
- Four layouts, nine colour themes including Android's own, three text sizes.
- A main colour that follows the theme, the day of the week (seven colours to choose) or the large image.
- Shortcuts at the top of the screen: twenty-four buttons to choose from, reordered by dragging.
- Two double buttons with a bubble: “Twitch live” stacks the previews of the channels you added that are live, and “End of the evening” shows the time left before the sleep timer pauses the video, with the episodes that still fit in it. When the platform doesn't give the length of the video, only the time left is shown.
- Three more of them: “Pick up again” stacks the posters of unfinished titles, with the time left in each; “Battery” says when it will be empty and whether it lasts until the end of the movie (Android 12 or later, when Android gives an estimate); “My week” shows the time watched over the last seven evenings. That count needs playback tracking, stops in private mode and stays on the tablet, encrypted with the history.
- The apps pinned to the bottom bar.
- The order, name and visibility of each row, the shape and size of the logos, the texts shown.
- A status page for services: app installed, catalog received, playback tracking on.

To open the settings, tap the settings button at the top of the screen or hold the large image.

## Installing

You need Android 11 or later. Only the Pixel C running Android 15 is targeted; a phone or another tablet may not display correctly.

### With the APK

1. Download the APK from the repository's "Releases" page.
2. Open it on the tablet and allow the installation if Android asks.
3. Open Night Owl Launcher: the app itself offers to become your home screen. You can also do it later, in "Customize", section "Home screen and privacy".

To go back to your previous home screen: Android settings, Apps, Default apps, Home app.

### Building the app

The project is written in Java, without Gradle or any external library. You need a JDK (17 recommended), the Android SDK with the `android-35` platform and `build-tools`, and Bash (Git Bash on Windows).

First create your own signing key, only once. Replace `PASSWORD` with yours, and keep it in a file named `accueil-cle.mdp` next to the key (git ignores both):

```bash
keytool -genkeypair -keystore accueil-cle.jks -alias accueil -keyalg RSA -keysize 2048 \
  -validity 10000 -storepass PASSWORD -keypass PASSWORD -dname "CN=Accueil"
```

Then build:

```bash
export ANDROID_HOME=/path/to/the/sdk
./construire.sh
```

The result is `NightOwlLauncher.apk`. Keep your key: without it, you can no longer update the installed app. An APK signed with another key cannot replace the one from "Releases", so you have to uninstall that one first.

### Adding Discord Rich Presence

This module is optional. It uses Discord's Social SDK, which is proprietary and therefore not in this repository.

1. In the [Discord developer portal](https://discord.com/developers/applications), create an application. In OAuth2, turn on "Public Client" and add the redirect `discord-APPLICATION_ID:/authorize/callback`.
2. Put `discord-APPLICATION_ID` in `res/values/discord.xml`, with your own ID.
3. Enable the Social SDK on the application's page, download the C++ version and unzip it in a `discord/` folder at the root of the project (git ignores it).
4. Install the NDK along with the Android SDK, then run `./construire.sh`.

### Translating

Texts live in `res/values/strings.xml` (English, used when a language is missing) and in one `res/values-xx/strings.xml` per language. To add a language, translate that file, list the language in `res/xml/langues.xml`, and set the `langue` text to its code. Code names and comments are mostly in French.

## Permissions

| Permission | Why | Required |
|---|---|---|
| Internet | Receive trending titles, images and the weather | Yes |
| See installed apps | Show the drawer and recognize streaming apps | Yes |
| Exact alarms | Trigger the timer and the evening question on time | Yes |
| Foreground service, audio playback | Keep relax mode playing when the screen is off, and stop the video when the timer ends | Yes, used only at those moments |
| Send notifications | Show the "Stop" button of relax mode | No, requested with the first sound |
| Run at startup | Restart the timer after a reboot | Yes |
| Modify secure settings | Toggle Night Light with one tap | No, only through `adb`. Without it, the button opens the Android setting |
| Notification access | Know which title is playing, for "Continue watching" and for Discord. Android offers no narrower access. The app does not read notifications | No, off by default |
| Accessibility | Show "Still watching?" on top of the video and turn off the screen. This service does not receive the screen's content | No, off by default |
| Accessibility, second service (beta) | Read the series name and episode in Netflix (home and details pages) and in the video player of Crunchyroll and Prime Video, which do not share them. No other app is read, and nothing is read in private mode | No, off by default |

The last three are granted by hand in Android's settings. If Android blocks them because the app comes from an APK, open the app's info page, then the menu at the top right, and choose "Allow restricted settings".

## Privacy

The app has no account of its own, no ads, no analytics and no server of its own. The history, the list, the series names you provide and the images of unnamed series are encrypted on the tablet, with a key that never leaves it. So is the access to your Discord account, if you connect it. Settings and received catalogs are not encrypted. Nothing is included in Android backups.

It contacts these servers directly, so they see your IP address:

| Server | What is sent | When |
|---|---|---|
| OmniCatalogs and Streaming Catalogs (`*.baby-beamup.club`) | The platform requested. The second one is a fallback | When the home screen opens, at most every 12 hours, or on request |
| Wikidata (`query.wikidata.org`) | The IMDb IDs of the titles received, and the language of the app. The name of titles in "Continue watching" and "My list" that are not trending, and of the current title for Discord | When new titles arrive, then weekly for those still incomplete. Once per title and per start to find its image |
| Cinemeta (`v3-cinemeta.strem.io`) | The ID of the title shown in the large image. The name of those same titles if Wikidata does not know them. The name of a Netflix series, read on screen or typed by you, then its ID to correct the episode number | When the year and duration are missing. Once per title and per start for its image and seasons |
| JustWatch (`apis.justwatch.com`) | The platforms installed. The name of a title you open when its link is not known yet | When a trending title has no link, at most every 12 hours. When you open a title without a recent link |
| Metahub (`images.metahub.space`) | The ID of the titles whose image is displayed | When displayed, then the image is kept, except for a title searched by name |
| Twitch (`static-cdn.jtvnw.net`) | The name of the channels you added | Every two minutes while the home screen is visible. Never in private mode |
| Open-Meteo (`api.open-meteo.com`, `geocoding-api.open-meteo.com`) | The coordinates of the chosen city, or the name you search for | Daytime clock, every 30 minutes. The weather can be turned off |
| Discord (`discord.com` and its servers) | Your consent, then the app you are using, the type of device (tablet or phone), the title and progress if you allow it, and the address of the images. Discord downloads them itself from PreMiD (`cdn.rcd.gg`), GitHub or Metahub. You also appear online | Only if you connect your account, during a video and for ten minutes after a pause |
| Discord, for your friends (`discord.com`, `cdn.discordapp.com`) | Your access, and the address of the pictures shown. Discord returns your friends list, their status and what they are watching with Night Owl, kept in memory only. The ID of the chosen friend stays in the settings. You also appear online | Only if you turn on "See my friends", while the home screen is visible and for one minute after. Never in private mode |
| The site of a web app you add | The address you typed | When you add it, then when you open "Name and icon" for it |
| The site of a streaming platform, or the one you give | A visit to its home page | When you open "Name and icon" for it, or on request. The address is kept on the tablet |

The starting city is Paris: change it in "Customize", tab "In bed". The app does not ask for your location.

Private mode stops the history, not these exchanges. When you open a movie, its link or title is passed to the platform's app.

## Known limits

- Trending titles come from unofficial third-party services. If they change or stop, the rows are no longer updated.
- Trending titles are those of France, whatever the app's language. A title with no translation in Wikidata keeps the name received.
- Some platforms have no direct link to their titles. The app then opens on its start page.
- The home screen cannot see whether you are signed in to a service. You note it yourself.
- Playback tracking depends on what each platform tells Android.
- Firefox does not always give the name of the site. Discord then shows "Firefox" and the title, and the home screen cannot filter sites.
- On the Pixel C, Night Light only works if "Disable HW overlays" is on in the developer options. Android forgets it at every restart.
- The timer requests a pause: a video app may ignore it. The screen then turns off after the delay set in Android.
- Android's real taskbar cannot be kept visible by an app: the one at the bottom is an imitation. Each has its own list of apps, because Android reserves its own for its own home screen.
- On Android 12, the alarm permission for the timer is requested but has not been tested.

## Credits

- Titles and trends: OmniCatalogs, Streaming Catalogs, Cinemeta and Metahub.
- Translated titles, descriptions and direct links: [Wikidata](https://www.wikidata.org/), under CC0.
- Direct links: JustWatch, through a service it does not document or offer to other apps. It may stop working; the links from Wikidata then take over.
- Weather: [Open-Meteo](https://open-meteo.com/), under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- Fonts: [Bricolage Grotesque](https://github.com/ateliertriay/bricolage) and [Instrument Sans](https://github.com/Instrument/instrument-sans), under the [SIL Open Font License 1.1](licences/OFL-1.1.txt).
- "All apps" button: Android Open Source Project, Launcher3, under [Apache 2.0](licences/Apache-2.0.txt).
- Illustrations: drawings made for this project, produced by the scripts in the `illustrations/` folder.

Platform names and logos belong to their owners. They are only used to refer to their apps. Posters and movie images are loaded when displayed and are not included in this repository.

## License

The code, the illustrations and the logo are under the [EUPL 1.2](LICENSE), the European Union Public Licence. You can use, modify and redistribute them, including commercially. If you distribute a modified version, keep the notices, share its source code and stay under the EUPL or a compatible license.

The fonts and the "All apps" button keep their own licenses, listed in the credits and included in `licences/`.
