# SARA Native Android Starter v1.1

## Added scaffolding
- Wake-word SDK dependency (Porcupine 4.0.2)
- Foreground microphone service with built-in `JARVIS` wake word for integration testing
- Notification reports wake-word listening/configuration status
- Online AI backend example (Node/Express) using OpenAI Responses API
- API key is kept on the backend, never in the Android app

## Important: setup is required
1. Create a Picovoice Console account and obtain an AccessKey.
2. Add it to Android app SharedPreferences key `picovoice_key` (this starter does not yet provide an in-app secure key-entry screen).
3. Build/run. The test wake phrase is **Jarvis**, not “Hey SARA”.
4. For exact "Hey SARA", train/download a custom `.ppn` model from Picovoice Console and update the service to use `.setKeywordPaths(...)`. Add required model file in app assets.
5. Android version/OEM power policies can stop microphone foreground services. 24/7 operation is not guaranteed; users must explicitly start the service and grant mic permission, and review battery optimization.

## Online AI backend
- In `ai-backend`: run `npm install`, set `OPENAI_API_KEY` and optionally `OPENAI_MODEL`, then `npm start`.
- Deploy backend to a secure HTTPS server.
- Android app still needs a UI/API client configured with your deployed backend URL. This starter provides the server example but has not connected the Android chat UI to it yet.
- OpenAI API keys are secret; never paste them into the APK. API usage may incur separate charges.

## Build
Open project in Android Studio, sync Gradle, build APK. This is a source project, not a prebuilt APK.
