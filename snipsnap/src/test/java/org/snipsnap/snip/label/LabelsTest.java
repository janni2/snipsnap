/*
 * Copyright (c) 2004 Thomas Mohaupt
 * All Rights Reserved.
 *
 * --LICENSE NOTICE--
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 * --LICENSE NOTICE--
 */
package org.snipsnap.snip.label;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Collection;

import org.snipsnap.api.snip.Snip;
import org.snipsnap.snip.SnipImpl;
import org.snipsnap.api.label.Label;
import org.snipsnap.api.label.Labels;
import org.snipsnap.snip.SnipTestSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * LabelsTest
 *
 */
public class LabelsTest extends SnipTestSupport {
  private Labels m_emptyLabels;
  private Labels m_filledLabels;
  private int m_numberOfLabels;
  private Snip m_aSnip;

  @BeforeEach
  protected void setUp() throws Exception {
    startComponents();
    m_aSnip = new SnipImpl("Labeled Snip", "Test Content");
    m_emptyLabels = new Labels();
    m_filledLabels = new Labels(m_aSnip, "SnipLabel:Type:Template"
        + "|SnipLabel:Category:zz"
        + "|SnipLabel:Category:yy"
        + "|SnipLabel:Category:xx"
    );
    m_numberOfLabels = 4;
    super.setUp();
  }

  @Test
  public void testInitLabels() {
    Collection<Label> c = m_emptyLabels.getAll();
    assertTrue(c.isEmpty());

    c = m_filledLabels.getAll();
    assertTrue(!c.isEmpty());
  }

  @Test
  public void testGetAll() {
    assertEquals(0, m_emptyLabels.getAll().size());
    assertEquals(m_numberOfLabels, m_filledLabels.getAll().size());
  }

  @Test
  public void testAddLabel() {
    Label label = new SnipLabel();
    m_emptyLabels.addLabel(label);
    m_filledLabels.addLabel(label);
    assertEquals(1, m_emptyLabels.getAll().size());
    assertEquals(m_numberOfLabels + 1, m_filledLabels.getAll().size());
  }

  @Test
  public void testLabelsOfAnUnknownTypeAreKept() {
    Labels labels = new Labels(m_aSnip, "TypeLabel:Type:Meeting|SnipLabel:word:value");
    assertEquals("Meeting", labels.getLabel("Type").getValue());
    assertEquals("SnipLabel", labels.getLabel("Type").getType());
    assertEquals(2, new Labels(m_aSnip, labels.toString()).getAll().size());
  }

  protected void getLabels(Labels aLabels, String name) {
    int before = aLabels.getAll().size();

    Label c1 = new SnipLabel("Category", "1");
    Label c2 = new SnipLabel("Category", "2");
    Label c3 = new SnipLabel("Category", "3");
    Label t1 = new SnipLabel("Type", "1");
    Label t2 = new SnipLabel("Type", "2");

    aLabels.addLabel(c1);
    aLabels.addLabel(c2);
    aLabels.addLabel(c3);
    aLabels.addLabel(t1);
    aLabels.addLabel(t2);

    Collection<Label> coll = aLabels.getAll();
    assertEquals(before + 5, coll.size());

    assertTrue(coll.contains(c1));
    assertTrue(coll.contains(c2));
    assertTrue(coll.contains(c3));
    assertTrue(coll.contains(t1));
    assertTrue(coll.contains(t2));
  }

  @Test
  public void testGetLabels() {
    getLabels(m_emptyLabels, "m_emptyLabels");
    getLabels(m_filledLabels, "m_filledLabels");
  }

  protected void removeLabels(Labels aLabels, String name) {
    int before = aLabels.getAll().size();

    Label c1 = new SnipLabel("Category", "1");
    Label c2 = new SnipLabel("Category", "2");
    Label t1 = new SnipLabel("Type", "1");

    aLabels.addLabel(c1);
    aLabels.addLabel(c2);
    aLabels.addLabel(t1);

    aLabels.removeLabel(c2.getName(), c2.getValue());
    aLabels.removeLabel(t1.getName(), t1.getValue());
    aLabels.removeLabel(c1.getName(), c1.getValue());

    Collection<Label> coll = aLabels.getAll();
    assertEquals(before, coll.size());

    assertTrue(!coll.contains(c1), name + ": remove labels");
    assertTrue(!coll.contains(c2), name + ": remove labels");
    assertTrue(!coll.contains(t1), name + ": remove labels");

    //assertTrue(false);
  }

  protected void removeOneLabel(Labels aLabels, String name) {
    try {
      aLabels.removeLabel("any", "any");
    } catch (Exception ex) {
      assertTrue(false, name + ": remove not existing label");
      ex.printStackTrace();
    }

    int before = aLabels.getAll().size();

    Label c1 = new SnipLabel("Category", "1");
    aLabels.addLabel(c1);

    aLabels.removeLabel(c1.getName(), c1.getValue());

    Collection<Label> coll = aLabels.getAll();
    assertEquals(before, coll.size(), name + ": remove a label");

    assertTrue(!coll.contains(c1), name + ": remove right label");
  }

  @Test
  public void testRemoveOneLabel() {
    removeOneLabel(m_emptyLabels, "m_emptyLabels");
    removeOneLabel(m_filledLabels, "m_filledLabels");
  }

  @Test
  public void testRemoveLabels() {
    removeLabels(m_emptyLabels, "m_emptyLabels");
    removeLabels(m_filledLabels, "m_filledLabels");
  }

}
