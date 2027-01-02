# LION - comprime il pacchetto per Windows. (c) Roberto Di Flumeri
import os, zipfile
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'); W = os.path.join(R, 'pacchetto', 'LION'); D = os.path.join(R, '..', 'AIForge', 'downloads', 'software'); os.makedirs(D, exist_ok=True)
with zipfile.ZipFile(os.path.join(D, 'lion.zip'), 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
    for d, _, fs in os.walk(W):
        for f in sorted(fs): p = os.path.join(d, f); z.write(p, os.path.relpath(p, os.path.dirname(W)))
print(os.path.getsize(os.path.join(D, 'lion.zip')))
