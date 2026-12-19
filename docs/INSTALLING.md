# Installing / Booting LuneOS on Surface RT

This document covers practical boot/deploy options for running the LuneOS Surface RT image.

## Important: Surface RT boot is special

The Microsoft Surface RT uses an NVIDIA Tegra 3 boot chain. You cannot just write a generic x86 image and boot it.

For mainline Linux, the usual path is:

1. Use the **Open Surface RT** project tooling to get U-Boot running (APX/tegra-uboot-flasher flow).
2. Use U-Boot to load `zImage` + a Surface RT DTB + the LuneOS root filesystem.

Open Surface RT references:
- https://open-rt.gitbook.io/open-surfacert/
- Mainline kernel source: https://open-rt.gitbook.io/open-surfacert/surface-rt/linux/kernel/source/mainline
- Configure/build: https://open-rt.gitbook.io/open-surfacert/surface-rt/linux/kernel/configure-and-build

> If you have never booted Linux on your Surface RT before, get a known-good Linux image booting first (per Open Surface RT docs), then swap in the LuneOS rootfs.

## What you need

- A Surface RT with the Open Surface RT boot chain available (U-Boot).
- A microSD card (recommended for first tests) or a plan for eMMC partitioning.
- The built LuneOS artifacts (see `docs/BUILDING.md`).
- A serial console is strongly recommended for bring-up.

## Boot artifacts

From this repo's `prebuilt/` (or from the BitBake deploy dir):

- `zImage`
- `tegra30-microsoft-surface-rt.dtb` (standard)
- `tegra30-microsoft-surface-rt-efi.dtb` (EFI boot-chain variant)

Rootfs (from BitBake):

- `luneos-dev-image-surface-rt.rootfs.tar.gz` (most flexible)

## Option A — SD card (recommended for first boot)

### 1. Partition the SD card

Create a simple layout:

| Partition | Type | Size | Contents |
|---|---|---:|---|
| p1 | FAT32 (`vfat`) | 256 MB | `zImage`, DTBs, `extlinux/extlinux.conf` |
| p2 | ext4 | rest | LuneOS rootfs |

Example (Linux host, **double-check the device name**):

```bash
# WARNING: replace /dev/sdX with your SD card device.
sudo parted /dev/sdX -- mklabel gpt
sudo parted /dev/sdX -- mkpart LUNEOS_BOOT fat32 1MiB 257MiB
sudo parted /dev/sdX -- mkpart LUNEOS_ROOT ext4 257MiB 100%
sudo mkfs.vfat -n LUNEOS_BOOT /dev/sdX1
sudo mkfs.ext4 -L LUNEOS_ROOT /dev/sdX2
```

### 2. Install boot files

```bash
sudo mkdir -p /mnt/srt-boot /mnt/srt-root
sudo mount /dev/sdX1 /mnt/srt-boot
sudo mount /dev/sdX2 /mnt/srt-root

sudo mkdir -p /mnt/srt-boot/extlinux
sudo cp prebuilt/zImage /mnt/srt-boot/
sudo cp prebuilt/tegra30-microsoft-surface-rt.dtb /mnt/srt-boot/
sudo cp prebuilt/tegra30-microsoft-surface-rt-efi.dtb /mnt/srt-boot/
sudo cp meta-surface-rt-luneos/recipes-bsp/surface-rt-bootfiles/files/extlinux.conf /mnt/srt-boot/extlinux/
```

### 3. Install the LuneOS rootfs

```bash
sudo tar -xpf deploy/images/surface-rt/luneos-dev-image-surface-rt.rootfs.tar.gz -C /mnt/srt-root
```

If you used the prebuilt kernel (or are installing modules manually), ensure modules and firmware are present:

```bash
# Modules
sudo mkdir -p /mnt/srt-root/lib/modules
sudo cp -a prebuilt/modules/lib/modules/* /mnt/srt-root/lib/modules/

# Marvell 88W8797 Wi-Fi/BT firmware
sudo mkdir -p /mnt/srt-root/lib/firmware/mrvl
sudo cp prebuilt/firmware/mrvl/sd8797_uapsta.bin /mnt/srt-root/lib/firmware/mrvl/
```

### 4. Adjust extlinux.conf for SD boot

Edit `/mnt/srt-boot/extlinux/extlinux.conf` and set the root device to the SD partition as seen by U-Boot/Linux (commonly `mmcblk1p2` for SD on Surface RT, but confirm on your setup):

```text
APPEND console=tty0 console=ttyS0,115200n8 root=/dev/mmcblk1p2 rootwait rw fbcon=rotate:1 video=DSI-1:panel_orientation=right_side_up
```

Also confirm the DTB name matches the file you copied.

### 5. Unmount and boot

```bash
sync
sudo umount /mnt/srt-boot /mnt/srt-root
```

Insert the SD card and boot via the Open Surface RT U-Boot flow. From the U-Boot prompt, extlinux should be able to load the entry automatically (or use `bootmenu` / `sysboot` depending on your U-Boot build).

## Option B — eMMC install

Installing to internal eMMC follows the same principle but is riskier because it affects the device's internal storage.

General approach:

- Use the Open Surface RT partitioning/boot instructions for eMMC.
- Place `zImage`, DTB, and `extlinux.conf` on the boot partition U-Boot reads.
- Unpack the LuneOS rootfs to the target root partition.
- Use `root=/dev/mmcblk0p2` (or the actual eMMC root partition) in `extlinux.conf`.

**Back up important data first.**

## Option C — Boot kernel only (rootfs validation)

To validate the kernel/DTB before using a LuneOS rootfs, boot the prebuilt kernel with a known-good rootfs (e.g. a Linux distro rootfs you already have working on Surface RT), then check:

```bash
uname -a
dmesg | grep -i mwifiex
dmesg | grep -i drm
ls /lib/firmware/mrvl/
```

Once the kernel/DTB/modules/firmware are confirmed, switch the root partition to the LuneOS rootfs.

## Serial console

The kernel command line in the provided extlinux config enables:

```text
console=tty0 console=ttyS0,115200n8
```

`ttyS0` is the primary serial console for early boot logs. Use a serial adapter appropriate for your Surface RT/U-Boot setup (see Open Surface RT hardware docs).

## Kernel command line tips

Base (from this port):

```text
console=tty0 console=ttyS0,115200n8 root=/dev/mmcblk0p2 rootwait rw
```

Useful additions:

- `fbcon=rotate:1` — rotate framebuffer console for portrait panel (adjust/remove as needed).
- `video=DSI-1:panel_orientation=right_side_up` — panel orientation hint (depends on kernel/driver support).
- `loglevel=7` — verbose kernel logging during bring-up.
- `systemd.log_level=debug systemd.log_target=console` — more userspace debug.

## First-boot checklist

- [ ] U-Boot loads `zImage` and the correct DTB
- [ ] Kernel boots to a shell / LuneOS init
- [ ] `uname -r` shows `6.4.0-rc6-next-20230616-g032fe376bdff-dirty` (for the prebuilt kernel)
- [ ] `/lib/modules/$(uname -r)` exists on the rootfs
- [ ] `mrvl/sd8797_uapsta.bin` exists under `/lib/firmware/mrvl/`
- [ ] `modprobe mwifiex_sdio` loads (if not auto-loaded)
- [ ] Touchscreen input events appear (`evtest` / `libinput debug-events`)
- [ ] LuneOS UI/compositor starts (or falls back to a shell for debugging)

## Known bring-up issues / notes

- **GPU:** Tegra 3 mainline graphics acceleration (Grate) is still evolving. If the LuneOS compositor requires GLES acceleration not available on your stack, use a software-rendered Qt/EGL configuration for initial bring-up.
- **Wi-Fi firmware timing:** `mwifiex_sdio` must load after the rootfs is mounted so it can read `/lib/firmware/mrvl/sd8797_uapsta.bin`. Building as a module (as this port does) is the correct setup.
- **Display rotation:** Surface RT's panel is portrait; LuneOS may need orientation configuration in the compositor/device profile.
- **DTB choice:** If one DTB fails to boot cleanly, try the other (`tegra30-microsoft-surface-rt-efi.dtb` vs `tegra30-microsoft-surface-rt.dtb`).
- **Type Cover:** Requires the Open Surface RT kernel patches (I2C hotplug gate / type cover support). The prebuilt 6.4 kernel should be checked for these; the source recipe is based on `grate-driver/linux` which carries Surface RT support.
- **Bluetooth:** May need additional userspace/service setup (`bluez5`, firmware loading) after Wi-Fi is confirmed.

## Files provided by this port

- `prebuilt/zImage` — prebuilt kernel
- `prebuilt/tegra30-microsoft-surface-rt.dtb` — DTB
- `prebuilt/tegra30-microsoft-surface-rt-efi.dtb` — EFI DTB
- `prebuilt/modules/` — matching kernel modules
- `prebuilt/firmware/mrvl/sd8797_uapsta.bin` — Marvell Wi-Fi/BT firmware
- `meta-surface-rt-luneos/recipes-bsp/surface-rt-bootfiles/files/extlinux.conf` — example extlinux config
