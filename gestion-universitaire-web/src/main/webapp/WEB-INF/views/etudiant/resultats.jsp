<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<c:if test="${not empty erreur}"><div class="alert alert-error"><c:out value="${erreur}"/></div></c:if>
<c:if test="${not empty etudiant}">
  <div style="display:flex;gap:16px;align-items:center;margin-bottom:14px">
    <c:if test="${etudiant.photo}"><img src="${ctx}/app/photo?id=${etudiant.id}" alt="" width="64" height="78" style="object-fit:cover;border-radius:6px;border:1px solid var(--border)"></c:if>
    <div><b><c:out value="${etudiant.nomComplet}"/></b> — <c:out value="${etudiant.matricule}"/><br><c:out value="${etudiant.classe.libelle}"/> · <a href="${ctx}/app/etudiant?id=${etudiant.id}">Ma fiche</a></div>
  </div>

  <div class="card">
    <h2>Mes bulletins et relevés</h2>
    <c:choose>
      <c:when test="${empty bulletins}"><p class="muted">Aucun bulletin disponible pour le moment.</p></c:when>
      <c:otherwise>
        <table>
          <tr><th>Année</th><th>Document</th><th>Session</th><th class="num">Moyenne</th><th>Mention</th><th>Rang</th><th>Décision du jury</th><th></th></tr>
          <c:forEach var="b" items="${bulletins}">
            <tr>
              <td><c:out value="${b.anneeAcademique}"/></td>
              <td>${b.type.libelle}<c:if test="${b.semestre > 0}"> — S${b.semestre}</c:if></td>
              <td>${b.session.libelle}</td>
              <td class="num">${b.moyenneGenerale}</td><td><c:out value="${b.mention}"/></td><td>${b.rang}/${b.effectif}</td>
              <td><span class="badge ${b.decision.reussite ? 'ok' : 'ko'}">${b.decision.libelle}</span></td>
              <td>
                <a class="btn small" href="${ctx}/api/bulletins/${b.id}">Bulletin PDF</a>
                <c:if test="${b.type == 'ANNUEL'}"><a class="btn small secondary" href="${ctx}/api/bulletins/${b.id}/releve">Relevé de notes</a></c:if>
              </td>
            </tr>
          </c:forEach>
        </table>
      </c:otherwise>
    </c:choose>
  </div>

  <div class="card">
    <h2>Détail de l'année en cours</h2>
    <c:choose>
      <c:when test="${not empty resultat}">
        <table>
          <tr><th>UE</th><th>Matière</th><th class="num">Coef.</th><th class="num">Note</th><th class="num">Moy. UE</th><th>Crédits</th></tr>
          <c:forEach var="ue" items="${resultat.calcul.ues}">
            <c:forEach var="m" items="${ue.matieres}" varStatus="s">
              <tr>
                <td><c:if test="${s.first}"><c:out value="${ue.code}"/> <c:out value="${ue.intitule}"/></c:if></td>
                <td><c:out value="${m.intitule}"/></td><td class="num">${m.coefficient}</td>
                <td class="num">${empty m.note ? '—' : m.note}</td>
                <td class="num"><c:if test="${s.first}">${empty ue.moyenne ? '—' : ue.moyenne}</c:if></td>
                <td><c:if test="${s.first}">${ue.validee ? ue.credits : 0}/${ue.credits}</c:if></td>
              </tr>
            </c:forEach>
          </c:forEach>
        </table>
        <p>Moyenne générale : <b>${resultat.calcul.moyenneGenerale}</b> / 20 — ${resultat.calcul.decision.libelle} — rang ${resultat.rang}/${resultat.effectif} — crédits ${resultat.calcul.creditsValides}/${resultat.calcul.creditsTotal}</p>
      </c:when>
      <c:otherwise><p class="muted"><c:out value="${infoResultat}"/></p></c:otherwise>
    </c:choose>
  </div>

  <c:if test="${not empty dettes}">
    <div class="card">
      <h2>Mes dettes (UE à rattraper)</h2>
      <table>
        <c:forEach var="d" items="${dettes}"><tr><td><c:out value="${d.ue.code}"/> — <c:out value="${d.ue.intitule}"/></td><td><c:out value="${d.anneeOrigine}"/></td>
          <td><span class="badge ${d.soldee ? 'ok' : 'ko'}">${d.soldee ? 'soldée' : 'à rattraper'}</span></td></tr></c:forEach>
      </table>
    </div>
  </c:if>

  <div class="card">
    <h2>Situation financière</h2>
    <p>Total dû : <b>${u:money(solde.du)}</b> · Payé : <b>${u:money(solde.paye)}</b> · Reste à payer : <b>${u:money(solde.reste)}</b></p>
    <c:if test="${not empty planning}">
      <h2>Échéancier prévu</h2>
      <table>
        <tr><th>Tranche</th><th>Date limite</th><th class="num">Montant</th><th>État</th></tr>
        <c:forEach var="e" items="${planning}"><tr><td>${e.echeance.numero}</td><td>${u:date(e.echeance.dateLimite)}</td><td class="num">${u:money(e.echeance.montant)}</td>
          <td><span class="badge ${e.statut == 'PAYEE' ? 'ok' : (e.statut == 'EN_RETARD' ? 'ko' : '')}">${e.statut == 'PAYEE' ? 'payée' : (e.statut == 'EN_RETARD' ? 'en retard' : 'à venir')}</span></td></tr></c:forEach>
      </table>
      <h2 style="margin-top:14px">Versements</h2>
    </c:if>
    <table>
      <tr><th>Versement</th><th>Date</th><th>Référence</th><th class="num">Montant</th><th class="num">Reste</th><th></th></tr>
      <c:forEach var="v" items="${echeancier}">
        <tr><td>n°${v.paiement.tranche}</td><td>${u:datetime(v.paiement.datePaiement)}</td><td><c:out value="${v.paiement.reference}"/></td>
          <td class="num">${u:money(v.paiement.montant)}</td><td class="num">${u:money(v.reste)}</td>
          <td><a class="btn small secondary" href="${ctx}/api/paiements/${v.paiement.id}/recu">Reçu PDF</a></td></tr>
      </c:forEach>
    </table>
  </div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
