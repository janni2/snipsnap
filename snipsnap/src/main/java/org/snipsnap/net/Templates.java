package org.snipsnap.net;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.snipsnap.util.ResourceManager;
import org.springframework.beans.factory.annotation.Value;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.io.IOException;
import java.util.Map;

/**
 * The templates in <code>src/main/resources/templates</code>. They work before the installation, too.
 */
public class Templates {
  private static final String DIRECTORY = "templates/";
  private static final String EXTENSION = ".html";

  private final SpringTemplateEngine engine = new SpringTemplateEngine();

  /**
   * @param cached false to see changed templates without a restart
   */
  public Templates(@Value("${snipsnap.cache-templates:true}") boolean cached) {
    ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver(Templates.class.getClassLoader());
    resolver.setPrefix(DIRECTORY);
    resolver.setSuffix(EXTENSION);
    resolver.setTemplateMode(TemplateMode.HTML);
    resolver.setCharacterEncoding("UTF-8");
    resolver.setCacheable(cached);
    engine.setTemplateResolver(resolver);
    engine.setMessageResolver(new PageMessages());
  }

  public boolean exists(String template) {
    return Templates.class.getClassLoader().getResource(DIRECTORY + template + EXTENSION) != null;
  }

  /**
   * @param texts name of the bundle with the texts of the page
   */
  public void write(String template, String texts, Map<String, Object> variables,
                    HttpServletRequest request, HttpServletResponse response) throws IOException {
    WebContext context = new WebContext(
      JakartaServletWebApplication.buildApplication(request.getServletContext()).buildExchange(request, response),
      ResourceManager.getLocale(texts), variables);
    context.setVariable(PageMessages.BUNDLE, texts);
    // nothing is sent before the page is complete, so that a mistake leads to the page for errors
    String html = engine.process(template, context);
    response.setContentType("text/html; charset=UTF-8");
    response.getWriter().write(html);
  }
}
