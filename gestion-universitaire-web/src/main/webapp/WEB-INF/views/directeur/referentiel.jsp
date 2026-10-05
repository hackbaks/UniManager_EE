<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <h2>Filières</h2>
  <form method="post" action="${ctx}/directeur/referentiel" class="form-row">
    <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="filiere">
    <label>Code <input name="code" required maxlength="20"></label>
    <label>Libellé <input name="libelle" required></label>
    <button type="submit">Ajouter</button>
  </form>
  <table><tr><th>Code</th><th>Libellé</th></tr>
    <c:forEach var="f" items="${filieres}"><tr><td><c:out value="${f.code}"/></td><td><c:out value="${f.libelle}"/></td></tr></c:forEach>
  </table>
</div>

<div class="card">
  <h2>Classes</h2>
  <form method="post" action="${ctx}/directeur/referentiel" class="form-row">
    <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="classe">
    <label>Code <input name="code" required maxlength="30"></label>
    <label>Libellé <input name="libelle" required></label>
    <label>Niveau <input name="niveau" placeholder="L1" maxlength="10"></label>
    <label>Filière <select name="filiereId" required><c:forEach var="f" items="${filieres}"><option value="${f.id}"><c:out value="${f.code}"/></option></c:forEach></select></label>
    <button type="submit">Ajouter</button>
  </form>
  <table><tr><th>Code</th><th>Libellé</th><th>Niveau</th><th>Filière</th></tr>
    <c:forEach var="c" items="${classes}"><tr><td><c:out value="${c.code}"/></td><td><c:out value="${c.libelle}"/></td><td><c:out value="${c.niveau}"/></td><td><c:out value="${c.filiere.code}"/></td></tr></c:forEach>
  </table>
</div>

<div class="card">
  <h2>Unités d'enseignement</h2>
  <form method="post" action="${ctx}/directeur/referentiel" class="form-row">
    <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="ue">
    <label>Code <input name="code" required maxlength="30"></label>
    <label>Intitulé <input name="intitule" required></label>
    <label>Crédits <input type="number" name="credits" min="1" required style="min-width:80px"></label>
    <label>Semestre <input type="number" name="semestre" min="1" value="1" required style="min-width:80px"></label>
    <label>Classe <select name="classeId" required><c:forEach var="c" items="${classes}"><option value="${c.id}"><c:out value="${c.code}"/></option></c:forEach></select></label>
    <button type="submit">Ajouter</button>
  </form>
  <table><tr><th>Code</th><th>Intitulé</th><th>Classe</th><th>Sem.</th><th>Crédits</th><th></th></tr>
    <c:forEach var="e" items="${ues}">
      <tr><td><c:out value="${e.code}"/></td><td><c:out value="${e.intitule}"/></td><td><c:out value="${e.classe.code}"/></td><td>${e.semestre}</td><td>${e.credits}</td>
        <td><form method="post" action="${ctx}/directeur/referentiel" class="inline" onsubmit="return confirm('Supprimer cette UE ?')">
          <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="supprimer-ue"><input type="hidden" name="id" value="${e.id}">
          <button class="small secondary" type="submit">Supprimer</button></form></td></tr>
    </c:forEach>
  </table>
</div>

<div class="card">
  <h2>Matières</h2>
  <form method="post" action="${ctx}/directeur/referentiel" class="form-row">
    <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="matiere">
    <label>Code <input name="code" required maxlength="30"></label>
    <label>Intitulé <input name="intitule" required></label>
    <label>Coefficient <input name="coefficient" value="1" required style="min-width:80px"></label>
    <label>UE <select name="ueId" required><c:forEach var="e" items="${ues}"><option value="${e.id}"><c:out value="${e.classe.code}"/> / <c:out value="${e.code}"/></option></c:forEach></select></label>
    <label>Enseignant <select name="enseignantId"><option value="">—</option><c:forEach var="e" items="${enseignants}"><option value="${e.id}"><c:out value="${e.nomComplet}"/></option></c:forEach></select></label>
    <button type="submit">Ajouter</button>
  </form>
  <table><tr><th>Code</th><th>Intitulé</th><th>UE</th><th>Coef.</th><th>Enseignant</th><th></th></tr>
    <c:forEach var="m" items="${matieres}">
      <tr><td><c:out value="${m.code}"/></td><td><c:out value="${m.intitule}"/></td><td><c:out value="${m.ue.code}"/></td><td>${m.coefficient}</td>
        <td>
          <form method="post" action="${ctx}/directeur/referentiel" class="inline">
            <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="affecter"><input type="hidden" name="matiereId" value="${m.id}">
            <select name="enseignantId"><option value="">—</option>
              <c:forEach var="e" items="${enseignants}"><option value="${e.id}" ${m.enseignant.id == e.id ? 'selected' : ''}><c:out value="${e.nomComplet}"/></option></c:forEach>
            </select>
            <button class="small secondary" type="submit">Affecter</button>
          </form>
        </td>
        <td><form method="post" action="${ctx}/directeur/referentiel" class="inline" onsubmit="return confirm('Supprimer cette matière ?')">
          <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="supprimer-matiere"><input type="hidden" name="id" value="${m.id}">
          <button class="small secondary" type="submit">Supprimer</button></form></td></tr>
    </c:forEach>
  </table>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
