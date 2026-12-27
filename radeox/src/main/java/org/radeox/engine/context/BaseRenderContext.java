package org.radeox.engine.context;

import org.radeox.api.engine.context.RenderContext;

import java.util.Map;

/**
 * @author Stephan J. Schmidt
 */
public class BaseRenderContext implements RenderContext {
  private Map<String, Object> parameters;

  public Map<String, Object> getParameters() {
    return parameters;
  }

  public void setParameters(Map<String, Object> parameters) {
    this.parameters = parameters;
  }
}
