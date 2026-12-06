# Sources and model references

These links document the Android build requirements, inference runtime, and model repositories used by Fusion. Check each linked card for updated file names, size, access requirements, and license terms before downloading weights.

## Android build requirements

- [Set up the Android 17 SDK](https://developer.android.com/about/versions/17/setup-sdk): API 37 uses `compileSdk = 37`; the manual setup page identifies the Android 17 platform and Build Tools 37 packages in the preview SDK channel.
- [Jetpack Compose August 2026 release](https://android-developers.googleblog.com/2026/08/jetpack-compose-august-2026-release.html): Compose 1.12 requires compile SDK API 37 and at least AGP 9.1.1.
- Fusion targets API 36 while compiling against API 37, so it can run on Android 16 devices without opting into Android 17 target behavior.

## On-device inference

- [Llamatik for Android](https://github.com/llamatik/Llamatik): Android/Kotlin integration for local `llama.cpp` inference.
- [Llamatik multimodal vision guide](https://docs.llamatik.com/guides/multimodal-vision/): image model/projector configuration and vision inference.

## Model cards

- Low-tier text: [Qwen3 1.7B GGUF](https://huggingface.co/unsloth/Qwen3-1.7B-GGUF).
- Medium-tier text: [Qwen3 4B GGUF](https://huggingface.co/Qwen/Qwen3-4B-GGUF).
- High-tier text: [Qwen3 8B GGUF](https://huggingface.co/Qwen/Qwen3-8B-GGUF).
- Vision: [Qwen3-VL 2B Instruct GGUF](https://huggingface.co/Qwen/Qwen3-VL-2B-Instruct-GGUF).
- Importable Gemma example: [Gemma 3 4B Instruct](https://huggingface.co/google/gemma-3-4b-it) and [Google's Gemma Terms](https://ai.google.dev/gemma/terms).

Model weights are not bundled with the application. Fusion only fetches models after the user chooses a download; importing Gemma remains subject to its terms and any repository access gates.
