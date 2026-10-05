<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card login-box">
  <c:choose>
    <c:when test="${envoye}">
      <div class="alert alert-success">Si un compte correspond, un email contenant un lien de réinitialisation (valable 30 minutes) vient d'être envoyé.</div>
      <p><a href="${ctx}/login">Retour à la connexion</a></p>
    </c:when>
    <c:otherwise>
      <p>Saisissez votre login ou votre email : vous recevrez un lien pour choisir un nouveau mot de passe.</p>
      <form method="post" action="${ctx}/mot-de-passe-oublie">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <label>Login ou email <input name="identifiant" required autofocus></label>
        <button type="submit">Envoyer le lien</button>
      </form>
      <p style="margin-top:12px"><a href="${ctx}/login">Retour à la connexion</a></p>
    </c:otherwise>
  </c:choose>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
