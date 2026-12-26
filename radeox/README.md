# Radeox

The heart of SnipSnap: turns wiki markup into HTML. It was written at Fraunhofer
FIRST together with SnipSnap, and other wikis used it as well.

## Where the sources come from

[codehaus/radeox](https://github.com/codehaus/radeox), commit `9b0d5d0301` of November 2004, licensed
under the [Apache License 2.0](LICENSE). SnipSnap used a JAR built shortly before. Changed here:

- `ResourceManager`, `InterWiki`, `FilterPipe` and the render contexts do what they did in the JAR,
  additions made after it was built are left out
- An `&` in the text is not escaped, so entities like `&auml;` can be used
- Left out: examples, performance tests and the connection to Jakarta ORO, which was replaced by the
  regular expressions of Java
- Without the layer around `java.util.regex`, without parts that nobody used and with type parameters
- Text from a page cannot leave an attribute, and links like `javascript:` are refused
- Logs with SLF4J, the logger of its own and Commons Logging are gone
- Two tests called the wrong class and never ran, one expected the order of a table in Java 1.4

`RenderExamplesTest` compares the output with that of the JAR.
