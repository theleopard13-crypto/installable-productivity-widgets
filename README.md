# installable-productivity-widgets

**Dot Widgets**: 29 dot-matrix Home screen widgets for Android 8 and later. "All in one" shows all of the six main cards as one list and stretches to the whole screen. All data, the owner's name and picture too, stays on the phone, but for two options that the person turns on: weather sends the location, rounded to about 1 km, to Open-Meteo.com (data CC BY 4.0); place names send it to the phone's address service and, rounded to about 100 m, to OpenStreetMap through overpass-api.de (© OpenStreetMap contributors, ODbL).

![The All in one widget in three looks, and the settings screen, with sample data](docs/preview.png)

- Build: `gradle assembleRelease` (JDK 17+, Android SDK 35). Tests and pictures of every widget: `gradle testDebugUnitTest`, see `build/shots`.
- `Cards.java` draws the faces, `Sheet.java` the list, `Look.java` holds the colours and transparency that `LookActivity.java` sets, `Owner.java` the owner's name and picture, `Data.java` reads the phone, `W.java` builds the widgets, `Act.java` handles taps, `Sense.java` reads sensors and GPS, `Online.java` gets weather and place names, `Panchang.java` works out the tithi, `Live.java` keeps widgets moving after a tap.
- The signing key is not in this repository. With `signing/dot-widgets.jks` and `signing/signing.properties` (`storePassword`, `keyAlias`, `keyPassword`) in place, the release build is signed with it; without them, with the debug key. An update installs over the app only with the same key.
- `local.properties` with `sdk.dir=` tells Gradle where the Android SDK is.
