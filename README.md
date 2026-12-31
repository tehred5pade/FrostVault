# Frost Vault

Offline Android password manager (Android 11+). Experimental: no security review.

## Build (Linux)
Needs a JDK, aapt2, dalvik-exchange, zipalign, apksigner, zip and an Android 30 `android.jar` in the folder above this one.

    KS_PASS=your-password bash build.sh

Keep `release.jks` private and backed up. It is not part of this repository.
