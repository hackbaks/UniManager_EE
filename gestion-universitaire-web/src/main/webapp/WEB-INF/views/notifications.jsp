<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <form method="post" action="${ctx}/app/notifications" style="margin-bottom:10px">
    <input type="hidden" name="_csrf" value="${csrfToken}">
    <button class="small secondary" type="submit">Tout marquer comme lu</button>
  </form>
  <table>
    <c:forEach var="n" items="${notifications}">
      <tr>
        <td style="width:150px" class="muted">${u:datetime(n.dateCreation)}</td>
        <td><c:if test="${not n.lue}"><span class="badge ko">nouveau</span> </c:if><b><c:out value="${n.titre}"/></b>
          <div style="white-space:pre-line"><c:out value="${n.message}"/></div></td>
      </tr>
    </c:forEach>
    <c:if test="${empty notifications}"><tr><td class="muted">Aucune notification.</td></tr></c:if>
  </table>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
