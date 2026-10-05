<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <h2>Mes classes</h2>
  <table>
    <tr><th>Classe</th><th>Filière</th><th>Niveau</th><th class="num">Effectif (année en cours)</th><th>Mes matières</th></tr>
    <c:forEach var="c" items="${classes}">
      <tr>
        <td><c:out value="${c.classe.code}"/> — <c:out value="${c.classe.libelle}"/></td>
        <td><c:out value="${c.classe.filiere.libelle}"/></td><td><c:out value="${c.classe.niveau.code}"/></td>
        <td class="num">${c.effectif}</td>
        <td><c:forEach var="m" items="${c.matieres}" varStatus="s"><c:out value="${m.code}"/><c:if test="${not s.last}">, </c:if></c:forEach></td>
      </tr>
    </c:forEach>
    <c:if test="${empty classes}"><tr><td colspan="5" class="muted">Aucune classe ne vous est attribuée pour le moment.</td></tr></c:if>
  </table>
</div>
<div class="card">
  <h2>Mes cours</h2>
  <table>
    <tr><th>Code</th><th>Matière</th><th>UE</th><th>Semestre</th><th class="num">Coef.</th><th class="num">Crédits UE</th><th></th></tr>
    <c:forEach var="m" items="${cours}">
      <tr>
        <td><c:out value="${m.code}"/></td><td><c:out value="${m.intitule}"/></td><td><c:out value="${m.ue.code}"/></td>
        <td>S${m.ue.semestre}</td><td class="num">${m.coefficient}</td><td class="num">${m.ue.credits}</td>
        <td><a class="btn small" href="${ctx}/enseignant/notes?matiereId=${m.id}">Saisir les notes</a></td>
      </tr>
    </c:forEach>
  </table>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
