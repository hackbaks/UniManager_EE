<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <div style="display:flex;gap:20px;flex-wrap:wrap;align-items:flex-start">
    <div>
      <c:choose>
        <c:when test="${etudiant.photo}"><img src="${ctx}/app/photo?id=${etudiant.id}" alt="Photo d'identité" width="140" height="170" style="object-fit:cover;border:1px solid var(--border);border-radius:6px"></c:when>
        <c:otherwise><div style="width:140px;height:170px;border:1px dashed var(--border);border-radius:6px;display:flex;align-items:center;justify-content:center" class="muted">Pas de photo</div></c:otherwise>
      </c:choose>
      <c:if test="${peutModifier}">
        <form method="post" enctype="multipart/form-data" action="${ctx}/app/photo?_csrf=${csrfToken}" style="margin-top:8px">
          <input type="hidden" name="id" value="${etudiant.id}">
          <input type="file" name="photo" accept="image/jpeg,image/png" required style="min-width:0;width:140px;font-size:.75rem">
          <button class="small" type="submit">Enregistrer la photo</button>
        </form>
        <c:if test="${etudiant.photo}">
          <form method="post" action="${ctx}/app/photo?_csrf=${csrfToken}" style="margin-top:4px">
            <input type="hidden" name="id" value="${etudiant.id}"><input type="hidden" name="action" value="supprimer">
            <button class="small secondary" type="submit">Supprimer la photo</button>
          </form>
        </c:if>
        <p class="muted" style="font-size:.75rem;max-width:150px">JPEG ou PNG, 1 Mo max.</p>
      </c:if>
    </div>
    <table style="width:auto;min-width:340px">
      <tr><th>Matricule</th><td><c:out value="${etudiant.matricule}"/></td></tr>
      <tr><th>Nom</th><td><c:out value="${etudiant.nom}"/></td></tr>
      <tr><th>Prénom</th><td><c:out value="${etudiant.prenom}"/></td></tr>
      <tr><th>Sexe</th><td>${etudiant.sexe.libelle}</td></tr>
      <tr><th>Date de naissance</th><td>${u:date(etudiant.dateNaissance)}</td></tr>
      <tr><th>Email</th><td><c:out value="${etudiant.email}"/></td></tr>
      <tr><th>Téléphone</th><td><c:out value="${etudiant.telephone}"/></td></tr>
      <tr><th>Adresse</th><td><c:out value="${etudiant.adresse}"/></td></tr>
      <tr><th>Classe actuelle</th><td><c:out value="${etudiant.classe.libelle}"/></td></tr>
      <tr><th>Dossier</th><td>${etudiant.statut} <c:if test="${etudiant.archive}"><span class="badge">archivé ${u:datetime(etudiant.dateArchivage)}</span></c:if></td></tr>
    </table>
  </div>
  <c:if test="${pageContext.request.isUserInRole('ADMIN')}"><p style="margin-top:12px"><a class="btn secondary" href="${ctx}/admin/audit?etudiant=${etudiant.id}">Historique des modifications (audit)</a></p></c:if>
  <c:if test="${peutModifier}"><p style="margin-top:12px"><a class="btn secondary" href="${ctx}/scolarite/etudiants?edit=${etudiant.id}">Modifier la fiche</a></p></c:if>
</div>

<div class="card">
  <h2>Historique des inscriptions</h2>
  <table>
    <tr><th>Année</th><th>Classe</th><th>Type</th><th>Statut</th><th>Date</th></tr>
    <c:forEach var="i" items="${inscriptions}">
      <tr><td><c:out value="${i.anneeAcademique}"/></td><td><c:out value="${i.classe.code}"/> — <c:out value="${i.classe.libelle}"/></td><td>${i.type}</td><td>${i.statut.libelle}</td><td>${u:datetime(i.dateInscription)}</td></tr>
    </c:forEach>
    <c:if test="${empty inscriptions}"><tr><td colspan="5" class="muted">Aucune inscription.</td></tr></c:if>
  </table>
  <c:if test="${not empty changements}">
    <h2 style="margin-top:14px">Changements de classe</h2>
    <table>
      <tr><th>Date</th><th>De</th><th>Vers</th><th>Motif</th><th>Par</th></tr>
      <c:forEach var="h" items="${changements}">
        <tr><td>${u:datetime(h.dateChangement)}</td><td><c:out value="${h.ancienneClasse.code}"/></td><td><c:out value="${h.nouvelleClasse.code}"/></td><td><c:out value="${h.motif}"/></td><td><c:out value="${h.effectuePar}"/></td></tr>
      </c:forEach>
    </table>
  </c:if>
</div>

<c:if test="${not empty dettes}">
  <div class="card">
    <h2>Dettes (UE à rattraper)</h2>
    <table>
      <tr><th>UE</th><th>Année d'origine</th><th>État</th><th></th></tr>
      <c:forEach var="d" items="${dettes}">
        <tr><td><c:out value="${d.ue.code}"/> — <c:out value="${d.ue.intitule}"/></td><td><c:out value="${d.anneeOrigine}"/></td>
          <td><span class="badge ${d.soldee ? 'ok' : 'ko'}">${d.soldee ? 'soldée' : 'à rattraper'}</span></td>
          <td><c:if test="${not d.soldee and pageContext.request.isUserInRole('DIRECTEUR')}">
            <form method="post" action="${ctx}/directeur/dettes" class="inline">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="id" value="${d.id}"><input type="hidden" name="etudiantId" value="${etudiant.id}">
              <button class="small" type="submit">Solder</button></form></c:if></td></tr>
      </c:forEach>
    </table>
  </div>
</c:if>

<c:if test="${not empty solde}">
  <div class="card">
    <h2>Situation financière (année en cours)</h2>
    <p>Total dû : <b>${u:money(solde.du)}</b> · Payé : <b>${u:money(solde.paye)}</b> · Reste : <b>${u:money(solde.reste)}</b></p>
    <table>
      <tr><th>Versement</th><th>Date</th><th class="num">Montant</th><th class="num">Cumul</th><th class="num">Reste</th></tr>
      <c:forEach var="v" items="${echeancier}">
        <tr><td>n°${v.paiement.tranche}</td><td>${u:datetime(v.paiement.datePaiement)}</td><td class="num">${u:money(v.paiement.montant)}</td><td class="num">${u:money(v.cumul)}</td><td class="num">${u:money(v.reste)}</td></tr>
      </c:forEach>
    </table>
  </div>
</c:if>

<c:if test="${not empty bulletins}">
  <div class="card">
    <h2>Bulletins</h2>
    <table>
      <tr><th>Année</th><th>Document</th><th>Session</th><th class="num">Moyenne</th><th>Décision</th><th>Rang</th><th></th></tr>
      <c:forEach var="b" items="${bulletins}">
        <tr><td><c:out value="${b.anneeAcademique}"/></td>
          <td>${b.type.libelle}<c:if test="${b.semestre > 0}"> S${b.semestre}</c:if></td><td>${b.session.libelle}</td>
          <td class="num">${b.moyenneGenerale}</td><td>${b.decision.libelle}</td><td>${b.rang}/${b.effectif}</td>
          <td><a class="btn small secondary" href="${ctx}/api/bulletins/${b.id}">PDF</a></td></tr>
      </c:forEach>
    </table>
  </div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
