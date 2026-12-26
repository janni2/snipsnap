# Graph

Draws trees, mind maps, project plans and UML class diagrams from a text. The macro `{graph}` uses it.
A builder reads the text, a renderer calculates the positions and paints a PNG.

## Where the sources come from

The library was only here as a JAR. Its sources are in the old
[Subversion archive of SnipSnap](https://sourceforge.net/p/snipsnap/code/HEAD/tree/tags/original/graph-ng/trunk/),
written by Elka Ehret at Fraunhofer FIRST and licensed under the GPL like SnipSnap. Changed here:

- Only the classes that SnipSnap needs. The generators for Java and C# code, the examples and the macro and servlet
  of the archive are left out
- With type parameters, without the output for debugging
- A comment in a UML diagram ends with `§` as intended. The JAR expected `ß`, because the sources were compiled
  with the wrong character encoding

All example diagrams look exactly like those of the JAR.
