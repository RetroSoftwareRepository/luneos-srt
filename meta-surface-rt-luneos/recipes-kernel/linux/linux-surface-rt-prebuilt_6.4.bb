SUMMARY = "Prebuilt mainline Linux 6.4 kernel for Microsoft Surface RT (Tegra 3)"
DESCRIPTION = "Packages the prebuilt Open Surface RT mainline kernel (zImage), \
device trees, and kernel modules supplied with this layer. Use this to get a \
bootable LuneOS image without rebuilding the kernel from source."
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-2.0-only;md5=801f80980d171dd6425610833a22dbe6"

# This recipe packages prebuilt artifacts; it does not compile the kernel.
# It must still act as a proper virtual/kernel provider so OE's kernel task
# contract (make-mod-scripts, module-base consumers, image packaging) resolves.
inherit kernel-arch
PACKAGE_ARCH = "${MACHINE_ARCH}"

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

SRC_URI += "file://kernel-module-rprovides.txt"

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
FILES:${PN}-modules = "${nonarch_base_libdir}/modules/${KERNEL_RELEASE}"
# Auto-provide kernel-module-* names for all shipped/builtin modules so
# dependencies from systemd/udev/etc. resolve against this prebuilt package.
def surface_rt_module_rprovides(d):
    import os
    prebuilt = d.getVar('SURFACE_RT_PREBUILT_DIR')
    krel = d.getVar('KERNEL_RELEASE')
    moddir = os.path.join(prebuilt, 'modules', 'lib', 'modules', krel)
    names = set(['kernel-modules'])
    # External .ko modules
    for root, _, files in os.walk(moddir):
        for fn in files:
            if fn.endswith('.ko') or fn.endswith('.ko.xz') or fn.endswith('.ko.gz'):
                base = fn.split('.ko')[0]
                names.add('kernel-module-' + base.replace('_', '-'))
    # Built-in modules (also satisfy kernel-module-* deps)
    builtin = os.path.join(moddir, 'modules.builtin')
    if os.path.exists(builtin):
        with open(builtin) as f:
            for line in f:
                line = line.strip()
                if not line:
                    continue
                base = os.path.basename(line)
                if base.endswith('.ko'):
                    base = base[:-3]
                names.add('kernel-module-' + base.replace('_', '-'))
    # The prebuilt Open Surface RT kernel is monolithic/builtin-heavy: the
    # functionality behind every kernel-module-* name the layers reference is
    # present in the shipped kernel or module set, even where OE's generated
    # package names differ (e.g. a feature built in rather than a .ko). Load
    # the full set gathered from the layer sources so the image dependency
    # graph resolves against this single prebuilt modules package.
    extra = os.path.join(d.getVar('THISDIR'), 'files/kernel-module-rprovides.txt')
    if os.path.exists(extra):
        with open(extra) as f:
            for line in f:
                name = line.strip()
                if name.startswith('kernel-module-'):
                    names.add(name)
    return ' '.join(sorted(names))

RPROVIDES:${PN}-modules = "${@surface_rt_module_rprovides(d)}"

# No configure/compile - just stage the prebuilt outputs.
do_configure[noexec] = "1"
do_compile[noexec] = "1"

# OE's kernel consumers (make-mod-scripts, module-base.bbclass, image recipes)
# depend on these tasks existing on virtual/kernel. The kernel and its modules
# are already built in the supplied archive, so they are no-ops, but the task
# graph must contain them or BitBake fails with "non-existent task" errors.
addtask shared_workdir after do_compile before do_compile_kernelmodules
do_shared_workdir[noexec] = "1"

addtask compile_kernelmodules after do_shared_workdir before do_install
do_compile_kernelmodules[noexec] = "1"

do_install() {
    install -d ${D}/boot
    install -d ${D}${nonarch_base_libdir}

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
        install -d ${D}${nonarch_base_libdir}/modules
        cp -r ${SURFACE_RT_PREBUILT_DIR}/modules/lib/modules/${KERNEL_RELEASE} \
            ${D}${nonarch_base_libdir}/modules/
    else
        bbwarn "Prebuilt modules not found at ${SURFACE_RT_PREBUILT_DIR}/modules/lib/modules/${KERNEL_RELEASE}"
    fi

    # Ensure the modules directory is not empty (basic sanity)
    if [ ! -d ${D}${nonarch_base_libdir}/modules/${KERNEL_RELEASE} ]; then
        bbfatal "No modules installed. Check SURFACE_RT_PREBUILT_DIR=${SURFACE_RT_PREBUILT_DIR}"
    fi
}

# The prebuilt modules were built against this specific release string.
# Prevent depmod from being run against a mismatched kernel version during packaging.
KERNEL_VERSION = "${KERNEL_RELEASE}"

# Skip QA checks that don't apply to prebuilt kernel/modules
INSANE_SKIP:${PN} += "already-stripped arch buildpaths"
INSANE_SKIP:${PN}-modules += "already-stripped arch buildpaths ldflags textrel usrmerge"

# Prebuilt binaries: don't let OE strip/split debug info (we intentionally
# don't depend on the cross toolchain and the .ko files are already built).
INHIBIT_PACKAGE_STRIP = "1"
INHIBIT_PACKAGE_DEBUG_SPLIT = "1"
INHIBIT_SYSROOT_STRIP = "1"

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
