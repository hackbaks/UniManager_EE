<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <c:choose>
    <c:when test="${empty matieres}"><p class="muted">Aucune matière ne vous est affectée pour le moment.</p></c:when>
    <c:otherwise>
      <form method="get" action="${ctx}/enseignant/notes" class="form-row">
        <label>Matière
          <select name="matiereId" required>
            <option value="">— choisir —</option>
            <c:forEach var="m" items="${matieres}"><option value="${m.id}" ${matiereId == m.id ? 'selected' : ''}><c:out value="${m.ue.classe.code}"/> · <c:out value="${m.code}"/> — <c:out value="${m.intitule}"/> (coef <c:out value="${m.coefficient}"/>)</option></c:forEach>
          </select>
        </label>
        <button type="submit">Afficher la classe</button>
      </form>
    </c:otherwise>
  </c:choose>
</div>
<c:if test="${not empty matiereId}">
  <div class="card">
    <c:choose>
      <c:when test="${empty etudiants}"><p class="muted">Aucun étudiant inscrit dans cette classe pour l'année courante.</p></c:when>
      <c:otherwise>
        <form method="post" action="${ctx}/enseignant/notes">
          <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="matiereId" value="${matiereId}">
          <table>
            <tr><th>Matricule</th><th>Étudiant</th><th>Note /20</th><th>Saisie par</th></tr>
            <c:forEach var="e" items="${etudiants}">
              <tr>
                <td><c:out value="${e.matricule}"/></td>
                <td><c:out value="${e.nomComplet}"/></td>
                <td><input name="note_${e.id}" inputmode="decimal" style="min-width:90px" value="${notes[e.id].valeur}"></td>
                <td class="muted"><c:out value="${notes[e.id].saisiePar}"/> ${u:datetime(notes[e.id].dateSaisie)}</td>
              </tr>
            </c:forEach>
          </table>
          <p><button type="submit">Enregistrer les notes</button> <span class="muted">Les notes sont verrouillées après validation des résultats.</span></p>
        </form>
      </c:otherwise>
    </c:choose>
  </div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
