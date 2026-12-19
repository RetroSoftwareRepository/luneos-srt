# Prebuilt Surface RT kernel artifacts

This directory contains the prebuilt mainline Linux 6.4 kernel artifacts used by this LuneOS Surface RT port.

## Contents

- `zImage` — Linux kernel image (ARM, Tegra 3)
- `tegra30-microsoft-surface-rt.dtb` — Device Tree Blob for Surface RT
- `tegra30-microsoft-surface-rt-efi.dtb` — Device Tree Blob for Surface RT (EFI boot path)
- `modules/lib/modules/6.4.0-rc6-next-20230616-g032fe376bdff-dirty/` — kernel modules
- `firmware/mrvl/sd8797_uapsta.bin` — Marvell 88W8797 Wi-Fi/BT firmware (from linux-firmware)

## Provenance

The kernel, DTBs, and modules were extracted from:

- `surface-rt-6.4-kernel-inc-modules.zip` (Open Surface RT mainline 6.4 build, downloaded by the user)

Kernel version string (from modules path):

- `6.4.0-rc6-next-20230616-g032fe376bdff-dirty`

The Marvell firmware file was downloaded from the upstream linux-firmware repository:

- https://git.kernel.org/pub/scm/linux/kernel/git/firmware/linux-firmware.git/plain/mrvl/sd8797_uapsta.bin

## Notes

- When installing modules manually, the directory name under `/lib/modules/` must match `uname -r` exactly.
- Wi-Fi requires `mwifiex_sdio` (module) and `mrvl/sd8797_uapsta.bin` on the root filesystem.
- For the Open Surface RT kernel build/config reference, see:
  - https://open-rt.gitbook.io/open-surfacert/surface-rt/linux/kernel/source/mainline
  - https://open-rt.gitbook.io/open-surfacert/surface-rt/linux/kernel/configure-and-build
