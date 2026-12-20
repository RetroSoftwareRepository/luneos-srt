# Upstream GCC15 patch no longer applies cleanly in this build checkout.
# Drop it locally; toolchain/build compatibility is handled by the current tree.
SRC_URI:remove = "file://0001-Fix-build-with-GCC-15.patch"
