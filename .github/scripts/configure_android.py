import os
import re

print("Starting Android project configuration...")

manifest_path = 'android/app/src/main/AndroidManifest.xml'
if os.path.exists(manifest_path):
    print(f'Configuring {manifest_path}...')
    with open(manifest_path, 'r', encoding='utf-8') as f:
        m = f.read()

    # Set display name to Quizlet Offline
    m = re.sub(r'android:label="[^"]*"', 'android:label="Quizlet Offline"', m)

    # Ensure TTS_SERVICE query exists for Android 11+
    if 'android.intent.action.TTS_SERVICE' not in m:
        tts_intent = '        <intent>\n            <action android:name="android.intent.action.TTS_SERVICE" />\n        </intent>\n'
        if '<queries>' in m:
            m = m.replace('<queries>', '<queries>\n' + tts_intent, 1)
        else:
            m = m.replace('    <application', f'    <queries>\n{tts_intent}    </queries>\n    <application', 1)

    with open(manifest_path, 'w', encoding='utf-8') as f:
        f.write(m)
    print(f'Successfully updated {manifest_path}')
else:
    print(f'Warning: {manifest_path} not found!')

print("Android configuration complete!")
