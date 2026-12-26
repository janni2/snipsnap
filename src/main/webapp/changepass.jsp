<%--
  ** Template for password changing from a pw key
  ** @author Stephan J. Schmidt
  ** @version $Id$
  --%>

<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="http://snipsnap.com/snipsnap" prefix="s" %>

<div class="snip-wrapper">
 <div class="snip-title"><h1 class="snip-name"><fmt:message key="user.password.change.title"/></h1></div>
 <div class="snip-content">
   <%-- display error message --%>
   <c:if test="${error != null}">
    <div class="error"><fmt:message key="${error}"/><p/></div>
   </c:if>
   <p><fmt:message key="user.password.enter"/></p>
   <%-- the login form --%>
   <form class="form" method="post" action="exec/changepass">
    <table>
     <c:if test="${empty param['key']}">
      <tr><td><label for="key"><fmt:message key="user.password.key"/></label></td><td><input id="key" name="key" type="text" size="40" value="" autocomplete="off" tabindex="0"/></td></tr>
     </c:if>
     <tr><td><label for="password"><fmt:message key="user.password.new"/></label></td><td><input id="password" name="password" type="password" size="20" value="" tabindex="0"/></td></tr>
     <tr><td><label for="password"><fmt:message key="user.password.verify"/></label></td><td><input id="password2" name="password2" type="password" size="20" value="" tabindex="0"/></td></tr>
     <tr><td class="form-buttons" colspan="2">
      <input value="<fmt:message key='user.passwort.change'/>" name="ok" type="submit" tabindex="0"/>
      <input value="<fmt:message key='dialog.cancel'/>" name="cancel" type="submit" tabindex="0"/>
     </td></tr>
    </table>
    <c:if test="${!empty param['key']}">
     <input name="key" type="hidden" value="<c:out value="${param['key']}"/>"/>
    </c:if>
   </form>
 </div>
</div>
