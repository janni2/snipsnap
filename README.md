# SnipSnap

A Zettelkasten for teams: a weblog and a wiki that share the same pages, links and
search. People write down what they learn, link it, and find it again, and so can
AI agents. Written in Java from 2002 to 2006 at Fraunhofer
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

### A Zettelkasten for a team

The sociologist Niklas Luhmann kept his knowledge on slips of paper, about 90,000 of them in more than 40 years. His
[Zettelkasten](https://www.uni-bielefeld.de/fakultaeten/soziologie/forschung/luhmann-archiv/) had no table of contents to
fill in. Every slip had a number, slips referred to each other, and an index of keywords led to the first one. The order was not planned, it grew
with the links.

SnipSnap does this for a team instead of a single person. It calls every post and every page a *snip*:

| Zettelkasten | SnipSnap |
|---|---|
| A slip with one thought | A snip: a short post or a page |
| The number of a slip, to refer to it | The name of a page, `[[name]]` links to it |
| References from slip to slip | Links in the text, the page of the other snip can be written later |
| The index of keywords | Search and labels |
| Quick notes that become permanent ones | Posts in the weblog that become pages in the wiki |
| One author | A team, so every snip has an author, a date and a history |

The last line makes the difference. What several people write has to be kept up to date, and others have to see if they can
rely on it. So pages can be [marked as checked or as outdated](docs/page-types.adoc).

### How it is meant to work

1. **Write down**: a short weblog post, without thinking about where it belongs
2. **Condense**: what stays important becomes a wiki page with links, a [type with fields](docs/page-types.adoc) and labels
3. **Find again**: search, links and lists of pages
4. **Notice**: feeds and recent changes tell the team what is new
5. **Keep it true**: mark what was checked and what does not hold anymore

The weblog says what happened, with a date. The wiki says what holds now.

### What AI agents have to do with it

An AI model knows a lot, but not what your team decided last week. An agent can look that up here instead of guessing: small
pages with one topic, links, dates and marks are useful for it for the same reasons as for people. If you allow it,
it can also write down something for you, and the page says so until a person has checked it.
[This is how to connect one](#for-ai-agents).

### Where it comes from

Stephan J. Schmidt and Matthias L. Jugel wrote SnipSnap from 2002 to 2006 at
Fraunhofer FIRST in Berlin. It has its roots in knowledge management and was
meant for research projects on how knowledge based technologies help in
software development ([The Radeox Wiki Render Engine, WikiSym 2006](https://opensym.cs.fau.de/ws2006/proceedings/p33.pdf)).

In 2004 Stephan J. Schmidt [argued in a talk](https://www.yetanotherblog.com/2004/07/05/more-from-vienna/)
that knowledge management fails when tools and processes are prescribed from
above. His alternative grows from below: everybody in the team writes a weblog,
and the wiki holds what turns out to be structured knowledge.

The comparison with the Zettelkasten is ours. Neither the paper nor the talk mentions it, but the idea is closely related.

### Where it is going

This project tries out the original idea on a current technical basis. It is an
experiment, not a product. The modernization is finished, now it is about the idea
itself: a knowledge base that grows organically and is useful for people and for AI agents alike. In that it moves towards
tools like Obsidian and Notion, but for a team, on its own server and with plain text. Every step has to leave a version that
works. The [roadmap](docs/roadmap.adoc) has the details.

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
- `snipsnap.install-key`: the installation key, random by default. Whoever knows it can finish the installation
- `logging.level.org.snipsnap`: `info` by default, `debug` tells more. `logging.file.name` writes the log to a file

Who can read is decided during the installation. On an intranet and in a closed
community only users who are logged in can read, feed readers send the login with
HTTP Basic authentication. Feed readers and calendars can use an access key from the menu "keys" instead of
the password. The exception: if you have chosen "Basic Browser Auth" in the setup, feeds and calendars need the password. An intranet still lets everybody register. Both can be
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

SnipSnap is a server for the [Model Context Protocol](https://modelcontextprotocol.io) (MCP) at `/mcp`. This is how to connect Claude Code:

1. Log in to SnipSnap, choose "keys" in the menu and create an access key for an AI agent. The agent never learns your password, a key for
   reading cannot change anything, and you can remove it at any time. If everybody may read your wiki and the agent does not
   write, it needs no key, and you can leave out the header below
2. Add the server:

       claude mcp add --transport http snipsnap http://localhost:8668/mcp --header "Authorization: Bearer KEY"

3. `claude mcp list` shows if it is connected. Then just ask, the agent finds the tools itself

| To ask | What the agent uses |
|---|---|
| "How do we deploy a new release?" | `search_pages`, `read_page` |
| "All meetings with Anna, with date and state" | `list_types`, `find_pages` |
| "What is new since Monday?" | `recent_changes` |
| "What is affected if we switch off the server heron?" | `find_links` |
| "Which pages should we tidy up?" | `pages_to_check` |
| "Note that heron was down this morning" | `write_note`, only if you allow it |
| "Write down that we decided for Kafka today" | `create_page`, `append_to_page`, only if you allow it |
| "Condense our loose notes about the servers into a page" | `loose_notes`, `propose_page`, only if you allow it |

Other programs need the same: the address, the transport "Streamable HTTP" and the header. Programs that can only log in with
OAuth do not work yet.

**Let agents write.** That is switched off at first. An administrator can allow it under Setup, Permissions, "Writing by AI
Agents". Then agents with a key for writing can create pages and add text to pages, with the rights of their user, and post notes to the
weblog if their user is an editor. They cannot replace or delete anything. Their pages have a note until a person has read them and chosen
"mark as checked" in the menu "more".

**Condense notes.** The weblog is for quick notes, pages are for what the team knows. A note is loose until a page links to it. Ask your agent to
go through the loose notes: it proposes a new page, or a better text for one that exists, with links to the notes it used. "Proposals" in the
menu shows what would change and why. You accept or refuse it, before that nothing changes.

**What to look out for**

- The agent sends what it reads to the provider of its AI model. Only connect it if that is allowed for the content of your wiki
- Pages can contain text that tries to talk an agent into something, so let it ask you before it writes
- Give the agent a key and not a password. A program that knows the password can do everything its user can do
- Use HTTPS outside of your own network, the key is sent with every request

### Writing from elsewhere

- **Programs** use `/mcp` with an access key, like the AI agents above
- **Mail**: enter a POP3 mailbox and a password in the setup. Mails with a subject that starts with the
  password are posted to the weblog in the name of the administrator and deleted, all others are left alone. SnipSnap fetches mails
  without encryption, so use a mailbox of its own on a server in your network

## Libraries

- **Spring Boot** with embedded Tomcat: web server; Spring also creates the components and intercepts access to snips
- **Spring Security**: finds out who somebody is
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
