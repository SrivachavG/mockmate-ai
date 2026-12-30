# MockMate AI — Complete Android Studio Project & Backend

MockMate AI is a native Android interview preparation application built with **Kotlin, Jetpack Compose, Material 3, MVVM, Coroutines/Flow, Navigation Compose, Retrofit, Room, DataStore, CameraX, SpeechRecognizer/TextToSpeech, Firebase Cloud Messaging, and Supabase**.

## Visual System
- **Primary Lime**: `#C8F45A` (primary CTAs, active tabs, highlights)
- **Background**: `#F5F5F2` (warm minimalist off-white)
- **Dark Surface**: `#171717` (AI Interview Room, hero containers, dark accents)
- **Pastel Cards**: Blue `#A9DDF5`, Orange `#FF9861`, Purple `#C9B9F5`

## Included Screens (All 20)
1. Splash Screen
2. Onboarding (3-page pager)
3. Login (Supabase Auth + Local Practice Mode)
4. Signup
5. Forgot Password
6. Home Dashboard
7. Interview Categories (`Technical`, `HR`, `Behavioral`, `Coding`, `Company-Specific`, `Custom`)
8. Interview Configuration
9. AI Interview Room (Dark mode, animated AI orb, CameraX self-preview, Mic STT, AI TTS, timer, pause/resume)
10. Interview Results (Overall score, 6-dimension rubric breakdown, strengths, weaknesses, ideal answers, export)
11. AI Coach (6 coaching modes with TTS playback)
12. Resume Analyzer (PDF & DOCX parser, ATS score, skills/education/experience/projects/certifications, personalized Qs)
13. Coding Arena (Python, Java, JavaScript, C, C++, test cases, Judge0 execution, AI review, Big-O analysis)
14. Question Bank (Search, category & saved filters, expandable ideal answers)
15. Interview Schedule (Weekly calendar pill selector, daily practice checklist, create/edit/cancel, local + FCM reminders)
16. Interview History
17. Performance Analytics (Readiness ring, Skill bars, Weekly bar chart, Monthly trend chart, Interview comparison)
18. User Profile
19. Settings
20. Subscription Plans

---

## Configuration & Setup

### 1. Supabase Backend
Deploy the database schema, RLS policies, storage bucket, and Deno Edge Functions located in `supabase/`:
- Schema & RLS: [202612300001_initial_schema.sql](supabase/migrations/202612300001_initial_schema.sql)
- Edge Functions (`GEMINI_API_KEY` & `JUDGE0_API_KEY` stay strictly server-side):
  - `generate-interview`
  - `evaluate-answer`
  - `ai-coach`
  - `analyze-resume`
  - `execute-code`
  - `send-reminder`

See [supabase/README.md](supabase/README.md) for deployment commands.

### 2. Android App Credentials (`local.properties`)
Copy `local.properties.example` to `local.properties` and set:
```properties
sdk.dir=C\:\\Users\\Sunny\\AppData\\Local\\Android\\Sdk
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_KEY
```
*(When left blank, the app runs seamlessly in full Local Practice Mode via `IntelligentFallbackEngine` + Room + DataStore.)*

### 3. Firebase Cloud Messaging (`google-services.json`)
Copy your Firebase Android config file to `app/google-services.json` (template at `app/google-services.json.example`). Gradle automatically applies `com.google.gms.google-services` whenever `app/google-services.json` is present.

---

## Testing Instructions

### Unit Tests (JVM)
```bash
./gradlew testDebugUnitTest
```
Covers question generation across all categories, 6-dimension answer grading, resume extraction/ATS scoring, multi-language coding evaluation, AI coach responses, and Room converters.

### Compose & Instrumentation Tests (Connected Device / Emulator)
```bash
./gradlew connectedDebugAndroidTest
```
Verify manually on device/emulator:
1. Launch app -> Splash -> Onboarding -> Login (or **Explore Local Practice Mode**).
2. Configure a Technical interview -> Enter **AI Interview Room** -> verify runtime Camera & Microphone permission prompt only triggers inside the room, and denying gracefully switches to text mode.
3. Submit voice/text answers -> verify **Interview Results** 6-dimension rubric & ideal answers.
4. Open **Resume Analyzer** -> upload a `.pdf` or `.docx` -> inspect parsed sections and launch custom interview.
5. Open **Coding Arena** -> switch languages (`Python`, `Java`, `JavaScript`, `C`, `C++`) -> Run Code & AI Review.
6. Open **Practice Calendar** -> create, edit, complete, and cancel scheduled sessions.

---

## Release-Ready APK Build Instructions

1. Generate a signing keystore (one-time):
   ```bash
   keytool -genkey -v -keystore keystore/mockmate-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias mockmate
   ```
2. Add signing credentials in `local.properties`:
   ```properties
   RELEASE_STORE_FILE=keystore/mockmate-release.jks
   RELEASE_STORE_PASSWORD=YOUR_STORE_PASSWORD
   RELEASE_KEY_ALIAS=mockmate
   RELEASE_KEY_PASSWORD=YOUR_KEY_PASSWORD
   ```
3. Build minified & resource-shrunk release APK / AAB:
   ```bash
   ./gradlew assembleRelease
   # Or Play Store App Bundle:
   ./gradlew bundleRelease
   ```
   Output APK: `app/build/outputs/apk/release/app-release.apk`
