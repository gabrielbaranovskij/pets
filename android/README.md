# PetCare Android (owners and caretakers)

## Run
1. Start MySQL (XAMPP). Run the desktop app once so the demo data is created.
2. Start the API (`api/`, port 8080).
3. Open `android/` in Android Studio, run `app` on an emulator (the emulator reaches the PC at `10.0.2.2`).
4. Real phone: set `HOME_URL` in `Utils.java` to the PC's LAN IP, e.g. `http://192.168.1.201:8080`.

Demo logins: `owner / owner` (pet owner), `caretaker / caretaker` (caretaker). Other roles get "Use the desktop app".
Command line build: `./gradlew assembleDebug`.

## Where is what (`app/src/main/java/com/example/petcare`)
- `Utils` - URLs, `sendRequest`, `downloadBytes`, Gson instance
- `SessionManager` - logged-in user in SharedPreferences; `PetCareApp` restores the token on start
- `BaseActivity` - edge-to-edge setup, background request + Toast, text dialog, spinner helpers
- `LoginActivity`, `MainActivity` (company list + menu)
- `ServicesActivity`, `SearchActivity` (req. 6), `ServiceDetailsActivity` (req. 8: free slots, booking)
- `PetsActivity`, `PetFormActivity`
- `ReservationsActivity`, `ReservationDetailsActivity` (status changes, req. 9)
- `ChatActivity` (req. 10), `ReportActivity` (req. 11), `ReviewsActivity` (req. 12), `CompanyCommentsActivity` (req. 13)
- `*Adapter` - one ArrayAdapter per list type; `model/` - Gson classes
- Layouts: `res/layout`, strings: `res/values/strings.xml`, spinner values: `res/values/arrays.xml`
