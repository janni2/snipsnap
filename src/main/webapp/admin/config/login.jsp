 <%--
  ** login dialog
  ** @author Matthias L. Jugel
  ** @version $Id$
  --%>

<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<fmt:setBundle basename="i18n.setup" scope="page" />

<table>
  <tr>
    <td><fmt:message key="config.login.text"/></td>
    <td>
      <fmt:message key="config.login"/><br/>
      <input type="password" name="key" value=""/>
    </td>
  </tr>
</table>