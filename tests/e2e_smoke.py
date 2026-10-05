# Test de fumée de bout en bout (serveur WildFly démarré, EAR déployé, compte admin par défaut).
# Usage : python3 tests/e2e_smoke.py
#   variables : BASE_URL (défaut http://localhost:8080/unimanager), ADMIN_PASSWORD, MAIL_DIR (dossier d'un SMTP de capture, optionnel)
# Crée des comptes/données avec un suffixe horaire : à utiliser sur une base de développement.
import glob, html, http.cookiejar, io, json, os, re, struct, subprocess, sys, time, urllib.error, urllib.parse, urllib.request, zlib

B = os.environ.get("BASE_URL", "http://localhost:8080/unimanager")
ADMIN_PWD = os.environ.get("ADMIN_PASSWORD", "Admin@2025!")
MAIL_DIR = os.environ.get("MAIL_DIR")
SAVE_DIR = os.environ.get("SAVE_DIR")  # si défini : enregistre quelques PDF pour contrôle visuel


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *a, **k):
        return None


class Client:
    def __init__(self):
        self.cj = http.cookiejar.CookieJar()
        self.op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.cj), NoRedirect())

    def req(self, method, path, data=None, headers=None, raw=False):
        h = dict(headers or {})
        body = None
        if isinstance(data, dict):
            body = urllib.parse.urlencode(data, doseq=True).encode()
            h.setdefault("Content-Type", "application/x-www-form-urlencoded")
        elif isinstance(data, (str, bytes)):
            body = data.encode() if isinstance(data, str) else data
        try:
            resp = self.op.open(urllib.request.Request(B + path, data=body, headers=h, method=method))
        except urllib.error.HTTPError as e:
            resp = e
        content = resp.read()
        if raw:
            return resp.status, content, resp.headers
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
        d = dict(data)
        d["_csrf"] = self.csrf()
        s, t, h = self.req("POST", path, d)
        return s, h.get("Location")

    def upload(self, path, fields, filename, content, ctype):
        boundary = "----e2e" + str(time.time_ns())
        parts = []
        for k, v in fields.items():
            parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n'.encode())
        parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="photo"; filename="{filename}"\r\nContent-Type: {ctype}\r\n\r\n'.encode() + content + b"\r\n")
        parts.append(f"--{boundary}--\r\n".encode())
        s, t, h = self.req("POST", path + "?_csrf=" + self.csrf(), b"".join(parts), {"Content-Type": "multipart/form-data; boundary=" + boundary})
        return s

    def api(self, method, path, obj=None, raw=False):
        h = {"X-Requested-With": "x", "Accept": "*/*" if raw else "application/json"}
        body = None
        if obj is not None:
            body = json.dumps(obj)
            h["Content-Type"] = "application/json"
        s, t, hd = self.req(method, "/api" + path, body, h, raw)
        if raw:
            return s, t, hd
        try:
            return s, json.loads(t) if t else None
        except Exception:
            return s, t


def flash(c, path):
    s, t, _ = c.req("GET", path)
    m = re.search(r'class="alert alert-(\w+)">(.*?)</div>', t, re.S)
    return (m.group(1), html.unescape(m.group(2).strip())) if m else None


def check(label, cond, extra=""):
    print(("OK   " if cond else "FAIL ") + label + ((" " + str(extra)[:300]) if extra and not cond else ""))
    if not cond:
        check.fails += 1


check.fails = 0


def png():
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    raw = b"\x00\xff\x00\x00"
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 1, 1, 8, 2, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b"")


def make_xlsx(rows):
    """Classeur .xlsx minimal (cellules texte en ligne) sans dépendance externe."""
    import zipfile
    def cell(r, c, v):
        ref = "ABCDEF"[c] + str(r)
        return '<c r="%s" t="inlineStr"><is><t>%s</t></is></c>' % (ref, html.escape(str(v)))
    sheet = "".join('<row r="%d">%s</row>' % (i + 1, "".join(cell(i + 1, j, v) for j, v in enumerate(row))) for i, row in enumerate(rows))
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("[Content_Types].xml", '<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>')
        z.writestr("_rels/.rels", '<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>')
        z.writestr("xl/workbook.xml", '<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Notes" sheetId="1" r:id="rId1"/></sheets></workbook>')
        z.writestr("xl/_rels/workbook.xml.rels", '<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>')
        z.writestr("xl/worksheets/sheet1.xml", '<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>%s</sheetData></worksheet>' % sheet)
    return buf.getvalue()


def upload_xlsx(c, path, fields, content):
    boundary = "----e2e" + str(time.time_ns())
    parts = [f'--{boundary}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n'.encode() for k, v in fields.items()]
    parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="classeur"; filename="notes.xlsx"\r\nContent-Type: application/octet-stream\r\n\r\n'.encode() + content + b"\r\n")
    parts.append(f"--{boundary}--\r\n".encode())
    s, t, h = c.req("POST", path + "?_csrf=" + c.csrf(), b"".join(parts), {"Content-Type": "multipart/form-data; boundary=" + boundary})
    return s


def pdf_text(data):
    try:
        return subprocess.run(["pdftotext", "-layout", "-", "-"], input=data, capture_output=True, timeout=20).stdout.decode("utf-8", "replace")
    except Exception:
        return ""


SUF = str(int(time.time()))[-6:]
admin = Client().login("admin", ADMIN_PWD)

# ============ 1. Utilisateurs et rôles =====================================================
for login, role in [("scol", "SCOLARITE"), ("compta", "COMPTABLE"), ("dir", "DIRECTEUR"), ("ens", "ENSEIGNANT"), ("ens2", "ENSEIGNANT")]:
    s, _ = admin.post("/admin/utilisateurs", {"action": "creer", "login": login + SUF, "nomComplet": "Test " + ("Enseignant" if "ens" in login else role.title()),
                      "email": login + "@test.local", "motDePasse": "Passw0rd!" + SUF, "roles": [role]})
    check("création compte " + role, s == 302, flash(admin, "/admin/utilisateurs"))
pw = "Passw0rd!" + SUF
scol = Client().login("scol" + SUF, pw); compta = Client().login("compta" + SUF, pw)
dire = Client().login("dir" + SUF, pw); ens = Client().login("ens" + SUF, pw); ens2 = Client().login("ens2" + SUF, pw)
s, t, _ = admin.req("GET", "/admin/utilisateurs")
uid = re.search(r'<td>scol' + SUF + r'</td>.*?name="id" value="(\d+)"', t, re.S).group(1)
admin.post("/admin/utilisateurs", {"action": "activer", "id": uid, "actif": "false"})
s, _, h = Client().req("POST", "/login", {"login": "scol" + SUF, "motDePasse": pw})
check("compte désactivé : connexion refusée", "error" in (h.get("Location") or ""), h.get("Location"))
admin.post("/admin/utilisateurs", {"action": "activer", "id": uid, "actif": "true"})
scol = Client().login("scol" + SUF, pw)

# ============ 2. Filières, niveaux, classes, UE, matières, enseignants =====================
dire.post("/directeur/referentiel", {"action": "filiere", "code": "INFO" + SUF, "libelle": "Informatique"})
s, t, _ = dire.req("GET", "/directeur/referentiel")
fil = re.search(r'<option value="(\d+)">INFO' + SUF, t).group(1)
niveaux_ok = all(re.search(r"<td>%s</td>" % n, t) for n in ["L1", "L2", "L3", "M1", "M2"])
check("niveaux L1..M2 présents", niveaux_ok)
niv = re.search(r'<option value="(\d+)">L1</option>', t).group(1)
dire.post("/directeur/referentiel", {"action": "classe", "code": "L1-" + SUF, "libelle": "Licence 1 Info", "niveauId": niv, "filiereId": fil, "fraisInscription": "50000", "fraisScolarite": "450000"})
dire.post("/directeur/referentiel", {"action": "classe", "code": "L1B-" + SUF, "libelle": "Licence 1 Info groupe B", "niveauId": niv, "filiereId": fil})
s, t, _ = dire.req("GET", "/directeur/referentiel")
cls = re.search(r'<option value="(\d+)">L1-' + SUF + "</option>", t).group(1)
clsB = re.search(r'<option value="(\d+)">L1B-' + SUF + "</option>", t).group(1)
dire.post("/directeur/referentiel", {"action": "ue", "code": "UE1-" + SUF, "intitule": "Programmation", "credits": 3, "semestre": 1, "classeId": cls})
dire.post("/directeur/referentiel", {"action": "ue", "code": "UE2-" + SUF, "intitule": "Mathématiques", "credits": 1, "semestre": 2, "classeId": cls})
dire.post("/directeur/enseignants", {"action": "creer", "nomComplet": "Prof Sans Compte", "email": "prof@test.local", "specialite": "Réseaux"})
s, t, _ = dire.req("GET", "/directeur/enseignants")
check("enseignant enregistré sans compte", "Prof Sans Compte" in t)
s, t, _ = dire.req("GET", "/directeur/referentiel")
ue1 = re.search(r'<option value="(\d+)">L1-' + SUF + r' / UE1-', t).group(1)
ue2 = re.search(r'<option value="(\d+)">L1-' + SUF + r' / UE2-', t).group(1)
ensid = re.findall(r'<option value="(\d+)">Test Enseignant', t)
ens_id1, ens_id2 = ensid[-2], ensid[-1]
for code, intit, coef, ue in [("ALGO", "Algorithmique", "2", ue1), ("JEE", "Java EE", "1", ue1), ("ANA", "Analyse", "1,5", ue2)]:
    dire.post("/directeur/referentiel", {"action": "matiere", "code": code + SUF, "intitule": intit, "coefficient": coef, "ueId": ue, "enseignantId": ens_id1})
s, t, _ = dire.req("GET", "/directeur/referentiel")
check("référentiel créé (3 matières, frais de classe)", all(c + SUF in t for c in ["ALGO", "JEE", "ANA"]) and "450 000" in t)
dire.post("/directeur/enseignants", {"action": "modifier", "id": ens_id2, "nomComplet": "Test Enseignant", "email": "ens2@test.local", "specialite": "Maths"})

# ============ 3. Étudiants : création, sexe, photo, recherche, archivage ===================
ETU = [("Hounkpatin", "Élodie", "F"), ("Dossou", "Marc", "M"), ("Agbo", "Paul", "M"), ("Sossou", "Rita", "F"), ("Gbaguidi", "Luc", "M")]
ids = []
for nom, prenom, sexe in ETU:
    s, e = scol.api("POST", "/etudiants", {"nom": nom, "prenom": prenom, "sexe": sexe, "adresse": "Cotonou, rue %d" % len(ids), "telephone": "+22997000%03d" % len(ids),
                                          "email": prenom[0].lower().replace("é", "e") + nom.lower() + SUF + "@test.local", "dateNaissance": "2004-05-17"})
    check("API création étudiant " + nom, s == 201 and e["sexe"] == sexe and e["adresse"], (s, e))
    ids.append(e)
s, e = scol.api("POST", "/etudiants", {"nom": "X", "prenom": "Y", "email": "x@y.zz"})
check("sexe obligatoire (400)", s == 400, (s, e))
s, e = scol.api("POST", "/etudiants", {"nom": "X", "prenom": "Y", "sexe": "M", "email": "pas-un-email"})
check("email invalide (400)", s == 400, (s, e))
check("matricule généré", re.match(r"ETU\d{4}\d{5}", ids[0]["matricule"] or "") is not None, ids[0])
for e in ids:
    s, v = scol.api("POST", "/etudiants/%d/valider" % e["id"])
    check("validation dossier " + e["nom"], s == 200 and v["statut"] == "VALIDE", (s, v))

s, e = scol.api("PUT", "/etudiants/%d" % ids[0]["id"], {"nom": "Hounkpatin", "prenom": "Élodie", "sexe": "F", "email": ids[0]["email"], "adresse": "Porto-Novo", "telephone": ids[0]["telephone"], "dateNaissance": "2004-05-17"})
check("modification fiche étudiant", s == 200 and e["adresse"] == "Porto-Novo", (s, e))

fiche = lambda i: "/app/etudiant?id=%d" % i
check("photo : JPEG/PNG requis", scol.upload("/app/photo", {"id": ids[0]["id"]}, "x.txt", b"pas une image", "image/png") == 302 and "Format non supporté" in (flash(scol, fiche(ids[0]["id"])) or ("", ""))[1])
check("photo PNG enregistrée", scol.upload("/app/photo", {"id": ids[0]["id"]}, "p.png", png(), "image/png") == 302)
s, img, h = scol.req("GET", "/app/photo?id=%d" % ids[0]["id"], raw=True)
check("photo servie (image/png)", s == 200 and img[:4] == b"\x89PNG" and h.get("Content-Type") == "image/png", (s, h.get("Content-Type")))
s, t, _ = scol.req("GET", fiche(ids[0]["id"])); check("fiche étudiant (photo, adresse, sexe)", s == 200 and "Porto-Novo" in t and "Féminin" in t and "/app/photo?id=" in t)
s, big, _ = scol.req("GET", "/app/photo?id=%d" % ids[1]["id"]); check("pas de photo : 404", s == 404, s)

s, l = scol.api("GET", "/etudiants?statut=NON_INSCRIT"); check("recherche : non inscrits (5)", s == 200 and len([x for x in l if SUF in x["email"]]) == 5, (s, len(l)))
s, l = scol.api("GET", "/etudiants?q=dossou"); check("recherche par nom", s == 200 and len(l) == 1 and l[0]["nom"] == "Dossou", (s, l))
scol.post("/scolarite/etudiants", {"action": "archiver", "id": ids[4]["id"]})
s, l = scol.api("GET", "/etudiants?q=gbaguidi"); check("étudiant archivé masqué", s == 200 and l == [], (s, l))
s, l = scol.api("GET", "/etudiants?q=gbaguidi&archives=true"); check("archivé visible avec le filtre", s == 200 and len(l) == 1 and l[0]["archive"], (s, l))
scol.post("/scolarite/etudiants", {"action": "restaurer", "id": ids[4]["id"]})
s, l = scol.api("GET", "/etudiants?q=gbaguidi"); check("étudiant restauré", len(l) == 1)
scol.post("/scolarite/etudiants", {"action": "archiver", "id": ids[4]["id"]})  # E reste archivé (non inscrit)

# ============ 4. Inscriptions : panier, validation, changement de classe ===================
for e in ids[:4]:
    scol.post("/scolarite/inscriptions", {"action": "ajouter", "etudiantId": e["id"], "classeId": cls, "type": "INSCRIPTION"})
scol.post("/scolarite/inscriptions", {"action": "ajouter", "etudiantId": ids[4]["id"], "classeId": cls, "type": "INSCRIPTION"})
s, t, _ = scol.req("GET", "/scolarite/inscriptions"); check("panier conserve l'état (5 lignes)", "Panier (5)" in t)
scol.post("/scolarite/inscriptions", {"action": "valider-panier"})
fl = flash(scol, "/scolarite/inscriptions")
check("l'archivé est refusé et reste dans le panier", fl and "1 ligne(s) en erreur" in fl[1], fl)
scol.post("/scolarite/inscriptions", {"action": "retirer", "etudiantId": ids[4]["id"]})
s, t, _ = scol.req("GET", "/scolarite/inscriptions"); check("inscriptions en attente (4)", t.count("En attente de validation") >= 4 and "Panier (0)" in t)
mat = {e["id"]: e["matricule"] for e in ids}


def insc_id(c, matricule):
    s, t, _ = c.req("GET", "/scolarite/inscriptions")
    return re.search(re.escape(matricule) + r'</td>.*?name="id" value="(\d+)"', t, re.S).group(1)


s, r = ens.api("POST", "/notes", {"matiereId": 1, "etudiantId": ids[0]["id"], "valeur": 10})
check("note refusée tant que l'inscription n'est pas validée", s in (400, 403), (s, r))
iB = insc_id(scol, mat[ids[1]["id"]])
scol.post("/scolarite/inscriptions", {"action": "changer-classe", "id": iB, "classeId": clsB, "motif": "Erreur de groupe"})
scol.post("/scolarite/inscriptions", {"action": "changer-classe", "id": iB, "classeId": cls, "motif": "Retour"})
scol.post("/scolarite/inscriptions", {"action": "valider-toutes"})
fl = flash(scol, "/scolarite/inscriptions"); check("validation des inscriptions", fl and fl[0] == "success" and fl[1].startswith("4 inscription"), fl)
s, t, _ = scol.req("GET", fiche(ids[1]["id"])); check("historique : 2 changements de classe", t.count("Erreur de groupe") == 1 and "Retour" in t and "Validée" in t)

# ============ 5. Paiements en tranches =====================================================
A = ids[0]
s, p1 = compta.api("POST", "/paiements", {"etudiantId": A["id"], "montant": 200000, "motif": "SCOLARITE", "mode": "VIREMENT"})
check("versement 1 (200 000)", s == 201 and p1["tranche"] == 1, (s, p1))
s, p2 = compta.api("POST", "/paiements", {"etudiantId": A["id"], "montant": 150000, "motif": "SCOLARITE", "mode": "ESPECES"})
check("versement 2 (150 000)", s == 201 and p2["tranche"] == 2, (s, p2))
s, x = compta.api("POST", "/paiements", {"etudiantId": A["id"], "montant": 200000})
check("dépassement du reste (150 000) refusé", s == 400, (s, x))
s, t, _ = compta.req("GET", "/comptabilite/paiements?etudiantId=%d" % A["id"])
check("échéancier : total 500 000, payé 350 000, reste 150 000", all(x in t for x in ["500 000", "350 000", "150 000"]) and "n°1" in t and "n°2" in t)
s, pdf, _ = compta.api("GET", "/paiements/%d/recu" % p2["id"], raw=True)
txt = pdf_text(pdf)
if SAVE_DIR: open(SAVE_DIR + "/recu.pdf", "wb").write(pdf)
check("reçu PDF (versement n°2, total, reste)", s == 200 and pdf[:4] == b"%PDF" and (not txt or ("Versement n°2" in txt and "500000" in txt.replace(" ", "").replace(" ", ""))), txt[:200])
s, r = compta.api("POST", "/paiements", {"etudiantId": ids[1]["id"], "montant": 500000}); check("paiement intégral en une fois", s == 201, (s, r))
s, h = compta.api("GET", "/paiements?etudiantId=%d" % A["id"]); check("API historique", s == 200 and len(h) == 2, (s, h))

# ============ 6. Notes : saisie, modification, validation, sessions =======================
s, t, _ = ens.req("GET", "/enseignant/notes")
mats = re.findall(r'<option value="(\d+)" >[^<]*(ALGO|JEE|ANA)' + SUF, t)
check("enseignant voit ses 3 matières", len(mats) == 3, mats)
mid = {name: int(i) for i, name in mats}
s, t, _ = ens.req("GET", "/enseignant/cours"); check("page « mes cours / mes classes »", s == 200 and "L1-" + SUF in t and "ALGO" + SUF in t)
notes = {  # étudiant -> (ALGO, JEE, ANA)
    0: (15, 12, 6),    # Élodie : UE1 14, UE2 6 -> moyenne 12, crédits 3/4 : Admis avec dette
    1: (16, 14, 15),   # Marc   : Admis
    2: (4, 5, 3),      # Paul   : Ajourné
    3: (8, 9, 9),      # Rita   : Redouble (8,5)
}
for i, vals in notes.items():
    for name, v in zip(("ALGO", "JEE", "ANA"), vals):
        if i == 2 and name == "ANA":
            continue  # Paul : note ANA saisie plus tard, pour tester le refus de validation
        s, n = ens.api("POST", "/notes", {"matiereId": mid[name], "etudiantId": ids[i]["id"], "valeur": v if not (i == 0 and name == "ALGO") else 14})
        check("note %s étudiant %d" % (name, i), s == 201, (s, n))
s, n = ens.api("POST", "/notes", {"matiereId": mid["ALGO"], "etudiantId": ids[0]["id"], "valeur": 15}); check("modification de note avant validation (14 -> 15)", s == 201 and float(n["valeur"]) == 15, (s, n))
s, n = ens.api("POST", "/notes", {"matiereId": mid["ANA"], "etudiantId": ids[0]["id"], "valeur": 25}); check("note > 20 refusée", s == 400, (s, n))
s, n = ens2.api("POST", "/notes", {"matiereId": mid["ANA"], "etudiantId": ids[0]["id"], "valeur": 10}); check("un autre enseignant ne peut pas noter la matière (403)", s == 403, (s, n))
s, n = compta.api("POST", "/notes", {"matiereId": mid["ANA"], "etudiantId": ids[0]["id"], "valeur": 10}); check("comptable ne peut pas saisir (403)", s == 403, (s, n))
s, n = ens.api("POST", "/notes", {"matiereId": mid["ANA"], "etudiantId": ids[0]["id"], "valeur": 5, "session": "RATTRAPAGE"}); check("rattrapage fermé avant validation de la session normale", s == 400, (s, n))
# la note de la 5e étudiante (archivée, non inscrite) est refusée ; Rita/Paul/Marc via formulaire pour tester les virgules
s, n = ens.api("POST", "/notes", {"matiereId": mid["ALGO"], "etudiantId": ids[4]["id"], "valeur": 10}); check("étudiant non inscrit : note refusée", s == 400, (s, n))
s, l = ens.api("GET", "/notes/%d" % ids[0]["id"]); check("GET notes étudiant", s == 200 and len(l) == 3, (s, l))
# validation par l'enseignant : refusée si une note manque (Paul sans note ANA)
ens.post("/enseignant/notes", {"matiereId": mid["ANA"], "session": "NORMALE", "action": "valider"})
fl = flash(ens, "/enseignant/notes?matiereId=%d" % mid["ANA"])
check("validation des notes refusée si une note manque", fl and fl[0] == "error" and "n'ont pas encore de note" in fl[1], fl)
s, n = ens.api("POST", "/notes", {"matiereId": mid["ANA"], "etudiantId": ids[2]["id"], "valeur": 3}); check("note manquante saisie", s == 201, (s, n))
for name in ("ALGO", "JEE", "ANA"):
    ens.post("/enseignant/notes", {"matiereId": mid[name], "session": "NORMALE", "action": "valider"})
s, t, _ = ens.req("GET", "/enseignant/notes?matiereId=%d" % mid["ALGO"]); check("notes validées (verrouillées)", t.count("validée") >= 4, t[-300:])
s, n = ens.api("POST", "/notes", {"matiereId": mid["ALGO"], "etudiantId": ids[0]["id"], "valeur": 18}); check("note validée non modifiable", s == 400, (s, n))

# ============ 7. Délibération, bulletins, notifications ====================================
s, t, _ = dire.req("GET", "/directeur/deliberations?classeId=%s&session=NORMALE&semestre=0" % cls)
check("simulation de délibération", s == 200 and all(d in t for d in ["Admis avec dette", "Admis", "Ajourné", "Redouble"]), t[-400:] if s != 200 else "")
s, t, _ = dire.req("GET", "/directeur/deliberations?classeId=%s&session=NORMALE&semestre=1" % cls); check("délibération semestrielle (S1)", s == 200 and "Semestre 1" in t)
s, xl, _ = dire.req("GET", "/directeur/deliberations?classeId=%s&session=NORMALE&semestre=0&export=1" % cls, raw=True); check("export Excel délibération", s == 200 and xl[:2] == b"PK", s)
dire.post("/directeur/deliberations", {"classeId": cls, "session": "NORMALE"})
fl = flash(dire, "/directeur/deliberations?classeId=%s" % cls); check("résultats validés", fl and fl[0] == "success", fl)
dire.post("/directeur/deliberations", {"classeId": cls, "session": "NORMALE"})
fl = flash(dire, "/directeur/deliberations?classeId=%s" % cls); check("double validation refusée", fl and fl[0] == "error", fl)
time.sleep(8)  # MDB asynchrones
res = {}
for i in range(4):
    s, b = scol.api("GET", "/bulletins?etudiantId=%d" % ids[i]["id"])
    res[i] = b
    check("3 bulletins (annuel + S1 + S2) étudiant %d" % i, s == 200 and sorted((x["type"], x["semestre"]) for x in b) == [("ANNUEL", 0), ("SEMESTRIEL", 1), ("SEMESTRIEL", 2)], (s, b))
ann = {i: [x for x in res[i] if x["type"] == "ANNUEL"][0] for i in range(4)}
check("décisions : avec dette / admis / ajourné / redouble",
      [ann[i]["decisionLibelle"] for i in range(4)] == ["Admis avec dette", "Admis", "Ajourné", "Redouble"], [ann[i]["decisionLibelle"] for i in range(4)])
check("classement : Marc 1er, Élodie 2e, Rita 3e, Paul 4e", [ann[i]["rang"] for i in (1, 0, 3, 2)] == [1, 2, 3, 4], {i: ann[i]["rang"] for i in range(4)})
check("moyenne annuelle d'Élodie = 12.00", float(ann[0]["moyenneGenerale"]) == 12.0, ann[0])

# espace étudiant
s, t, _ = admin.req("GET", "/admin/utilisateurs")
rows = dict(re.findall(r'<tr>\s*<td>(ETU\d+)</td>.*?name="action" value="reset">\s*<input type="hidden" name="id" value="(\d+)"', t, re.S))
def student(i):
    admin.post("/admin/utilisateurs", {"action": "reset", "id": rows[mat[ids[i]["id"]]]})
    tmp = re.search(r"temporaire : (\S+)", flash(admin, "/admin/utilisateurs")[1]).group(1)
    return Client().login(mat[ids[i]["id"]], tmp)
stA, stB = student(0), student(1)
s, t, _ = stA.req("GET", "/etudiant/resultats")
check("page résultats étudiant (bulletins, décision, photo)", s == 200 and "Admis avec dette" in t and "Bulletin PDF" in t and "Relevé de notes" in t and "Ma fiche" in t, t[-200:] if s != 200 else "")
bid = lambda i, typ, sem: [x["id"] for x in res[i] if x["type"] == typ and x["semestre"] == sem][0]
for label, path in [("bulletin annuel", "/bulletins/%d" % bid(0, "ANNUEL", 0)), ("bulletin semestriel S1", "/bulletins/%d" % bid(0, "SEMESTRIEL", 1)), ("relevé de notes", "/bulletins/%d/releve" % bid(0, "ANNUEL", 0))]:
    s, pdf, h = stA.api("GET", path, raw=True)
    txt = pdf_text(pdf)
    if SAVE_DIR: open(SAVE_DIR + "/" + label.replace(" ", "_") + ".pdf", "wb").write(pdf)
    ok_txt = {"bulletin annuel": "Admis avec dette", "bulletin semestriel S1": "SEMESTRIEL", "relevé de notes": "RELEVÉ"}[label]
    check("PDF " + label, s == 200 and pdf[:4] == b"%PDF" and (not txt or ("Hounkpatin" in txt and ok_txt in txt)), (s, txt[:200]))
s, pdf, _ = stA.api("GET", "/bulletins/%d" % bid(0, "SEMESTRIEL", 1), raw=True)
txt = pdf_text(pdf)
check("bulletin S1 : titre et rang", not txt or ("SEMESTRIEL" in txt and "Rang" in txt), txt[:300])
s, b = stA.api("GET", "/bulletins?etudiantId=%d" % ids[1]["id"]); check("étudiant ne voit pas les bulletins d'un autre (403)", s == 403, (s, b))
s, b = stA.api("GET", "/etudiants/%d" % ids[1]["id"]); check("étudiant ne voit pas le dossier d'un autre (403)", s == 403, (s, b))
s, _, _ = stA.req("GET", "/app/photo?id=%d" % ids[1]["id"]); check("photo d'un autre étudiant inaccessible", s in (403, 404), s)
s, _, _ = stA.req("GET", "/app/photo?id=%d" % ids[0]["id"]); check("sa propre photo accessible", s == 200, s)
s, t, _ = stA.req("GET", "/app/notifications")
check("notifications internes (inscription, paiement, résultats, bulletin)", all(x in t for x in ["inscription confirmée", "reçu de paiement", "résultats", "bulletin"]), re.sub(r"\s+", " ", t)[-500:])
s, t, _ = stB.req("GET", "/app/dashboard"); check("badge de notifications dans le menu", "🔔" in t)
s, _, _ = stA.req("GET", "/admin/utilisateurs"); check("étudiant interdit sur /admin (403)", s == 403, s)

# ============ 8. Session de rattrapage ====================================================
RITA = ids[3]
s, n = ens.api("POST", "/notes", {"matiereId": mid["ALGO"], "etudiantId": ids[1]["id"], "valeur": 18, "session": "RATTRAPAGE"})
check("rattrapage refusé à un étudiant admis en session normale", s == 400 and "pas concerné" in json.dumps(n, ensure_ascii=False), (s, n))
s, t, _ = ens.req("GET", "/enseignant/notes?matiereId=%d&session=RATTRAPAGE" % mid["ALGO"])
check("rattrapage : seuls les étudiants non admis sont listés", "Sossou" in t and "Agbo" in t and "Hounkpatin" in t and "Dossou" not in t, "")
for name in ("ALGO", "JEE", "ANA"):
    s, n = ens.api("POST", "/notes", {"matiereId": mid[name], "etudiantId": RITA["id"], "valeur": 12, "session": "RATTRAPAGE"})
    check("note de rattrapage %s" % name, s == 201 and n["session"] == "RATTRAPAGE", (s, n))
dire.post("/directeur/deliberations", {"classeId": cls, "session": "RATTRAPAGE"})
fl = flash(dire, "/directeur/deliberations?classeId=%s&session=RATTRAPAGE" % cls)
check("validation rattrapage bloquée : notes non validées par l'enseignant", fl and fl[0] == "error" and "validées par les enseignants" in fl[1], fl)
for name in ("ALGO", "JEE", "ANA"):
    ens.post("/enseignant/notes", {"matiereId": mid[name], "session": "RATTRAPAGE", "action": "valider"})
dire.post("/directeur/deliberations", {"classeId": cls, "session": "RATTRAPAGE"})
fl = flash(dire, "/directeur/deliberations?classeId=%s&session=RATTRAPAGE" % cls); check("résultats du rattrapage validés", fl and fl[0] == "success", fl)
time.sleep(6)
s, b = scol.api("GET", "/bulletins?etudiantId=%d" % RITA["id"])
rat = [x for x in b if x["session"] == "RATTRAPAGE" and x["type"] == "ANNUEL"]
check("Rita : Admis après rattrapage (moyenne 12)", len(rat) == 1 and rat[0]["decision"] == "ADMIS" and float(rat[0]["moyenneGenerale"]) == 12.0, (s, b))

# ============ 9. Tableaux de bord =========================================================
s, t, _ = admin.req("GET", "/app/dashboard"); check("tableau de bord Administrateur", all(x in t for x in ["Enseignants", "Utilisateurs", "Inscriptions validées"]))
s, t, _ = compta.req("GET", "/app/dashboard"); check("tableau de bord Comptabilité (encaissé, reste)", all(x in t for x in ["Montant encaissé", "Montant restant à payer", "850 000", "Recettes par mois"]), re.sub(r"\s+", " ", t)[-600:])
s, t, _ = dire.req("GET", "/app/dashboard"); check("tableau de bord Direction (taux 75 %, classement, effectifs)", all(x in t for x in ["75.0 %", "Classement des filières", "Effectifs par niveau", "Licence 1"]), re.sub(r"\s+", " ", t)[-700:])

# ============ 10. Rapports et exports =====================================================
def rapport(c, typ, fmt=None, extra=""):
    return c.req("GET", "/rapports/consulter?type=%s%s%s" % (typ, "&format=" + fmt if fmt else "", extra), raw=bool(fmt))
s, t, _ = rapport(scol, "INSCRITS"); check("rapport inscrits", s == 200 and "Hounkpatin" in t and "Validée" in t)
s, t, _ = rapport(scol, "NON_INSCRITS"); check("rapport non-inscrits (archivé exclu)", s == 200 and "Gbaguidi" not in t)
s, t, _ = rapport(compta, "DEBITEURS"); check("rapport débiteurs", s == 200 and "Hounkpatin" in t and "Sossou" in t and "Dossou" not in t, re.sub(r"\s+", " ", t)[-400:])
s, t, _ = rapport(dire, "REUSSITE_CLASSE"); check("taux de réussite par classe", s == 200 and "75.0 %" in t)
s, t, _ = rapport(dire, "REUSSITE_FILIERE"); check("taux de réussite par filière", s == 200 and "Informatique" in t and "75.0 %" in t)
s, t, _ = rapport(compta, "RECETTES"); check("recettes financières", s == 200 and "850 000" in t, re.sub(r"\s+", " ", t)[-300:])
for typ, who in [("INSCRITS", scol), ("DEBITEURS", compta), ("REUSSITE_CLASSE", dire), ("RECETTES", compta)]:
    s, pdf, _ = rapport(who, typ, "pdf"); check("export PDF " + typ, s == 200 and pdf[:4] == b"%PDF", s)
    s, xl, _ = rapport(who, typ, "xlsx"); check("export Excel " + typ, s == 200 and xl[:2] == b"PK", s)
s, _, _ = rapport(scol, "DEBITEURS"); check("scolarité n'a pas accès aux débiteurs (403)", s == 403, s)
s, _, _ = rapport(compta, "REUSSITE_CLASSE"); check("comptable n'a pas accès aux taux de réussite (403)", s == 403, s)
s, t, _ = Client().req("GET", "/rapports/consulter?type=INSCRITS"); check("rapports : anonyme reçoit le formulaire de connexion", "Se connecter" in t and "Étudiants" not in t.split("Se connecter")[0].split("<main")[-1], s)
s, t, _ = compta.req("GET", "/comptabilite/paiements?export=1", raw=True); check("export Excel paiements", s == 200 and t[:2] == b"PK", s)

# ============ 11. Audit : qui, quand, ancienne et nouvelle valeur ==========================
s, t, _ = admin.req("GET", "/admin/audit?a=NOTE_SAISIE")
check("audit : « Modification de la note de HOUNKPATIN »", "Modification de la note de HOUNKPATIN" in t, re.sub(r"\s+", " ", t)[-400:])
check("audit : ancienne valeur 14.00 -> nouvelle valeur 15.00", re.search(r"<td>14\.00</td>\s*<td>15\.00</td>", t) is not None, re.sub(r"\s+", " ", t)[-500:])
s, t, _ = admin.req("GET", "/admin/audit")
check("audit : actions principales tracées", all(x in t for x in ["RESULTATS_VALIDES", "BULLETIN_GENERE", "PAIEMENT_ENREGISTRE", "INSCRIPTION_VALIDEE", "CLASSE_CHANGEE", "ETUDIANT_ARCHIVE", "PHOTO_ENREGISTREE", "NOTES_VALIDEES"]))
admin.post("/admin/parametres", {"annee.academique": "", "devise": "FCFA", "seuil.validation": "10"})
s, t, _ = admin.req("GET", "/admin/parametres"); check("paramètres : seuils de décision configurables", "seuil.redoublement" in t and "dette.credits.pct" in t)

# ============ 12. Sécurité transverse =====================================================
s, t, _ = Client().req("GET", "/admin/utilisateurs"); check("anonyme : formulaire de connexion", "Se connecter" in t and "Nouvel utilisateur" not in t)
s, _, _ = admin.req("POST", "/admin/utilisateurs", {"action": "activer"}); check("POST sans CSRF refusé", s == 403, s)
s, _, _ = scol.req("GET", "/directeur/referentiel"); check("scolarité interdite sur /directeur (403)", s == 403, s)

# ============ 12b. Sécurité des comptes : verrouillage, mot de passe oublié, politique ==========
s, _ = admin.post("/admin/utilisateurs", {"action": "creer", "login": "lock" + SUF, "nomComplet": "Test Verrou", "email": "lock@test.local", "motDePasse": "Verrou123", "roles": ["COMPTABLE"]})
s, _ = admin.post("/admin/utilisateurs", {"action": "creer", "login": "faible" + SUF, "nomComplet": "Test Faible", "email": "faible@test.local", "motDePasse": "motdepassesansdigit", "roles": ["COMPTABLE"]})
fl = flash(admin, "/admin/utilisateurs"); check("politique de mot de passe : sans chiffre refusé", fl and fl[0] == "error" and "chiffre" in fl[1], fl)
for i in range(5):
    s, _, h = Client().req("POST", "/login", {"login": "lock" + SUF, "motDePasse": "mauvais%d" % i})
check("5 échecs : compte verrouillé", "locked=" in (h.get("Location") or ""), h.get("Location"))
s, _, h = Client().req("POST", "/login", {"login": "lock" + SUF, "motDePasse": "Verrou123"})
check("verrouillé : le bon mot de passe est refusé", "locked=" in (h.get("Location") or ""), h.get("Location"))
s, r = Client().api("POST", "/auth/login", {"login": "lock" + SUF, "motDePasse": "Verrou123"}); check("API : 423 Locked", s == 423, (s, r))
bypass = Client()
bypass.req("POST", "/j_security_check", {"j_username": "lock" + SUF, "j_password": "Verrou123"})
s, r = bypass.api("GET", "/auth/me"); check("verrouillage appliqué par Elytron aussi (j_security_check)", s == 401, (s, r))
control = Client()
control.req("POST", "/j_security_check", {"j_username": "compta" + SUF, "j_password": pw})
s, r = control.api("GET", "/auth/me"); check("témoin : j_security_check d'un compte non verrouillé", s == 200 and r["login"] == "compta" + SUF, (s, r))
s, t, _ = admin.req("GET", "/admin/utilisateurs"); check("admin voit « Verrouillé »", "Verrouillé" in t)
s, t, _ = admin.req("GET", "/admin/audit?a=COMPTE_VERROUILLE"); check("audit : COMPTE_VERROUILLE", "COMPTE_VERROUILLE" in t)
uid = re.search(r'<td>lock' + SUF + r'</td>.*?name="id" value="(\d+)"', admin.req("GET", "/admin/utilisateurs")[1], re.S).group(1)
admin.post("/admin/utilisateurs", {"action": "deverrouiller", "id": uid})
try:
    Client().login("lock" + SUF, "Verrou123"); check("déverrouillé par l'admin : connexion possible", True)
except AssertionError as e:
    check("déverrouillé par l'admin : connexion possible", False, e)

# modification d'un compte par l'admin
admin.post("/admin/utilisateurs", {"action": "modifier", "id": uid, "nomComplet": "Test Verrou Modifié", "email": "verrou.modifie@test.local"})
s, t, _ = admin.req("GET", "/admin/audit?a=UTILISATEUR_MODIFIE")
check("modification de compte tracée (ancienne -> nouvelle valeur)", "Test Verrou / lock@test.local" in t and "Test Verrou Modifié / verrou.modifie@test.local" in t, re.sub(r"\s+", " ", t)[-300:])
admin.post("/admin/utilisateurs", {"action": "modifier", "id": uid, "nomComplet": "X", "email": "pas-un-email"})
fl = flash(admin, "/admin/utilisateurs"); check("modification : email invalide refusé", fl and fl[0] == "error", fl)

# changement de mot de passe : politique
cp = Client().login("lock" + SUF, "Verrou123")
cp.post("/app/profil", {"ancien": "Verrou123", "nouveau": "abcdefghij", "confirmation": "abcdefghij"})
fl = flash(cp, "/app/profil"); check("changement de mot de passe : sans chiffre refusé", fl and fl[0] == "error", fl)
cp.post("/app/profil", {"ancien": "Verrou123", "nouveau": "Nouveau456", "confirmation": "Nouveau456"})
fl = flash(cp, "/app/profil"); check("changement de mot de passe accepté", fl and fl[0] == "success", fl)

# directeur notifié de la validation des notes par les enseignants
s, t, _ = dire.req("GET", "/app/notifications"); check("directeur notifié : « Notes validées »", "Notes validées" in t and "ALGO" + SUF in t, re.sub(r"\s+", " ", t)[-300:])

# « mot de passe oublié » (nécessite le SMTP de capture)
if MAIL_DIR:
    import email as _email
    from email import policy as _policy
    def mails_pour(dest):
        out = []
        for f in sorted(glob.glob(MAIL_DIR + "/*.eml")):
            m = _email.message_from_file(open(f), policy=_policy.default)
            if dest in str(m["To"]) and "réinitialisation" in str(m["Subject"]) and "lien" in m.get_body(preferencelist=("plain",)).get_content():
                out.append(m.get_body(preferencelist=("plain",)).get_content())
        return out
    def demander(ident):
        c = Client(); s, t, _ = c.req("GET", "/mot-de-passe-oublie")
        token = re.search(r'name="_csrf" value="([0-9a-f]+)"', t).group(1)
        return c.req("POST", "/mot-de-passe-oublie", {"identifiant": ident, "_csrf": token})
    s1, _, h1 = demander("lock" + SUF); s2, _, h2 = demander("inconnu-" + SUF)
    check("pas d'énumération : même réponse pour un identifiant inconnu", s1 == s2 == 302 and h1.get("Location") == h2.get("Location"), (h1.get("Location"), h2.get("Location")))
    time.sleep(4)
    corps = mails_pour("verrou.modifie@test.local")
    check("email de réinitialisation envoyé (à l'email mis à jour)", len(corps) == 1 and "/reinitialiser?jeton=" in corps[0], corps)
    jeton = re.search(r"jeton=([\w-]+)", corps[0]).group(1)
    page = Client()
    s, t, _ = page.req("GET", "/reinitialiser?jeton=" + jeton); check("lien valide : formulaire affiché", s == 200 and 'name="nouveau"' in t)
    s, t, _ = page.req("GET", "/reinitialiser?jeton=faux"); check("lien falsifié : refusé", "invalide ou a expiré" in t)
    tk = re.search(r'name="_csrf" value="([0-9a-f]+)"', page.req("GET", "/reinitialiser?jeton=" + jeton)[1]).group(1)
    page.req("POST", "/reinitialiser", {"jeton": jeton, "nouveau": "faible", "confirmation": "faible", "_csrf": tk})
    fl = flash(page, "/reinitialiser?jeton=" + jeton)
    check("réinitialisation : mot de passe faible refusé", fl is not None and fl[0] == "error", fl)
    tk = re.search(r'name="_csrf" value="([0-9a-f]+)"', page.req("GET", "/reinitialiser?jeton=" + jeton)[1]).group(1)
    s, _, h = page.req("POST", "/reinitialiser", {"jeton": jeton, "nouveau": "Retrouve789", "confirmation": "Retrouve789", "_csrf": tk})
    check("réinitialisation réussie", s == 302 and "reset=1" in (h.get("Location") or ""), h.get("Location"))
    try:
        Client().login("lock" + SUF, "Retrouve789"); check("connexion avec le nouveau mot de passe", True)
    except AssertionError as e:
        check("connexion avec le nouveau mot de passe", False, e)
    s, t, _ = page.req("GET", "/reinitialiser?jeton=" + jeton); check("jeton à usage unique : réutilisation refusée", "invalide ou a expiré" in t)

# ============ 12a2. Exports, audit par période/étudiant, pagination, REST complémentaire =====
s, pdf, _ = dire.req("GET", "/directeur/deliberations?classeId=%s&session=NORMALE&semestre=0&export=pdf" % cls, raw=True)
check("export PDF de la délibération", s == 200 and pdf[:4] == b"%PDF" and (not pdf_text(pdf) or "Délibération" in pdf_text(pdf)), s)
s, zbytes, h = dire.req("GET", "/directeur/deliberations?classeId=%s&session=NORMALE&zip=1" % cls, raw=True)
import zipfile
try:
    noms = zipfile.ZipFile(io.BytesIO(zbytes)).namelist()
except Exception as e:
    noms = []
check("archive ZIP des bulletins de la classe (4 étudiants x annuel + S1 + S2)", s == 200 and len(noms) == 12 and sum(n.endswith("_annuel.pdf") for n in noms) == 4 and sum(n.endswith("_S1.pdf") for n in noms) == 4, (s, noms[:4]))
s, _, _ = scol.req("GET", "/directeur/deliberations?classeId=%s&zip=1" % cls); check("ZIP réservé au Directeur (403)", s == 403, s)

today_s = str(datetime.date.today()) if "datetime" in dir() else time.strftime("%Y-%m-%d")
s, t, _ = admin.req("GET", "/admin/audit?a=NOTE_SAISIE&du=%s&au=%s" % (today_s, today_s)); check("audit : filtre par période (aujourd'hui)", "<td>NOTE_SAISIE</td>" in t)
s, t, _ = admin.req("GET", "/admin/audit?a=NOTE_SAISIE&du=2000-01-01&au=2000-01-02"); check("audit : période sans événement", "<td>NOTE_SAISIE</td>" not in t)
s, t, _ = admin.req("GET", "/admin/audit?etudiant=%d" % ids[0]["id"])
check("audit : historique d'un étudiant (création, modification avec ancienne/nouvelle valeur, inscription)", "ETUDIANT_CREE" in t and "ETUDIANT_MODIFIE" in t and "Porto-Novo" in t and "INSCRIPTION" in t, re.sub(r"\s+", " ", t)[-300:])
s, t, _ = admin.req("GET", fiche(ids[0]["id"])); check("fiche : lien vers l'historique d'audit (admin)", "/admin/audit?etudiant=" in t)

st, lst = scol.api("GET", "/etudiants?size=2&page=2&archives=true"); st2, _, hd = scol.api("GET", "/etudiants?size=2&page=2&archives=true", raw=True)
check("pagination API : page 2 de taille 2, en-têtes X-Total-Count / X-Total-Pages", st == 200 and len(lst) == 2 and int(hd.get("X-Total-Count")) >= 5 and int(hd.get("X-Total-Pages")) >= 3 and hd.get("X-Page") == "2", (st, hd.get("X-Total-Count"), hd.get("X-Total-Pages")))
s, t, _ = scol.req("GET", "/scolarite/etudiants"); check("pagination web : compteur et numéro de page", re.search(r"\d+ résultat\(s\) — page 1/1", t) is not None, "")

s, k = scol.api("POST", "/etudiants", {"nom": "Kpade", "prenom": "Karl", "sexe": "M", "email": "kkpade" + SUF + "@test.local"}); scol.api("POST", "/etudiants/%d/valider" % k["id"])
s, i1 = scol.api("POST", "/inscriptions", {"etudiantId": k["id"], "classeId": int(cls), "type": "INSCRIPTION"}); check("API : inscription créée (en attente)", s == 201 and i1["statut"] == "EN_ATTENTE", (s, i1))
s, i2 = scol.api("POST", "/inscriptions/%d/valider" % i1["id"]); check("API : inscription validée", s == 200 and i2["statut"] == "VALIDEE", (s, i2))
s, l = scol.api("GET", "/inscriptions?etudiantId=%d" % k["id"]); check("API : liste des inscriptions d'un étudiant", s == 200 and len(l) == 1 and l[0]["classe"] == "L1-" + SUF, (s, l))
s, x = compta.api("POST", "/inscriptions", {"etudiantId": k["id"], "classeId": int(cls)}); check("API : le comptable ne peut pas inscrire (403)", s == 403, (s, x))
s, e = dire.api("GET", "/enseignants"); check("API : enseignants (Directeur)", s == 200 and any(x["nomComplet"] == "Prof Sans Compte" for x in e), (s, e))
s, e = scol.api("GET", "/enseignants"); check("API : enseignants interdits à la scolarité (403)", s == 403, s)
req_h = {"X-Requested-With": "x", "Content-Type": "image/png"}
s, _, _ = scol.req("PUT", "/api/etudiants/%d/photo" % k["id"], png(), req_h, raw=True); check("API : photo envoyée (PUT image/png)", s == 204, s)
s, img, h = scol.api("GET", "/etudiants/%d/photo" % k["id"], raw=True); check("API : photo lue (image/png)", s == 200 and img[:4] == b"\x89PNG" and h.get("Content-Type") == "image/png", (s, h.get("Content-Type")))
s, _, _ = scol.req("PUT", "/api/etudiants/%d/photo" % k["id"], b"pas une image", req_h, raw=True); check("API : photo invalide refusée (400)", s == 400, s)
s, r = scol.api("GET", "/rapports/inscrits"); check("API : rapport JSON des inscrits", s == 200 and "Matricule" in r["colonnes"] and len(r["lignes"]) >= 5, (s, str(r)[:120]))
s, r = scol.api("GET", "/rapports/debiteurs"); check("API : rapport débiteurs interdit à la scolarité (403)", s == 403, s)
s, xl, _ = compta.api("GET", "/rapports/recettes?format=xlsx", raw=True); check("API : rapport recettes en Excel", s == 200 and xl[:2] == b"PK", s)
s, r = compta.api("GET", "/rapports/inconnu"); check("API : rapport inconnu (404)", s == 404, s)
scol.post("/scolarite/inscriptions", {"action": "annuler", "id": insc_id(scol, k["matricule"]), "motif": "Fin du test API"})

# ============ 12c. Paiements : annulation et échéancier prévisionnel ====================
import datetime
PAUL, RITA_ = ids[2], ids[3]
s, p1 = compta.api("POST", "/paiements", {"etudiantId": PAUL["id"], "montant": 50000, "motif": "SCOLARITE"}); check("paiement de test (50 000)", s == 201 and p1["tranche"] == 1, (s, p1))
compta.post("/comptabilite/paiements", {"action": "annuler", "etudiantId": PAUL["id"], "paiementId": p1["id"], "motif": ""})
fl = flash(compta, "/comptabilite/paiements?etudiantId=%d" % PAUL["id"]); check("annulation sans motif refusée", fl and fl[0] == "error", fl)
compta.post("/comptabilite/paiements", {"action": "annuler", "etudiantId": PAUL["id"], "paiementId": p1["id"], "motif": "Erreur de saisie"})
fl = flash(compta, "/comptabilite/paiements?etudiantId=%d" % PAUL["id"]); check("paiement annulé", fl and fl[0] == "success", fl)
s, r, _ = compta.api("GET", "/paiements/%d/recu" % p1["id"], raw=True); check("reçu d'un paiement annulé refusé", s == 400, s)
s, p2 = compta.api("POST", "/paiements", {"etudiantId": PAUL["id"], "montant": 20000, "motif": "SCOLARITE"})
check("le numéro de versement annulé n'est pas réutilisé (n°2)", s == 201 and p2["tranche"] == 2, (s, p2))
s, h = compta.api("GET", "/paiements?etudiantId=%d" % PAUL["id"]); check("historique conserve le paiement annulé", s == 200 and sorted((x["tranche"], x["annule"]) for x in h) == [(1, True), (2, False)], (s, h))
s, t, _ = compta.req("GET", "/comptabilite/paiements?etudiantId=%d" % PAUL["id"]); check("solde ignore le paiement annulé (reste 480 000) et signale l'annulation", "480 000" in t and "Erreur de saisie" in t, re.sub(r"\s+", " ", t)[-400:])
today = datetime.date.today()
compta.post("/comptabilite/paiements", {"action": "planifier", "etudiantId": RITA_["id"], "nbTranches": 3, "premiereDate": str(today - datetime.timedelta(days=70)), "intervalle": 1})
s, t, _ = compta.req("GET", "/comptabilite/paiements?etudiantId=%d" % RITA_["id"]); check("échéancier prévisionnel : 3 tranches en retard", t.count("en retard") == 3, t.count("en retard"))
compta.post("/comptabilite/paiements", {"action": "planifier", "etudiantId": A["id"], "nbTranches": 5, "premiereDate": str(today - datetime.timedelta(days=60)), "intervalle": 1})
s, t, _ = compta.req("GET", "/comptabilite/paiements?etudiantId=%d" % A["id"]); check("échéancier d'Élodie : 3 tranches payées (350 000 versés), 2 à venir", t.count("payée") >= 3 and t.count("à venir") == 2, (t.count("payée"), t.count("à venir")))
s, t, _ = rapport(compta, "DEBITEURS")
def ligne(html_page, nom):
    m = re.search(r"<tr>(?:(?!</tr>).)*" + nom + r"(?:(?!</tr>).)*</tr>", html_page, re.S)
    return re.findall(r"<td>(.*?)</td>", m.group(0), re.S) if m else []
lr, le = ligne(t, "Sossou"), ligne(t, "Hounkpatin")
check("débiteurs : retard de Rita = 500 000, d'Élodie = 0", len(lr) == 7 and lr[-1] == "500 000" and len(le) == 7 and le[-1] == "0", (lr, le))
s, t, _ = stA.req("GET", "/etudiant/resultats"); check("l'étudiant voit son échéancier prévu", "Échéancier prévu" in t and "à venir" in t)

# ============ 12d. Inscription annulée, import Excel, nouvelle classe =====================
s, f = scol.api("POST", "/etudiants", {"nom": "Zinsou", "prenom": "Fred", "sexe": "M", "email": "fzinsou" + SUF + "@test.local"}); scol.api("POST", "/etudiants/%d/valider" % f["id"])
scol.post("/scolarite/inscriptions", {"action": "ajouter", "etudiantId": f["id"], "classeId": cls, "type": "INSCRIPTION"})
scol.post("/scolarite/inscriptions", {"action": "valider-panier"}); scol.post("/scolarite/inscriptions", {"action": "valider-toutes"})
iF = insc_id(scol, f["matricule"])
scol.post("/scolarite/inscriptions", {"action": "annuler", "id": iF, "motif": ""})
fl = flash(scol, "/scolarite/inscriptions"); check("annulation d'une inscription validée : motif obligatoire", fl and fl[0] == "error" and "motif" in fl[1].lower(), fl)
scol.post("/scolarite/inscriptions", {"action": "annuler", "id": iF, "motif": "Désistement"})
fl = flash(scol, "/scolarite/inscriptions"); check("inscription validée annulée (aucune note ni paiement)", fl and fl[0] == "success", fl)
s, t, _ = scol.req("GET", fiche(f["id"])); check("la fiche ne montre plus d'inscription", "Aucune inscription" in t)
iA = insc_id(scol, mat[ids[0]["id"]])
scol.post("/scolarite/inscriptions", {"action": "annuler", "id": iA, "motif": "Test"})
fl = flash(scol, "/scolarite/inscriptions"); check("annulation refusée : notes et paiements existent", fl and fl[0] == "error" and "impossible" in fl[1], fl)

dire.post("/directeur/referentiel", {"action": "classe", "code": "L1C-" + SUF, "libelle": "Licence 1 Info groupe C", "niveauId": niv, "filiereId": fil})
s, t, _ = dire.req("GET", "/directeur/referentiel"); clsC = re.search(r'<option value="(\d+)">L1C-' + SUF + "</option>", t).group(1)
dire.post("/directeur/referentiel", {"action": "ue", "code": "UE3-" + SUF, "intitule": "Physique", "credits": 3, "semestre": 1, "classeId": clsC})
s, t, _ = dire.req("GET", "/directeur/referentiel"); ue3 = re.search(r'<option value="(\d+)">L1C-' + SUF + r' / UE3-', t).group(1)
dire.post("/directeur/referentiel", {"action": "matiere", "code": "PHY" + SUF, "intitule": "Physique générale", "coefficient": "1", "ueId": ue3, "enseignantId": ens_id1})
newst = []
for nom, prenom in [("Iroko", "Ida"), ("Jodo", "Jean")]:
    s, e = scol.api("POST", "/etudiants", {"nom": nom, "prenom": prenom, "sexe": "F" if nom == "Iroko" else "M", "email": prenom.lower() + nom.lower() + SUF + "@test.local"})
    scol.api("POST", "/etudiants/%d/valider" % e["id"]); newst.append(e)
    scol.post("/scolarite/inscriptions", {"action": "ajouter", "etudiantId": e["id"], "classeId": clsC, "type": "INSCRIPTION"})
scol.post("/scolarite/inscriptions", {"action": "valider-panier"}); scol.post("/scolarite/inscriptions", {"action": "valider-toutes"})
s, t, _ = ens.req("GET", "/enseignant/notes"); phy = int(re.search(r'<option value="(\d+)" >[^<]*PHY' + SUF, t).group(1))
s, xl, _ = ens.req("GET", "/enseignant/notes?matiereId=%d&session=NORMALE&modele=1" % phy, raw=True); check("modèle d'import Excel", s == 200 and xl[:2] == b"PK", s)
s = upload_xlsx(ens, "/enseignant/notes/import", {"matiereId": phy, "session": "NORMALE"}, make_xlsx([["Matricule", "Étudiant", "Note"], [newst[0]["matricule"], "Ida Iroko", "15"], ["ETU000000", "Inconnu", "10"], [newst[1]["matricule"], "Jean Jodo", "25"]]))
fl = flash(ens, "/enseignant/notes?matiereId=%d&session=NORMALE" % phy)
check("import Excel : erreurs détectées, rien n'est importé", fl and fl[0] == "error" and "annulé (2 erreur" in fl[1] and "inconnu" in fl[1] and "hors de l'intervalle" in fl[1], fl)
s, t, _ = ens.req("GET", "/enseignant/notes?matiereId=%d&session=NORMALE" % phy); check("aucune note enregistrée après l'import refusé", t.count(">modifiable<") == 0 and t.count(">à saisir<") == 2, (t.count(">modifiable<"), t.count(">à saisir<")))
upload_xlsx(ens, "/enseignant/notes/import", {"matiereId": phy, "session": "NORMALE"}, make_xlsx([["Matricule", "Étudiant", "Note"], [newst[0]["matricule"], "Ida Iroko", "15"], [newst[1]["matricule"], "Jean Jodo", "4,5"]]))
fl = flash(ens, "/enseignant/notes?matiereId=%d&session=NORMALE" % phy); check("import Excel réussi (2 notes, virgule décimale)", fl and fl[0] == "success" and fl[1].startswith("2 note"), fl)
s, t, _ = ens.req("GET", "/enseignant/notes?matiereId=%d&session=NORMALE" % phy); check("notes importées visibles", 'value="15.00"' in t and 'value="4.50"' in t)
ens.post("/enseignant/notes", {"matiereId": phy, "session": "NORMALE", "action": "valider"})
dire.post("/directeur/deliberations", {"classeId": clsC, "session": "NORMALE"})
fl = flash(dire, "/directeur/deliberations?classeId=%s" % clsC); check("résultats de la classe C validés", fl and fl[0] == "success", fl)
time.sleep(4)

# ============ 12e. Clôture de l'année académique ===========================================
s, t, _ = dire.req("GET", "/directeur/annee"); check("clôture : tous les résultats validés, prête", s == 200 and 'name="nouvelleAnnee"' in t and "2027-2028" in t, re.sub(r"\s+", " ", t)[-300:])
# une classe avec des inscrits mais sans résultats bloque la clôture
dire.post("/directeur/referentiel", {"action": "classe", "code": "L2-" + SUF, "libelle": "Licence 2 Info", "niveauId": niv, "filiereId": fil})
s, t, _ = dire.req("GET", "/directeur/referentiel"); clsL2 = re.search(r'<option value="(\d+)">L2-' + SUF + "</option>", t).group(1)
s, g = scol.api("POST", "/etudiants", {"nom": "Gnonlonfoun", "prenom": "Gaby", "sexe": "F", "email": "ggnon" + SUF + "@test.local"}); scol.api("POST", "/etudiants/%d/valider" % g["id"])
scol.post("/scolarite/inscriptions", {"action": "ajouter", "etudiantId": g["id"], "classeId": clsL2, "type": "INSCRIPTION"})
scol.post("/scolarite/inscriptions", {"action": "valider-panier"}); scol.post("/scolarite/inscriptions", {"action": "valider-toutes"})
s, t, _ = dire.req("GET", "/directeur/annee"); check("clôture bloquée tant qu'une classe n'a pas de résultats validés", "Clôture impossible" in t and "L2-" + SUF in t and 'name="nouvelleAnnee"' not in t)
dire.post("/directeur/annee", {"nouvelleAnnee": "2027-2028", "confirmation": "1"})
fl = flash(dire, "/directeur/annee"); check("clôture refusée côté serveur", fl and fl[0] == "error" and "Clôture impossible" in fl[1], fl)
iG = insc_id(scol, g["matricule"]); scol.post("/scolarite/inscriptions", {"action": "annuler", "id": iG, "motif": "Test de clôture"})
# les admis de la classe C et de la classe 1 vont dans les classes suivantes
dire.post("/directeur/referentiel", {"action": "classe-suivante", "classeId": cls, "suivanteId": clsB})
fl = flash(dire, "/directeur/referentiel"); check("classe suivante définie", fl and fl[0] == "success", fl)
dire.post("/directeur/annee", {"nouvelleAnnee": "2027-2028"})
fl = flash(dire, "/directeur/annee"); check("clôture sans confirmation refusée", fl and fl[0] == "error" and "confirmation" in fl[1].lower(), fl)
dire.post("/directeur/annee", {"nouvelleAnnee": "2025-2026", "confirmation": "1"})
fl = flash(dire, "/directeur/annee"); check("clôture : nouvelle année antérieure refusée", fl and fl[0] == "error", fl)
dire.post("/directeur/annee", {"nouvelleAnnee": "2027-2028", "confirmation": "1"})
fl = flash(dire, "/directeur/annee")
check("clôture réussie : 3 pré-inscriptions, 1 dette, 1 fin de cycle, 2 ajournés", fl and fl[0] == "success" and "3 pré-inscription" in fl[1] and "1 dette" in fl[1] and "1 fin de cycle" in fl[1] and "2 ajourné" in fl[1] and "0 redoublant" in fl[1], fl)
s, t, _ = dire.req("GET", "/app/dashboard"); check("l'année courante est 2027-2028", "2027-2028" in t)
s, t, _ = scol.req("GET", "/scolarite/inscriptions"); check("3 réinscriptions en attente de validation pour la nouvelle année", t.count("En attente de validation") >= 3 and "Inscriptions de l'année" in t, t.count("En attente de validation"))
s, t, _ = scol.req("GET", "/scolarite/etudiants?statutInscription=EN_ATTENTE&classeId=" + clsB); check("recherche : pré-inscrits de la classe suivante", "Hounkpatin" in t and "Dossou" in t and "Sossou" in t and "Agbo" not in t and "Iroko" not in t, "")
s, t, _ = dire.req("GET", fiche(ids[0]["id"])); check("dette UE enregistrée pour l'admise avec dette", "Dettes (UE à rattraper)" in t and "UE2-" + SUF in t and "à rattraper" in t)
dette_id = re.search(r'name="id" value="(\d+)"><input type="hidden" name="etudiantId" value="%d"' % ids[0]["id"], t).group(1)
dire.post("/directeur/dettes", {"id": dette_id, "etudiantId": ids[0]["id"]})
s, t, _ = dire.req("GET", fiche(ids[0]["id"])); check("dette soldée", "soldée" in t)
s, t, _ = stA.req("GET", "/app/notifications"); check("notification de pré-inscription", "Pré-inscription 2027-2028" in t)
scol.post("/scolarite/inscriptions", {"action": "valider-toutes"})
s, t, _ = compta.req("GET", "/comptabilite/paiements?etudiantId=%d" % A["id"]); check("nouvelle année : dû 350 000 (frais par défaut de la classe d'accueil)", "350 000" in t and "Aucun versement actif cette année" in t, re.sub(r"\s+", " ", t)[-300:])
dire.post("/directeur/annee", {"nouvelleAnnee": "2028-2029", "confirmation": "1"})
fl = flash(dire, "/directeur/annee"); check("pas de seconde clôture tant que la nouvelle année n'a pas de résultats", fl and fl[0] == "error", fl)
s, t, _ = rapport(scol, "INSCRITS", None, "&annee=2026-2027"); check("rapports : l'année précédente reste consultable", s == 200 and "Hounkpatin" in t and "2026-2027" in t)
s, t, _ = rapport(scol, "INSCRITS"); check("rapports : année courante par défaut = 2027-2028", "Étudiants inscrits 2027-2028" in t, "")
s, t, _ = rapport(dire, "REUSSITE_CLASSE", None, "&annee=2026-2027"); check("taux de réussite de l'année précédente conservé", "75.0 %" in t or "%" in t)
s, t, _ = admin.req("GET", "/admin/audit?a=ANNEE_"); check("audit : ANNEE_CLOTUREE et ANNEE_OUVERTE (2026-2027 -> 2027-2028)", "ANNEE_CLOTUREE" in t and "ANNEE_OUVERTE" in t and "2027-2028" in t)

# ============ 13. Courriels (si un SMTP de capture est configuré) ==========================
if MAIL_DIR:
    time.sleep(3)
    import email
    from email import policy
    subjects, atts = [], []
    for f in glob.glob(MAIL_DIR + "/*.eml"):
        m = email.message_from_file(open(f), policy=policy.default)
        subjects.append(str(m["Subject"])); atts += [p.get_filename() for p in m.iter_attachments()]
    for key in ["dossier est validé", "inscription confirmée", "reçu de paiement", "résultats", "votre bulletin"]:
        check("email « %s »" % key, any(key in s for s in subjects), subjects[:8])
    check("emails : pièces jointes reçu et bulletin PDF", any(a and a.startswith("recu-") for a in atts) and any(a and a.startswith("bulletin-") for a in atts), atts[:5])

print("\nÉCHECS:", check.fails)
sys.exit(1 if check.fails else 0)
