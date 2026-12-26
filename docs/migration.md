# From 2006 to Spring Boot

How SnipSnap got from Ant, Jetty 4 and PicoContainer to Maven, Java 21 and Spring
Boot in December 2026, what went wrong on the way and what was left behind. The
commits tell the details, this is the overview.

## Where it started

The last release work was done in 2006. A Dockerfile of 2020 brought SnipSnap back
to life, but its base image for Java 7 had disappeared in the meantime.

| | Before | After |
|---|---|---|
| Build | Ant, 49 JAR files in the repository | Maven, 4 of them left |
| Java | 7 | 21 |
| Server | Jetty 4, separate installer | Spring Boot 4 with embedded Tomcat, one file to start |
| Components | PicoContainer, nanocontainer, dynaop | Spring, Spring AOP |
| Search | Lucene 1.4 | Lucene 10 |
| Feeds, RDF | Rome 0.5, Jena | Rome 2, written directly |
| Database | DBCP, own JDBC code in a closed JAR | HikariCP, Spring JDBC |
| Passwords | SHA-1 | PBKDF2 with salt |
| Unit tests | never started, `junit.jar` was missing | 89 |
| Tests over HTTP | none | 155 checks, with files and with a database |

## The rule: every step works

Each step ended with a version that builds, starts and passes its tests. The order
followed from that:

1. **Reproducible build and a safety net.** Before anything changed, a smoke test was
   written against the old version. It only knows addresses and form fields, so it
   stayed valid while everything below was replaced
2. **Remove dead code.** What is gone does not have to be migrated. The unused classes
   were found in the dependencies of the bytecode, starting at the entry points
3. **Maven**, with exactly the old libraries, so that a difference could only come from the build
4. **Security holes**, still on the old basis
5. **Java 21 and Spring as container.** The old libraries generated classes in a way
   that current Java versions refuse
6. **Libraries**, one after the other
7. **Spring Boot**, replacing the server, the installer and `web.xml`
8. **Standard layout** of directories, tests and packages

## Decisions

- **Spring Boot instead of Quarkus.** SnipSnap lives on servlets, JSPs and components
  that are looked up at runtime. That fits Spring, and it could be done in small steps
- **Bring back lost sources.** The search, the feeds, the database storage and the access
  control only existed as JAR files bound to libraries of 2004. Without their sources no
  update was possible, so they are part of the project again
- **Keep the pages.** Servlets and JSPs were moved to the current APIs, not rewritten.
  A new user interface would have been a different project
- **Two Spring contexts.** The storage is chosen during the installation, when the web
  server is already running. The components therefore have a context of their own
- **Old content stays usable.** `snipsnap.home` accepts the `WEB-INF` directory of an old
  installation, old password hashes are replaced at the next login. This was tried with
  installations of the version with Maven and the old libraries, with files and with Mckoi

## Surprises

- **A test that tested something else.** `NiceTimeTest` started those of `ImageTest` when
  it ran alone. Only the hand-written suite had hidden it
- **Copying a page emptied its attachments.** Original and copy used the same file
- **Nobody could log in with the database storage.** Loaded users got a hash of their
  password hash
- **The feeds did not work** at the address that every page announced
- **Everybody was an administrator** at the XML-RPC port: it accepted any password
- **Mckoi knows no `ESCAPE` in `LIKE`.** The tests with H2 were green, the bundled database failed
- **A forged request could steal a password reset.** The link and even the sender of the
  mail were taken from the request. Only a test that really sent a mail showed the sender
- **The first pages after a start** could be wrong if they were requested at the same time.
  Only a test with parallel requests showed it
- **GraalVM is different.** Tomcat evaluates expressions in JSPs in its own way there, and
  the installation failed. The tests in Docker used another JDK and did not notice
- **A space in the path was enough.** Started from a directory like `My Projects`, every page
  failed, because Tomcat encodes the path of a war twice. Such a war is unpacked at the start now
- **Tests depended on the language** of the computer they ran on

## Left behind

- The separate installer, the administration port 8574 and its command line client
- Several web applications in one server; start several processes instead
- Feeds and macros written in Groovy inside of wiki pages: every user who could
  create such a page could have run code on the server
- DAML export
- The way to the PDF of the developer guide: a Ruby script copied the examples into XML, XSLT made LaTeX of it.
  The guide is written in AsciiDoc now and its examples are unit tests
- Jabber and jmDNS notifications, Python macros: never connected to the rest

Everything can still be found in the Git history.

## Where to look

`git log --reverse 46718be9^..` shows the steps in order.
What is not finished is in the [roadmap](roadmap.md).
