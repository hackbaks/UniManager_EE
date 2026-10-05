<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/layout/taglibs.jspf" %>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card">
  <p>Année en cours : <b><c:out value="${apercu.anneeCourante}"/></b>. La clôture :</p>
  <ul>
    <li>pré-inscrit les étudiants <b>admis</b> (et admis avec dette) dans la <b>classe suivante</b> de leur classe, et les <b>redoublants</b> dans leur classe actuelle (inscriptions « en attente » à valider par le Service Inscription) ;</li>
    <li>enregistre les <b>dettes UE</b> des étudiants admis avec dette ;</li>
    <li>ouvre la nouvelle année comme année courante. Les ajournés ne sont pas pré-inscrits.</li>
  </ul>
  <p class="muted">Le résultat retenu est celui du rattrapage s'il existe, sinon celui de la session normale. Une classe sans « classe suivante » est une fin de cycle (définissez-la dans <a href="${ctx}/directeur/referentiel">Filières, UE, matières</a>).</p>
</div>
<div class="card">
  <h2>Situation des classes</h2>
  <table>
    <tr><th>Classe</th><th class="num">Effectif</th><th>Résultats</th><th class="num">Admis</th><th class="num">Redoublent</th><th class="num">Ajournés</th><th>Classe suivante</th></tr>
    <c:forEach var="l" items="${apercu.lignes}">
      <tr>
        <td><c:out value="${l.classe.code}"/></td><td class="num">${l.effectif}</td>
        <td><span class="badge ${l.resultatsValides ? 'ok' : 'ko'}">${l.resultatsValides ? 'validés' : 'non validés'}</span></td>
        <td class="num">${l.admis}</td><td class="num">${l.redoublants}</td><td class="num">${l.ajournes}</td>
        <td><c:choose><c:when test="${empty l.classeSuivante}"><span class="muted">fin de cycle</span></c:when><c:otherwise><c:out value="${l.classeSuivante.code}"/></c:otherwise></c:choose></td>
      </tr>
    </c:forEach>
  </table>
</div>
<c:choose>
  <c:when test="${apercu.pret}">
    <div class="card">
      <form method="post" action="${ctx}/directeur/annee" onsubmit="return confirm('Clôturer définitivement l\'année ?')">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <div class="form-row">
          <label>Nouvelle année académique <input name="nouvelleAnnee" required value="<c:out value='${apercu.anneeProposee}'/>" pattern="\d{4}-\d{4}"></label>
          <label class="checks"><span><input type="checkbox" name="confirmation" value="1"> Je confirme la clôture de <c:out value="${apercu.anneeCourante}"/></span></label>
          <button type="submit">Clôturer l'année</button>
        </div>
      </form>
    </div>
  </c:when>
  <c:otherwise>
    <div class="alert alert-error"><b>Clôture impossible pour le moment :</b>
      <ul><c:forEach var="b" items="${apercu.blocages}"><li><c:out value="${b}"/></li></c:forEach></ul></div>
  </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
