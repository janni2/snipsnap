package org.snipsnap.net;

import org.snipsnap.util.ResourceManager;
import org.thymeleaf.context.ITemplateContext;
import org.thymeleaf.messageresolver.AbstractMessageResolver;

import java.text.MessageFormat;
import java.util.ResourceBundle;

/**
 * Finds the texts of pages in the language of the browser.
 */
class PageMessages extends AbstractMessageResolver {
  private final String bundle;

  PageMessages(String bundle) {
    this.bundle = bundle;
  }

  @Override
  public String resolveMessage(ITemplateContext context, Class<?> origin, String key, Object[] parameters) {
    ResourceBundle texts = ResourceManager.getBundle(bundle);
    if (!texts.containsKey(key)) {
      return null;
    }
    String text = texts.getString(key);
    // a text without parameters may contain single quotes and braces
    return parameters == null || parameters.length == 0 ? text
      : new MessageFormat(text, texts.getLocale()).format(parameters);
  }

  @Override
  public String createAbsentMessageRepresentation(ITemplateContext context, Class<?> origin, String key, Object[] parameters) {
    return "???" + key + "???";
  }
}
