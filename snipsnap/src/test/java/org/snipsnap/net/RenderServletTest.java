package org.snipsnap.net;

import org.junit.jupiter.api.Test;
import org.snipsnap.graph.builder.StringTreeBuilder;
import org.snipsnap.graph.graph.Node;
import org.snipsnap.graph.graph.Tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class RenderServletTest {
  @Test
  public void testLinksOfDiagrams() {
    Node root = ((Tree) new StringTreeBuilder("(Lucene[:url=https://lucene.apache.org/?a=b])").build()).getRoot();
    RenderServlet.escapeLinks(root);
    assertEquals("https://lucene.apache.org/?a=b", root.getAttribute("url"));

    root = ((Tree) new StringTreeBuilder("(a\"b[:url=/x\"onclick=\"alert`1`](c[:url=javascript:alert`1`]))").build()).getRoot();
    RenderServlet.escapeLinks(root);
    assertEquals("a'b", root.getName());
    assertEquals("/x&#34;onclick=&#34;alert`1`", root.getAttribute("url"));
    assertNull(((Node) root.getChildrenList().get(0)).getAttribute("url"));
  }
}
