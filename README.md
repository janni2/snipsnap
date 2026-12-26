SnipSnap 
Copyright (c) 2000-2006 Fraunhofer Gesellschaft
Fraunhofer Institute for Computer Architecture and Software Technology
All Rights Reserved. See License Agreement for terms and conditions of use.
Responsible Authors: Stephan J. Schmidt, Matthias L. Jugel.

SnipSnap is a personal content management system in a box.
It is available under the terms and conditions of the GNU
General Public License (see license.txt).

The latest version is always available here:

	http://snipsnap.org/

Installation instructions can be found here:

	http://snipsnap.org/space/install

Enjoy your SnipSnap!

-----------------------------------------------------------------------

### Build & Run

With a JDK (21 or later) and Maven:

- `mvn package` builds the server and runs the unit tests
- `target/dist/run.sh` starts it from `target/dist` (libraries in `lib`, configuration in `conf`)

Or with Docker, meant for building and testing only:

- `docker build -t snipsnap .`
- `docker run -p 8668:8668 snipsnap`

The server prints the address of the installer. In Docker it contains the
container name; open http://localhost:8668/install/<key> instead.

### Tests

- JUnit: `mvn test` or `docker build --target test .`
- Smoke test (fresh installation, login, pages, search; no internet access):
  `docker compose -f docker-compose.smoke.yml up --build --abort-on-container-exit --exit-code-from smoke`

### Layout

- `src/main/java`, `src/main/resources`: server and wiki
- `src/main/webapp`: the wiki web application (`snipsnap.war`)
- `src/main/installer`: the installer (`snipsnap-installer.war`)
- `src/main/ant/package.xml`: JSP compilation and packaging steps Maven has no plugin for
- `repo`: Maven repository with the libraries of 2006 that are not on Maven Central

![Screenshot](/screenshot.png?raw=true "Screenshot")

-----------------------------------------------------------------------

## Libraries & Technologies

SnipSnap relies on a robust set of open-source libraries. Here is a detailed breakdown of their usage within the codebase:

### Core Server & Web Container
*   **Jetty (`org.mortbay.jetty`):** Used as the embedded HTTP server and Servlet container. Key components like `AppServer` and `ApplicationLoader` directly interface with Jetty to lifecycle manage the web application.
*   **XML-RPC (`org.apache.xmlrpc`):** Heavily used for remote administration and inter-service communication (e.g., `AdminXmlRpcHandler`, `SnipSnapHandler`). It powers the remote API for administering the wiki.

### Search & Content Rendering
*   **Radeox (`org.radeox`):** The heart of the wiki rendering engine. It is used extensively throughout the application (over 270 references) to parse and render SnipSnap's wiki syntax, handle macros, and filter content.
*   **Lucene (`org.apache.lucene`):** Provides the underlying full-text search capabilities for wiki pages (Snips) and labels.
*   **J2H:** Used for syntax highlighting of code blocks within the wiki (Java2HTML).

### Data & Storage
*   **JDBC & SQL (`java.sql`):** Standard JDBC interfaces are used for database interactions, supporting different backends like MySQL, PostgreSQL, and the embedded MckoiDB.
*   **Dom4j (`org.dom4j`):** Used extensively for XML processing, particularly for importing/exporting data (`XMLSnipExport`, `XMLSnipImport`) and handling serialization.

### Frameworks & Dependency Injection
*   **PicoContainer (`org.picocontainer`):** Used for lightweight dependency injection, managing component lifecycles and wiring together core services.

### Networking & Integration
*   **JavaMail (`javax.mail`):** Handles email notifications and fetching content via email (`PostDaemon`).
*   **Commons HttpClient:** Included for making outbound HTTP requests, likely for features like pinging other services or fetching remote feeds.

### Utilities
*   **Rome:** Handles RSS and Atom syndication feeds.
*   **Jena:** Semantic Web framework used for RDF/DAML serialization.
*   **Groovy:** Renders `.gsp` templates of plugins (`PluginServlet`).
