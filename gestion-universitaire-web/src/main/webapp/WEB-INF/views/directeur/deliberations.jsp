<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <form method="get" action="${ctx}/directeur/deliberations" class="form-row">
    <label>Classe (année <c:out value="${annee}"/>)
      <select name="classeId" required>
        <option value="">— choisir —</option>
        <c:forEach var="c" items="${classes}"><option value="${c.id}" ${classe.id == c.id ? 'selected' : ''}><c:out value="${c.code}"/> — <c:out value="${c.libelle}"/></option></c:forEach>
      </select>
    </label>
    <label>Session
      <select name="session"><c:forEach var="s" items="${sessions}"><option value="${s}" ${session == s ? 'selected' : ''}>${s.libelle}</option></c:forEach></select>
    </label>
    <label>Période
      <select name="semestre">
        <option value="0" ${semestre == 0 ? 'selected' : ''}>Année complète</option>
        <c:forEach var="n" items="${semestres}"><option value="${n}" ${semestre == n ? 'selected' : ''}>Semestre ${n}</option></c:forEach>
      </select>
    </label>
    <button type="submit">Délibérer</button>
  </form>
  <p class="muted">Décisions : <b>Admis</b> (moyenne ≥ seuil et tous les crédits) · <b>Admis avec dette</b> (moyenne ≥ seuil, crédits validés ≥ 75 %) · <b>Redouble</b> (moyenne ≥ 8 ou crédits insuffisants) · <b>Ajourné</b> (moyenne &lt; 8). Seuils modifiables dans Paramètres.</p>
</div>
<c:if test="${not empty classe}">
  <div class="card">
    <h2><c:out value="${classe.libelle}"/> — ${session.libelle} — ${semestre == 0 ? 'année complète' : 'semestre'}${semestre > 0 ? ' ' : ''}${semestre > 0 ? semestre : ''} — ${valide ? 'résultats validés' : 'simulation de délibération'}</h2>
    <c:if test="${nonValidees > 0 and not valide}"><div class="alert alert-info">${nonValidees} note(s) saisie(s) ne sont pas encore validées par les enseignants : la validation des résultats est bloquée.</div></c:if>
    <c:choose>
      <c:when test="${empty resultats}"><p class="muted">Aucun étudiant avec une inscription validée dans cette classe.</p></c:when>
      <c:otherwise>
        <table>
          <tr>
            <th>Rang</th><th>Matricule</th><th>Étudiant</th>
            <c:forEach var="ue" items="${resultats[0].calcul.ues}"><th class="num"><c:out value="${ue.code}"/></th></c:forEach>
            <th class="num">Moyenne</th><th>Crédits</th><th>Mention</th><th>Décision</th>
          </tr>
          <c:forEach var="r" items="${resultats}">
            <tr>
              <td>${r.rang > 0 ? r.rang : '—'}</td>
              <td><c:out value="${r.etudiant.matricule}"/></td>
              <td><c:out value="${r.etudiant.nomComplet}"/></td>
              <c:forEach var="ue" items="${r.calcul.ues}">
                <td class="num">${empty ue.moyenne ? '—' : ue.moyenne}</td>
              </c:forEach>
              <td class="num"><b>${empty r.calcul.moyenneGenerale ? '—' : r.calcul.moyenneGenerale}</b></td>
              <td>${r.calcul.creditsValides}/${r.calcul.creditsTotal}</td>
              <td><c:out value="${r.calcul.mention}"/></td>
              <td><span class="badge ${r.calcul.decision.reussite ? 'ok' : (r.calcul.decision == 'INCOMPLET' ? '' : 'ko')}">${r.calcul.decision.libelle}</span></td>
            </tr>
          </c:forEach>
        </table>
        <div class="form-row" style="margin-top:14px">
          <a class="btn secondary" href="${ctx}/directeur/deliberations?classeId=${classe.id}&session=${session}&semestre=${semestre}&export=xlsx">Export Excel</a>
          <a class="btn secondary" href="${ctx}/directeur/deliberations?classeId=${classe.id}&session=${session}&semestre=${semestre}&export=pdf">Export PDF</a>
          <c:if test="${valide}"><a class="btn secondary" href="${ctx}/directeur/deliberations?classeId=${classe.id}&session=${session}&zip=1">Tous les bulletins (ZIP)</a></c:if>
          <c:if test="${not valide}">
            <form method="post" action="${ctx}/directeur/deliberations" class="inline"
                  onsubmit="return confirm('Valider définitivement ? Bulletins semestriels et annuel générés, étudiants notifiés.')">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="classeId" value="${classe.id}"><input type="hidden" name="session" value="${session}">
              <button type="submit">Valider les résultats (${session.libelle.toLowerCase()})</button>
            </form>
          </c:if>
        </div>
      </c:otherwise>
    </c:choose>
  </div>
  <c:if test="${not valide}">
    <div class="card">
      <h2>Déverrouiller les notes d'une matière</h2>
      <p class="muted">Rouvre la saisie à l'enseignant tant que les résultats de la session ne sont pas validés.</p>
      <table>
        <c:forEach var="m" items="${matieres}">
          <tr><td><c:out value="${m.code}"/> — <c:out value="${m.intitule}"/></td><td><c:out value="${m.enseignant.nomComplet}"/></td>
            <td><form method="post" action="${ctx}/directeur/deliberations" class="inline">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="deverrouiller">
              <input type="hidden" name="classeId" value="${classe.id}"><input type="hidden" name="session" value="${session}"><input type="hidden" name="matiereId" value="${m.id}">
              <button class="small secondary" type="submit">Déverrouiller</button></form></td></tr>
        </c:forEach>
      </table>
    </div>
  </c:if>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
