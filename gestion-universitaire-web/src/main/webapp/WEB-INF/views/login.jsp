<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card login-box">
  <c:if test="${erreur}"><div class="alert alert-error">Identifiants invalides ou compte désactivé.</div></c:if>
  <c:if test="${not empty verrou}"><div class="alert alert-error">Compte verrouillé après plusieurs échecs. Réessayez dans <c:out value="${verrou}"/> minute(s) ou <a href="${ctx}/mot-de-passe-oublie">réinitialisez votre mot de passe</a>.</div></c:if>
  <c:if test="${reinitialise}"><div class="alert alert-success">Mot de passe modifié : vous pouvez vous connecter.</div></c:if>
  <form method="post" action="${ctx}/login" autocomplete="on">
    <label>Login <input name="login" required autofocus autocomplete="username"></label>
    <label>Mot de passe <input name="motDePasse" type="password" required autocomplete="current-password"></label>
    <button type="submit">Se connecter</button>
  </form>
  <p style="margin-top:12px"><a href="${ctx}/mot-de-passe-oublie">Mot de passe oublié ?</a></p>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
