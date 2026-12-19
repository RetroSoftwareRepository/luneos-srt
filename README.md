# LuneOS on Microsoft Surface RT (Tegra 3)

This repository contains a **LuneOS/OpenEmbedded port layer** for the **Microsoft Surface RT** (NVIDIA Tegra 3 / T30, ARMv7), using a **mainline Linux 6.4 kernel** and firmware from the **Open Surface RT** project ecosystem.

It is intended to be dropped into a LuneOS/webOS-ports build (`webos-ports-setup`) and used to build a `luneos-dev-image` (or other LuneOS image) for `MACHINE=surface-rt`.

> **Status:** port/scaffold + bootable-kernel integration. LuneOS userspace on Tegra 3 mainline is not as mature as PinePhone/PineTab targets. Expect bring-up work (display/touch/input/compositor) depending on the exact image and LuneOS release.

---

## What's included

```
.
├── README.md
├── docs/
│   ├── BUILDING.md
│   └── INSTALLING.md
├── prebuilt/                          # Extracted from the supplied Open Surface RT 6.4 archive
│   ├── zImage
│   ├── tegra30-microsoft-surface-rt.dtb
│   ├── tegra30-microsoft-surface-rt-efi.dtb
│   ├── firmware/
│   │   └── mrvl/sd8797_uapsta.bin     # Marvell 88W8797 Wi-Fi/BT firmware
│   └── modules/
│       └── lib/modules/6.4.0-rc6-next-20230616-g032fe376bdff-dirty/...
└── meta-surface-rt-luneos/            # OpenEmbedded / LuneOS layer
    ├── conf/
    │   ├── layer.conf
    │   └── machine/surface-rt.conf
    ├── recipes-kernel/linux/
    │   ├── linux-surface-rt_6.4.bb            # Build from source (grate-driver/linux)
    │   ├── linux-surface-rt-prebuilt_6.4.bb   # Package the supplied prebuilt kernel
    │   └── linux-surface-rt/defconfig
    ├── recipes-bsp/
    │   ├── firmware/linux-firmware-marvell-sd8797.bb
    │   └── surface-rt-bootfiles/{surface-rt-extlinux.bb,files/extlinux.conf}
    └── wic/surface-rt-luneos.wks
```

The prebuilt kernel corresponds to:

- **Kernel:** `6.4.0-rc6-next-20230616-g032fe376bdff-dirty` (Open Surface RT / mainline-next build)
- **Image:** `zImage` (ARM)
- **DTBs:** `tegra30-microsoft-surface-rt.dtb`, `tegra30-microsoft-surface-rt-efi.dtb`
- **Modules:** included under `prebuilt/modules/lib/modules/...`

Source archive used: `surface-rt-6.4-kernel-inc-modules.zip` (from the user's Downloads).

---

## Hardware target

| Item | Details |
|---|---|
| Device | Microsoft Surface RT (1st gen, "Surface RT") |
| SoC | NVIDIA Tegra 3 (T30), quad-core Cortex-A9 |
| Arch | ARMv7 (armv7a, hardfp, NEON) |
| RAM | 2 GB |
| Storage | 32/64 GB internal eMMC + microSD slot |
| Display | 1366x768 (portrait panel, Tegra DRM/KMS) |
| Touch | Atmel maXTouch (atmel_mxt_ts) |
| Wi-Fi/BT | Marvell 88W8797 (Avastar) — SDIO Wi-Fi (`mwifiex_sdio`) + BT |
| Audio | WM8962 codec |
| Input | Type Cover / Touch Cover (via Open Surface RT kernel patches) |
| Boot | Tegra APX / U-Boot (Open Surface RT flow) |

---

## Kernel / firmware notes (Open Surface RT)

This port follows the Open Surface RT mainline guidance:

- Mainline kernel source: https://open-rt.gitbook.io/open-surfacert/surface-rt/linux/kernel/source/mainline
- Build/config guide: https://open-rt.gitbook.io/open-surfacert/surface-rt/linux/kernel/configure-and-build
- Grate-driver kernel (recommended source base): https://github.com/grate-driver/linux

Required kernel config options (handled by `linux-surface-rt_6.4.bb`):

```text
CONFIG_EFI_STUB=y
CONFIG_EFI=y
CONFIG_I2C_HID_OF=y
CONFIG_I2C_HOTPLUG_GPIO=y
CONFIG_BATTERY_CHARGER_SURFACE_RT=y
CONFIG_MWIFIEX=m
CONFIG_MWIFIEX_SDIO=m
CONFIG_SND_SOC_TEGRA_WM8962=y
CONFIG_HID_MICROSOFT=y
```

**Important:** Wi-Fi must be built as a module (`MWIFIEX_SDIO=m`). The Marvell firmware is loaded at probe time and must be present on the root filesystem.

Firmware:

- `mrvl/sd8797_uapsta.bin` (Marvell 88W8797) — included in `prebuilt/firmware/mrvl/` and packaged by `linux-firmware-marvell-sd8797.bb`.

---

## Quick start (LuneOS build)

See **[docs/BUILDING.md](docs/BUILDING.md)** for the full build and **[docs/INSTALLING.md](docs/INSTALLING.md)** for boot/install.

Short version (inside an existing `webos-ports-setup` build):

```bash
# 1. Clone/copy this layer into your webos-ports tree
cp -r meta-surface-rt-luneos /path/to/webos-ports/meta-surface-rt-luneos

# 2. Add the layer
cd /path/to/webos-ports
source setup-env
bitbake-layers add-layer ../meta-surface-rt-luneos

# 3. Build (using the prebuilt kernel, recommended for first boot)
MACHINE=surface-rt PREFERRED_PROVIDER_virtual/kernel=linux-surface-rt-prebuilt \
  bitbake luneos-dev-image
```

To build the kernel from source instead:

```bash
MACHINE=surface-rt bitbake luneos-dev-image
```

---

## Choosing the kernel provider

| Provider | Recipe | When to use |
|---|---|---|
| `linux-surface-rt-prebuilt` | `linux-surface-rt-prebuilt_6.4.bb` | **Recommended first.** Uses the supplied/prebuilt 6.4 zImage+DTBs+modules. |
| `linux-surface-rt` | `linux-surface-rt_6.4.bb` | Builds from `grate-driver/linux` source. Use when you want to rebuild/patch the kernel. |

Select in `conf/local.conf` or on the command line:

```conf
MACHINE = "surface-rt"
PREFERRED_PROVIDER_virtual/kernel = "linux-surface-rt-prebuilt"
```

> The prebuilt recipe reads artifacts from `prebuilt/` in this repository by default (`SURFACE_RT_PREBUILT_DIR`). Override it if your prebuilt files are elsewhere.

---

## Deploying / booting

The Surface RT does **not** boot like a normal UEFI PC. Mainline boot is typically done via the **Open Surface RT** U-Boot/APX flow.

High-level options:

1. **U-Boot + extlinux (recommended):** boot U-Boot using the Open Surface RT `tegra-uboot-flasher` scripts, then load `zImage` + DTB + rootfs from SD/eMMC using `extlinux.conf`.
2. **EFI DTB path:** use `tegra30-microsoft-surface-rt-efi.dtb` with the EFI-capable boot chain (see Open Surface RT docs).
3. **Manual kernel test:** boot `zImage` + DTB with an existing Linux rootfs first to validate hardware, then switch rootfs to LuneOS.

See [docs/INSTALLING.md](docs/INSTALLING.md) for details and an extlinux example.

---

## Expected bring-up status

| Component | Expected status | Notes |
|---|---:|---|
| Boot (U-Boot -> zImage) | Good | With correct DTB/bootargs |
| Serial console | Good | `ttyS0,115200n8` |
| Display (DRM/KMS) | Likely works | Tegra DRM; panel orientation may need config |
| Touchscreen (Atmel) | Likely works | `atmel_mxt_ts` |
| Wi-Fi (mwifiex_sdio) | Likely works | Needs `mrvl/sd8797_uapsta.bin` and module loaded after rootfs mount |
| Bluetooth | Possible | Requires UART/firmware setup; may need extra userspace config |
| Audio (WM8962) | Possible | Depends on UCM/ALSA routing |
| Type Cover | Possible | Requires patched kernel support (present in grate/Open Surface RT trees) |
| GPU acceleration | Limited/bring-up | Tegra Gallium (Grate) is WIP; expect software rendering initially |
| Camera/sensors | Unknown | Not the focus of this port |

---

## References

- Open Surface RT (docs): https://open-rt.gitbook.io/open-surfacert/
- Open Surface RT mainline kernel guide: https://open-rt.gitbook.io/open-surfacert/surface-rt/linux/kernel/source/mainline
- Open Surface RT kernel config/build: https://open-rt.gitbook.io/open-surfacert/surface-rt/linux/kernel/configure-and-build
- Grate driver Linux tree: https://github.com/grate-driver/linux
- LuneOS: https://webos-ports.org/
- LuneOS porting guide: https://github.com/webOS-ports/luneos-porting-mcp / https://wiki.webos-ports.org/wiki/Porting_Guide
- linux-surface-2 (related Marvell 88W8797 bring-up notes): https://unisphere.systems/en/articles/linux-on-surface-2

---

## License

- Layer metadata in this repository: MIT (unless otherwise noted in individual files).
- Linux kernel: GPL-2.0 (see kernel source).
- Marvell firmware: `Firmware-Marvell` (redistributed under its upstream license).
