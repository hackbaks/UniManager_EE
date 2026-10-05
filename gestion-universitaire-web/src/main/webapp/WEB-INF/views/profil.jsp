<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <p><b><c:out value="${profil.nomComplet}"/></b> — <c:out value="${profil.login}"/> — <c:out value="${profil.email}"/></p>
  <p>Rôles : <c:out value="${profil.rolesLibelle}"/> · Dernière connexion : ${u:datetime(profil.derniereConnexion)}</p>
</div>
<div class="card">
  <h2>Changer mon mot de passe</h2>
  <form method="post" action="${ctx}/app/profil">
    <input type="hidden" name="_csrf" value="${csrfToken}">
    <div class="form-row">
      <label>Ancien <input type="password" name="ancien" required autocomplete="current-password"></label>
      <label>Nouveau (8 car. min., lettre + chiffre) <input type="password" name="nouveau" minlength="8" required autocomplete="new-password"></label>
      <label>Confirmation <input type="password" name="confirmation" minlength="8" required autocomplete="new-password"></label>
      <button type="submit">Modifier</button>
    </div>
  </form>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
