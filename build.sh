set -e
: "${KS_PASS:?Set KS_PASS to your keystore password}"; export KS_PASS
rm -rf out; mkdir -p out/classes
aapt2 compile --dir res -o out/res.zip
aapt2 link -I ../android.jar --manifest AndroidManifest.xml out/res.zip -o out/base.apk
javac -encoding utf-8 -nowarn -source 8 -target 8 -bootclasspath ../android.jar -d out/classes src/app/vault/*.java
dalvik-exchange --dex --min-sdk-version=30 --output=out/classes.dex out/classes
(cd out && zip -q base.apk classes.dex)
zipalign -f 4 out/base.apk out/aligned.apk
[ -f release.jks ] || keytool -genkeypair -keystore release.jks -storepass "$KS_PASS" -alias k -keyalg RSA -validity 10000 -dname CN=FrostVault
apksigner sign --ks release.jks --ks-pass env:KS_PASS --out out/FrostVault.apk out/aligned.apk
apksigner verify out/FrostVault.apk && echo OK
