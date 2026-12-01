import sys

log_path = sys.argv[1] if len(sys.argv) > 1 else 'build.log'
try:
    with open(log_path, 'r', encoding='utf-8', errors='ignore') as f:
        lines = [l.strip() for l in f if l.strip()]

    # Prioritize Kotlin / KSP / AAPT compiler error lines first!
    high_pri = [
        l for l in lines
        if l.startswith('e: ')
        or '[ksp]' in l.lower()
        or 'unresolved reference' in l.lower()
        or 'type mismatch' in l.lower()
        or 'cannot find symbol' in l.lower()
        or 'aapt' in l.lower()
        or 'execution failed for task' in l.lower()
    ]
    med_pri = [
        l for l in lines
        if any(k in l for k in ['Error:', 'FAILURE:', 'error:', 'What went wrong:'])
        and l not in high_pri
    ]
    chosen = (high_pri + med_pri)[:10] or lines[-10:]
    for e in chosen:
        print('::error::' + e[:280])
except Exception as ex:
    print(f'::error::Could not read {log_path}: {ex}')
