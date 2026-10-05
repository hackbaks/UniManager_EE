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
  <h2>Niveaux</h2>
  <form method="post" action="${ctx}/directeur/referentiel" class="form-row">
    <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="niveau">
    <label>Code <input name="code" required maxlength="10" placeholder="L1"></label>
    <label>Libellé <input name="libelle" required placeholder="Licence 1"></label>
    <label>Ordre <input type="number" name="ordre" min="1" value="1" style="min-width:80px"></label>
    <button type="submit">Ajouter</button>
  </form>
  <table><tr><th>Ordre</th><th>Code</th><th>Libellé</th></tr>
    <c:forEach var="n" items="${niveaux}"><tr><td>${n.ordre}</td><td><c:out value="${n.code}"/></td><td><c:out value="${n.libelle}"/></td></tr></c:forEach>
  </table>
</div>

<div class="card">
  <h2>Classes</h2>
  <form method="post" action="${ctx}/directeur/referentiel" class="form-row">
    <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="classe">
    <label>Code <input name="code" required maxlength="30"></label>
    <label>Libellé <input name="libelle" required></label>
    <label>Niveau <select name="niveauId" required><c:forEach var="n" items="${niveaux}"><option value="${n.id}"><c:out value="${n.code}"/></option></c:forEach></select></label>
    <label>Filière <select name="filiereId" required><c:forEach var="f" items="${filieres}"><option value="${f.id}"><c:out value="${f.code}"/></option></c:forEach></select></label>
    <label>Frais d'inscription <input name="fraisInscription" placeholder="par défaut" inputmode="decimal" style="min-width:110px"></label>
    <label>Frais de scolarité <input name="fraisScolarite" placeholder="par défaut" inputmode="decimal" style="min-width:110px"></label>
    <button type="submit">Ajouter</button>
  </form>
  <table><tr><th>Code</th><th>Libellé</th><th>Niveau</th><th>Filière</th><th class="num">Frais inscr.</th><th class="num">Frais scol.</th><th class="num">Effectif</th><th>Classe suivante (admis)</th></tr>
    <c:forEach var="c" items="${classes}"><tr><td><c:out value="${c.code}"/></td><td><c:out value="${c.libelle}"/></td><td><c:out value="${c.niveau.code}"/></td><td><c:out value="${c.filiere.code}"/></td>
      <td class="num">${empty c.fraisInscription ? 'défaut' : u:money(c.fraisInscription)}</td><td class="num">${empty c.fraisScolarite ? 'défaut' : u:money(c.fraisScolarite)}</td>
      <td class="num"><b>${empty effectifs[c.id] ? 0 : effectifs[c.id]}</b></td>
      <td>
        <form method="post" action="${ctx}/directeur/referentiel" class="inline">
          <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="classe-suivante"><input type="hidden" name="classeId" value="${c.id}">
          <select name="suivanteId" style="min-width:90px"><option value="">fin de cycle</option>
            <c:forEach var="x" items="${classes}"><c:if test="${x.id != c.id}"><option value="${x.id}" ${c.classeSuivante.id == x.id ? 'selected' : ''}><c:out value="${x.code}"/></option></c:if></c:forEach></select>
          <button class="small secondary" type="submit">OK</button>
        </form>
      </td></tr></c:forEach>
  </table>
  <p class="muted">Effectif = inscriptions validées pour l'année en cours. Les étudiants sont affectés aux classes via « Inscriptions ».</p>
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
