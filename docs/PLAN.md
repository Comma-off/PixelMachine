# Plan

## Why a fork

DroidDeck already runs Steam on PowerVR experimentally: it loads the phone's own Vulkan driver into the Linux session through libhybris, with matching patches to DXVK, gamescope and Mesa. Writing that again would take far longer and end up worse. The licence allows it, and a fork can make the Pixel the main target instead of a side case.

## How a session runs

1. The app unpacks an ARM64 Linux runtime into its private storage and runs it with proot or DroidDeck's own path rewriting. No root.
2. Valve's ARM64 Steam client runs in gamescope, which draws into a Wayland compositor inside the app.
3. Windows games run in ARM64 Proton. FEX translates x86 code and DXVK or VKD3D-Proton turns DirectX into Vulkan.
4. On PowerVR, Vulkan calls go through `SystemVulkanDriver` and libhybris to `/vendor/lib64/hw/vulkan.powervr.so`. On Mali Tensors they go through the Mali bridge.

## Done in 0.1.0

- Own package, name, icon, update source and CI.
- `TensorSoc`: names for Tensor G1 to G6 and their GPUs.
- `GameThreadHints` on every Tensor, backing off at severe heat.
- Add-on packs, including the PowerVR runtime, ship in the APK. DroidDeck downloads them from releases that only its own CI can publish.
- A note in Device info when a Tensor PowerVR phone still has a Vulkan 1.3 driver.

## Done in 0.2.0

- PixelMachine's name, logo, mascot colours and startup movie everywhere in the app. Names of DroidDeck's own components (DroidDeck-Proton and others) stay, because that is what they are.
- Material 3 Expressive on Material 3 1.5.0, which needed Compose 1.13, Kotlin 2.2 and Android Gradle plugin 9.1.
- The **UI previews** workflow draws the app's screens without a phone and pushes them to the `ui-previews` branch.

## Already right upstream, kept as is

- The 720p default cap suits these GPUs, so Gaming Mode keeps it on them instead of filling the panel.
- Moving a steady game off the fastest core reads core capacity, so it handles Tensor's one big core.
- Auto never installs Turnip, an Adreno-only driver, on PowerVR.

## Left out on purpose

- **Pinning games away from the small cores by default.** DroidDeck shipped an unmeasured core default for one Snapdragon and had to revert it (#1441). It stays a setting until it is measured on a Pixel.
- **Replacing the PowerVR driver.** No open driver for the Tensor G5 or G6 GPU is ready to stand in, the way Turnip does on Adreno.

## Measured on a real Pixel

- **Pixel 11 Pro (Tensor G6), 0.4.2:** with Steam's pages put together on the processor, Steam lagged heavily and the phone overheated. GPU drawing fixed it, so it is the default on the Tensor G6 from 0.4.3. The Tensor G5 keeps it as a switch until someone tries it.

## Next, each needing a real Pixel

1. **First boot (Pixel 10 and 11):** runtime installs, Steam reaches Gaming Mode, sign-in works, the session survives sleep. Collect **Share logs** and Device info.
2. **Games:** one native Linux, one DirectX 9, one DirectX 11 and one DirectX 12 title. Record frame rate and heat over 20 minutes.
3. **Measure each change against DroidDeck on the same phone:** thread boost on and off, severe against critical heat cut-off, game cores with and without the Cortex-A520s. Drop whatever does not help.
4. **Driver faults:** reduce crashes to a DXVK or compatibility-layer workaround per driver version.
5. **Own signing key** before a wide release.

## Taking in DroidDeck updates

The import is one commit, so there is no shared git history. Fetch the old and new DroidDeck commits, apply their difference with `git diff OLD NEW -- . ':!docs/releases/media' ':!docs/media' | git apply -3`, then run `python3 tools/pixelmachine/rebrand.py` and regenerate `docs/settings-map.md` as `AGENTS.md` describes.
