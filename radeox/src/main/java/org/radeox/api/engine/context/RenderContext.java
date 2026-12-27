package org.radeox.api.engine.context;

import java.util.Map;

/**
 * What a page is rendered with.
 *
 * @author Stephan J. Schmidt
 */
public interface RenderContext {
  /** The parameters of the request, escaped, or null. */
  Map<String, Object> getParameters();

  void setParameters(Map<String, Object> parameters);
}
