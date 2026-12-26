<%@ page import="org.snipsnap.api.app.Application,
                 org.snipsnap.api.config.Configuration"%>
 <%--
  ** Template for redirection the root page to the start page
  ** @author Matthias L. Jugel
  ** @version $Id$
  --%>

<%
  org.snipsnap.api.config.Configuration snipConfig = org.snipsnap.api.app.Application.get().getConfiguration();
  response.sendRedirect(snipConfig.getSnipUrl(snipConfig.getStartSnip()));
  return;
%>