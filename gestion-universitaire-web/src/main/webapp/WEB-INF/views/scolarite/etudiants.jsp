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
      <label>Sexe <select name="sexe" required>
        <option value="">—</option>
        <c:forEach var="s" items="${sexes}"><option value="${s}" ${edition.sexe == s ? 'selected' : ''}>${s.libelle}</option></c:forEach>
      </select></label>
      <label>Date de naissance <input type="date" name="dateNaissance" value="${edition.dateNaissance}"></label>
    </div>
    <div class="form-row">
      <label>Email <input type="email" name="email" required value="<c:out value='${edition.email}'/>"></label>
      <label>Téléphone <input name="telephone" value="<c:out value='${edition.telephone}'/>"></label>
      <label>Adresse <input name="adresse" style="min-width:300px" value="<c:out value='${edition.adresse}'/>"></label>
      <button type="submit">${empty edition ? 'Créer' : 'Enregistrer'}</button>
      <c:if test="${not empty edition}"><a class="btn secondary" href="${ctx}/scolarite/etudiants">Annuler</a></c:if>
    </div>
  </form>
  <c:if test="${empty edition}"><p class="muted">Le matricule est généré automatiquement. La photo d'identité s'ajoute depuis la fiche de l'étudiant.</p></c:if>
</div>

<div class="card">
  <h2>Recherche avancée</h2>
  <form method="get" action="${ctx}/scolarite/etudiants">
    <div class="form-row">
      <label>Matricule, nom, email <input name="q" value="<c:out value='${critere.q}'/>"></label>
      <label>Filière <select name="filiereId"><option value="">Toutes</option>
        <c:forEach var="f" items="${filieres}"><option value="${f.id}" ${critere.filiereId == f.id ? 'selected' : ''}><c:out value="${f.code}"/> — <c:out value="${f.libelle}"/></option></c:forEach></select></label>
      <label>Classe <select name="classeId"><option value="">Toutes</option>
        <c:forEach var="c" items="${classes}"><option value="${c.id}" ${critere.classeId == c.id ? 'selected' : ''}><c:out value="${c.code}"/></option></c:forEach></select></label>
      <label>Année académique <input name="annee" placeholder="${annee}" value="<c:out value='${critere.annee}'/>" style="min-width:110px"></label>
      <label>Statut d'inscription <select name="statutInscription"><option value="">Tous</option>
        <c:forEach var="s" items="${statuts}"><option value="${s}" ${critere.statutInscription == s ? 'selected' : ''}>${s.libelle}</option></c:forEach></select></label>
      <label class="checks"><span><input type="checkbox" name="archives" value="1" ${critere.inclureArchives ? 'checked' : ''}> Inclure les archivés</span></label>
      <button type="submit">Rechercher</button>
      <a class="btn secondary" href="${ctx}/scolarite/etudiants">Réinitialiser</a>
    </div>
  </form>
  <p class="muted">${page.total} résultat(s) — page ${page.page}/${page.nbPages}. Les filtres filière, classe et statut portent sur l'année <b><c:out value="${annee}"/></b>.</p>
  <table>
    <tr><th></th><th>Matricule</th><th>Nom</th><th>Sexe</th><th>Email</th><th>Classe</th><th>Dossier</th><th>Actions</th></tr>
    <c:forEach var="e" items="${etudiants}">
      <tr>
        <td><c:if test="${e.photo}"><img src="${ctx}/app/photo?id=${e.id}" alt="" width="32" height="32" style="object-fit:cover;border-radius:50%"></c:if></td>
        <td><c:out value="${e.matricule}"/></td>
        <td><a href="${ctx}/app/etudiant?id=${e.id}"><c:out value="${e.nomComplet}"/></a> <c:if test="${e.archive}"><span class="badge">archivé</span></c:if></td>
        <td>${e.sexe}</td>
        <td><c:out value="${e.email}"/></td>
        <td><c:out value="${e.classe.code}"/></td>
        <td><span class="badge ${e.statut == 'VALIDE' ? 'ok' : (e.statut == 'REJETE' ? 'ko' : '')}">${e.statut}</span></td>
        <td>
          <a class="btn small secondary" href="${ctx}/app/etudiant?id=${e.id}">Fiche</a>
          <a class="btn small secondary" href="${ctx}/scolarite/etudiants?edit=${e.id}">Modifier</a>
          <c:if test="${e.statut != 'VALIDE'}">
            <form method="post" action="${ctx}/scolarite/etudiants" class="inline">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="id" value="${e.id}">
              <button class="small" name="action" value="valider" type="submit">Valider</button>
              <c:if test="${e.statut != 'REJETE'}"><button class="small danger" name="action" value="rejeter" type="submit">Rejeter</button></c:if>
            </form>
          </c:if>
          <form method="post" action="${ctx}/scolarite/etudiants" class="inline">
            <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="id" value="${e.id}">
            <c:choose>
              <c:when test="${e.archive}"><button class="small secondary" name="action" value="restaurer" type="submit">Restaurer</button></c:when>
              <c:otherwise><button class="small secondary" name="action" value="archiver" type="submit" onclick="return confirm('Archiver cet étudiant ?')">Archiver</button></c:otherwise>
            </c:choose>
          </form>
        </td>
      </tr>
    </c:forEach>
  </table>
  <p>
    <c:if test="${page.precedente}"><a class="btn small secondary" href="${ctx}/scolarite/etudiants?page=${page.page - 1}${filtresQs}">← Précédente</a></c:if>
    <c:if test="${page.suivante}"><a class="btn small secondary" href="${ctx}/scolarite/etudiants?page=${page.page + 1}${filtresQs}">Suivante →</a></c:if>
  </p>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
