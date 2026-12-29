import sys, os, html
sys.path.insert(0, os.path.dirname(__file__))
from strings_a import S as A
from strings_b import S as B, P
from strings_c import S as C
from strings_d import S as D, P as PD
from strings_e import S as E, P as PE
from strings_f import S as F, P as PF
from strings_g import S as G, P as PG
from strings_h import S as H, P as PH
from strings_i import S as I, P as PI
from strings_j import S as J, P as PJ
from strings_k import S as K
S = {**A, **B, **C, **D, **E, **F, **G, **H, **I, **J, **K}
P = {**P, **PD, **PE, **PF, **PG, **PH, **PI, **PJ}
LANGS = ["", "-it", "-fr", "-de", "-es"]
ORDER = [1, 0, 2, 3, 4]  # values = en
def esc(s):
    s = html.escape(s, quote=False)
    s = s.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if s.startswith("@") or s.startswith("?"): s = "\\" + s
    return s
root = sys.argv[1]
for li, suf in enumerate(LANGS):
    idx = ORDER[li]
    out = ['<?xml version="1.0" encoding="utf-8"?>', '<!-- Generato da tools/gen_strings.py: modificare lì. -->', '<resources>']
    for k, v in S.items():
        t = v[idx] if len(v) > 1 else v[0]
        extra = ' translatable="false"' if k == "app_name" else ""
        if k == "app_name" and suf: continue
        out.append(f'    <string name="{k}"{extra}>{esc(t)}</string>')
    for k, v in P.items():
        one, other = v[idx]
        out.append(f'    <plurals name="{k}">')
        out.append(f'        <item quantity="one">{esc(one)}</item>')
        if suf in ("-fr", "-es", "-it"): out.append(f'        <item quantity="many">{esc(other)}</item>')
        out.append(f'        <item quantity="other">{esc(other)}</item>')
        out.append('    </plurals>')
    out.append('</resources>')
    d = os.path.join(root, "values" + suf); os.makedirs(d, exist_ok=True)
    open(os.path.join(d, "strings.xml"), "w").write("\n".join(out) + "\n")
print(len(S), len(P))
