<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<c:if test="${not empty erreur}"><div class="alert alert-error"><c:out value="${erreur}"/></div></c:if>
<c:if test="${not empty etudiant}">
  <p><b><c:out value="${etudiant.nomComplet}"/></b> — <c:out value="${etudiant.matricule}"/> — <c:out value="${etudiant.classe.libelle}"/></p>

  <div class="card">
    <h2>Mes bulletins</h2>
    <c:choose>
      <c:when test="${empty bulletins}"><p class="muted">Aucun bulletin disponible pour le moment.</p></c:when>
      <c:otherwise>
        <table>
          <tr><th>Année</th><th>Classe</th><th class="num">Moyenne</th><th>Mention</th><th>Rang</th><th>Décision</th><th></th></tr>
          <c:forEach var="b" items="${bulletins}">
            <tr>
              <td><c:out value="${b.anneeAcademique}"/></td><td><c:out value="${b.classe.code}"/></td>
              <td class="num">${b.moyenneGenerale}</td><td><c:out value="${b.mention}"/></td><td>${b.rang}/${b.effectif}</td>
              <td><span class="badge ${b.decision == 'ADMIS' ? 'ok' : 'ko'}">${b.decision}</span></td>
              <td>
                <a class="btn small" href="${ctx}/api/bulletins/${b.id}">Bulletin PDF</a>
                <a class="btn small secondary" href="${ctx}/api/bulletins/${b.id}/releve">Relevé PDF</a>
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
        <p>Moyenne générale : <b>${resultat.calcul.moyenneGenerale}</b> / 20 — ${resultat.calcul.decision} — rang ${resultat.rang}/${resultat.effectif}</p>
      </c:when>
      <c:otherwise><p class="muted"><c:out value="${infoResultat}"/></p></c:otherwise>
    </c:choose>
  </div>

  <div class="card">
    <h2>Situation financière</h2>
    <p>Dû : <b>${u:money(solde.du)}</b> · Payé : <b>${u:money(solde.paye)}</b> · Reste : <b>${u:money(solde.reste)}</b></p>
    <table>
      <tr><th>Date</th><th>Référence</th><th>Motif</th><th class="num">Montant</th><th></th></tr>
      <c:forEach var="p" items="${historique}">
        <tr><td>${u:datetime(p.datePaiement)}</td><td><c:out value="${p.reference}"/></td><td>${p.motif}</td><td class="num">${u:money(p.montant)}</td>
          <td><a class="btn small secondary" href="${ctx}/api/paiements/${p.id}/recu">Reçu PDF</a></td></tr>
      </c:forEach>
    </table>
  </div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
