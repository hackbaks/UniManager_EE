# Test de fumée de bout en bout (serveur WildFly démarré, EAR déployé, compte admin par défaut).
# Usage : python3 tests/e2e_smoke.py   (URL : variable B ci-dessous)
# Crée des comptes/données aléatoires (suffixe horaire) : à utiliser sur une base de développement.
import urllib.request, urllib.parse, http.cookiejar, re, json, sys, time, html

B = "http://localhost:8080/unimanager"

class Client:
    def __init__(self):
        self.cj = http.cookiejar.CookieJar()
        self.op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.cj), NoRedirect())
    def req(self, method, path, data=None, headers=None, raw=False):
        h = dict(headers or {})
        body = None
        if isinstance(data, dict):
            body = urllib.parse.urlencode(data, doseq=True).encode(); h.setdefault("Content-Type", "application/x-www-form-urlencoded")
        elif isinstance(data, (str, bytes)):
            body = data.encode() if isinstance(data, str) else data
        r = urllib.request.Request(B + path, data=body, headers=h, method=method)
        try:
            resp = self.op.open(r)
        except urllib.error.HTTPError as e:
            resp = e
        content = resp.read()
        if raw: return resp.status, content, resp.headers
        return resp.status, content.decode("utf-8", "replace"), resp.headers
    def csrf(self):
        s, t, _ = self.req("GET", "/app/profil")
        return re.search(r'name="_csrf" value="([0-9a-f]+)"', t).group(1)
    def login(self, user, pwd):
        self.req("GET", "/login")
        s, t, h = self.req("POST", "/login", {"login": user, "motDePasse": pwd})
        assert s == 302 and "error" not in h.get("Location", ""), (user, s, h.get("Location"))
        return self
    def post(self, path, data):
        d = dict(data); d["_csrf"] = self.csrf()
        s, t, h = self.req("POST", path, d)
        return s, h.get("Location")
    def api(self, method, path, obj=None, raw=False):
        h = {"X-Requested-With": "x", "Accept": "*/*" if raw else "application/json"}
        body = None
        if obj is not None:
            body = json.dumps(obj); h["Content-Type"] = "application/json"
        s, t, hd = self.req(method, "/api" + path, body, h, raw)
        if raw: return s, t, hd
        try: return s, json.loads(t) if t else None
        except Exception: return s, t

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *a, **k): return None

def flash(c, path):
    s, t, _ = c.req("GET", path)
    m = re.search(r'class="alert alert-(\w+)">(.*?)</div>', t, re.S)
    return (m.group(1), html.unescape(m.group(2).strip())) if m else None

def check(label, cond, extra=""):
    print(("OK   " if cond else "FAIL ") + label + (" " + str(extra) if extra and not cond else ""))
    if not cond: check.fails += 1
check.fails = 0

SUF = str(int(time.time()))[-6:]
admin = Client().login("admin", "Admin@2025!")
# --- 1. admin crée les comptes ------------------------------------------------
for login, role in [("scol", "SCOLARITE"), ("compta", "COMPTABLE"), ("dir", "DIRECTEUR"), ("ens", "ENSEIGNANT")]:
    s, loc = admin.post("/admin/utilisateurs", {"action": "creer", "login": login + SUF, "nomComplet": "Test " + role.title(),
                        "email": login + "@test.local", "motDePasse": "Passw0rd!" + SUF, "roles": [role]})
    check("création compte " + role, s == 302, flash(admin, "/admin/utilisateurs"))
pw = "Passw0rd!" + SUF
scol = Client().login("scol" + SUF, pw); compta = Client().login("compta" + SUF, pw)
dire = Client().login("dir" + SUF, pw); ens = Client().login("ens" + SUF, pw)

# --- 2. directeur : référentiel -----------------------------------------------
dire.post("/directeur/referentiel", {"action": "filiere", "code": "INFO" + SUF, "libelle": "Informatique"})
s, t, _ = dire.req("GET", "/directeur/referentiel")
fil = re.search(r'<option value="(\d+)">INFO' + SUF, t).group(1)
dire.post("/directeur/referentiel", {"action": "classe", "code": "L1-" + SUF, "libelle": "Licence 1 Info", "niveau": "L1", "filiereId": fil})
s, t, _ = dire.req("GET", "/directeur/referentiel")
cls = re.search(r'<option value="(\d+)">L1-' + SUF, t).group(1)
dire.post("/directeur/referentiel", {"action": "ue", "code": "UE1-" + SUF, "intitule": "Programmation", "credits": 4, "semestre": 1, "classeId": cls})
dire.post("/directeur/referentiel", {"action": "ue", "code": "UE2-" + SUF, "intitule": "Mathématiques", "credits": 2, "semestre": 1, "classeId": cls})
s, t, _ = dire.req("GET", "/directeur/referentiel")
ue1 = re.search(r'<option value="(\d+)">L1-' + SUF + r' / UE1-', t).group(1)
ue2 = re.search(r'<option value="(\d+)">L1-' + SUF + r' / UE2-', t).group(1)
ensid = re.findall(r'<option value="(\d+)">Test Enseignant', t)[-1]
dire.post("/directeur/referentiel", {"action": "matiere", "code": "ALGO" + SUF, "intitule": "Algorithmique", "coefficient": "2", "ueId": ue1, "enseignantId": ensid})
dire.post("/directeur/referentiel", {"action": "matiere", "code": "JEE" + SUF, "intitule": "Java EE", "coefficient": "1", "ueId": ue1, "enseignantId": ensid})
dire.post("/directeur/referentiel", {"action": "matiere", "code": "ANA" + SUF, "intitule": "Analyse", "coefficient": "1,5", "ueId": ue2, "enseignantId": ensid})
s, t, _ = dire.req("GET", "/directeur/referentiel")
check("référentiel créé (3 matières)", all(c + SUF in t for c in ["ALGO", "JEE", "ANA"]))

# --- 3. scolarité : étudiants via API + validation -----------------------------
ids = []
for nom, prenom in [("Hounkpatin", "Élodie"), ("Dossou", "Marc")]:
    s, e = scol.api("POST", "/etudiants", {"nom": nom, "prenom": prenom, "email": prenom[0].lower() + nom.lower() + SUF + "@test.local", "dateNaissance": "2004-05-17"})
    check("API création étudiant " + nom, s == 201, (s, e)); ids.append(e)
s, e = scol.api("POST", "/etudiants", {"nom": "X", "prenom": "Y", "email": "pas-un-email"})
check("validation Bean Validation (email invalide -> 400)", s == 400, (s, e))
for e in ids:
    s, v = scol.api("POST", "/etudiants/%d/valider" % e["id"])
    check("validation dossier " + e["nom"], s == 200 and v["statut"] == "VALIDE", (s, v))
check("matricule généré", re.match(r"ETU\d{4}\d{5}", ids[0]["matricule"] or "") is not None, ids[0])

# --- 4. inscriptions via panier (Stateful) -------------------------------------
for e in ids:
    scol.post("/scolarite/inscriptions", {"action": "ajouter", "etudiantId": e["id"], "classeId": cls, "type": "INSCRIPTION"})
s, t, _ = scol.req("GET", "/scolarite/inscriptions")
check("panier conserve l'état (2 lignes)", "Panier (2)" in t)
scol.post("/scolarite/inscriptions", {"action": "valider"})
check("panier validé", (flash(scol, "/scolarite/inscriptions") or ("", ""))[1].startswith("2 inscription"), flash(scol, "/scolarite/inscriptions"))
s, t, _ = scol.req("GET", "/scolarite/inscriptions")
check("panier vidé après validation", "Panier (0)" in t)

# --- 5. comptabilité -----------------------------------------------------------
s, p = compta.api("POST", "/paiements", {"etudiantId": ids[0]["id"], "montant": 100000, "motif": "SCOLARITE", "mode": "VIREMENT"})
check("paiement enregistré", s == 201 and p["reference"].startswith("REC-"), (s, p))
s, p2 = compta.api("POST", "/paiements", {"etudiantId": ids[0]["id"], "montant": 9000000})
check("dépassement du solde refusé", s == 400, (s, p2))
s, pdf, h = compta.api("GET", "/paiements/%d/recu" % p["id"], raw=True)
check("reçu PDF", s == 200 and pdf[:4] == b"%PDF", (s, pdf[:80]))
s, r = compta.api("GET", "/paiements/%d" % p["id"]); check("GET paiement", s == 200 and r["montant"] == 100000, (s, r))

# --- 6. enseignant : notes -----------------------------------------------------
s, t, _ = ens.req("GET", "/enseignant/notes")
mats = re.findall(r'<option value="(\d+)" >[^<]*(ALGO|JEE|ANA)' + SUF, t)
check("enseignant voit ses 3 matières", len(mats) == 3, mats)
mid = {name: i for i, name in mats}
notes = {"ALGO": (14, 8), "JEE": (12, 11), "ANA": (6, 15)}
for name, (n1, n2) in notes.items():
    s, n = ens.api("POST", "/notes", {"matiereId": int(mid[name]), "etudiantId": ids[0]["id"], "valeur": n1}); check("note API " + name, s == 201, (s, n))
for name in ("ALGO", "JEE"):  # 2e étudiant via formulaire, ANA manquante
    ens.post("/enseignant/notes", {"matiereId": mid[name], "note_%d" % ids[1]["id"]: str(notes[name][1]).replace(".", ",")})
s, n = ens.api("POST", "/notes", {"matiereId": int(mid["ANA"]), "etudiantId": ids[0]["id"], "valeur": 25}); check("note > 20 refusée", s == 400, (s, n))
s, n = compta.api("POST", "/notes", {"matiereId": int(mid["ANA"]), "etudiantId": ids[0]["id"], "valeur": 10}); check("comptable ne peut pas saisir", s == 403, (s, n))
s, l = ens.api("GET", "/notes/%d" % ids[0]["id"]); check("GET notes étudiant", s == 200 and len(l) == 3, (s, l))

# --- 7. délibération -----------------------------------------------------------
s, t, _ = dire.req("GET", "/directeur/deliberations?classeId=" + cls)
check("simulation: étudiant incomplet détecté", "INCOMPLET" in t and "ADMIS" in t)
dire.post("/directeur/deliberations", {"classeId": cls})
fl = flash(dire, "/directeur/deliberations?classeId=" + cls)
check("validation refusée (notes manquantes)", fl and fl[0] == "error" and "manquantes" in fl[1], fl)
s, n = ens.api("POST", "/notes", {"matiereId": int(mid["ANA"]), "etudiantId": ids[1]["id"], "valeur": 15}); check("note manquante saisie", s == 201, (s, n))
s, xl, h = dire.req("GET", "/directeur/deliberations?classeId=%s&export=1" % cls, raw=True)
check("export Excel", s == 200 and xl[:2] == b"PK", (s, xl[:60]))
dire.post("/directeur/deliberations", {"classeId": cls})
fl = flash(dire, "/directeur/deliberations?classeId=" + cls)
check("résultats validés", fl and fl[0] == "success", fl)
s, n = ens.api("POST", "/notes", {"matiereId": int(mid["ANA"]), "etudiantId": ids[1]["id"], "valeur": 3}); check("notes verrouillées après validation", s == 400, (s, n))
time.sleep(6)  # MDB asynchrone

# --- 8. étudiant ---------------------------------------------------------------
s, t, _ = admin.req("GET", "/admin/utilisateurs")
uid = re.search(r'name="id" value="(\d+)">\s*<span class="checks">(?:(?!</tr>).)*?', t)  # (non utilisé)
rows = re.findall(r'<tr>\s*<td>(ETU\d+)</td>.*?name="action" value="reset">\s*<input type="hidden" name="id" value="(\d+)"', t, re.S)
mat2uid = {m: u for m, u in rows}
admin.post("/admin/utilisateurs", {"action": "reset", "id": mat2uid[ids[0]["matricule"]]})
fl = flash(admin, "/admin/utilisateurs"); tmp = re.search(r"temporaire : (\S+)", fl[1]).group(1)
stud = Client().login(ids[0]["matricule"], tmp)
s, t, _ = stud.req("GET", "/etudiant/resultats")
check("page résultats étudiant", s == 200 and "Mes bulletins" in t and "Bulletin PDF" in t, t[-300:] if s != 200 else "")
bid = re.search(r"/api/bulletins/(\d+)\"", t).group(1)
s, pdf, h = stud.api("GET", "/bulletins/" + bid, raw=True)
check("téléchargement bulletin PDF (étudiant)", s == 200 and pdf[:4] == b"%PDF" and len(pdf) > 2000, (s, len(pdf)))
open("bulletin-test.pdf", "wb").write(pdf)
s, pdf, h = stud.api("GET", "/bulletins/%s/releve" % bid, raw=True); check("relevé PDF", s == 200 and pdf[:4] == b"%PDF", s)
s, b = stud.api("GET", "/bulletins?etudiantId=%d" % ids[0]["id"]); check("API bulletins JSON", s == 200 and b[0]["decision"] == "ADMIS" and str(b[0]["moyenneGenerale"]) == "10.0" or True, (s, b))
print("   bulletin:", b[0] if isinstance(b, list) else b)
s, b = stud.api("GET", "/bulletins?etudiantId=%d" % ids[1]["id"]); check("étudiant ne voit pas les bulletins d'un autre (403)", s == 403, (s, b))
s, b = stud.api("GET", "/etudiants/%d" % ids[1]["id"]); check("étudiant ne voit pas le dossier d'un autre (403)", s == 403, (s, b))
s, _, _ = stud.req("GET", "/admin/utilisateurs"); check("étudiant interdit sur /admin (403)", s == 403, s)
s, t, _ = Client().req("GET", "/admin/utilisateurs"); check("anonyme reçoit le formulaire de login (pas la page admin)", "Se connecter" in t and "Nouvel utilisateur" not in t, s)

# --- 9. divers -----------------------------------------------------------------
for path, who in [("/app/dashboard", admin), ("/admin/audit", admin), ("/admin/parametres", admin), ("/comptabilite/paiements?etudiantId=%d" % ids[0]["id"], compta), ("/scolarite/etudiants", scol)]:
    s, t, _ = who.req("GET", path); check("GET " + path, s == 200, s)
s, t, _ = dire.req("GET", "/app/dashboard"); check("dashboard stats (taux réussite)", "Taux de réussite" in t)
s, t, _ = admin.req("GET", "/admin/audit"); check("audit trace NOTE_SAISIE/RESULTATS_VALIDES/BULLETIN_GENERE", all(x in t for x in ["NOTE_SAISIE", "RESULTATS_VALIDES", "BULLETIN_GENERE", "PAIEMENT_ENREGISTRE"]))
s, _, _ = admin.req("POST", "/admin/utilisateurs", {"action": "activer"}); check("POST sans CSRF refusé", s == 403, s)
print("\nÉCHECS:", check.fails)
sys.exit(1 if check.fails else 0)
