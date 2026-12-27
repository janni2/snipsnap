<%@ page pageEncoding="iso-8859-1" %><%--
--%><%@ page contentType="text/xml; charset=UTF-8"%><%--
--%><%@ page import="org.snipsnap.api.snip.SnipSpace"%><%--
--%><?xml version="1.0" encoding="utf-8"?>
<%@ taglib uri="jakarta.tags.core" prefix="c" %><%-- hack to remove linefeed
--%><%@ taglib uri="http://snipsnap.com/snipsnap" prefix="s" %><%--
--%><!-- name="generator" content="SnipSnap/<c:out value="${config.version}"/>" -->
<rsd version="1.0" xmlns="http://archipelago.phrasewise.com/rsd" >
<service>
  <engineName>SnipSnap</engineName>
  <engineLink>http://snipsnap.org</engineLink>
  <homePageLink><c:out value="${url}/${snip.nameEncoded}"/></homePageLink>
  <apis>
   <api name="MetaWeblog" preferred="true" apiLink="<c:out value="${baseurl}"/>/RPC2" blogID="<c:out value="${snip.name}"/>"/>
   <api name="Blogger" preferred="false" apiLink="<c:out value="${baseurl}"/>/RPC2" blogID="<c:out value="${snip.name}"/>"/>
  </apis>
</service>
</rsd>