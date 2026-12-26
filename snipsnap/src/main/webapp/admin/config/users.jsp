<%@ page import="java.util.*,
                 org.snipsnap.api.config.Configuration,
                 org.snipsnap.api.app.Application,
                 org.snipsnap.api.container.Components,
                 org.snipsnap.user.UserManager"%>
 <%--
  ** User management
  ** @author Matthias L. Jugel
  ** @version $Id$
  --%>

<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<fmt:setBundle basename="i18n.setup" scope="page" />

<c:choose>
  <c:when test="${not empty edit}">
    <c:import url="config/users.edit.jsp"/>
  </c:when>
  <c:otherwise>
    <div class="users">
      <c:import url="config/users.list.jsp"/>
    </div>
  </c:otherwise>
</c:choose>
