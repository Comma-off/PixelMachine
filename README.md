<p align="center"><img src="artwork/pixelmachine-mark.svg" width="120" alt="PixelMachine mark: a pixel letter P"></p>

# PixelMachine

Steam Gaming Mode and a full Linux desktop on Android, set up for **Google Tensor** and **PowerVR** phones. No root.

PixelMachine is a fork of [DroidDeck](https://github.com/Droid-Deck/DroidDeck), which does nearly all the work: it installs an ARM64 Linux runtime inside the app and runs Valve's own Steam client, gamescope and Proton in it. It is a SteamOS-like session, not Valve's SteamOS image.

<p align="center"><img src="docs/images/home.png" width="49%" alt="The home screen with the PixelMachine wordmark and a Play Steam button"> <img src="docs/images/settings.png" width="49%" alt="Settings with pill tabs and rounded cards"></p>

> **Status: experimental.** No build of this fork has been confirmed on a Pixel yet. Expect some games to fail. Please open an issue with the zip from **Share logs**.

## What differs from DroidDeck

| | DroidDeck 0.8.0085 | PixelMachine |
|---|---|---|
| Busy game threads get a performance boost (Android's ADPF) | Snapdragon 8 Elite only | Also every Google Tensor |
| When that boost stops for heat | Critical | Severe on Tensor, one step earlier |
| PowerVR graphics runtime | Separate download on first launch | Inside the APK, with the other add-on packs |
| Tensor chips and their PowerVR GPUs | Shown as a bare model | Named, including Tensor G5 and G6 |
| Old Pixel 10 GPU driver | Not mentioned | Noted under Device info |
| Look | DroidDeck's own design | Material 3 Expressive, with a PixelMachine theme and a Material You theme that follows your wallpaper |
| Package | `com.droiddeck.launcher` | `com.pixel.machine`, installs beside DroidDeck |

No speed-up is claimed: none of this has been benchmarked. [docs/PLAN.md](docs/PLAN.md) has the reasoning and what comes next.

## Devices

| Chip | GPU | Graphics route |
|---|---|---|
| Tensor G5 (Pixel 10), Tensor G6 (Pixel 11) | PowerVR DXT / CXTP | The phone's own Vulkan driver through libhybris. **Main target** |
| Other PowerVR phones | varies | Same route, if the app can open the GPU's render node |
| Tensor, G2, G3, G4 (Pixel 6 to 9) | Mali | DroidDeck's Mali bridge |
| Snapdragon | Adreno | Works as in DroidDeck, which is the better choice there |

## Install

1. Update Android first: newer Pixel 10 updates carry a newer PowerVR driver.
2. Install the APK from [Releases](https://github.com/Comma-off/PixelMachine/releases). You need about 3 GB free, plus 1.1 GB for the desktop.
3. On Android 14 and newer, turn on **Disable child process restrictions** in Developer options.
4. Open the app, install the Linux runtime, press **Play** and sign in to Steam.

If a game stutters, try **Performance > Game cores** without the slowest cores. This is not the default because a similar untested default made other phones slower.

## Build

GitHub Actions builds the APK on every push to `main` (**Build APK**, artifact `droiddeck-apk`). To publish one, run that workflow by hand with **release** ticked. To publish a build that already passed, run **Publish a finished build** with its run number. Releases are marked pre-release until you have your own signing key.

The app looks for new releases here twice a day and installs them from Settings › Updates. Write what changed in `tools/pixelmachine/whats-new.txt` before each release.

Releases are signed with Android's public test key. To move to your own key without anyone reinstalling:

1. Run `tools/release/make-release-key.sh` on your computer, back up the folder it makes, and push `keystore/next-signer.sha256`.
2. Publish a release. It still has the test key, and its updater trusts yours.
3. Move the fingerprint from `keystore/next-signer.sha256` to `keystore/release-signer.sha256` and publish again. That release and every later one have your key.

A phone that skips the release from step 2 has to install the next one by hand, over the app it has.

To build locally, install what [DroidDeck lists](https://github.com/Droid-Deck/DroidDeck#build) and run `tools/build_local.sh`.

## Licence and credits

[GPL-3.0](LICENSE), like DroidDeck. Based on [DroidDeck 0.8.0085](https://github.com/Droid-Deck/DroidDeck/tree/c83d4bcec255bae98a2754b84294507ee485f8cd) and modified since 16 December 2026; the commits after the import show every change. DroidDeck's authors and the projects it builds on are credited in [its README](https://github.com/Droid-Deck/DroidDeck#credits-and-licence), kept here as [docs/UPSTREAM_README.md](docs/UPSTREAM_README.md).

Parts of this fork were written with Claude, an AI assistant. DroidDeck does not accept commits authored or co-authored by AI tools, so check its rules before sending changes there.

Steam, SteamOS and Proton belong to Valve; Pixel and Tensor to Google; PowerVR to Imagination Technologies. PixelMachine is not affiliated with them or with DroidDeck.
