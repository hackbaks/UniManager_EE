<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%
    Integer code = (Integer) request.getAttribute("jakarta.servlet.error.status_code");
    Throwable t = (Throwable) request.getAttribute("jakarta.servlet.error.exception");
    boolean refus = code != null && code == 403;
    for (Throwable c = t; c != null && !refus; c = c.getCause()) {
        refus = c instanceof com.unimanager.ejb.exception.AccesRefuseException || c instanceof jakarta.ejb.EJBAccessException;
    }
    if (refus) response.setStatus(403);
    request.setAttribute("refus", refus);
    request.setAttribute("introuvable", code != null && code == 404);
    request.setAttribute("titre", "Erreur");
%>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <c:choose>
    <c:when test="${introuvable}">Page introuvable.</c:when>
    <c:when test="${refus}">Accès refusé : vous n'avez pas les droits nécessaires.</c:when>
    <c:otherwise>Une erreur est survenue. Réessayez ou contactez l'administrateur.</c:otherwise>
  </c:choose>
  <p><a href="${ctx}/app/dashboard">Retour au tableau de bord</a></p>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
