SUMMARY = "Marvell Avastar 88W8797 (sd8797) Wi-Fi/Bluetooth firmware for Surface RT"
DESCRIPTION = "Firmware for the Marvell 88W8797 combo chip used in Microsoft Surface RT. \
The chip provides SDIO Wi-Fi (mwifiex_sdio) and UART/SDIO Bluetooth. \
The mainline mwifiex_sdio driver expects mrvl/sd8797_uapsta.bin in /lib/firmware."
HOMEPAGE = "https://git.kernel.org/pub/scm/linux/kernel/git/firmware/linux-firmware.git/"
LICENSE = "Firmware-Marvell"
LIC_FILES_CHKSUM = "file://LICENCE.Marvell;md5=28b6ed8bd04ba105af6e4dcd6e997772"
NO_GENERIC_LICENSE[Firmware-Marvell] = "LICENCE.Marvell"

# Fetch firmware + license from linux-firmware.
# A local copy is also kept in this repo at prebuilt/firmware/mrvl/sd8797_uapsta.bin
# for offline/manual use.
SRC_URI = " \
    https://git.kernel.org/pub/scm/linux/kernel/git/firmware/linux-firmware.git/plain/mrvl/sd8797_uapsta.bin;name=sd8797 \
    https://git.kernel.org/pub/scm/linux/kernel/git/firmware/linux-firmware.git/plain/LICENCE.Marvell;name=lic \
"
SRC_URI[sd8797.sha256sum] = "8839aa899b4499a6a5e6f3645b38ab1bb458e0babda3047846b393e5e0dbdd97"
SRC_URI[lic.sha256sum] = "f26b245c20430adbdc73eac676057e4cfd11eed470c84f761bd061ff505ae6fb"

S = "${UNPACKDIR}"

inherit allarch

do_configure[noexec] = "1"
do_compile[noexec] = "1"

do_install() {
    install -d ${D}${nonarch_base_libdir}/firmware/mrvl
    install -m 0644 ${UNPACKDIR}/sd8797_uapsta.bin ${D}${nonarch_base_libdir}/firmware/mrvl/
}

PACKAGES = "${PN}"
FILES:${PN} = "${nonarch_base_libdir}/firmware/mrvl/sd8797_uapsta.bin"

# Also satisfy common names used by other layers/images.
RPROVIDES:${PN} = "linux-firmware-sd8797 marvell-sd8797-firmware"

INHIBIT_PACKAGE_DEBUG_SPLIT = "1"
INHIBIT_PACKAGE_STRIP = "1"
