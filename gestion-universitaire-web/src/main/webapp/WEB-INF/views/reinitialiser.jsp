<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card login-box">
  <c:choose>
    <c:when test="${valide}">
      <form method="post" action="${ctx}/reinitialiser">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <input type="hidden" name="jeton" value="<c:out value='${jeton}'/>">
        <label>Nouveau mot de passe <input type="password" name="nouveau" minlength="8" required autocomplete="new-password"></label>
        <label>Confirmation <input type="password" name="confirmation" minlength="8" required autocomplete="new-password"></label>
        <p class="muted">8 caractères minimum, avec au moins une lettre et un chiffre.</p>
        <button type="submit">Enregistrer</button>
      </form>
    </c:when>
    <c:otherwise>
      <div class="alert alert-error">Ce lien est invalide ou a expiré.</div>
      <p><a href="${ctx}/mot-de-passe-oublie">Faire une nouvelle demande</a></p>
    </c:otherwise>
  </c:choose>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
