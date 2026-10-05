<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <h2>${empty edition ? 'Nouveau dossier étudiant' : 'Modifier le dossier'}</h2>
  <form method="post" action="${ctx}/scolarite/etudiants">
    <input type="hidden" name="_csrf" value="${csrfToken}">
    <input type="hidden" name="action" value="${empty edition ? 'creer' : 'modifier'}">
    <c:if test="${not empty edition}"><input type="hidden" name="id" value="${edition.id}"></c:if>
    <div class="form-row">
      <label>Nom <input name="nom" required value="<c:out value='${edition.nom}'/>"></label>
      <label>Prénom <input name="prenom" required value="<c:out value='${edition.prenom}'/>"></label>
      <label>Email <input type="email" name="email" required value="<c:out value='${edition.email}'/>"></label>
      <label>Téléphone <input name="telephone" value="<c:out value='${edition.telephone}'/>"></label>
      <label>Date de naissance <input type="date" name="dateNaissance" value="${edition.dateNaissance}"></label>
      <button type="submit">${empty edition ? 'Créer' : 'Enregistrer'}</button>
      <c:if test="${not empty edition}"><a class="btn secondary" href="${ctx}/scolarite/etudiants">Annuler</a></c:if>
    </div>
  </form>
</div>
<div class="card">
  <form method="get" action="${ctx}/scolarite/etudiants" class="form-row">
    <label>Recherche <input name="q" value="<c:out value='${q}'/>" placeholder="nom, matricule, email"></label>
    <button type="submit">Rechercher</button>
  </form>
  <table>
    <tr><th>Matricule</th><th>Nom</th><th>Email</th><th>Classe</th><th>Dossier</th><th>Actions</th></tr>
    <c:forEach var="e" items="${etudiants}">
      <tr>
        <td><c:out value="${e.matricule}"/></td>
        <td><c:out value="${e.nomComplet}"/></td>
        <td><c:out value="${e.email}"/></td>
        <td><c:out value="${e.classe.code}"/></td>
        <td><span class="badge ${e.statut == 'VALIDE' ? 'ok' : (e.statut == 'REJETE' ? 'ko' : '')}">${e.statut}</span></td>
        <td>
          <a class="btn small secondary" href="${ctx}/scolarite/etudiants?edit=${e.id}">Modifier</a>
          <c:if test="${e.statut != 'VALIDE'}">
            <form method="post" action="${ctx}/scolarite/etudiants" class="inline">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="id" value="${e.id}">
              <button class="small" name="action" value="valider" type="submit">Valider</button>
              <c:if test="${e.statut != 'REJETE'}"><button class="small danger" name="action" value="rejeter" type="submit">Rejeter</button></c:if>
            </form>
          </c:if>
          <form method="post" action="${ctx}/scolarite/etudiants" class="inline" onsubmit="return confirm('Supprimer ce dossier ?')">
            <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="id" value="${e.id}">
            <button class="small secondary" name="action" value="supprimer" type="submit">Supprimer</button>
          </form>
        </td>
      </tr>
    </c:forEach>
  </table>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
