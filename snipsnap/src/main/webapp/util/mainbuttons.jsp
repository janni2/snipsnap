<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="http://snipsnap.com/snipsnap" prefix="s" %>

<span class="sep">[ </span><c:choose>
 <c:when test="${snip.name==app.configuration.startSnip}"><span class="inactive"><fmt:message key="menu.start"/></span></c:when>
 <c:otherwise><a href="space/<c:out value='${app.configuration.startSnip}'/>"><fmt:message key="menu.start"/></a></c:otherwise>
</c:choose><span class="sep"> | </span><a href="space/snipsnap-index"><fmt:message key="menu.index"/></a><span class="sep"> | </span>
<c:if test="${not app.user.guest}"><span class="user"><fmt:message key="menu.loggedIn"><fmt:param><c:out value="${app.user.login}"/></fmt:param></fmt:message></span><span class="sep"> | </span><a href="exec/authenticate?logoff=true"><fmt:message key="menu.logoff"/></a></c:if>
<c:if test="${app.user.guest}"><a href="exec/login.jsp"><fmt:message key="menu.login"/></a>
<c:if test="${app.configuration.allowRegister}">
  <span class="sep"><fmt:message key="menu.or"/> </span><a href="exec/register.jsp"><fmt:message key="menu.register"/></a>
</c:if>
</c:if>
<s:check permission="POST_BLOG" context="${requestScope.snip}"><span class="sep"> | </span>
  <c:choose>
    <c:when test="${snip.weblog}">
       <a href="exec/post.jsp?name=<c:out value='${requestScope.snip}'/>">
       <fmt:message key="menu.post"/></a>
    </c:when>
    <c:otherwise>
       <a href="exec/post.jsp?name=<c:out value='${app.configuration.startSnip}'/>">
       <fmt:message key="menu.post"/></a>
   </c:otherwise>
  </c:choose>
</s:check>
<c:if test="${app.user.admin}"><span class="sep"> | </span><a href="admin/configure"><fmt:message key="menu.setup"/></a></c:if><span class="sep"> ]</span>
