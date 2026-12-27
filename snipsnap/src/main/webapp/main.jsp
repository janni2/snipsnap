 <%--
  ** Main layout template.
  ** @author Matthias L. Jugel
  ** @version $Id$
  --%>

<%@ page import="org.snipsnap.api.snip.SnipSpace,
                 org.snipsnap.api.app.Application,
                 org.snipsnap.api.container.Components,
                 org.snipsnap.api.snip.Snip,
                 java.util.Collection,
                 org.snipsnap.api.label.Label,
                 org.snipsnap.net.filter.ReadGuard,
                 org.snipsnap.snip.label.TypeLabel"%>
<%@ page pageEncoding="iso-8859-1" %>
<%-- the login page must not show any content to somebody who may not read --%>
<% boolean mayRead = ReadGuard.mayRead(Application.get().getConfiguration(), Application.get().getUser());
   pageContext.setAttribute("mayRead", Boolean.valueOf(mayRead)); %>
<% response.setContentType("text/html; charset="+Application.get().getConfiguration().getEncoding()); %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="http://snipsnap.com/snipsnap" prefix="s" %>

<!DOCTYPE html>
<html lang="<c:out value='${app.configuration.locale.language}'/>">
 <head>
  <!-- base of this document to make all links relative -->
  <base href="<c:out value='${app.configuration.url}/'/>"/>
  <meta charset="<c:out value='${app.configuration.encoding}'/>"/>
  <meta name="viewport" content="width=device-width, initial-scale=1"/>
  <meta name="generator" content="SnipSnap/<c:out value="${app.configuration.version}"/>"/>
  <s:geoUrl/>
  <!-- aggregrator related info -->
  <link rel="EditURI" type="application/rsd+xml" title="RSD" href="<c:out value='${app.configuration.url}/exec/rsd'/>"/>
  <c:choose>
   <c:when test="${not snip.weblog}">
    <link rel="alternate" type="application/rss+xml" title="RSS" href="<c:out value='${app.configuration.url}/exec/rss'/>"/>
   </c:when>
   <c:otherwise>
    <link rel="alternate" type="application/rss+xml" title="RSS" href="<c:out value='${app.configuration.url}/exec/rss?snip=${snip.nameEncoded}'/>"/>
   </c:otherwise>
  </c:choose>
  <link rel="index" href="<c:out value='${app.configuration.url}/space/snipsnap-index'/>"/>
  <!-- icons and stylesheet -->
  <link rel="shortcut icon" href="<c:out value='${app.configuration.url}/favicon.ico'/>"/>
  <link rel="icon" href="<c:out value='${app.configuration.url}/favicon.ico'/>"/>
  <link rel="stylesheet" href="<c:out value='${app.configuration.url}/theme/default.css'/>"/>
  <!-- title of this document -->
  <title><c:out value="${app.configuration.name}" default="SnipSnap"/> :: <c:out value="${snip.name}"/></title>
 </head>
 <body>
 <header id="page-header">
  <div id="page-logo">
   <c:choose>
    <c:when test="${not mayRead}"><c:out value="${app.configuration.name}" default="SnipSnap"/></c:when>
    <c:when test="${snip.name==app.configuration.startSnip && not(empty app.configuration.logo)}"><s:image root="SnipSnap/config" name="${app.configuration.logo}" alt="${app.configuration.name}"/></c:when>
    <c:when test="${snip.name!=app.configuration.startSnip && not(empty app.configuration.logo)}"><a href="<c:out value='${app.configuration.url}'/>" accesskey="1"><s:image root="SnipSnap/config" name="${app.configuration.logo}" alt="${app.configuration.name}"/></a></c:when>
    <c:when test="${snip.name==app.configuration.startSnip && empty app.configuration.logo}"><c:out value="${app.configuration.name}" default="SnipSnap"/></c:when>
    <c:otherwise><a href="<c:out value='${app.configuration.url}'/>" accesskey="1"><c:out value="${app.configuration.name}" default="SnipSnap"/></a></c:otherwise>
   </c:choose>
  </div>
  <div id="page-title">
   <div id="page-tagline"><c:out value="${app.configuration.tagline}"/></div>
   <nav id="page-buttons"><c:import url="util/mainbuttons.jsp"/></nav>
   <c:if test="${mayRead}">
    <form id="page-search" role="search" method="get" action="space/snipsnap-search">
     <input type="search" name="query" value="<c:out value='${param.query}'/>" aria-label="<fmt:message key='menu.search'/>" placeholder="<fmt:message key='menu.search'/>"/>
     <button type="submit"><fmt:message key="menu.search"/></button>
    </form>
   </c:if>
  </div>
 </header>
  <div id="page-wrapper">
   <main id="page-content">
    <c:import url="${page}"/>
   </main>
   <%
     SnipSpace space = Components.getComponent(SnipSpace.class);
     for(int i = 1; mayRead && (space.exists("snipsnap-portlet-"+i) || space.exists("SnipSnap/portlet/"+i)); i++) {
       Snip snip = space.load("snipsnap-portlet-"+i);
       if(null == snip) {
         snip = space.load("SnipSnap/portlet/" + i);
       }
       pageContext.setAttribute("portlet", snip);
       pageContext.removeAttribute("view_handler");
       pageContext.removeAttribute("mime_type");

           String viewHandler;
           String type;
           Collection<Label> mimeTypes = snip.getLabels().getLabels("TypeLabel");
           if (!mimeTypes.isEmpty()) {
             for (Label label : mimeTypes) {
               TypeLabel typeLabel = (TypeLabel) label;
               viewHandler = typeLabel.getViewHandler();
               // search for default handler if non found
               if (null == viewHandler) {
                 viewHandler = TypeLabel.getViewHandler(typeLabel.getTypeValue());
               }

               if (null != viewHandler) {
                 type = typeLabel.getTypeValue();
                 pageContext.setAttribute("view_handler", viewHandler);
                 pageContext.setAttribute("mime_type", type);
                 break;
               }
             }
           }

   %>
    <aside id="page-portlet-<%=i%>-wrapper">
     <div id="page-portlet-<%=i%>">
       <%-- if there is a special view handler, use it, else display standard page --%>
       <c:choose>
         <c:when test="${not empty(view_handler)}">
           <c:catch var="error">
             <c:import url="/plugin/${view_handler}"/>
           </c:catch>
         </c:when>
         <c:otherwise>
           <c:out value="${portlet.XMLContent}" escapeXml="false" />
         </c:otherwise>
       </c:choose>
     </div>
    </aside>
   <% } %>
  </div>
  <footer id="page-bottom"><c:if test="${mayRead}"><s:snip name="snipsnap-copyright"/></c:if></footer>
 <script>
  // diagrams are described in the page and drawn in the browser
  if (document.querySelector("pre.mermaid")) {
    const script = document.createElement("script");
    script.src = "mermaid/mermaid.min.js";
    script.onload = () => {
      const [r, g, b, alpha = 1] = getComputedStyle(document.body).backgroundColor.match(/[\d.]+/g).map(Number);
      const dark = alpha > 0 && r + g + b < 384;
      mermaid.initialize({startOnLoad: false, securityLevel: "strict", theme: dark ? "dark" : "default"});
      mermaid.run();
    };
    document.body.append(script);
  }
 </script>
 </body>
</html>