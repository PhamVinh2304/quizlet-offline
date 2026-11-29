import os
import glob
import re

print("Starting Android project configuration...")

# 1. Patch build.gradle / build.gradle.kts
for fpath in glob.glob('android/app/build.gradle*'):
    print(f'Configuring {fpath}...')
    with open(fpath, 'r', encoding='utf-8') as f:
        c = f.read()
    c = re.sub(r'minSdk\s*=\s*flutter\.minSdkVersion', 'minSdk = 21', c)
    c = re.sub(r'minSdkVersion\s+flutter\.minSdkVersion', 'minSdkVersion 21', c)
    c = re.sub(r'compileSdk\s*=\s*flutter\.compileSdkVersion', 'compileSdk = 34', c)
    c = re.sub(r'compileSdkVersion\s+flutter\.compileSdkVersion', 'compileSdkVersion 34', c)
    if 'multiDexEnabled' not in c:
        c = re.sub(r'(defaultConfig\s*\{)', r'\1\n        multiDexEnabled = true', c)
    with open(fpath, 'w', encoding='utf-8') as f:
        f.write(c)
    print(f'Successfully updated {fpath}')

# 2. Patch AndroidManifest.xml for TTS and App Label
manifest_path = 'android/app/src/main/AndroidManifest.xml'
if os.path.exists(manifest_path):
    print(f'Configuring {manifest_path}...')
    with open(manifest_path, 'r', encoding='utf-8') as f:
        m = f.read()
    m = re.sub(r'android:label="[^"]*"', 'android:label="Quizlet Offline"', m)
    if 'android.intent.action.TTS_SERVICE' not in m:
        tts_queries = '    <queries>\n        <intent>\n            <action android:name="android.intent.action.TTS_SERVICE" />\n        </intent>\n    </queries>\n'
        m = m.replace('    <application', tts_queries + '    <application')
    with open(manifest_path, 'w', encoding='utf-8') as f:
        f.write(m)
    print(f'Successfully updated {manifest_path}')

print("Android configuration complete!")
