package org.snipsnap.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/** Compares the examples in docs/rendering.adoc, each is a block with the text and one with the HTML. */
class RenderingDocTest {
  private static final Path DOCUMENT = Path.of("../docs/rendering.adoc");
  private static final Pattern BLOCK = Pattern.compile("^----\n(.*?)\n----$", Pattern.MULTILINE | Pattern.DOTALL);

  @Test
  void examples() throws IOException {
    List<String> blocks = BLOCK.matcher(Files.readString(DOCUMENT).replace("\r\n", "\n")).results().map(block -> block.group(1)).toList();
    assertEquals(18, blocks.size());
    ExampleEngine engine = new ExampleEngine();
    for (int i = 0; i < blocks.size(); i += 2) {
      assertEquals(blocks.get(i + 1), engine.render(blocks.get(i)).strip());
    }
  }
}
