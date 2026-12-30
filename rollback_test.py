"""Used once for KAN-47. Checks one stage of the rollback test."""
import re, sys, requests
B = "http://localhost:8080"; stage = sys.argv[1]; n = 0
def s_(u):
    global n; n += 1
    s = requests.Session(); s.headers["X-Forwarded-For"] = f"10.210.{sum(map(ord, stage)) % 250}.{n}"
    r = post(s, "/login", "/login", username=u, password="password123"); print(f"  {u} signs in:", r.url.split("8080")[1]); return s
def post(s, page, action, **d):
    t = re.search(r'name="_csrf"[^>]*value="([^"]+)"', s.get(B + page).text)
    return s.post(B + action, data={**d, "_csrf": t.group(1) if t else ""})
def new(s, text): post(s, "/requests/new", "/requests/new", description=text, category="HARDWARE", priority="LOW")
def find(s, text):
    r = s.get(B + "/kanban"); 
    for i in sorted({int(x) for x in re.findall(r"/requests/(\d+)", r.text)}):
        p = s.get(f"{B}/requests/{i}")
        if text in p.text: return i
def show(m):
    a, b = find(m, "BEFORE the backup"), find(m, "AFTER the backup")
    au = m.get(B + "/manager/reports/audit")
    ok = au.status_code == 200 and "<table" in au.text and "/audit" in au.url
    print(f"RESULT {stage}: request from before the backup={'found' if a else 'MISSING'}; request from after the backup={'found' if b else 'not there'}; "
          f"audit page={'works' if ok else 'BROKEN'} ({au.status_code} {au.url.split('8080')[1]})", flush=True); return a
e, m = s_("ahmet.yilmaz"), s_("zeynep.kaya")
if stage == "1-old": new(e, "Request BEFORE the backup")
if stage == "2-new":
    i = find(m, "BEFORE the backup"); new(e, "Request AFTER the backup")
    r = post(m, f"/requests/{i}", f"/requests/{i}/priority", priority="HIGH", deadline="KEEP"); print("  priority changed:", "PRIORITY_CHANGED" in r.text)
show(m)
