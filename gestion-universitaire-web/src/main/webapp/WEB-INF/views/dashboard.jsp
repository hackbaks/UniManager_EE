<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<p class="muted">Année académique <b><c:out value="${annee}"/></b></p>

<c:if test="${not empty statsAdmin}">
  <h2>Administration</h2>
  <div class="grid">
    <div class="stat"><b>${statsAdmin.nbEtudiants}</b><span>Étudiants (hors archivés)</span></div>
    <div class="stat"><b>${statsAdmin.nbEnseignants}</b><span>Enseignants</span></div>
    <div class="stat"><b>${statsAdmin.nbUtilisateurs}</b><span>Utilisateurs</span></div>
    <div class="stat"><b>${statsAdmin.nbInscriptions}</b><span>Inscriptions validées</span></div>
    <div class="stat"><b>${statsAdmin.nbInscriptionsEnAttente}</b><span>Inscriptions en attente</span></div>
  </div>
</c:if>

<c:if test="${not empty statsCompta}">
  <h2>Comptabilité</h2>
  <div class="grid">
    <div class="stat"><b>${u:money(statsCompta.montantEncaisse)} <c:out value="${devise}"/></b><span>Montant encaissé (${statsCompta.nbPaiements} versements)</span></div>
    <div class="stat"><b>${u:money(statsCompta.resteAPayer)} <c:out value="${devise}"/></b><span>Montant restant à payer</span></div>
    <div class="stat"><b>${u:money(statsCompta.montantAttendu)} <c:out value="${devise}"/></b><span>Montant attendu</span></div>
    <div class="stat"><b>${statsCompta.nbDebiteurs}</b><span>Étudiants débiteurs</span></div>
  </div>
  <div class="card">
    <h2>Recettes par mois</h2>
    <table>
      <tr><th>Mois</th><th class="num">Montant</th></tr>
      <c:forEach var="m" items="${statsCompta.recettesParMois}"><tr><td><c:out value="${m.key}"/></td><td class="num">${u:money(m.value)}</td></tr></c:forEach>
      <c:if test="${empty statsCompta.recettesParMois}"><tr><td colspan="2" class="muted">Aucun paiement.</td></tr></c:if>
    </table>
    <h2 style="margin-top:14px">Recettes par motif</h2>
    <table>
      <c:forEach var="m" items="${statsCompta.recettesParMotif}"><tr><td><c:out value="${m.key}"/></td><td class="num">${u:money(m.value)}</td></tr></c:forEach>
    </table>
  </div>
</c:if>

<c:if test="${not empty statsDirection}">
  <h2>Direction des études</h2>
  <div class="grid">
    <div class="stat"><b>${statsDirection.tauxReussite} %</b><span>Taux de réussite (${statsDirection.nbReussites} / ${statsDirection.nbResultats})</span></div>
  </div>
  <div class="card">
    <h2>Classement des filières (taux de réussite)</h2>
    <table>
      <tr><th>#</th><th>Filière</th><th class="num">Étudiants</th><th class="num">Réussites</th><th class="num">Taux</th></tr>
      <c:forEach var="f" items="${statsDirection.classementFilieres}" varStatus="s">
        <tr><td>${s.count}</td><td><c:out value="${f.libelle}"/></td><td class="num">${f.total}</td><td class="num">${f.reussites}</td><td class="num"><b>${f.taux} %</b></td></tr>
      </c:forEach>
      <c:if test="${empty statsDirection.classementFilieres}"><tr><td colspan="5" class="muted">Aucun résultat validé.</td></tr></c:if>
    </table>
    <h2 style="margin-top:14px">Effectifs par niveau</h2>
    <table>
      <c:forEach var="n" items="${statsDirection.effectifsParNiveau}"><tr><td><c:out value="${n.key}"/></td><td class="num">${n.value}</td></tr></c:forEach>
      <c:if test="${empty statsDirection.effectifsParNiveau}"><tr><td class="muted">Aucune inscription validée.</td></tr></c:if>
    </table>
  </div>
</c:if>

<c:if test="${empty statsAdmin and empty statsCompta and empty statsDirection}">
  <div class="card">
    <h2>Bienvenue</h2>
    <p>Utilisez le menu pour accéder aux fonctions de votre rôle. Vos notifications sont accessibles via la cloche 🔔.</p>
  </div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
