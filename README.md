# Fusion

Fusion is an open-source Android app for private, on-device AI. The app interface is in English. Text and image inference run locally through the `llama.cpp`-based Llamatik runtime; Fusion does not use a model API key or cloud inference service.

## Chat and images

- **One Chat screen** handles general questions and coding help. There are no separate Code or Vision tabs.
- Attach a photo or screenshot from Chat to ask about it. Fusion runs a downloaded vision model locally; if a text model is also downloaded, it can add context in a second stage. The models run one at a time to reduce memory use.
- Create multiple conversations. Their messages are saved in app-private storage on the device. The active conversation's recent turns are included as context for follow-up replies.
- Assistant replies support common Markdown formatting. Private blocks wrapped in tags such as `<think>`, `<analysis>`, `<reasoning>`, `<internal>`, `<scratchpad>`, or `<open>` are filtered instead of being shown as raw markup.
- Optional web search is enabled per chat with the Internet icon. The query goes to DuckDuckGo; Fusion fetches result pages and provides their text to the local model. Only pages Fusion successfully fetched are shown as consulted sources. Search is off by default.

## Models

Fusion includes a starter model list and a model manager. Model files are downloaded only when the user chooses them and stay in Fusion's private app storage. The Models screen can search Hugging Face for public GGUF text models beyond the starter list, inspect files and quantizations, and add a selected file to the download list. Review each model card and license before use. Users can also import a local `.gguf` text model.

| Tier | Model | Approximate download | Notes |
|---|---|---:|---|
| Low | [Qwen3 1.7B Instruct, Q4_K_M](https://huggingface.co/unsloth/Qwen3-1.7B-GGUF) | 1.1 GB | Compact chat and coding help. |
| Medium | [Qwen3 4B Instruct, Q4_K_M](https://huggingface.co/Qwen/Qwen3-4B-GGUF) | 2.5 GB | Recommended balance for a tablet. |
| High | [Qwen3 8B Instruct, Q4_K_M](https://huggingface.co/Qwen/Qwen3-8B-GGUF) | 5.0 GB | Heavy; may run out of memory on an 8 GB device. Uses a shorter context. |
| Vision | [Qwen3-VL 2B Instruct, Q4_K_M + Q8 projector](https://huggingface.co/Qwen/Qwen3-VL-2B-Instruct-GGUF) | 1.6 GB | Local image questions and OCR. Both files are required. |

The model files are **not bundled in the APK**. Download size is not the same as runtime RAM use: models also need memory for context and buffers. Qwen model weights are provided under Apache-2.0 in the cited model repositories. Fusion downloads public model files only after the user chooses a download.

For Gemma, first review and accept [Google's Gemma Terms](https://ai.google.dev/gemma/terms) and any Hugging Face access conditions yourself. See the [Gemma 3 4B model card](https://huggingface.co/google/gemma-3-4b-it). Fusion does not bypass gated access or automatically download Gemma files.

## Build

Requirements: JDK 21, Android SDK Platform 37.0 and Build Tools 37.0.0 from SDK channel 3, and internet access for Gradle dependencies. `compileSdk = 37` is needed by Compose 1.12; Fusion keeps `targetSdk = 36` for Android 16 compatibility. The installable APK is built for `arm64-v8a` to reduce its size. See [the source notes](docs/SOURCES.md) for Google's SDK guidance.

```bash
./gradlew testDebugUnitTest assembleDebug
```

Source code: [AtlasJe/Fusion](https://github.com/AtlasJe/Fusion). GitHub Actions builds the installable debug APK and uploads it as a workflow artifact; version tags (`v*`) also publish a [GitHub Release](https://github.com/AtlasJe/Fusion/releases/latest). A local debug build is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Install on a tablet

Transfer `app-debug.apk` to the Android device, open it, and allow installation from that source if Android asks. Open **Models**, download a text model, and tap **Load model**. To analyze an image, also download the Qwen3-VL model and attach a photo or screenshot in Chat. Start with the 1.7B or 4B text model on an 8 GB tablet.

## Privacy and network behavior

- Text and image inference run on the device.
- Model files are fetched from their linked Hugging Face repositories only after the user chooses a download.
- When web search is enabled, the query is sent to DuckDuckGo and Fusion fetches relevant result pages; local chat history is not sent to the search provider.
- Fusion uses HTTPS for downloads/search, does not request storage-wide permission, and stores model files and conversations in app-private storage.

## Licensing

Fusion source is licensed under Apache-2.0. Llamatik is an MIT-licensed dependency and is distributed through Maven Central. Qwen weights remain subject to their respective model licenses and are downloaded separately; model links and license labels are shown in the app. See `NOTICE` for attribution notes.
