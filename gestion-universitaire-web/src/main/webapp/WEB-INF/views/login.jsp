<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card login-box">
  <c:if test="${erreur}"><div class="alert alert-error">Identifiants invalides ou compte désactivé.</div></c:if>
  <form method="post" action="${ctx}/login" autocomplete="on">
    <label>Login <input name="login" required autofocus autocomplete="username"></label>
    <label>Mot de passe <input name="motDePasse" type="password" required autocomplete="current-password"></label>
    <button type="submit">Se connecter</button>
  </form>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
