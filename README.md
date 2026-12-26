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

## The idea

SnipSnap is a project memory for small software teams: a weblog and a wiki
that share the same pages, links and search.

### Where it comes from

Stephan J. Schmidt and Matthias L. Jugel wrote SnipSnap from 2002 to 2006 at
Fraunhofer FIRST in Berlin. It has its roots in knowledge management and was
meant for research projects on how knowledge based technologies help in
software development ([The Radeox Wiki Render Engine, WikiSym 2006](https://opensym.cs.fau.de/ws2006/proceedings/p33.pdf)).

In 2004 Stephan J. Schmidt [argued in a talk](https://www.yetanotherblog.com/2004/07/05/more-from-vienna/)
that knowledge management fails when tools and processes are prescribed from
above. His alternative grows from below: everybody in the team writes a weblog,
and the wiki holds what turns out to be structured knowledge.

The code still shows this idea. Pages can be labelled as Person, Technology,
Meeting, Book, Process or Summary, and there are macros for source code, API
links, UML and mind maps.

### How it is meant to work

This is our reading of the paper, the talk and the code:

1. **Write down**: a short weblog post, without thinking about where it belongs
2. **Condense**: what stays important becomes a wiki page with links, a type and labels
3. **Find again**: search, backlinks, labels and graphs
4. **Notice**: feeds tell the team what is new

### Where it is going

This project tries out the original idea on a current technical basis. It is an
experiment, not a product, and every step has to leave a version that works.

- [x] Maven, Java 21, current libraries and Spring Boot
- [x] Knowledge that stays in the team: reading only with a login
- [ ] Page types that do something: templates and overviews for meetings,
      technologies, processes and people
- [ ] Notifications by mail or webhook; the old setting for Jabber has no effect
- [ ] Posting by mail: test it, then repair or remove it

One question is open: how does the idea change with AI? Condensing notes into
linked pages is the work teams never found time for, and a machine could now
help with it. What matters more then is what is true, what is still valid and
why something was decided. Pages with an author and a history are a good start
for that.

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

Who can read is decided during the installation. On an intranet and in a closed
community only users who are logged in can read, feed readers send the login with
HTTP Basic authentication. An intranet still lets everybody register. Both can be
changed later under Setup, Permissions. Existing installations stay readable for
everybody until "Reading without Login" is switched off there.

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
