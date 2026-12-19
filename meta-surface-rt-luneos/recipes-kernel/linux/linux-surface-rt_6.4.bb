SUMMARY = "Mainline Linux kernel for Microsoft Surface RT (Tegra 3)"
DESCRIPTION = "Linux 6.4 mainline kernel for the Microsoft Surface RT (T30) \
using the Open Surface RT / Grate driver project device tree and patches. \
Wi-Fi (Marvell 88W8797) is built as a module (mwifiex_sdio) as required."
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://COPYING;md5=6bc538ed5bd9a7fc9398086aedcd7e46"

inherit kernel

# ---------------------------------------------------------------------------
# Source
# ---------------------------------------------------------------------------
# Option A (recommended): use the Grate driver tree which already carries
# Surface RT support patches and device trees.
# Pin SRCREV to a known-good commit for reproducibility.
SRC_URI = "git://github.com/grate-driver/linux.git;protocol=https;branch=master \
           file://defconfig \
"

# This is the 6.4-era commit referenced by the prebuilt archive shipped with this layer:
# 6.4.0-rc6-next-20230616-g032fe376bdff-dirty
# Update SRCREV when moving to a newer mainline/grate revision.
SRCREV = "${AUTOREV}"
PV = "6.4+git${SRCPV}"

S = "${WORKDIR}/git"

# ---------------------------------------------------------------------------
# Kernel metadata
# ---------------------------------------------------------------------------
KERNEL_IMAGETYPE = "zImage"
KERNEL_DEVICETREE = "tegra30-microsoft-surface-rt.dtb tegra30-microsoft-surface-rt-efi.dtb"

# Surface RT is 32-bit ARMv7
COMPATIBLE_MACHINE = "surface-rt"

# ---------------------------------------------------------------------------
# Defconfig / config
# ---------------------------------------------------------------------------
# We provide a defconfig fragment-style full defconfig. The do_configure_prepend
# ensures the required Surface RT options are present even when using
# tegra_defconfig as a base.
KERNEL_DEFCONFIG ?= "tegra_defconfig"

do_configure() {
    # Start from tegra_defconfig, then merge our required options.
    oe_runmake -C ${S} O=${B} ${KERNEL_DEFCONFIG}

    # Required options per Open Surface RT build guide
    cfg="${B}/.config"
    ensure_cfg() {
        local key="$1"
        local val="$2"
        # remove existing setting/comment then append
        sed -i "/^${key}=/d;/^# ${key} is not set/d" "$cfg"
        echo "${key}=${val}" >> "$cfg"
    }

    ensure_cfg CONFIG_EFI_STUB y
    ensure_cfg CONFIG_EFI y
    ensure_cfg CONFIG_I2C_HID_OF y
    ensure_cfg CONFIG_I2C_HOTPLUG_GPIO y
    ensure_cfg CONFIG_BATTERY_CHARGER_SURFACE_RT y
    ensure_cfg CONFIG_MWIFIEX m
    ensure_cfg CONFIG_MWIFIEX_SDIO m
    ensure_cfg CONFIG_SND_SOC_TEGRA_WM8962 y
    ensure_cfg CONFIG_HID_MICROSOFT y

    # Useful extras for LuneOS/mobile use
    ensure_cfg CONFIG_BT m
    ensure_cfg CONFIG_BT_HIDP m
    ensure_cfg CONFIG_BT_MRVL m
    ensure_cfg CONFIG_BT_MRVL_SDIO m
    ensure_cfg CONFIG_INPUT_EVDEV y
    ensure_cfg CONFIG_TOUCHSCREEN_ATMEL_MXT y
    ensure_cfg CONFIG_DRM_TEGRA y
    ensure_cfg CONFIG_DRM_TEGRA_STAGING y
    ensure_cfg CONFIG_PWM_TEGRA y
    ensure_cfg CONFIG_TEGRA30_TSENSOR y
    ensure_cfg CONFIG_USB_GADGET y

    oe_runmake -C ${S} O=${B} olddefconfig
}

# ---------------------------------------------------------------------------
# Install DTB name compatibility
# ---------------------------------------------------------------------------
# Some boot setups expect the DTB under /boot/dtb/ or /boot/.
# The kernel class handles standard deployment; add a convenience link.
do_install:append() {
    install -d ${D}/boot
    for dtb in ${KERNEL_DEVICETREE}; do
        name=$(basename "$dtb")
        if [ -f ${D}/boot/$name ]; then
            ln -sf $name ${D}/boot/tegra30-surface-rt.dtb || true
        fi
    done
}

FILES:${KERNEL_PACKAGE_NAME} += "/boot/tegra30-surface-rt.dtb"
