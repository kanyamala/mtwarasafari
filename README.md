# Safari Group Mtwara

Android app for trip groups in Mtwara: group chat + Mapbox map.
Kotlin, Jetpack Compose (Material 3), Firebase (Auth, Firestore), Room, Mapbox, Cloudinary.

## Features
- **Chats**: trip groups (guide creates, travellers join with a 6-letter code); text, photos, voice notes
  (hold mic, slide to cancel), edit, delete, search history (Room, works offline), share current location or a place,
  typing indicator, seen ticks. Place names in messages ("Meet at Mikindani") become chips that open the route on the map.
- **Map**: Mapbox map with place markers loaded from Firestore → Room (seeded from `app/src/main/assets/places_seed.json`
  into Firestore on first run, never hard-coded in the UI), live group members, my location with permission handling
  ("Location needed to find your group" when denied), place/address search, route with distance + time (car/walk/bike).
- **Places**: list, filter by type (Beach / Historical / Nature / City), distance filter and nearest-first sort,
  detail screen with photo, description, **Show Route**, share to group.
- **Profile**: name, role, live-location toggle, light/dark theme, sign out.

## Setup
1. Open the folder in Android Studio (JDK 17).
2. Firebase: create a project, add Android app `com.safarigroup.mtwara`, enable Email/Password auth and Firestore.
   Put the downloaded `google-services.json` in `app/`. Paste `firestore.rules` into the console.
3. Cloudinary: create a product environment, then create an **unsigned upload preset** named `safari_group_mtwara`
   (Console → Settings → Upload presets → Add upload preset → Signing Mode: unsigned). Chat photos and voice notes
   are uploaded there, so Firebase Storage is not needed. Add to `local.properties`:
   ```
   CLOUDINARY_CLOUD_NAME=your_cloud_name
   CLOUDINARY_UPLOAD_PRESET=safari_group_mtwara
   ```
   Never put the Cloudinary API secret/key in the Android app.
4. Mapbox: create a public token at account.mapbox.com and add it to `local.properties`:
   ```
   MAPBOX_ACCESS_TOKEN=pk.xxxxx
   USE_FIREBASE_EMULATOR=false
   ```
5. Run the `app` configuration.

### Local testing without a Firebase project
Set `USE_FIREBASE_EMULATOR=true`, run `firebase emulators:start --project demo-safari` and use the Android emulator
(the app connects to `10.0.2.2`).
