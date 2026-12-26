<%--
  ** Snip comments display template.
  ** @author Matthias L. Jugel
  ** @version $Id$
  --%>

<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="http://snipsnap.com/snipsnap" prefix="s" %>

<div class="snip-wrapper">
 <%-- include snip header and content --%>
 <c:import url="util/snip-base.jsp" />
 <%-- comments --%>
 <div class="snip-comments">
  <c:forEach items="${snip.comments.comments}" var="comment" >
   <%-- title/header of a comment --%>
   <div class="comment-title">
    <a name="<c:out value='${comment.name}'/>"/>
    <h2 class="comment-name">
     <a href="raw/<c:out value='${comment.name}'/>"><s:image name="Icon-Comment"/></a> <c:out value="${comment.modified['short']}" escapeXml="false" />
     <a href="comments/<c:out value='${snip.nameEncoded}'/>#<c:out value='${comment.name}'/>"><s:image name="Icon-Permalink"/></a>
    </h2>
    <s:check permission="EDIT_COMMENT" context="${comment}">
      <div class="comment-buttons">[<a href="exec/edit?name=<c:out value='${comment.nameEncoded}'/>"><fmt:message key="menu.edit"/></a>]
      <s:check permission="REMOVE_COMMENT" context="${comment}">
         [<form style="display:inline" method="post" action="exec/remove" enctype="multipart/form-data" onsubmit="return confirm('<fmt:message key="dialog.deleteSnipSure"/>');"><input type="hidden" name="name" value="<c:out value='${comment.name}'/>"/><button type="submit" style="background:none;border:0;padding:0;margin:0;width:auto;font:inherit;color:inherit;text-decoration:underline;cursor:pointer"><fmt:message key="menu.delete"/></button></form>]
      </s:check>
      </div>
    </s:check>
   </div>
   <%-- content --%>
   <div class="comment-content"><c:out value="${comment.XMLContent}" escapeXml="false" /></div>
  </c:forEach>
  <%-- input field --%>
  <s:check permission="POST_COMMENT" context="${snip}">
   <div class="comment-input">
    <a name="post"></a>
    <c:if test="${not empty preview}"><div class="preview"><div class="comment-content"><c:out value="${preview}" escapeXml="false"/></div></div></c:if>
    <form class="form" name="f" method="post" action="exec/storecomment#post" enctype="multipart/form-data">
     <table>
      <tr><td><textarea name="content" type="text" cols="80" rows="20" tabindex="0"><c:out value="${content}" escapeXml="true"/></textarea></td></tr>
      <tr><td class="form-buttons">
       <input value="<fmt:message key='dialog.preview'/>" name="preview" type="submit"/>
       <input value="<fmt:message key='post.comment'/>" name="save" type="submit"/>
       <input value="<fmt:message key='dialog.cancel'/>" name="cancel" type="submit"/>
      </td></tr>
     </table>
     <input name="comment" type="hidden" value="<c:out value="${snip.name}"/>"/>
     <input name="referer" type="hidden" value="<c:out value="${header.referer}"/>"/>
    </form>
   </div>
  </s:check>
  <s:check permission="POST_COMMENT" context="${snip}" invert="true" >
    <fmt:message key="login.please">
      <fmt:param><fmt:message key="post.comment"/></fmt:param>
    </fmt:message>
  </s:check>
 </div>
</div>


