package org.snipsnap.net;

import org.junit.jupiter.api.Test;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.StringTemplateResolver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PagesTest {
  private static final Path TEMPLATES = Path.of("src/main/resources/templates");

  private static List<Path> templates() throws IOException {
    try (Stream<Path> files = Files.walk(TEMPLATES)) {
      return files.filter(file -> file.toString().endsWith(".html")).toList();
    }
  }

  private static void check(String regex, BiConsumer<Path, String> check) throws IOException {
    Pattern pattern = Pattern.compile(regex);
    for (Path file : templates()) {
      Matcher matcher = pattern.matcher(Files.readString(file));
      while (matcher.find()) {
        check.accept(file, matcher.group(1));
      }
    }
  }

  @Test
  public void testTextsExist() throws IOException {
    assertFalse(templates().isEmpty());
    ResourceBundle pages = ResourceBundle.getBundle("i18n.messages", Locale.ENGLISH);
    ResourceBundle setup = ResourceBundle.getBundle("i18n.setup", Locale.ENGLISH);
    check("#\\{([\\w.]+)", (file, key) ->
      assertTrue((file.startsWith(TEMPLATES.resolve("setup")) ? setup : pages).containsKey(key), file + ": " + key));
  }

  @Test
  public void testPartsExist() throws IOException {
    check("~\\{([\\w/]+)( ::[^}]*)?}", (file, part) -> assertTrue(Files.exists(TEMPLATES.resolve(part + ".html")), file + ": " + part));
  }

  @Test
  public void testParametersOfTexts() {
    SpringTemplateEngine engine = new SpringTemplateEngine();
    engine.setTemplateResolver(new StringTemplateResolver());
    engine.setMessageResolver(new PageMessages());
    Context context = new Context(Locale.ENGLISH, Map.of("name", "<b>", PageMessages.BUNDLE, "i18n.messages"));
    assertTrue(engine.process("<p th:text=\"#{dialog.back.to(${name})}\"></p>", context).endsWith("&lt;b&gt;</p>"));
    assertEquals("<p>???no.such.text???</p>", engine.process("<p th:text=\"#{no.such.text}\"></p>", context));
  }
}
