SUMMARY = "Marvell Avastar 88W8797 (sd8797) Wi-Fi/Bluetooth firmware for Surface RT"
DESCRIPTION = "Firmware for the Marvell 88W8797 combo chip used in Microsoft Surface RT. \
The chip provides SDIO Wi-Fi (mwifiex_sdio) and UART/SDIO Bluetooth. \
The mainline mwifiex_sdio driver expects mrvl/sd8797_uapsta.bin in /lib/firmware."
HOMEPAGE = "https://git.kernel.org/pub/scm/linux/kernel/git/firmware/linux-firmware.git/"
# Prebuilt binary firmware blob; no common-licenses entry in this OE-core.
LICENSE = "CLOSED"

# Install from the prebuilt firmware shipped in this repo (no remote fetch).
SURFACE_RT_PREBUILT_DIR ?= "${THISDIR}/../../../prebuilt"

S = "${UNPACKDIR}"

inherit allarch

do_configure[noexec] = "1"
do_compile[noexec] = "1"

do_install() {
    install -d ${D}${nonarch_base_libdir}/firmware/mrvl
    install -m 0644 ${SURFACE_RT_PREBUILT_DIR}/firmware/mrvl/sd8797_uapsta.bin \
        ${D}${nonarch_base_libdir}/firmware/mrvl/sd8797_uapsta.bin
}

# Nothing to fetch/compile; avoid network/license checks.
do_fetch[noexec] = "1"
do_unpack[noexec] = "1"
do_patch[noexec] = "1"

PACKAGES = "${PN}"
FILES:${PN} = "${nonarch_base_libdir}/firmware/mrvl/sd8797_uapsta.bin"

# Also satisfy common names used by other layers/images.
RPROVIDES:${PN} = "linux-firmware-sd8797 marvell-sd8797-firmware"

INHIBIT_PACKAGE_DEBUG_SPLIT = "1"
INHIBIT_PACKAGE_STRIP = "1"
