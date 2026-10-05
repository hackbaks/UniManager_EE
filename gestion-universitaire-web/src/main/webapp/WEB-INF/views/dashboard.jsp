<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<p class="muted">Année académique <b><c:out value="${annee}"/></b></p>
<c:if test="${not empty stats}">
  <div class="grid">
    <div class="stat"><b>${stats.nbEtudiants}</b><span>Étudiants (tous dossiers)</span></div>
    <div class="stat"><b>${stats.nbInscrits}</b><span>Inscrits en <c:out value="${annee}"/></span></div>
    <div class="stat"><b>${stats.nbDossiersEnAttente}</b><span>Dossiers en attente</span></div>
    <div class="stat"><b>${stats.tauxReussite} %</b><span>Taux de réussite (${stats.nbAdmis} / ${stats.nbBulletins})</span></div>
    <div class="stat"><b>${u:money(stats.montantEncaisse)} <c:out value="${devise}"/></b><span>Montant encaissé</span></div>
    <div class="stat"><b>${u:money(stats.montantAttendu)} <c:out value="${devise}"/></b><span>Montant attendu</span></div>
  </div>
</c:if>
<div class="card">
  <h2>Bienvenue</h2>
  <p>Utilisez le menu pour accéder aux fonctions de votre rôle. Les statistiques sont mises en cache 60 secondes.</p>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
