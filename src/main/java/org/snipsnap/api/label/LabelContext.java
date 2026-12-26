package org.snipsnap.api.label;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.label.Label;

/**
 * A class holding context information about a Label. Subclasses can add all sorts of things so that
 * LabelSerializers can make use of it.
 *
 * @author gis
 */

public class LabelContext {
  public org.snipsnap.api.label.Label label;
  public org.snipsnap.api.snip.Snip snip;

  public LabelContext() {
  }

  public LabelContext(org.snipsnap.api.snip.Snip snip, org.snipsnap.api.label.Label label) {
    this.snip = snip;
    this.label = label;
  }

  public org.snipsnap.api.snip.Snip getSnip() {
    return snip;     
  }

  public Label getLabel() {
    return label;
  }
}
