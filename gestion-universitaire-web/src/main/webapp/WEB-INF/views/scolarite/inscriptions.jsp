<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <h2>1. Chercher un étudiant (dossier validé)</h2>
  <form method="get" action="${ctx}/scolarite/inscriptions" class="form-row">
    <label>Recherche <input name="q" value="<c:out value='${q}'/>" placeholder="nom, matricule, email"></label>
    <button type="submit">Rechercher</button>
  </form>
  <c:if test="${not empty resultats}">
    <table>
      <tr><th>Matricule</th><th>Nom</th><th>Classe actuelle</th><th>Ajouter au panier</th></tr>
      <c:forEach var="e" items="${resultats}">
        <tr>
          <td><c:out value="${e.matricule}"/></td>
          <td><c:out value="${e.nomComplet}"/></td>
          <td><c:out value="${e.classe.code}"/></td>
          <td>
            <form method="post" action="${ctx}/scolarite/inscriptions" class="form-row" style="margin:0">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <input type="hidden" name="action" value="ajouter">
              <input type="hidden" name="etudiantId" value="${e.id}">
              <select name="classeId" required>
                <c:forEach var="c" items="${classes}"><option value="${c.id}"><c:out value="${c.code}"/> — <c:out value="${c.libelle}"/></option></c:forEach>
              </select>
              <select name="type">
                <option value="INSCRIPTION" ${empty e.classe ? 'selected' : ''}>Inscription</option>
                <option value="REINSCRIPTION" ${not empty e.classe ? 'selected' : ''}>Réinscription</option>
              </select>
              <button class="small" type="submit">Ajouter</button>
            </form>
          </td>
        </tr>
      </c:forEach>
    </table>
  </c:if>
  <c:if test="${q != null and empty resultats}"><p class="muted">Aucun étudiant au dossier validé ne correspond.</p></c:if>
</div>
<div class="card">
  <h2>2. Panier (${fn:length(panier)})</h2>
  <c:choose>
    <c:when test="${empty panier}"><p class="muted">Le panier est vide.</p></c:when>
    <c:otherwise>
      <table>
        <tr><th>Matricule</th><th>Étudiant</th><th>Classe</th><th>Type</th><th>Statut</th><th></th></tr>
        <c:forEach var="l" items="${panier}">
          <tr>
            <td><c:out value="${l.matricule}"/></td>
            <td><c:out value="${l.etudiantNom}"/></td>
            <td><c:out value="${l.classeLibelle}"/></td>
            <td>${l.type}</td>
            <td><c:if test="${not empty l.erreur}"><span class="badge ko"><c:out value="${l.erreur}"/></span></c:if></td>
            <td>
              <form method="post" action="${ctx}/scolarite/inscriptions" class="inline">
                <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="retirer">
                <input type="hidden" name="etudiantId" value="${l.etudiantId}">
                <button class="small secondary" type="submit">Retirer</button>
              </form>
            </td>
          </tr>
        </c:forEach>
      </table>
      <form method="post" action="${ctx}/scolarite/inscriptions" class="form-row" style="margin-top:12px">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <button name="action" value="valider-panier" type="submit">Enregistrer les inscriptions du panier</button>
        <button class="secondary" name="action" value="vider" type="submit">Vider</button>
      </form>
    </c:otherwise>
  </c:choose>
</div>
<div class="card">
  <h2>3. Inscriptions de l'année (${fn:length(inscriptions)})</h2>
  <form method="post" action="${ctx}/scolarite/inscriptions" style="margin-bottom:10px">
    <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="valider-toutes">
    <button class="small" type="submit">Valider toutes les inscriptions en attente</button>
  </form>
  <table>
    <tr><th>Date</th><th>Matricule</th><th>Étudiant</th><th>Classe</th><th>Type</th><th class="num">Frais dus</th><th>Statut</th><th>Actions</th></tr>
    <c:forEach var="i" items="${inscriptions}">
      <tr>
        <td>${u:datetime(i.dateInscription)}</td>
        <td><c:out value="${i.etudiant.matricule}"/></td>
        <td><a href="${ctx}/app/etudiant?id=${i.etudiant.id}"><c:out value="${i.etudiant.nomComplet}"/></a></td>
        <td><c:out value="${i.classe.code}"/></td>
        <td>${i.type}</td>
        <td class="num">${u:money(i.fraisTotal)}</td>
        <td><span class="badge ${i.statut == 'VALIDEE' ? 'ok' : ''}">${i.statut.libelle}</span></td>
        <td>
          <c:if test="${i.statut == 'EN_ATTENTE'}">
            <form method="post" action="${ctx}/scolarite/inscriptions" class="inline">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="id" value="${i.id}">
              <button class="small" name="action" value="valider" type="submit">Valider</button>
              <button class="small secondary" name="action" value="annuler" type="submit">Annuler</button>
            </form>
          </c:if>
          <c:if test="${i.statut == 'VALIDEE'}">
            <form method="post" action="${ctx}/scolarite/inscriptions" class="inline" onsubmit="return confirm('Annuler cette inscription validée ?')">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="id" value="${i.id}"><input type="hidden" name="action" value="annuler">
              <input name="motif" placeholder="motif (obligatoire)" required style="min-width:100px;width:130px">
              <button class="small danger" type="submit">Annuler l'inscription</button>
            </form>
          </c:if>
          <form method="post" action="${ctx}/scolarite/inscriptions" class="inline">
            <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="changer-classe"><input type="hidden" name="id" value="${i.id}">
            <select name="classeId" style="min-width:90px">
              <c:forEach var="c" items="${classes}"><option value="${c.id}" ${c.id == i.classe.id ? 'selected' : ''}><c:out value="${c.code}"/></option></c:forEach>
            </select>
            <input name="motif" placeholder="motif" style="min-width:80px;width:100px">
            <button class="small secondary" type="submit">Changer de classe</button>
          </form>
        </td>
      </tr>
    </c:forEach>
  </table>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
