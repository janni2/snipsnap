package org.snipsnap.graph;

import org.junit.jupiter.api.Test;
import org.snipsnap.graph.builder.StringDirectedAcyclicGraphBuilder;
import org.snipsnap.graph.builder.StringTreeBuilder;
import org.snipsnap.graph.builder.StringUMLBuilder;
import org.snipsnap.graph.context.GraphRendererContext;
import org.snipsnap.graph.context.UMLRendererContext;
import org.snipsnap.graph.context.UrlContext;
import org.snipsnap.graph.graph.uml.UMLGraph;
import org.snipsnap.graph.renderer.DirectedAcyclicGraphRenderer;
import org.snipsnap.graph.renderer.ExplorerRenderer;
import org.snipsnap.graph.renderer.HorizontalRenderer;
import org.snipsnap.graph.renderer.HtmlMapRenderer;
import org.snipsnap.graph.renderer.MindMapRenderer;
import org.snipsnap.graph.renderer.Renderer;
import org.snipsnap.graph.renderer.UMLGraphRenderer;
import org.snipsnap.graph.renderer.VerticalRenderer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DiagramTest {
  private static final String TREE = "(Root[attribute][:color:red](a(b[:url:http://example.org])(c))(d(e)))";

  @Test
  public void testTree() {
    assertEquals("Root[attribute][:color:red] (a (b[:url:http://example.org]) (c)) (d (e))",
        new StringTreeBuilder(TREE).build().getRoot().toString());
  }

  @Test
  public void testCommentInATree() {
    assertEquals("Root (a)", new StringTreeBuilder("(Root<not shown>(a))").build().getRoot().toString());
  }

  @Test
  public void testTreesAreDrawn() throws IOException {
    for (Renderer renderer : List.of(new HorizontalRenderer(), new VerticalRenderer(), new MindMapRenderer(),
        new ExplorerRenderer())) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      renderer.render(new StringTreeBuilder(TREE).build(), out, new GraphRendererContext());
      assertDrawn(renderer.getClass().getSimpleName(), out);
    }
  }

  @Test
  public void testLinkInATree() {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    new HtmlMapRenderer().render(new StringTreeBuilder(TREE).build(), out, new UrlContext("id", new MindMapRenderer()));
    String map = out.toString();

    assertTrue(map.startsWith("<map name=\"id\">"), map);
    assertTrue(map.contains("href=\"http://example.org\" alt=\"b\""), map);
    assertEquals(map.indexOf("<area"), map.lastIndexOf("<area"), map);
  }

  @Test
  public void testPlanIsDrawn() throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    new DirectedAcyclicGraphRenderer().render(new StringDirectedAcyclicGraphBuilder(
        "((Ask[:status:done])(Build[:depend:Ask])(Test[:depend:Build])(Milestone[:depend:Test][:date:1.1.2004]))").build(),
        out, new GraphRendererContext());
    assertDrawn("plan", out);
  }

  @Test
  public void testUml() throws IOException {
    UMLGraph graph = new StringUMLBuilder("((Person[name:String]$a comment\u00a7)(Boss[:extends:Person][has:Person#1..*]))").build();
    assertEquals(new ArrayList<>(List.of("Person", "Boss")), new ArrayList<>(graph.getNodeList().keySet()));
    assertEquals(1, graph.getNodeList().get("Boss").getExtendsList().size());
    assertEquals(1, graph.getNodeList().get("Boss").getAssociationList().size());

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    new UMLGraphRenderer().render(graph, out, new UMLRendererContext());
    assertDrawn("uml", out);
  }

  @Test
  public void testManyClasses() throws IOException {
    StringBuilder text = new StringBuilder("(");
    for (int i = 1; i <= 12; i++) {
      text.append("(C" + i + "[next:C" + (i % 12 + 1) + "][other:C" + (i * 5 % 12 + 1) + "])");
    }
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    new UMLGraphRenderer().render(new StringUMLBuilder(text + ")").build(), out, new UMLRendererContext());
    assertDrawn("many classes", out);
  }

  private static void assertDrawn(String name, ByteArrayOutputStream out) throws IOException {
    BufferedImage image = ImageIO.read(new ByteArrayInputStream(out.toByteArray()));
    assertNotNull(image, name);
    int white = 0xffffffff;
    int drawn = 0;
    for (int pixel : image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth())) {
      if (pixel != white) {
        drawn++;
      }
    }
    assertTrue(drawn > 100, name + " is empty");
  }
}
