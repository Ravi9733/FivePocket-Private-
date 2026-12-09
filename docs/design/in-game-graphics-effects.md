# In-game graphics effects

Status: implementation investigation started on `feature/in-game-graphics-effects`.
This document is a design gate, not a claim that the effects are implemented.

## User-visible controls

The Graphics page will expose:

- Colorful: saturation control, default 100%.
- Dark / Bright: one exposure/brightness control, default 0 (neutral), with negative and positive values.
- Contrast: contrast control, default 100%.
- Blur: optional blur amount, default 0 (off).

All controls must be persisted by the existing settings store and written to a runtime settings file only when the installed native runtime advertises the corresponding capability. Unsupported runtimes must show the row as unavailable rather than silently accepting a no-op value.

## Rendering path findings

- `runtime/direct_present.frag` is a Vulkan fullscreen presentation shader. It currently performs scanout LUT mapping, scaling/filtering and border handling.
- `runtime/direct_present.h` documents that this direct-present swapchain path is opt-in through `files/private-trace/diag-direct-present`; it is not safe to treat it as the universal game-frame path.
- The direct presenter has a CPU fallback and audit/failure behavior. Any effect implementation must preserve exact identity output when all effect values are neutral and must not bypass existing audit/fallback logic.
- `runtime/direct_present_spirv.h` is a checked-in generated SPIR-V header. Updating only the GLSL source would not update the shipped native shader; the header must be regenerated with the repository's pinned shader compiler and validated.
- Existing Android settings are schema-driven (`SettingsSchema`, `SettingsPages`, `SettingsStore`, `RuntimeMapping`, `CapabilityScanner`). Adding UI rows without a native consumer is explicitly prohibited.

## Additional presentation-path trace

`runtime/generic_renderer.cpp`'s `Renderer::present()` resolves the guest front buffer, blits it into `presentImage`, draws the optional FPS overlay, then either calls the opt-in direct presenter or continues through the ordinary readback/CPU packing path. The direct-present condition is explicitly false for gamma/sRGB, frame interpolation, census, display-ramp and other cases. Therefore the common GPU image immediately after the guest-frame blit (and before either direct-present or readback) is the candidate shared hook. A compute pass there can affect both the normal CPU-readback output and the opt-in GPU-present output without enabling direct-present globally. This must be proven against all exceptional frame paths before implementation.

The Android app's `editions/single-screen/android/app/src/main/cpp/CMakeLists.txt` builds the bootstrap/loader and GPU check, not the game renderer. The game runtime is a separately delivered library; changing only the Android app CMake target cannot change its rendering. The runtime's own build/ship pipeline and its generated shader headers are therefore part of the required delivery path.

## Implementation sequence

1. Trace every production game-frame route into `Renderer::present`, including GPU-direct, CPU readback, loading/synchronous frames, gamma-ramp frames and fallback.
2. Identify the always-used native presentation/composition point. Do not enable the opt-in direct-present path globally merely to obtain a shader hook.
3. Add a small native effect-settings reader with strict ranges, neutral defaults, atomic/consistent polling and a capability marker emitted by the runtime.
4. Apply color transforms in the final game-image stage: saturation (Colorful), exposure (Dark/Bright), contrast, then optional blur. Keep letterbox pixels, alpha, HUD policy and existing scaler behavior defined and tested.
5. Add a separable/two-pass or otherwise bounded-cost blur only if the presentation path has safe intermediate-image lifetime and synchronization. Blur remains off by default.
6. Add app schema/page/store/runtime mapping and capability reporting only after the native file contract exists.
7. Add CPU reference tests, shader/SPIR-V validation, Vulkan identity-output audit, effect-range tests, fallback tests and Android build checks.
8. Do not merge or call the APK ready until CI passes and a real device gameplay test confirms the live frame changes.

## Acceptance checks

- Neutral settings reproduce the existing output within the current renderer's exact/tolerance audit.
- Each effect changes gameplay pixels, not launcher UI or touch controls.
- Settings survive app restart and are applied to the selected game only.
- Unsupported/older runtime builds do not display active controls that cannot work.
- Blur off has no extra render pass, image allocation or per-frame cost.
- GPU failure returns to the existing safe presentation path without corrupting frames.


## First implementation slice (2026-12-10)

The branch now contains an initial end-to-end contract, but it is not yet a performance-complete release:

- `runtime/game_image_effects.h` defines strict parsing for `settings/game-image-effects.txt`, neutral defaults, a capability marker, CPU colour-reference math and a separable blur reference.
- `runtime/generic_renderer.cpp` polls that file every 120 presents. When any effect is active, it opts out of the GPU-direct shortcut and applies the transforms to the returned RGBA frame after the established readback. With all settings neutral, the old direct-present decision and output path are unchanged.
- The Android settings schema now has Colorful, Dark / Bright, Contrast and Blur controls. Runtime mapping writes the settings file only when both the file name and the native capability marker are found in the installed game library; older libraries do not expose active controls.
- `runtime/game_image_effects_test.cpp` contains host-side parser, neutral-colour and blur checks. The release-check workflow compiles and runs this test.

Known limitations still blocking a finished build:

- Active effects currently use CPU readback and CPU processing, not a dedicated Vulkan post-process shader. This can reduce frame rate, especially with Blur; the GPU shader/SPIR-V path and profiling remain required before release.
- The Android app settings code compiled successfully in the GitHub Android public-APK workflow for commit `871d4d0138156d4ae7bcb588e74bbefa04937891`; the APK artifact was uploaded. This validates the app build only, not the native game runtime bundle.
- The host-side image-effects reference test passed in release-check run `48415001440`. The overall release-check job still fails later in the repository's pre-existing secret scan because it flags `editions/single-screen/android/app/src/turnip/jniLibs/arm64-v8a/libvulkan_freedreno.so` as an unsupported file type; this is separate from the effects test.
- The native `generic_renderer.cpp` integration has not yet been compiled into a game `.bundle`, and no device gameplay test has been run.
- Frame-generation, display-ramp, exceptional present and fallback paths still require a full route audit against the new active-effects branch before claiming complete coverage.

## Runtime build and delivery audit (2026-12-10)

The repository's own build documentation resolves the remaining delivery boundary:

- `docs/BUILDING.md` identifies `tools/own_disc/builder.py` / `disc_builder.py` as the builder that compiles `runtime/` together with code translated from the user's own discs into the game library bundle (`.bundle`). The runtime sources are not compiled into the Android APK.
- `runtime/README.md` states that the `*_spirv.h`, `fg_gen_spirv.h`, `frame_interp_shaders.h` and `generic_*.inc` files are generated shader outputs. For GLSL, the documented command is NDK r27 `glslc --target-env=vulkan1.1 -O SOURCE -o OUT.spv`; HLSL uses DXC 1.9. A source-only shader edit is not a complete runtime change.
- The checked-in `.github/workflows/android-public-build.yml` builds only `:app:assemblePublic` from `editions/single-screen/android`. It does not run the own-disc builder, compile `runtime/generic_renderer.cpp`, regenerate runtime shader headers, or produce a game `.bundle`. A green Android APK workflow therefore cannot validate these effects.
- The builder's normal pipeline requires the user's own game discs and generated local inputs. Those private inputs and the resulting game bundle must stay on the user's machine; they must not be uploaded to GitHub Actions or committed.
- Existing runtime settings already use the app's files directory and a bounded, polled text-file contract (see `runtime/scaler_settings.h`). A graphics-effects setting must follow that same native ownership boundary and be delivered in the generated game bundle, while the Android app only writes the supported settings file.

### Required end-to-end validation

1. Build the native runtime/bundle locally with the user's own discs after adding the native effect code and generated SPIR-V.
2. Run the builder's host tests and the new CPU-reference/settings/shader tests before packaging.
3. Build the Android loader APK separately with the documented Android workflow.
4. Import the locally built bundle, verify the runtime capability marker, then test each control in live gameplay and confirm neutral output, frame pacing, blur-off cost, and safe fallback.
5. Keep the bundle and all disc-derived outputs local. Publish only source changes and non-game-derived test results.

This means the feature cannot honestly be marked complete from the Android APK CI alone. The runtime source, generated shader, own-disc builder output, app settings contract and real-device gameplay check are all required parts of one release.
