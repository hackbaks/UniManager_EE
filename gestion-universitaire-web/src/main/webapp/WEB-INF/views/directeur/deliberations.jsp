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
    <button type="submit">Délibérer</button>
  </form>
</div>
<c:if test="${not empty classe}">
  <div class="card">
    <h2><c:out value="${classe.libelle}"/> — ${valide ? 'résultats validés' : 'simulation de délibération'}</h2>
    <c:choose>
      <c:when test="${empty resultats}"><p class="muted">Aucun étudiant inscrit dans cette classe.</p></c:when>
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
              <td><span class="badge ${r.calcul.decision == 'ADMIS' ? 'ok' : (r.calcul.decision == 'AJOURNE' ? 'ko' : '')}">${r.calcul.decision}</span></td>
            </tr>
          </c:forEach>
        </table>
        <div class="form-row" style="margin-top:14px">
          <a class="btn secondary" href="${ctx}/directeur/deliberations?classeId=${classe.id}&export=1">Export Excel</a>
          <c:if test="${not valide}">
            <form method="post" action="${ctx}/directeur/deliberations" class="inline"
                  onsubmit="return confirm('Valider définitivement ? Les notes seront verrouillées et les bulletins envoyés par email.')">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="classeId" value="${classe.id}">
              <button type="submit">Valider les résultats</button>
            </form>
          </c:if>
        </div>
      </c:otherwise>
    </c:choose>
  </div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
