# SnipSnap

A project memory for small software teams: a weblog and a wiki that share the
same pages, links and search. Written in Java from 2002 to 2006 at Fraunhofer
FIRST, now running on Java 21 and Spring Boot.

> [!WARNING]
> **This version is not compatible with the data of older SnipSnap versions, and there is no way to update an existing
> installation.** Do not start it with old files, databases or exports, their content cannot be taken over: how content is stored
> has changed, and pages are written in Markdown now instead of the old wiki syntax. Start with a new, empty installation and
> keep the old version for the old content.

| | |
|---|---|
| [docs/introduction.adoc](docs/introduction.adoc) | What it is good for, in five minutes with pictures |
| [Quickstart](#quickstart-with-docker) | Try it out with Docker |
| [docs/development.adoc](docs/development.adoc) | Start here to change the code |
| [docs/rendering.adoc](docs/rendering.adoc) | The heart: how Markdown becomes HTML, with examples |
| [docs/developer-guide.adoc](docs/developer-guide.adoc) | How it works inside: macros, storages |
| [docs/page-types.adoc](docs/page-types.adoc) | A concept: page types with fields, for facts with a fixed shape |
| [docs/migration.adoc](docs/migration.adoc) | How it got from 2006 to Spring Boot |
| [docs/roadmap.adoc](docs/roadmap.adoc) | What is being done and ideas for later |
| [CHANGELOG.md](CHANGELOG.md) | What changed, since 2002 |

[![The start page: posts of the team, recent changes and a calendar](docs/images/intro-weblog.png)](docs/introduction.adoc)

## The idea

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
Meeting, Book, Process or Summary, and there is colour for source code and
there are diagrams.

### How it is meant to work

This is our reading of the paper, the talk and the code:

1. **Write down**: a short weblog post, without thinking about where it belongs
2. **Condense**: what stays important becomes a wiki page with links, a type and labels
3. **Find again**: search, backlinks and labels
4. **Notice**: feeds tell the team what is new

### Where it is going

This project tries out the original idea on a current technical basis. It is an
experiment, not a product. The modernization is finished, now it is about the idea
itself. Every step has to leave a version that works. The
[roadmap](docs/roadmap.adoc) has the details.

The aim is a knowledge base that grows organically and is useful for people and
for AI agents alike: an agent can look up facts in it, for example the current
state of things in a company, instead of guessing. The two halves of SnipSnap fit
that well:

- the weblog says what happened, with a date and an author
- the wiki says what holds now, on pages with links, types and labels

In that it moves towards tools like Obsidian and Notion, but for a team, on its own server and with plain text. A next
step are [page types with fields](docs/page-types.adoc), for facts that have the same shape every time.

Whoever relies on a fact wants to know who wrote it, when, and whether it still
holds. Author, date, history and backlinks are there, and agents can [search and read](#for-ai-agents).
Marking what still holds is an [idea for later](docs/roadmap.adoc).

This is also the measure for what stays in the code: it has to help to write
knowledge down, to condense it, to find it again or to look it up.

## Quickstart with Docker

For trying it out on your own computer:

1. `docker compose up --build`
2. Open http://localhost:8668/admin/configure?key=local
3. Choose "File System Storage", create your administrator and choose "Intranet" as
   usage
4. Finish the installation, log in and write your first post

Only your own computer can reach it. The content survives a restart.
`docker compose down` stops SnipSnap, `docker compose down -v` also **deletes the
content**.

To change the code, read [Getting started as a developer](docs/development.adoc).

## Build and run without Docker

With a JDK (21 or later); on Windows use `.\mvnw` instead of `./mvnw`:

- `./mvnw package` builds `snipsnap/target/snipsnap.war` and runs the unit tests
- `java -jar snipsnap/target/snipsnap.war` starts it at http://localhost:8668

The first start prints an address with an installation key. Open it to choose
the storage and to create the administrator.

## Configuration

SnipSnap is a Spring Boot application. Options can be given as arguments
(`--server.port=80`) or environment variables (`SERVER_PORT=80`):

- `server.port`: 8668 by default
- `snipsnap.home`: directory for configuration and content, `data` by default
- `snipsnap.install-key`: the installation key, random by default. XML-RPC accepts it as the password of an
  administrator, so keep it secret on a public site
- `logging.level.org.snipsnap`: `info` by default, `debug` tells more. `logging.file.name` writes the log to a file

Who can read is decided during the installation. On an intranet and in a closed
community only users who are logged in can read, feed readers send the login with
HTTP Basic authentication. An intranet still lets everybody register. Both can be
changed later under Setup, Permissions.

The data of an older version cannot be used, see the warning at the top. SnipSnap refuses to start with such a directory or database and
leaves the content as it is. An old export can technically be imported, but its pages show the old wiki syntax as plain text, and nothing converts them.

The separate installer, the administration port 8574, its command line client
and several web applications in one server no longer exist. Start one process
for each application instead.

### On the internet

- Run it behind a proxy that offers HTTPS
- Switch off "Autodetect URL" under Setup, Proxy Server and enter the address. Only then
  the mail for a forgotten password contains a link, otherwise it only has a key to enter:
  a detected address could be forged
- After 5 wrong passwords for a user from the same address, further logins are refused for
  30 seconds and longer, at most 15 minutes. Behind a proxy all requests seem to have the same
  address, so anybody can block the login of a user for that time. With
  `server.forward-headers-strategy=native` SnipSnap uses the address the proxy reports

### For AI agents

SnipSnap is a server for the [Model Context Protocol](https://modelcontextprotocol.io) (MCP) at `/mcp`. An agent like Claude
Code can search the pages and read them, with author and date of the last change. It cannot change anything unless you allow it.

An administrator can switch on "Writing by AI Agents" in the setup, with the permissions. Agents that log in can then create
pages and add text to pages, with the rights of their user. They cannot replace or delete anything. Their pages have a note
until a person marks them as checked. Pages can contain text that tries to talk an agent into something, so let it ask you before it writes.
These limits hold for `/mcp`. A program that knows the password can do everything its user can do, so give the agent a user without a role.

If reading needs a login, the agent needs one too. Register a user of its own for it, so that you never give away your
password. For Claude Code, in a Unix shell:

    claude mcp add --transport http snipsnap http://localhost:8668/mcp \
      --header "Authorization: Basic $(printf 'LOGIN:PASSWORD' | base64)"

Other programs need the same: the address, the transport "Streamable HTTP" and the header. Programs that can only log in with
OAuth do not work yet. The agent sends what it reads to the provider of its AI model, so only connect it if that is allowed
for the content of your wiki. Use HTTPS outside of your own network, the password is sent with every request.

### Writing from elsewhere

- **Weblog clients** use the MetaWeblog API at `/RPC2`, with the login of an editor or administrator.
  Texts are in Markdown, and drafts are published at once
- **Mail**: enter a POP3 mailbox and a password in the setup. Mails with a subject that starts with the
  password are posted to the weblog in the name of the administrator and deleted, all others are left alone. SnipSnap fetches mails
  without encryption, so use a mailbox of its own on a server in your network

## Libraries

- **Spring Boot** with embedded Tomcat: web server; Spring also creates the components and intercepts access to snips
- **commonmark-java**: reads Markdown
- **Mermaid**: draws diagrams in the browser
- **Lucene**: full-text search
- **Spring JDBC** and **HikariCP**: storage in a database; drivers for MySQL and PostgreSQL are included, **H2** is the embedded database
- **dom4j**: import and export; **Rome**: RSS and Atom feeds
- **Angus Mail**: password reset and posting by mail

## License

Copyright (c) 2000-2006 Fraunhofer Gesellschaft, Fraunhofer Institute for Computer
Architecture and Software Technology. Responsible authors: Stephan J. Schmidt and
Matthias L. Jugel.

In 2026 SnipSnap got a major update by janni2 together with
[Claude](https://claude.com/claude-code), see [how it was modernized](docs/migration.adoc).

SnipSnap is available under the terms and conditions of the GNU General Public
License, see [LICENSE](LICENSE). The macros and the encoder come from Radeox, the engine that Fraunhofer FIRST published
under the [Apache License 2.0](licenses/APACHE_LICENSE_2.0), see the headers of the files and the [notice](licenses/RADEOX_NOTICE).
