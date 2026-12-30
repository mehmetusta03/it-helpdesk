"""End-to-end request lifecycle against a running application.

Start the application with `docker compose up --build` first, then run:
    pip install requests
    python3 scripts/smoke/lifecycle.py
Set HELPDESK_TRUSTED_PROXIES=172.16.0.0/12,192.168.0.0/16 for the application, because every
simulated user sends an own address. Without it, the sign-in limit stops the script.
The script uses the demo accounts, so run it only on a demo database.
"""
import re, sys, time, requests
from datetime import datetime, timedelta, timezone
B = "http://localhost:8080"; fails = 0; ipn = 0
def check(name, ok, info=""):
    global fails; fails += not ok
    print(("PASS " if ok else "FAIL ") + name, "" if ok else info, flush=True)
def session():
    global ipn; ipn += 1
    s = requests.Session(); s.headers["X-Forwarded-For"] = f"10.200.0.{ipn}"; return s
def post(s, page, action, **data):
    t = re.search(r'name="_csrf"[^>]*value="([^"]+)"', s.get(B + page).text)
    return s.post(B + action, data={**data, "_csrf": t.group(1) if t else ""})
def login(u, p="password123"):
    s = session(); r = post(s, "/login", "/login", username=u, password=p); return s, r
def status(s, i):
    t = s.get(f"{B}/requests/{i}").text
    m = re.search(r'<select id="status".*?</select>', t, re.S)
    return re.findall(r'value="([A-Z_]+)"', m.group(0)) if m else []

emp, r = login("ahmet.yilmaz"); check("employee login", "/dashboard" in r.url, r.url)
tec, r = login("elif.demir");   check("technician login", "/dashboard" in r.url, r.url)
man, r = login("zeynep.kaya");  check("manager login", "/dashboard" in r.url, r.url)
g = session()
codes = [post(g, "/login", "/login", username="ahmet.yilmaz", password="wrong").status_code for _ in range(11)]
check("11th sign-in attempt in a minute gets 429", codes == [200] * 10 + [429], codes)
_, r = login("ahmet.yilmaz", "wrong"); check("wrong password rejected", "error" in r.url, r.url)

n = session(); u = f"smoke{int(time.time())}"
r = post(n, "/register", "/register", username=u, password="Smoke-pass1", fullName="Smoke User")
check("register employee", "/login" in r.url, r.url)
_, r = login(u, "Smoke-pass1"); check("login as new user", "/dashboard" in r.url, r.url)
m = session(); bad = u + "m"
post(m, "/register", "/register", username=bad, password="Smoke-pass1", fullName="Bad", role="MANAGER")
b, r = login(bad, "Smoke-pass1"); check("role sent at registration is ignored", b.get(B + "/manager/users").status_code == 403, r.url)
r = post(session(), "/register", "/register", username=u + "s", password="1234567", fullName="Short")
check("7 character password rejected", r.url.endswith("/register"), r.url)
page = man.get(B + "/manager/users").text
uid = re.search(rf'<td>{u}</td>.*?/manager/users/(\d+)/role', page, re.S)
check("manager sees the new account", bool(uid))
post(man, "/manager/users", f"/manager/users/{uid.group(1)}/role", role="TECHNICIAN")
b, r = login(u, "Smoke-pass1"); check("promoted account has the technician role", "TECHNICIAN" in b.get(B + "/dashboard").text, r.url)

d = f"smoke {time.time()}"
html = emp.get(B + "/requests/new").text
cat = [v for v in re.findall(r'<option[^>]*value="([A-Z_]+)"', html)]
r = post(emp, "/requests/new", "/requests/new", description=d, category=cat[0], priority="HIGH")
check("create request", r.ok and "/dashboard" in r.url, f"{r.status_code} {r.url}")
ids = [int(x) for x in re.findall(r'/requests/(\d+)', emp.get(B + "/kanban").text)]
i = max(ids) if ids else 0
check("request on board and opens", d in emp.get(f"{B}/requests/{i}").text, str(ids))
tr = datetime.now(timezone(timedelta(hours=3)))  # Türkiye time, the default of HELPDESK_TIMEZONE
shown = re.search(r"Oluşturulma</dt>\s*<dd>([^<]+)", emp.get(f"{B}/requests/{i}").text)
shown = shown.group(1) if shown else ""
check("creation time is local time", shown in [(tr - timedelta(minutes=m)).strftime("%d.%m.%Y %H:%M") for m in range(4)], f"{shown} / {tr:%d.%m.%Y %H:%M}")
P = f"/requests/{i}"
html = man.get(B + P).text; sel = re.search(r'<select id="technicianId".*?</select>', html, re.S)
opt = re.findall(r'value="(\d+)"[^>]*>([^<]*)', sel.group(0)) if sel else []
tid = next((a for a, b in opt if "Elif" in b), None); check("manager sees technicians", bool(tid), str(opt))
r = post(man, P, P + "/assign", technicianId=tid); check("assign technician", r.ok, r.status_code)
r = post(man, P, P + "/priority", priority="CRITICAL", deadline="RESTART"); check("manager changes the priority", "PRIORITY_CHANGED" in r.text, r.status_code)
r = post(tec, P, P + "/priority", priority="LOW", deadline="KEEP"); check("technician cannot change the priority", "PRIORITY_CHANGED" in r.text and r.text.count("PRIORITY_CHANGED") == 1, r.status_code)
print("  options after assign:", status(tec, i))
if "IN_PROGRESS" in status(tec, i): post(tec, P, P + "/status", status="IN_PROGRESS")
check("in progress", status(tec, i) == ["RESOLVED"], status(tec, i))
r = post(tec, P, P + "/resolve", resolutionNotes="Replaced the cable"); check("resolution notes saved", "Replaced the cable" in tec.get(B + P).text, r.status_code)
if "RESOLVED" in status(tec, i): post(tec, P, P + "/status", status="RESOLVED")
check("resolved", set(status(emp, i)) == {"CLOSED", "REOPENED"}, status(emp, i))
post(emp, P, P + "/status", status="REOPENED"); check("reopened", status(tec, i) == ["IN_PROGRESS"], status(tec, i))
for s, st in ((tec, "IN_PROGRESS"), (tec, "RESOLVED"), (emp, "CLOSED")): post(s, P, P + "/status", status=st)
check("closed", status(man, i) == [], status(man, i))

for name, s, pages in (("employee", emp, ["/dashboard", "/kanban", "/requests/new", "/notifications", "/profile"]),
                       ("technician", tec, ["/dashboard", "/kanban", "/notifications", "/profile"]),
                       ("manager", man, ["/dashboard", "/kanban", "/manager/reports", "/manager/reports/audit", "/manager/users", "/swagger-ui.html"])):
    for p in pages:
        r = s.get(B + p); check(f"{name} {p}", r.status_code == 200 and "/login" not in r.url, f"{r.status_code} {r.url}")
r = emp.get(B + "/manager/reports"); check("employee blocked from manager reports", "/manager/reports" not in r.url or r.status_code == 403, f"{r.status_code} {r.url}")
print("FAILED:" , fails); sys.exit(bool(fails))
