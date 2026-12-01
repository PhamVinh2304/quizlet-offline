import sys

log_path = sys.argv[1] if len(sys.argv) > 1 else 'build.log'
try:
    with open(log_path, 'r', encoding='utf-8', errors='ignore') as f:
        lines = [l.rstrip() for l in f]

    chosen = []
    # 1. Capture lines right after "* What went wrong:"
    for idx, l in enumerate(lines):
        if '* What went wrong:' in l:
            for sub in lines[idx+1:idx+10]:
                s = sub.strip()
                if s and not s.startswith('* Try:'):
                    chosen.append(s)
            break

    # 2. Capture Kotlin / KSP / AAPT error lines
    for l in lines:
        s = l.strip()
        if s.startswith('e: ') or '[ksp]' in s.lower() or 'unresolved reference' in s.lower() or 'type mismatch' in s.lower():
            if s not in chosen:
                chosen.append(s)

    if not chosen:
        chosen = [l.strip() for l in lines if l.strip()][-10:]

    for e in chosen[:10]:
        print('::error::' + e[:280])
except Exception as ex:
    print(f'::error::Could not read {log_path}: {ex}')
