# When the prebuilt Surface RT kernel is selected there is no kernel source
# tree in STAGING_KERNEL_DIR to run "make scripts" against, and every module
# the image needs is already supplied in the prebuilt archive.
#
# make-mod-scripts is still part of the task graph (module-base.bbclass and
# OE's packaging code depend on it), so keep the recipe and its tasks, but
# turn the source-dependent work into no-ops for this configuration.
python () {
    provider = d.getVar('PREFERRED_PROVIDER_virtual/kernel') or ''
    if d.getVar('MACHINE') == 'surface-rt' and provider == 'linux-surface-rt-prebuilt':
        d.setVarFlag('do_configure', 'noexec', '1')
        d.setVarFlag('do_compile', 'noexec', '1')
}
