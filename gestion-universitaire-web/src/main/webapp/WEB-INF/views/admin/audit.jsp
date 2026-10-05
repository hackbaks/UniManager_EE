<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <form method="get" action="${ctx}/admin/audit" class="form-row">
    <label>Utilisateur <input name="u" value="<c:out value='${filtreUtilisateur}'/>"></label>
    <label>Action <input name="a" value="<c:out value='${filtreAction}'/>"></label>
    <label>Du <input type="date" name="du" value="<c:out value='${filtreDu}'/>"></label>
    <label>Au <input type="date" name="au" value="<c:out value='${filtreAu}'/>"></label>
    <button type="submit">Filtrer</button>
    <a class="btn secondary" href="${ctx}/admin/audit">Réinitialiser</a>
  </form>
  <c:if test="${not empty etudiant}"><p>Historique de <b><c:out value="${etudiant.nomComplet}"/></b> (<c:out value="${etudiant.matricule}"/>) — <a href="${ctx}/app/etudiant?id=${etudiant.id}">fiche</a></p></c:if>
  <table>
    <tr><th>Date et heure</th><th>Utilisateur</th><th>Action</th><th>Objet</th><th>Ancienne valeur</th><th>Nouvelle valeur</th></tr>
    <c:forEach var="l" items="${logs}">
      <tr>
        <td>${u:datetime(l.dateAction)}</td>
        <td><c:out value="${l.utilisateur}"/></td>
        <td><c:out value="${l.action}"/></td>
        <td><c:out value="${l.details}"/><br><span class="muted"><c:out value="${l.entite}"/> <c:out value="${l.entiteId}"/></span></td>
        <td><c:out value="${l.ancienneValeur}"/></td>
        <td><c:out value="${l.nouvelleValeur}"/></td>
      </tr>
    </c:forEach>
  </table>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
