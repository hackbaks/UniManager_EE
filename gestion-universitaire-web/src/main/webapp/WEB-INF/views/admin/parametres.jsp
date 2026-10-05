<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <form method="post" action="${ctx}/admin/parametres">
    <input type="hidden" name="_csrf" value="${csrfToken}">
    <div class="form-row" style="flex-direction:column;align-items:stretch;max-width:520px">
      <c:forEach var="p" items="${parametres}">
        <label><c:out value="${p.key}"/> <input name="${p.key}" value="<c:out value='${p.value}'/>" required></label>
      </c:forEach>
    </div>
    <button type="submit">Enregistrer</button>
  </form>
  <p class="muted">Année académique au format 2025-2026. Les frais et le seuil de validation doivent être des nombres positifs.</p>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
