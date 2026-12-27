SUMMARY = "Extlinux boot configuration for Surface RT (LuneOS)"
DESCRIPTION = "Installs an extlinux.conf for booting LuneOS on Microsoft Surface RT via U-Boot."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = "file://extlinux.conf"

S = "${UNPACKDIR}"

inherit allarch deploy

do_install() {
    install -d ${D}/boot/extlinux
    install -m 0644 ${UNPACKDIR}/extlinux.conf ${D}/boot/extlinux/extlinux.conf
}

do_deploy() {
    install -d ${DEPLOYDIR}
    install -m 0644 ${UNPACKDIR}/extlinux.conf ${DEPLOYDIR}/extlinux.conf
}

addtask deploy after do_install before do_build

FILES:${PN} = "/boot/extlinux/extlinux.conf"
COMPATIBLE_MACHINE = "surface-rt"
