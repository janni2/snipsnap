<%@ page import="java.util.*,
                 org.snipsnap.api.config.Configuration"%>
 <%--
  ** Permission settings
  ** @author Matthias L. Jugel
  ** @version $Id$
  --%>

<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>

<fmt:setBundle basename="i18n.setup" scope="page" />

<table>
  <tr>
    <td><fmt:message key="config.app.perm.read.text"/></td>
    <td>
      <fmt:message key="config.app.perm.read"/><br/>
      <input type="checkbox" name="app.perm.read" value="allow"
        <c:if test="${newconfig.permRead == 'allow'}">checked="checked"</c:if>>
    </td>
  </tr>
  <tr>
    <td><fmt:message key="config.app.perm.register.text"/></td>
    <td>
      <fmt:message key="config.app.perm.register"/><br/>
      <input type="checkbox" name="app.perm.register" value="allow"
        <c:if test="${newconfig.permRegister == 'allow'}">checked="checked"</c:if>>
    </td>
  </tr>
  <tr>
    <td><fmt:message key="config.app.perm.weblogsPing.text"/></td>
    <td>
      <fmt:message key="config.app.perm.weblogsPing"/><br/>
      <input type="checkbox" name="app.perm.weblogsPing" value="allow"
        <c:if test="${newconfig.permWeblogsPing == 'allow'}">checked="checked"</c:if>>
    </td>
  </tr>
    <tr>
    <td><fmt:message key="config.app.perm.notification.text"/></td>
    <td>
      <fmt:message key="config.app.perm.notification"/><br/>
      <input type="checkbox" name="app.perm.notification" value="allow"
        <c:if test="${newconfig.permNotification == 'allow'}">checked="checked"</c:if>>
    </td>
  </tr>
  <tr>
    <td><fmt:message key="config.app.perm.externalImages.text"/></td>
    <td>
      <fmt:message key="config.app.perm.externalImages"/><br/>
      <input type="checkbox" name="app.perm.externalImages" value="allow"
        <c:if test="${newconfig.permExternalImages == 'allow'}">checked="checked"</c:if>>
    </td>
  </tr>
    <tr>
    <td><fmt:message key="config.app.perm.multiplePosts.text"/></td>
    <td>
      <fmt:message key="config.app.perm.multiplePosts"/><br/>
      <input disabled="disabled" type="checkbox" name="app.perm.multiplePosts" value="allow"
        <c:if test="${newconfig.permMultiplePosts == 'allow'}">checked="checked"</c:if>>
    </td>
  </tr>
</table>
