SUMMARY = "Prebuilt mainline Linux 6.4 kernel for Microsoft Surface RT (Tegra 3)"
DESCRIPTION = "Packages the prebuilt Open Surface RT mainline kernel (zImage), \
device trees, and kernel modules supplied with this layer. Use this to get a \
bootable LuneOS image without rebuilding the kernel from source."
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-2.0-only;md5=801f80980d171dd6425610833a22dbe6"

# This recipe packages prebuilt artifacts; it does not compile the kernel.
inherit module-base

PROVIDES = "virtual/kernel"
COMPATIBLE_MACHINE = "surface-rt"

# ---------------------------------------------------------------------------
# Prebuilt artifacts
# ---------------------------------------------------------------------------
# Point SURFACE_RT_PREBUILT_DIR at the extracted contents of
# surface-rt-6.4-kernel-inc-modules.zip (the directory containing zImage,
# tegra30-microsoft-surface-rt*.dtb, and modules/).
#
# By default this points to the `prebuilt/` directory at the root of this
# repository (meta-surface-rt-luneos/../prebuilt).
SURFACE_RT_PREBUILT_DIR ?= "${THISDIR}/../../../prebuilt"

# The kernel release string encoded in the modules directory name.
KERNEL_RELEASE = "6.4.0-rc6-next-20230616-g032fe376bdff-dirty"
PV = "6.4.0-rc6-next"

# Skip the usual kernel tasks; we only install prebuilt files.
INHIBIT_DEFAULT_DEPS = "1"
DEPENDS = ""

# Tell the image/kernel packaging what to expect.
KERNEL_IMAGETYPE = "zImage"
KERNEL_DEVICETREE = "tegra30-microsoft-surface-rt.dtb tegra30-microsoft-surface-rt-efi.dtb"

PACKAGES = "${PN} ${PN}-modules"
FILES:${PN} = " \
    /boot/zImage \
    /boot/tegra30-microsoft-surface-rt.dtb \
    /boot/tegra30-microsoft-surface-rt-efi.dtb \
    /boot/tegra30-surface-rt.dtb \
"
FILES:${PN}-modules = "/lib/modules/${KERNEL_RELEASE}"
RPROVIDES:${PN}-modules = "kernel-modules"

# No configure/compile - just stage the prebuilt outputs.
do_configure[noexec] = "1"
do_compile[noexec] = "1"

do_install() {
    install -d ${D}/boot
    install -d ${D}/lib

    # Kernel image
    install -m 0644 ${SURFACE_RT_PREBUILT_DIR}/zImage ${D}/boot/zImage

    # Device trees
    install -m 0644 ${SURFACE_RT_PREBUILT_DIR}/tegra30-microsoft-surface-rt.dtb \
        ${D}/boot/tegra30-microsoft-surface-rt.dtb
    install -m 0644 ${SURFACE_RT_PREBUILT_DIR}/tegra30-microsoft-surface-rt-efi.dtb \
        ${D}/boot/tegra30-microsoft-surface-rt-efi.dtb

    # Convenience symlink
    ln -sf tegra30-microsoft-surface-rt.dtb ${D}/boot/tegra30-surface-rt.dtb

    # Modules (the zip contains modules/lib/modules/<release>/...)
    if [ -d ${SURFACE_RT_PREBUILT_DIR}/modules/lib/modules/${KERNEL_RELEASE} ]; then
        install -d ${D}/lib/modules
        cp -r ${SURFACE_RT_PREBUILT_DIR}/modules/lib/modules/${KERNEL_RELEASE} \
            ${D}/lib/modules/
    else
        bbwarn "Prebuilt modules not found at ${SURFACE_RT_PREBUILT_DIR}/modules/lib/modules/${KERNEL_RELEASE}"
    fi

    # Ensure the modules directory is not empty (basic sanity)
    if [ ! -d ${D}/lib/modules/${KERNEL_RELEASE} ]; then
        bbfatal "No modules installed. Check SURFACE_RT_PREBUILT_DIR=${SURFACE_RT_PREBUILT_DIR}"
    fi
}

# The prebuilt modules were built against this specific release string.
# Prevent depmod from being run against a mismatched kernel version during packaging.
KERNEL_VERSION = "${KERNEL_RELEASE}"

# Skip QA checks that don't apply to prebuilt kernel/modules
INSANE_SKIP:${PN} += "already-stripped arch buildpaths"
INSANE_SKIP:${KERNEL_PACKAGE_NAME}-modules += "already-stripped arch buildpaths"

# Also deploy artifacts for WIC / boot partition consumers
inherit deploy

do_deploy() {
    install -d ${DEPLOYDIR}
    install -m 0644 ${SURFACE_RT_PREBUILT_DIR}/zImage ${DEPLOYDIR}/zImage
    install -m 0644 ${SURFACE_RT_PREBUILT_DIR}/tegra30-microsoft-surface-rt.dtb \
        ${DEPLOYDIR}/tegra30-microsoft-surface-rt.dtb
    install -m 0644 ${SURFACE_RT_PREBUILT_DIR}/tegra30-microsoft-surface-rt-efi.dtb \
        ${DEPLOYDIR}/tegra30-microsoft-surface-rt-efi.dtb
}
addtask deploy after do_install before do_build
