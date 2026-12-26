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

- `mvn package` builds `target/snipsnap.war` and runs the unit tests
- `java -jar target/snipsnap.war` starts it at http://localhost:8668

The first start prints an address with an installation key. Open it to choose
the storage and to create the administrator.

Or with Docker, meant for building and testing only:

- `docker build -t snipsnap .`
- `docker run -p 8668:8668 snipsnap`

### Configuration

SnipSnap is a Spring Boot application. Options can be given as arguments
(`--server.port=80`) or environment variables (`SERVER_PORT=80`):

- `server.port`: 8668 by default
- `snipsnap.home`: directory for configuration and content, `data` by default
- `snipsnap.install-key`: the installation key, random by default

To continue with the content of an older version, make a backup and set
`snipsnap.home` to its `WEB-INF` directory, for example
`applications/_8668_/webapp/WEB-INF`. The search index is built again.

The separate installer, the administration port 8574, its command line client
and several web applications in one server no longer exist. Start one process
for each application instead.

### Tests

- JUnit: `mvn test` or `docker build --target test .`
- Smoke test (fresh installation, all pages, search, restart; no internet access):
  `docker compose -f docker-compose.smoke.yml up --build --abort-on-container-exit --exit-code-from smoke`,
  with `DATABASE=jdbc.mckoi` for the bundled database instead of files

### Layout

- `src/main/java`, `src/main/resources`: the application, it starts in `SnipSnapApplication`;
  `WebConfiguration` lists all servlets, `org.snipsnap.container` the components
- `src/main/webapp`: pages (JSP), images and stylesheets
- `repo`: Maven repository with the libraries of 2006 that are not on Maven Central

![Screenshot](/screenshot.png?raw=true "Screenshot")

-----------------------------------------------------------------------

## Libraries & Technologies

- **Spring Boot** with embedded Tomcat: web server; Spring also creates the components and intercepts access to snips
- **Radeox** (from `repo`): renders the wiki syntax; **J2H** and **graph-snipsnap** draw code and graphs
- **Lucene**: full-text search
- **Spring JDBC** and **HikariCP**: storage in a database; drivers for MySQL, PostgreSQL and the embedded Mckoi are included
- **dom4j**: import and export; **Rome**: RSS and Atom feeds
- **Angus Mail**: notifications and posting by mail
- **Apache XML-RPC** (from `repo`): weblog APIs at `/RPC2`
- **Groovy**: `.gsp` templates of plugins
