# Building LuneOS for Surface RT

This guide explains how to build a LuneOS image for the Microsoft Surface RT using the `meta-surface-rt-luneos` layer in this repository.

## Prerequisites

- A Linux host (Ubuntu/Debian recommended) with the standard OpenEmbedded/Yocto build dependencies.
- A working `webos-ports-setup` checkout (LuneOS build environment).
- Disk space: 100+ GB recommended for a full LuneOS image build.
- The prebuilt kernel archive extracted (already present in `prebuilt/` in this repo), or network access to build the kernel from source.

LuneOS/webOS-ports setup reference:
- https://webos-ports.org/wiki/Build_Instructions
- https://github.com/webOS-ports/webos-ports-setup

## 1. Get the LuneOS build environment

If you don't already have one:

```bash
git clone https://github.com/webOS-ports/webos-ports-setup.git
cd webos-ports-setup
./setup-webos-ports.sh
```

(Use the branch appropriate for your target LuneOS release; follow the upstream LuneOS instructions if they differ.)

## 2. Add this layer

Copy this repository's layer into your webos-ports tree (or symlink it):

```bash
cp -r /path/to/LuneOS-SurfaceRT/meta-surface-rt-luneos /path/to/webos-ports/meta-surface-rt-luneos
```

Then initialize the build environment and add the layer:

```bash
cd /path/to/webos-ports
source setup-env
bitbake-layers add-layer ../meta-surface-rt-luneos
```

Verify:

```bash
bitbake-layers show-layers | grep surface
```

## 3. Configure the build

In `conf/local.conf` (or via environment variables):

```conf
MACHINE = "surface-rt"

# Recommended for the first boot: use the prebuilt 6.4 kernel/modules from this repo.
PREFERRED_PROVIDER_virtual/kernel = "linux-surface-rt-prebuilt"

# Point to the prebuilt artifacts (the directory containing zImage, DTBs, modules/).
# Default is already ../prebuilt relative to the recipe, but you can override explicitly:
# SURFACE_RT_PREBUILT_DIR = "/absolute/path/to/LuneOS-SurfaceRT/prebuilt"
```

### Option A — Use the prebuilt kernel (recommended)

This uses the Open Surface RT 6.4 mainline kernel + DTBs + modules that were supplied with this port.

```bash
MACHINE=surface-rt PREFERRED_PROVIDER_virtual/kernel=linux-surface-rt-prebuilt \
  bitbake luneos-dev-image
```

Pros:
- Fast (no kernel compile)
- Known-good kernel version for the supplied DTB/modules
- Works for a full `bitbake luneos-dev-image` build: the prebuilt recipe
  provides the OE kernel task stubs (`do_shared_workdir`,
  `do_compile_kernelmodules`) and a `make-mod-scripts` bbappend skips the
  source-dependent `make scripts` step, since all modules ship prebuilt.

### Option B — Build the kernel from source

This builds Linux from the Grate driver tree (`linux-surface-rt_6.4.bb`).

```bash
MACHINE=surface-rt PREFERRED_PROVIDER_virtual/kernel=linux-surface-rt \
  bitbake luneos-dev-image
```

Notes:
- The recipe starts from `tegra_defconfig` and applies the required Open Surface RT config options (EFI stub, mwifiex_sdio as module, WM8962, etc.).
- For reproducible builds, pin `SRCREV` in `linux-surface-rt_6.4.bb` to a known-good commit.
- The Grate tree already includes Surface RT support; if using upstream `torvalds/linux`, you may need to apply the Open Surface RT patches/devicetree manually.

## 4. Build outputs

After a successful build, images are under:

```text
build/tmp-glibc/deploy/images/surface-rt/
```

Useful artifacts:

- `luneos-dev-image-surface-rt.rootfs.tar.gz` — root filesystem (for manual deployment)
- `luneos-dev-image-surface-rt.rootfs.ext4` — ext4 rootfs image (if produced)
- `luneos-dev-image-surface-rt.rootfs.wic.gz` — WIC disk image (if produced)
- `zImage` — kernel image
- `tegra30-microsoft-surface-rt.dtb` — device tree
- `tegra30-microsoft-surface-rt-efi.dtb` — EFI-oriented DTB variant
- `modules-*.tgz` / module packages — kernel modules

## 5. Building just the kernel

Prebuilt package:

```bash
MACHINE=surface-rt bitbake linux-surface-rt-prebuilt
```

Source build:

```bash
MACHINE=surface-rt bitbake linux-surface-rt
```

## 6. Integrating the prebuilt zip manually (without BitBake)

If you only want to combine the supplied prebuilt kernel with an existing LuneOS rootfs:

```bash
# From this repo root
mkdir -p /mnt/luneos-root
tar -xpf /path/to/luneos-dev-image-surface-rt.rootfs.tar.gz -C /mnt/luneos-root

# Install modules
cp -a prebuilt/modules/lib/modules /mnt/luneos-root/lib/

# Install firmware (Marvell 88W8797)
mkdir -p /mnt/luneos-root/lib/firmware/mrvl
cp -a prebuilt/firmware/mrvl/sd8797_uapsta.bin /mnt/luneos-root/lib/firmware/mrvl/

# Install kernel + DTBs to boot partition
cp prebuilt/zImage /mnt/boot/
cp prebuilt/tegra30-microsoft-surface-rt.dtb /mnt/boot/
cp prebuilt/tegra30-microsoft-surface-rt-efi.dtb /mnt/boot/
```

Make sure the kernel release string matches the modules directory name:

```text
6.4.0-rc6-next-20230616-g032fe376bdff-dirty
```

## 7. Troubleshooting

- **Modules not found at boot:** confirm `/lib/modules/6.4.0-rc6-next-20230616-g032fe376bdff-dirty/` exists on the rootfs.
- **Wi-Fi not working:** confirm `mrvl/sd8797_uapsta.bin` is present and `mwifiex_sdio` is loaded *after* rootfs mount.
- **No display:** try the alternate DTB (`tegra30-microsoft-surface-rt-efi.dtb`) and check bootargs; connect serial console.
- **Build picks wrong kernel:** ensure `PREFERRED_PROVIDER_virtual/kernel` is set for `MACHINE=surface-rt`.
- **Layer not parsed:** check `LAYERSERIES_COMPAT` in `meta-surface-rt-luneos/conf/layer.conf` matches your Yocto/LuneOS series; adjust if needed.
