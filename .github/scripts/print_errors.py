import sys

log_path = sys.argv[1] if len(sys.argv) > 1 else 'build.log'
try:
    with open(log_path, 'r', encoding='utf-8', errors='ignore') as f:
        lines = [l.strip() for l in f if l.strip()]
    errs = [l for l in lines if any(k in l for k in ['Error:', 'FAILURE:', 'error:', 'What went wrong:', 'Exception'])]
    for e in (errs[:10] or lines[-10:]):
        print('::error::' + e[:250])
except Exception as ex:
    print(f'::error::Could not read {log_path}: {ex}')
