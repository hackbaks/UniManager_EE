<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <form method="get" action="${ctx}/rapports/consulter" class="form-row">
    <label>Rapport
      <select name="type" required>
        <option value="">— choisir —</option>
        <c:forEach var="t" items="${types}"><option value="${t}" ${type == t ? 'selected' : ''}>${t.libelle}</option></c:forEach>
      </select>
    </label>
    <label>Année académique
      <select name="annee"><c:forEach var="a" items="${annees}"><option value="${a}" ${annee == a ? 'selected' : ''}>${a}</option></c:forEach></select>
    </label>
    <label>Classe (si applicable)
      <select name="classeId"><option value="">Toutes</option>
        <c:forEach var="c" items="${classes}"><option value="${c.id}" ${classeId == c.id ? 'selected' : ''}><c:out value="${c.code}"/></option></c:forEach>
      </select>
    </label>
    <button type="submit">Afficher</button>
  </form>
</div>
<c:if test="${not empty rapport}">
  <div class="card">
    <h2><c:out value="${rapport.titre}"/></h2>
    <p>
      <a class="btn small" href="${ctx}/rapports/consulter?type=${type}&classeId=${classeId}&annee=${annee}&format=pdf">Export PDF</a>
      <a class="btn small secondary" href="${ctx}/rapports/consulter?type=${type}&classeId=${classeId}&annee=${annee}&format=xlsx">Export Excel</a>
    </p>
    <table>
      <tr><c:forEach var="c" items="${rapport.colonnes}"><th><c:out value="${c}"/></th></c:forEach></tr>
      <c:forEach var="l" items="${rapport.lignes}">
        <tr><c:forEach var="v" items="${l}"><td><c:out value="${v}"/></td></c:forEach></tr>
      </c:forEach>
      <c:if test="${empty rapport.lignes}"><tr><td colspan="${fn:length(rapport.colonnes)}" class="muted">Aucune donnée.</td></tr></c:if>
    </table>
  </div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
