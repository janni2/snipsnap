<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="http://snipsnap.com/snipsnap" prefix="s" %>

<s:check permission="EDIT_SNIP" context="${snip}"><span class="sep">[</span><a class="primary" href="exec/edit?name=<c:out value='${snip.nameEncoded}'/>"><fmt:message key="menu.edit"/></a><span class="sep">]</span></s:check>
<c:if test="${snip.version > 1}"><span class="sep">[</span><a href="exec/history?name=<c:out value='${snip.nameEncoded}'/>"><fmt:message key="menu.history"/></a><span class="sep">]</span></c:if>
<details class="more">
 <summary><fmt:message key="menu.more"/></summary>
 <div>
<c:if test="${snip.version > 1}"><span class="sep">[</span><a href="exec/diff?name=<c:out value='${snip.nameEncoded}'/>&amp;oldVersion=<c:out value="${snip.version-1}"/>&amp;newVersion=<c:out value="${snip.version}"/>"><fmt:message key="menu.diff"/></a><span class="sep">]</span></c:if>
<s:check permission="VIEW_RAW_SNIP" context="${snip}"><span class="sep">[</span><a href="raw/<c:out value='${snip.nameEncoded}'/>"><fmt:message key="menu.view"/></a><span class="sep">]</span></s:check>
<s:check permission="CREATE_SNIP" context="${snip}"><span class="sep">[</span><a href="exec/new?parent=<c:out value='${snip.nameEncoded}'/>"><fmt:message key="menu.new"/></a><span class="sep">]</span></s:check>
<s:check permission="COPY_SNIP" context="${snip}"><span class="sep">[</span><a href="exec/copy?snip=<c:out value='${snip.nameEncoded}'/>"><fmt:message key="menu.copy"/></a><span class="sep">]</span></s:check>
<span class="sep">[</span><a href="rdf/<c:out value='${snip.nameEncoded}'/>">rdf</a><span class="sep">]</span>
<s:check permission="REMOVE_SNIP" context="${snip}"><form class="delete" method="post" action="exec/remove" enctype="multipart/form-data" onsubmit="return confirm('<fmt:message key="dialog.deleteSnipSure"/>');"><input type="hidden" name="name" value="<c:out value='${snip.name}'/>"/><button type="submit"><fmt:message key="menu.delete"/></button></form></s:check>
 </div>
</details>
<%-- keep extra --%>
<s:check permission="VIEW_PERMISSIONS" context="${snip}"><div class="permissions"><c:out value="${snip.permissions}"/></div></s:check>
