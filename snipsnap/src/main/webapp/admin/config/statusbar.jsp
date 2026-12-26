 <%--
  ** status bar
  ** @author Matthias L. Jugel
  ** @version $Id$
  --%>

<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<fmt:setBundle basename="i18n.setup" scope="page" />

<c:set var="percentage" value="${param.statusCurrent * 100 / param.statusMax}" scope="request"/>
<fmt:message key="${param.statusMessage}">
  <fmt:param value="${percentage}"/>
</fmt:message><br/>
<table class="statusbar">
  <tr>
    <c:forEach begin="0" end="99" step="10" var="completed" >
      <td <c:if test="${percentage > completed}">class="completed"</c:if>></td>
    </c:forEach>
  </tr>
</table>