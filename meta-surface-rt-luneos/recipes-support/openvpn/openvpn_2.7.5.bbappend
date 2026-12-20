# Work around patch that fails to apply in this build checkout (context mismatch).
# The base recipe carries a local-only build-path cleanup patch; dropping it is
# safe for functionality (it only affects --version output).
SRC_URI:remove = "file://0001-configure.ac-eliminate-build-path-from-openvpn-versi.patch"
