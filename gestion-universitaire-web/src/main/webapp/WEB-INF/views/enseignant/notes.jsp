<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <c:choose>
    <c:when test="${empty matieres}"><p class="muted">Aucune matière ne vous est affectée pour le moment.</p></c:when>
    <c:otherwise>
      <form method="get" action="${ctx}/enseignant/notes" class="form-row">
        <label>Matière
          <select name="matiereId" required>
            <option value="">— choisir —</option>
            <c:forEach var="m" items="${matieres}"><option value="${m.id}" ${matiereId == m.id ? 'selected' : ''}><c:out value="${m.ue.classe.code}"/> · <c:out value="${m.code}"/> — <c:out value="${m.intitule}"/> (coef <c:out value="${m.coefficient}"/>)</option></c:forEach>
          </select>
        </label>
        <label>Session
          <select name="session"><c:forEach var="s" items="${sessions}"><option value="${s}" ${session == s ? 'selected' : ''}>${s.libelle}</option></c:forEach></select>
        </label>
        <button type="submit">Afficher la classe</button>
      </form>
    </c:otherwise>
  </c:choose>
</div>
<c:if test="${not empty matiereId}">
  <div class="card">
    <h2>${session.libelle}</h2>
    <c:choose>
      <c:when test="${empty etudiants}"><p class="muted">Aucun étudiant avec une inscription validée dans cette classe pour l'année courante.</p></c:when>
      <c:otherwise>
        <form method="post" action="${ctx}/enseignant/notes">
          <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="matiereId" value="${matiereId}"><input type="hidden" name="session" value="${session}">
          <table>
            <tr><th>Matricule</th><th>Étudiant</th><th>Note /20</th><th>État</th><th>Saisie par</th></tr>
            <c:forEach var="e" items="${etudiants}">
              <tr>
                <td><c:out value="${e.matricule}"/></td>
                <td><c:out value="${e.nomComplet}"/></td>
                <td><input name="note_${e.id}" inputmode="decimal" style="min-width:90px" value="${notes[e.id].valeur}" ${notes[e.id].valide ? 'readonly' : ''}></td>
                <td><c:choose>
                  <c:when test="${empty notes[e.id]}"><span class="badge">à saisir</span></c:when>
                  <c:when test="${notes[e.id].valide}"><span class="badge ok">validée</span></c:when>
                  <c:otherwise><span class="badge">modifiable</span></c:otherwise></c:choose></td>
                <td class="muted"><c:out value="${notes[e.id].saisiePar}"/> ${u:datetime(notes[e.id].dateSaisie)}</td>
              </tr>
            </c:forEach>
          </table>
          <p>
            <button type="submit">Enregistrer les notes</button>
            <button class="secondary" type="submit" name="action" value="valider" onclick="return confirm('Valider les notes de cette matière ? Elles ne seront plus modifiables.')">Valider les notes</button>
          </p>
          <p class="muted">Modifiable tant que les notes ne sont pas validées. La validation par l'enseignant précède la délibération du Directeur des Études.<c:if test="${session == 'RATTRAPAGE'}"> La session de rattrapage s'ouvre après la validation des résultats de la session normale ; la meilleure des deux notes est retenue.</c:if></p>
        </form>
        <h2 style="margin-top:16px">Import Excel</h2>
        <p><a class="btn small secondary" href="${ctx}/enseignant/notes?matiereId=${matiereId}&session=${session}&modele=1">Télécharger le modèle</a>
           <span class="muted">Colonnes : Matricule, Étudiant, Note (la 1re ligne est ignorée). Tout est vérifié avant l'import : en cas d'erreur, rien n'est enregistré.</span></p>
        <form method="post" enctype="multipart/form-data" action="${ctx}/enseignant/notes/import?_csrf=${csrfToken}" class="form-row">
          <input type="hidden" name="matiereId" value="${matiereId}"><input type="hidden" name="session" value="${session}">
          <input type="file" name="classeur" accept=".xlsx" required>
          <button class="secondary" type="submit">Importer</button>
        </form>
      </c:otherwise>
    </c:choose>
  </div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
