set -e
python3 package.py
zipalign -f -p 4 unsigned.apk aligned.apk
apksigner sign --ks "$HOME/.android/debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --min-sdk-version 18 --v4-signing-enabled false --out DiPlay-rv3.apk aligned.apk
apksigner verify --verbose --min-sdk-version 18 DiPlay-rv3.apk |head -6
zipalign -c -p 4 DiPlay-rv3.apk
aapt dump badging DiPlay-rv3.apk |grep -E "^(package:|sdkVersion|targetSdkVersion|native-code|application-label:|launchable-activity)"
