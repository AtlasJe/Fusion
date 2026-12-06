# Fusion

Fusion is an open-source Android app for local text, coding, and image-understanding agents, with optional web search. The app interface is in English. Chat and image inference run on the device through the `llama.cpp`-based Llamatik runtime; no model API key or cloud inference service is used.

## What is included

- **Chat** and **Code** agents use whichever local text GGUF you load.
- **Vision** uses a matching Qwen3-VL model and projector pair, with Android's photo picker. Images are resized locally before inference.
- **Optional web search** uses DuckDuckGo HTML results. Only the query is sent to DuckDuckGo when the switch is on; results appear as clickable sources. Search is off by default.
- **Model manager** downloads Qwen GGUF files to private app storage, reports progress, resumes partial downloads, and lets you import other `.gguf` text models.
- Chat history is stored locally on the device.

## Starter model catalog

| Tier | Model | Approximate download | Notes |
|---|---|---:|---|
| Low | Qwen3 1.7B Instruct, Q4_K_M | 1.1 GB | Faster, compact chat and light coding. |
| Medium | Qwen3 4B Instruct, Q4_K_M | 2.5 GB | Recommended balance for a tablet. |
| High | Qwen3 8B Instruct, Q4_K_M | 5.0 GB | Heavy; may run out of memory on an 8 GB device. Uses a shorter context. |
| Vision | Qwen3-VL 2B Instruct, Q4_K_M + Q8 projector | 1.6 GB | Offline image questions and OCR. Both files are required. |

The model files are **not bundled in the APK**. Download size is not the same as runtime RAM use: models also need memory for context and buffers. Qwen model weights are provided under Apache-2.0 in the cited model repositories. Fusion downloads public Qwen files from Hugging Face at the user's request; see the model cards linked in the app for the latest notices.

### Gemma and other models

Fusion can import a local `.gguf` text model. For Gemma, first review and accept Google's Gemma Terms and any Hugging Face access conditions yourself. Fusion does not bypass gated access or automatically download Gemma files. Imported models stay inside Fusion's private app storage and are intended for text/code unless you use the built-in paired vision catalog.

## Build

Requirements: JDK 21, Android SDK platform/build tools 36, and internet access for Gradle dependencies.

```bash
./gradlew assembleDebug
```

The installable debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. A GitHub Actions workflow in `.github/workflows/android.yml` runs the same build and uploads the APK as a workflow artifact. The project is not published to a GitHub account by this workspace.

## Install on a tablet

Transfer `app-debug.apk` to the Android device, open it, and allow installation from that source if Android asks. Launch Fusion, open **Models**, choose a tier, download a model, and tap **Load model**. Start with the 1.7B or 4B text model. Vision requires loading the separate Qwen3-VL entry and choosing an image.

## Privacy and network behavior

- Local generation is performed by the native runtime on the device.
- Models are fetched from their linked Hugging Face repositories only after the user chooses a download.
- When web search is enabled for a message, the search query is sent to DuckDuckGo; the local model receives the returned titles/snippets/URLs and generates the answer on-device.
- Fusion uses HTTPS for downloads/search, does not request storage-wide permission, and stores model files in its app-private directory.

## Licensing

Fusion source is licensed under Apache-2.0. Llamatik is an MIT-licensed dependency and is distributed through Maven Central. Qwen weights remain subject to their respective model licenses and are downloaded separately; model links and license labels are shown in the app. See `NOTICE` for attribution notes.
