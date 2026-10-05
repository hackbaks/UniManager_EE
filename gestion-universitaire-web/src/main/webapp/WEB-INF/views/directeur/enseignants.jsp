<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <h2>Nouvel enseignant</h2>
  <form method="post" action="${ctx}/directeur/enseignants" class="form-row">
    <input type="hidden" name="_csrf" value="${csrfToken}">
    <input type="hidden" name="action" value="${empty selection ? 'creer' : 'modifier'}">
    <c:if test="${not empty selection}"><input type="hidden" name="id" value="${selection.id}"></c:if>
    <label>Nom complet <input name="nomComplet" required value="<c:out value='${selection.nomComplet}'/>"></label>
    <label>Email <input type="email" name="email" value="<c:out value='${selection.email}'/>"></label>
    <label>Téléphone <input name="telephone" value="<c:out value='${selection.telephone}'/>"></label>
    <label>Spécialité <input name="specialite" value="<c:out value='${selection.specialite}'/>"></label>
    <button type="submit">${empty selection ? 'Enregistrer' : 'Modifier'}</button>
    <c:if test="${not empty selection}"><a class="btn secondary" href="${ctx}/directeur/enseignants">Annuler</a></c:if>
  </form>
  <p class="muted">L'affectation aux matières se fait dans « Filières, UE, matières ». Le compte de connexion est créé par l'administrateur (rôle Enseignant) ; le profil est alors relié automatiquement.</p>
</div>
<div class="card">
  <table>
    <tr><th>Nom</th><th>Email</th><th>Téléphone</th><th>Spécialité</th><th>Compte</th><th></th></tr>
    <c:forEach var="e" items="${enseignants}">
      <tr>
        <td><c:out value="${e.nomComplet}"/></td><td><c:out value="${e.email}"/></td><td><c:out value="${e.telephone}"/></td>
        <td><c:out value="${e.specialite}"/></td><td><c:out value="${e.utilisateur.login}"/></td>
        <td><a class="btn small secondary" href="${ctx}/directeur/enseignants?id=${e.id}">Cours et classes</a></td>
      </tr>
    </c:forEach>
  </table>
</div>
<c:if test="${not empty selection}">
  <div class="card">
    <h2>Cours enseignés par <c:out value="${selection.nomComplet}"/></h2>
    <table>
      <tr><th>Classe</th><th>Effectif</th><th>Matières</th></tr>
      <c:forEach var="c" items="${classes}">
        <tr><td><c:out value="${c.classe.code}"/> — <c:out value="${c.classe.libelle}"/></td><td>${c.effectif}</td>
          <td><c:forEach var="m" items="${c.matieres}" varStatus="s"><c:out value="${m.code}"/> (<c:out value="${m.intitule}"/>, coef ${m.coefficient})<c:if test="${not s.last}"> · </c:if></c:forEach></td></tr>
      </c:forEach>
      <c:if test="${empty classes}"><tr><td colspan="3" class="muted">Aucune matière affectée.</td></tr></c:if>
    </table>
  </div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
