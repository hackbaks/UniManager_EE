<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <h2>Nouvel utilisateur</h2>
  <form method="post" action="${ctx}/admin/utilisateurs">
    <input type="hidden" name="_csrf" value="${csrfToken}">
    <input type="hidden" name="action" value="creer">
    <div class="form-row">
      <label>Login <input name="login" required pattern="[A-Za-z0-9._@\-]{3,60}"></label>
      <label>Nom complet <input name="nomComplet" required></label>
      <label>Email <input type="email" name="email" required></label>
      <label>Mot de passe (8 min.) <input type="password" name="motDePasse" minlength="8" required autocomplete="new-password"></label>
    </div>
    <div class="form-row"><div class="checks">
      <c:forEach var="r" items="${roles}"><label><input type="checkbox" name="roles" value="${r.code}"> <c:out value="${r.libelle}"/></label></c:forEach>
    </div></div>
    <button type="submit">Créer</button>
  </form>
</div>
<div class="card">
  <h2>Utilisateurs (${fn:length(utilisateurs)})</h2>
  <table>
    <tr><th>Login</th><th>Nom</th><th>Email</th><th>Rôles</th><th>Statut</th><th>Dernière connexion</th><th>Actions</th></tr>
    <c:forEach var="x" items="${utilisateurs}">
      <tr>
        <td><c:out value="${x.login}"/></td>
        <td><c:out value="${x.nomComplet}"/></td>
        <td><c:out value="${x.email}"/></td>
        <td>
          <form method="post" action="${ctx}/admin/utilisateurs" class="inline">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <input type="hidden" name="action" value="roles">
            <input type="hidden" name="id" value="${x.id}">
            <span class="checks">
              <c:forEach var="r" items="${roles}"><label><input type="checkbox" name="roles" value="${r.code}" ${x.hasRole(r.code) ? 'checked' : ''}> <c:out value="${r.code}"/></label></c:forEach>
            </span>
            <button class="small secondary" type="submit">Enregistrer</button>
          </form>
        </td>
        <td><span class="badge ${x.actif ? 'ok' : 'ko'}">${x.actif ? 'Actif' : 'Désactivé'}</span></td>
        <td>${u:datetime(x.derniereConnexion)}</td>
        <td>
          <form method="post" action="${ctx}/admin/utilisateurs" class="inline">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <input type="hidden" name="action" value="activer">
            <input type="hidden" name="id" value="${x.id}">
            <input type="hidden" name="actif" value="${not x.actif}">
            <button class="small secondary" type="submit">${x.actif ? 'Désactiver' : 'Activer'}</button>
          </form>
          <form method="post" action="${ctx}/admin/utilisateurs" class="inline" onsubmit="return confirm('Réinitialiser le mot de passe ?')">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <input type="hidden" name="action" value="reset">
            <input type="hidden" name="id" value="${x.id}">
            <button class="small secondary" type="submit">Réinitialiser mdp</button>
          </form>
        </td>
      </tr>
    </c:forEach>
  </table>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
