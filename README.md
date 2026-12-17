# Chat Context (Android)

A small Android app that captures visible text while you scroll through an LLM chat, then uses Groq to create a context you can copy. Requires Android 8.0 or later.

## Get the APK from GitHub Actions

1. Push this branch to GitHub. In the repository, open **Actions → Build Android APK → Run workflow**, and select this branch. Pushes and pull requests also trigger builds.
2. Open the completed run and download **ChatContext-debug** from Artifacts. Unzip it and install `app-debug.apk` on your Android phone. You may need to allow installation from your browser or file manager. This is a debug-signed APK, not a production release.
3. Open the app and paste your Groq API key in the key field, then tap **Save key**. This is the recommended approach; the key is stored in the app's private storage on the device (not encrypted by the app). Clearing app data removes it. You can also leave the key unsaved and use it for the current session.

### Dedicated key file (optional, local builds)

Copy `groq.properties.example` to **`groq.properties`** at the repository root and paste your key after `GROQ_API_KEY=`. This real file is ignored by Git. With JDK 17, Android SDK 35, and Gradle 8.9 installed, run `gradle assembleDebug`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`.

For a GitHub Actions build, the ignored local file is not uploaded to GitHub. If you explicitly want to embed a key in the CI APK, add a repository **Actions secret** named `GROQ_API_KEY`; the workflow uses it at build time. Alternatively leave the secret unset and enter the key on your phone. **Warning: a key embedded in any APK can be extracted by anyone who gets the APK, including from GitHub Actions artifacts.** Don't commit a real key or distribute an APK containing one. If a key is exposed, revoke it in Groq. An in-app key overrides an embedded key.

## Use

1. In the app tap **Open accessibility settings**, find **Chat Context capture**, and enable it. Android will explain the powerful accessibility permission. A floating purple button appears; drag it if needed. Disable the service in settings to remove it.
2. Open the target chat app and scroll to the beginning of the conversation. Tap **●** to start a new capture. Scroll slowly to the end, pausing at each screen; tap **■** to stop. The capture is restricted to the app that was in the foreground when you started.
3. Return to Chat Context. Tap **Load latest capture** if it doesn't appear automatically. Edit the text: screen controls, repeated text, or missing messages can appear. You may also paste a transcript instead. Tap **Generate context**, review the output, and copy it.

The service only reads visible accessibility text after you start capture, and only from the selected app while it is active. Capture is in memory only, and may disappear if Android kills the app; stop and review promptly. The app sends the text you review to Groq only when you tap Generate. Long text is split and summarized in multiple requests, which may incur API usage and rate limits. The model is `llama-3.3-70b-versatile` and requires access through your Groq account. Outputs can be incomplete or inaccurate; review before use.

## Limitations

- The service cannot access messages that were never displayed, and some apps do not expose their text to accessibility. There is no screenshot/OCR fallback. Screen layouts can result in duplicates, out-of-order content, missing speaker labels, or missed messages. Scroll slowly and check the transcript. Pasted text is an alternative.
- New capture replaces the previous in-memory capture. Maximum capture/pasted input is 200,000 characters. Avoid confidential chats unless you accept sending their contents to Groq.
- The floating button uses Android's accessibility overlay, not a separate draw-over-apps permission. Accessibility APIs are sensitive; distribution via Google Play requires reviewing its current policies and disclosure requirements.
- No iOS version is included. This app is not affiliated with Groq or any chat provider.
