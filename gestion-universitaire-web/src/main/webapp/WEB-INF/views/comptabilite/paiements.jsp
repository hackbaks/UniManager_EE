<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <form method="get" action="${ctx}/comptabilite/paiements" class="form-row">
    <label>Rechercher un étudiant <input name="q" value="<c:out value='${q}'/>" placeholder="nom, matricule, email"></label>
    <button type="submit">Rechercher</button>
    <a class="btn secondary" href="${ctx}/comptabilite/paiements?export=1">Export Excel (année courante)</a>
  </form>
  <c:if test="${not empty resultats}">
    <table>
      <tr><th>Matricule</th><th>Nom</th><th>Dossier</th><th></th></tr>
      <c:forEach var="e" items="${resultats}">
        <tr>
          <td><c:out value="${e.matricule}"/></td><td><c:out value="${e.nomComplet}"/></td><td>${e.statut}</td>
          <td><a class="btn small" href="${ctx}/comptabilite/paiements?etudiantId=${e.id}">Ouvrir</a></td>
        </tr>
      </c:forEach>
    </table>
  </c:if>
</div>
<c:if test="${not empty etudiant}">
  <div class="card">
    <h2><c:out value="${etudiant.nomComplet}"/> — <c:out value="${etudiant.matricule}"/></h2>
    <p>Dû : <b>${u:money(solde.du)}</b> · Payé : <b>${u:money(solde.paye)}</b> · Reste : <b>${u:money(solde.reste)}</b></p>
    <form method="post" action="${ctx}/comptabilite/paiements" class="form-row">
      <input type="hidden" name="_csrf" value="${csrfToken}">
      <input type="hidden" name="etudiantId" value="${etudiant.id}">
      <label>Montant <input name="montant" required inputmode="decimal"></label>
      <label>Motif <select name="motif"><c:forEach var="m" items="${motifs}"><option>${m}</option></c:forEach></select></label>
      <label>Mode <select name="mode"><c:forEach var="m" items="${modes}"><option>${m}</option></c:forEach></select></label>
      <button type="submit">Enregistrer le paiement</button>
    </form>
    <h2>Échéancier et historique (année en cours)</h2>
    <table>
      <tr><th>Versement</th><th>Date</th><th>Référence</th><th>Motif</th><th>Mode</th><th class="num">Montant</th><th class="num">Cumul</th><th class="num">Reste à payer</th><th>Caissier</th><th></th></tr>
      <c:forEach var="v" items="${echeancier}">
        <tr>
          <td>n°${v.paiement.tranche}</td><td>${u:datetime(v.paiement.datePaiement)}</td><td><c:out value="${v.paiement.reference}"/></td><td>${v.paiement.motif}</td><td>${v.paiement.mode}</td>
          <td class="num">${u:money(v.paiement.montant)}</td><td class="num">${u:money(v.cumul)}</td><td class="num">${u:money(v.reste)}</td><td><c:out value="${v.paiement.enregistrePar}"/></td>
          <td><a class="btn small secondary" href="${ctx}/api/paiements/${v.paiement.id}/recu">Reçu PDF</a>
            <form method="post" action="${ctx}/comptabilite/paiements" class="inline" onsubmit="return confirm('Annuler ce paiement ?')">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="annuler">
              <input type="hidden" name="etudiantId" value="${etudiant.id}"><input type="hidden" name="paiementId" value="${v.paiement.id}">
              <input name="motif" placeholder="motif" required style="min-width:80px;width:110px">
              <button class="small danger" type="submit">Annuler</button>
            </form></td>
        </tr>
      </c:forEach>
      <c:if test="${empty echeancier}"><tr><td colspan="10" class="muted">Aucun versement actif cette année.</td></tr></c:if>
    </table>
    <c:forEach var="p" items="${historique}"><c:if test="${p.annule}">
      <p class="muted">⚠ Annulé : <c:out value="${p.reference}"/> (${u:money(p.montant)}) le ${u:datetime(p.dateAnnulation)} par <c:out value="${p.annulePar}"/> — <c:out value="${p.motifAnnulation}"/></p>
    </c:if></c:forEach>

    <h2 style="margin-top:16px">Échéancier prévisionnel</h2>
    <form method="post" action="${ctx}/comptabilite/paiements" class="form-row">
      <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="planifier"><input type="hidden" name="etudiantId" value="${etudiant.id}">
      <label>Nombre de tranches <input type="number" name="nbTranches" min="1" max="12" value="3" style="min-width:80px"></label>
      <label>Première échéance <input type="date" name="premiereDate" required></label>
      <label>Intervalle (mois) <input type="number" name="intervalle" min="1" max="12" value="1" style="min-width:80px"></label>
      <button class="secondary" type="submit">${empty planning ? 'Planifier' : 'Replanifier'}</button>
    </form>
    <c:if test="${not empty planning}">
      <table>
        <tr><th>Tranche</th><th>Date limite</th><th class="num">Montant</th><th class="num">Cumul prévu</th><th>État</th></tr>
        <c:forEach var="e" items="${planning}">
          <tr><td>${e.echeance.numero}</td><td>${u:date(e.echeance.dateLimite)}</td><td class="num">${u:money(e.echeance.montant)}</td><td class="num">${u:money(e.cumulPrevu)}</td>
            <td><span class="badge ${e.statut == 'PAYEE' ? 'ok' : (e.statut == 'EN_RETARD' ? 'ko' : '')}">${e.statut == 'PAYEE' ? 'payée' : (e.statut == 'EN_RETARD' ? 'en retard' : 'à venir')}</span></td></tr>
        </c:forEach>
      </table>
    </c:if>
  </div>
</c:if>
<div class="card">
  <h2>Derniers paiements</h2>
  <table>
    <tr><th>Date</th><th>Référence</th><th>Étudiant</th><th class="num">Montant</th></tr>
    <c:forEach var="p" items="${recents}">
      <tr>
        <td>${u:datetime(p.datePaiement)}</td><td><c:out value="${p.reference}"/></td>
        <td><c:out value="${p.etudiant.nomComplet}"/></td><td class="num">${u:money(p.montant)}</td>
      </tr>
    </c:forEach>
  </table>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
