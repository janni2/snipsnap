package org.snipsnap.net;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.net.filter.ReadGuard;
import org.springframework.beans.factory.annotation.Value;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;

/**
 * Writes pages with the templates in <code>src/main/resources/templates</code>. What a page shows is
 * in the directory <code>page</code>, <code>frame.html</code> is around it. A page without a template is a JSP.
 */
public class Pages {
  private static final String DIRECTORY = "templates/";
  private static final String EXTENSION = ".html";

  private final SpringTemplateEngine engine = new SpringTemplateEngine();
  private final SnipSpace space;

  /**
   * @param cached false to see changed templates without a restart
   */
  public Pages(SnipSpace space, @Value("${snipsnap.cache-templates:true}") boolean cached) {
    this.space = space;
    ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver(Pages.class.getClassLoader());
    resolver.setPrefix(DIRECTORY);
    resolver.setSuffix(EXTENSION);
    resolver.setTemplateMode(TemplateMode.HTML);
    resolver.setCharacterEncoding("UTF-8");
    resolver.setCacheable(cached);
    engine.setTemplateResolver(resolver);
    engine.setMessageResolver(new PageMessages("i18n.messages"));
  }

  /**
   * @param page name of the page, like "login"
   * @return false if there is no such page, then nothing is written
   */
  public boolean write(String page, HttpServletRequest request, HttpServletResponse response)
    throws ServletException, IOException {
    String jsp = null;
    if (!hasTemplate(page)) {
      if (request.getServletContext().getResource("/" + page + ".jsp") == null) {
        return false;
      }
      jsp = include("/" + page + ".jsp", request, response);
    }
    Application app = Application.get();
    PageTools tools = new PageTools(space, app.getUser(), request.getHeader("Referer"));
    WebContext context = new WebContext(
      JakartaServletWebApplication.buildApplication(request.getServletContext()).buildExchange(request, response),
      tools.getLocale(), Map.of("app", app, "tools", tools,
        "mayRead", ReadGuard.mayRead(app.getConfiguration(), app.getUser())));
    context.setVariable("page", page);
    context.setVariable("jsp", jsp);
    // nothing is sent before the page is complete, so that a mistake leads to the page for errors
    String html = engine.process("frame", context);
    response.setContentType("text/html; charset=UTF-8");
    response.getWriter().write(html);
    return true;
  }

  private static boolean hasTemplate(String page) {
    return page.matches("[a-z]+") && Pages.class.getClassLoader().getResource(DIRECTORY + "page/" + page + EXTENSION) != null;
  }

  private static String include(String path, HttpServletRequest request, HttpServletResponse response)
    throws ServletException, IOException {
    StringWriter content = new StringWriter();
    PrintWriter writer = new PrintWriter(content);
    RequestDispatcher dispatcher = request.getRequestDispatcher(path);
    dispatcher.include(request, new HttpServletResponseWrapper(response) {
      @Override
      public PrintWriter getWriter() {
        return writer;
      }
    });
    writer.flush();
    return content.toString();
  }
}
