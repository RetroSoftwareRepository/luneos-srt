# The webOS-specific ptmalloc3 patch does not apply cleanly in this checkout.
# Drop it for now to unblock the image build.
SRC_URI:remove = "file://ptmalloc3-current-webos.patch"
