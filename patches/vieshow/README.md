# Vie Show English booking

An experimental Morphe patch for Vie Show Cinemas Android app `com.vieshow.vscinemas`, version **1.0.5**, build **31**, ARM64. It adds an in-app language picker and translates built-in strings across movie browsing, booking, ticket collection, sign-in, and account settings.

Version 0.4.0 shortens the wallet tabs and translates filters, weekday abbreviations, and common display values such as cinema names, regions, auditorium numbers, and ticket formats. Cinema names use short forms from the [Vie Show cinema directory](https://www.vscinemas.com.tw/theater/). New or unrecognized names use the original text.

Version 0.5.0 adds **Language options** to the main Member list, next to **Account settings**. The new page uses the app's light header, rounded cards, and black action button.

Version 0.6.0 adds English movie and ticket categories, English titles in **My tickets** for known films, and more English names for concessions and ticket packages. The Member page uses a shorter **Benefits** button and shorter tier labels to save space.

Version 0.6.1 changes how **Member → Language options** opens the picker. The added row uses Flutter's original callback entry and queues the Android activity launch after the navigation reply.

Version 0.7.0 shows the English title above the Chinese title in the movie booking header when **Prefer English movie titles** is enabled. English mode also localizes seat counts, filter headings, common runtimes, and the Unrated badge. The ticket history includes additional archived movie titles and translations for parking vouchers and the DBS concession offer.

Version 0.8.0 translates auditorium and language labels on showtime tiles and names the northern region **Taoyuan, Hsinchu & Miaoli**. It also translates the recognized Gold-to-Platinum progress message, eligible credit card and stored balance screens, and known reward vouchers. Dates, amounts, quantities, and masked card digits come from the original app text.

Version 0.9.0 adds English labels for ticket types, the checkout countdown and totals, food categories, and the app's popcorn, Coke, hot dog, and churro add-ons.

Version 0.10.0 translates iShow points history labels, the Gold Class reward sheet, and native top-up status messages.

Version 0.11.0 translates the presale notice, bank ticket rules, package names and known descriptions, and the remaining buttons in the seat and package dialogs. English mode allows four lines for package descriptions and shows the general-audience rating as **G 0+**.

Version 0.12.0 translates known labels in the embedded **Redeem points** and **Top up** pages in English mode. It uses a bundled script on Vie Show's two matching HTTPS routes. The script updates display text and placeholders in the page, including rewards loaded later, while the original page handles forms and payments. Longer policy paragraphs and unfamiliar rewards may appear in Chinese. Pages opened in an external browser use that browser's language features.

Version 0.13.0 expands translations for empty states, showtime cutoff notices, booking errors, refunds, and account messages. The package picker uses a curated translation when one is available, then tries the English name or description already in the ticket data. The remaining rating badges also have English labels.

Version 0.13.1 recognizes Vie Show's verified `/VieShowTicketT2/Redeem` and `/LiveTicketT2/Redeem` routes and translates more labels from their public reward catalogues.

Version 0.13.2 translates the native waiting-room title and status labels for processing, message loading, activation, and payment checks.
Version 0.13.3 runs the Redeem points translator in the WebView component used by the Member screen.
Version 0.13.4 adds **Page log** to the header of the Member web screen. Open **Member → Redeem points → Page log → Copy log** to copy a redacted address, WebView callbacks, and the translation status. The report stays in the app until you copy it.
Version 0.13.5 translates known ticket information sheets and can use the English description supplied by Vie Show. With English movie titles enabled, the collapsible booking header prefers the English title. English mode uses compact age badges.
Version 0.13.6 adds **Last page log** to **Language options**. Load **Redeem points**, go back once, then open **Language options → Last page log → Copy log**. The report includes the redacted initial WebView request and remains available after the page closes.
Version 0.13.7 puts **Language options** and **Last page log** at the bottom of **Member → Account settings**. The picker opens inside the running app. A separate reload activity starts only when you apply a different language.
Version 0.13.8 recognizes the app’s signed-in **Redeem points** destination at `/VieShowTicket/Mobile`.
Version 0.13.9 opens the language picker with the same Android dialog component as **Last page log**. The picker records caught open and reload launch errors in **Last page log** for the current app session.
Version 0.13.10 adds a dedicated **Language options** page with the language choices, **Apply and reload**, and **Last page log**. The standard picker is available as a fallback if the custom page cannot open.
Version 0.13.11 adds a gear-marked **Language options** entry to the hamburger menu, including when the menu is still loading its other entries.
Version 0.13.12 adds **Language options** next to **Account settings** in the Member list. The row uses Vie Show’s sliders icon and regular list styling. Open **Last page log** from the Language options page.
Version 0.13.13 opens **Language options** as a full-screen settings page with section headers, standard rows, and a back arrow.
Version 0.13.14 opens **Language options** from the Member list and hamburger menu through Vie Show’s Flutter navigation. The page uses Vie Show’s app bar and back stack with bundled offline settings content.
Version 0.13.15 keeps **Language options** in the Member list below **Account settings** and removes the extra entry points.
Version 0.13.16 opens **Language options** in the current app window through Android’s Flutter platform channel. The settings screen uses Android controls and supports the app bar back arrow and Android Back.
Version 0.13.17 preserves the member tier badge in English and prefers Chinese movie titles in Traditional Chinese.
Version 0.13.18 applies the same movie title order to the showtime list opened from **Cinemas**.
Version 0.13.19 translates the information sheets for stored-balance tickets, paper group vouchers, points and promo tickets, and group discount tickets.
Version 0.13.20 translates the senior and disability ticket eligibility notes.
Version 0.13.21 translates the 3D English showtime label and four MUVIE popcorn, Coke, and churro listings.
Version 0.13.22 translates the low-balance notices and ticket purchase agreement on the checkout screen.
Version 0.13.23 translates order history payment and gift labels, DBS discounts, and quantities. The iShow Benefits WebView translates known headings, membership tiers, prices, and reward table labels.

Version 0.13.24 expands the Benefits page translation and translates the Add card form and hot dog options.
Version 0.13.25 renames the main patch to **English translation** and adds optional **Clone app** and **English app name** patches.

Version 0.13.26 translates additional order-history and barcode text and adds English/Traditional Chinese document controls under **Member → Other**. Both documents open in English. The bundled Chinese originals prevail.

Version 0.13.27 opens a native Benefits page in English mode, with membership tiers, the published ticket price table, and points rewards. Prices and rewards are bundled snapshots of the official page on December 1, 2026.

Version 0.13.28 uses Vie Show’s own navigation bar for the two legal documents and adds a labeled English / Traditional Chinese switch.

Version 0.13.29 gives the added controls an outlined format dropdown, black and gray selection pills, and matching action buttons.

Version 0.13.30 translates known ticket and add-on names in the itemized Order history rows before adding their quantities.
Version 0.13.31 translates lettered auditorium labels and widens the English booking details label column.
Version 0.13.32 prefers English package descriptions from the ticket API and matches saved booking-site descriptions when the API has no English for a known bundle.
Version 0.13.33 prefers English concession names from the API and translates known TI and MU product variants when needed.
Version 0.13.34 translates the booking timeout action as **Start over**.

## Apply the patch

Use the original split XAPK that includes `config.arm64_v8a.apk`. The patch checks the original ARM64 library's SHA-256 so it can identify the exact build it supports.

### Morphe Manager on Android

1. In **Sources**, use **Update** on the **Vie Show English** source and select `dist/vieshow-english-0.13.34.mpp`. If the source is missing, use **+ → Local**.
2. Open that source card, enable **Experimental app versions**, and check **Apps** to make sure **Vie Show Cinemas** is selected. If the card shows **Update Morphe**, update Manager first.
3. Return to **Home**, tap **Vie Show Cinemas**, choose **1.0.5**, then choose **No, I already have an APK** and select the original `.xapk`.
4. In **Expert mode**, leave **English translation** selected. Its gear menu shows **Default app language** and **English movie titles**.
5. Select **Clone app** to install beside the original. It uses `com.vieshow.vscinemas.english` by default and starts with its own sign-in and preferences. Use the same clone package name when updating. Android may offer both installs for the LINE Pay return link.
6. Select **English app name** for the launcher label **Vie Show English**. Use its gear menu to enter a different name.

After installation, open **Member → Language options**. Choose **English** or **繁體中文** and tap **Apply and reload**. The app saves that choice, shows a loading indicator, and starts Vie Show again in the selected language. This returns to the normal startup screen.

The Morphe **English movie titles** option applies in English mode. When enabled, booking and search cards prefer Vie Show's explicit English title, and the booking header shows the Chinese title as its subtitle. Traditional Chinese mode prefers the catalog's Chinese title and falls back to Vie Show's default title when the Chinese field is empty. In English mode the included catalogue covers known titles in the booking views and all three ticket tabs. The app's wallet parser reads one film name per ticket. The patch uses known title pairs from the public catalogue when ticket history contains a Chinese name. Unrecognized titles fall back to the app's existing text.

### Morphe Desktop

With [Morphe Desktop 2.5.0](https://github.com/MorpheApp/morphe-desktop/releases/tag/v2.5.0) and Java 21:

```sh
java -jar morphe-desktop-2.5.0-all.jar patch \
  --patches dist/vieshow-english-0.13.34.mpp \
  --out vieshow-english.apk \
  path/to/vieshow-1.0.5.xapk
```

For a separate install with the English launcher name, add `--enable "Clone app" --enable "English app name"` after the patch bundle argument.

The patched APK uses a Morphe signing key. Android requires matching signatures for an in-place update, so enable **Clone app** to keep the Play Store installation alongside the patched version. Vie Show lists Android 15 or later in its [official app guide](https://www.vscinemas.com.tw/mk/vieshow_new_app/).

## Build from source

Use Python 3 with `keystone-engine==0.9.2`, a JDK, Android SDK Platform 35, the [Kotlin 2.4.10 command-line compiler](https://kotlinlang.org/docs/command-line.html), and Google's R8 JAR for D8. Use the Morphe Desktop JAR as the Kotlin compile classpath.

```sh
mkdir -p build/classes build/recipes build/extension-classes build/extension-dex dist
python3 tools/make_recipe.py path/to/vieshow-1.0.5.xapk build/recipes/translation.recipe \
  --traditional-recipe build/recipes/traditional.recipe \
  --combined-recipe build/recipes/combined.recipe
kotlinc -no-stdlib -no-reflect -jvm-target 11 -classpath morphe-desktop-2.5.0-all.jar \
  -d build/classes src/VieShowEnglish.kt
javac -source 8 -target 8 -classpath path/to/android-35/android.jar \
  -d build/extension-classes extension/*.java
find build/extension-classes -name '*.class' -print0 | xargs -0 \
  java -cp r8.jar com.android.tools.r8.D8 --release --min-api 26 --lib path/to/android-35/android.jar \
  --output build/extension-dex
python3 tools/package_patch.py build/classes build/recipes dist/vieshow-english-0.13.34.mpp \
  --r8 r8.jar --classpath morphe-desktop-2.5.0-all.jar --extension build/extension-dex/classes.dex
```

Edit `translations.tsv` to update built-in labels. The generator edits both copies of each string's length metadata in the Dart snapshot and preserves its exact Dart hash with invisible Unicode characters. The invisible characters can appear in copied text. Edit `display_names.tsv` for labels, venues, and product names, or `movie_names.tsv` for catalogue titles. These substitutions apply when a Flutter text widget is built. Keep membership tier labels in `display_names.tsv` so the badge can match the original rank values. The app still uses the original booking and membership records for its operations.

## Verification and limits

Morphe Desktop 2.5.0 built and signed APKs with both starting languages. ARM64 emulation verified the display mappings, weekday abbreviations, and movie-title fallback. Flutter initializes one library per process, so a separate reload activity reopens the app after saving the new selection.

The booking sample for 2026-12-02 at 11:30 was verified in both languages using a fresh cookie jar. It showed MUVIE CINEMAS Taipei A13, auditorium 2, and rating G. The two responses matched by ID and price for 19 ticket rows and eight concession items. The included mappings are based on those responses and Vie Show's public film catalogue. The patch uses these mappings offline. [Booking sample](https://sales.vscinemas.com.tw/LiveTicketT2/?agree=on&cinemacode=21&txtSessionId=171246) · [Film catalogue](https://www.vscinemas.com.tw/film/index.aspx) · [Full title for the sample film](https://www.vscinemas.com.tw/VsWeb/film/detail.aspx?id=9139)

The Member layout, opening the language picker, and the signed-in WebViews still need verification on a phone. Poster artwork, titles and products outside the included catalogue, membership messages outside the recognized format, and payment pages outside the supported Vie Show routes may still appear in Chinese.
