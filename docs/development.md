# Getting started as a developer

What SnipSnap is and where it is going is described in the [README](../README.md).
This page takes you from a checkout to your first change.

## Start

You need a JDK (21 or later). Maven is downloaded when it is needed, on Windows use
`.\mvnw` instead of `./mvnw`.

```
./mvnw spring-boot:run
```

starts SnipSnap at http://localhost:8668. In an IDE, import `pom.xml` and run
`org.snipsnap.SnipSnapApplication` with the project as working directory. The
log shows the address for the installation. Choose "File System Storage" and
"Intranet" as usage, a public site tells weblog services on the internet about
new posts.

Content and settings are in `data`. Delete this directory to start again.

With `./mvnw spring-boot:run` a changed JSP shows up when you load the page again,
changed Java code needs a restart. Warnings about missing files like
`jakarta-oro.jar` are harmless, old libraries name files that are not needed.

## Words

- **Snip**: a page. Weblog posts, comments, users' homepages, themes and even the configuration are snips
- **SnipSpace**: all snips; load, store and search them here
- **Label**: a name and a value attached to a snip, for example its type
- **Macro**: `{name:parameter}` in the text of a snip, runs Java code
- **Filter**: replaces markup in the text, for example `__bold__`

## What happens when a page is shown

`http://localhost:8668/space/start` passes these classes:

1. `RequestGuard` refuses changes that come from other web sites
2. `InitFilter` finds the configuration and the user and puts both into `Application`,
   which belongs to the current thread; `ReadGuard` shows the login if the user may not read
3. `SnipViewServlet` loads the snip from the `SnipSpace`
4. `main.jsp` is the frame of all pages, `snip.jsp` shows the snip in it
5. `SnipRenderEngine` turns the text into HTML with filters and macros

`WebConfiguration` lists which servlet answers which address.

## Where to find what

The directories are those of every Maven project. In addition there are:

- `docs`: documents. `./mvnw -Pdocs generate-resources` writes the developer guide as HTML and PDF to `target/docs`
- `repo`: Maven repository with the libraries of 2006 that are not on Maven Central
- `contrib`: extras that are not part of the application

In `src/main/java`:

| Package | Content |
|---|---|
| `org.snipsnap.api` | Interfaces and classes for plugins: `Snip`, `SnipSpace`, `User`, `Application`, `Configuration` |
| `org.snipsnap.net` | Servlets; `filter` guards the requests, `admin` is the installation and setup |
| `org.snipsnap.snip` | Snips, their labels, attachments and storage |
| `org.snipsnap.render` | Filters and macros |
| `org.snipsnap.container` | Which components exist and how they are created |
| `org.snipsnap.security` | Who may do what; `acl` reads the rules from `access.acl` in the resources |
| `org.snipsnap.interceptor` | Permission checks around snips, the space and weblogs |
| `org.snipsnap.user` | Users, passwords, sessions, roles |
| `org.snipsnap.components` | Search |
| `org.snipsnap.feeder` | Feeds |

In `src/main`: `webapp` holds the pages (JSP), `resources/i18n` the texts and the
first snips of a new installation, `resources/META-INF/services` the list of
macros, filters, labels and other plugins.

There are two Spring contexts. Spring Boot starts the web server. The components
live in a context of their own (`SpringContainer`), because the storage is only
known after the installation. Get them with `Components.getComponent(...)`.

## Your first macro

Create `src/main/java/org/snipsnap/render/macro/GreetMacro.java`:

```java
package org.snipsnap.render.macro;

import org.radeox.util.Encoder;
import org.snipsnap.render.macro.parameter.SnipMacroParameter;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.user.User;

import java.io.IOException;
import java.io.Writer;

public class GreetMacro extends SnipMacro {
  public String getName() {
    return "greet";
  }

  public String getDescription() {
    return "Greets the user.";
  }

  public void execute(Writer writer, SnipMacroParameter params) throws IOException {
    User user = Application.get().getUser();
    writer.write("Hello, " + (user.isGuest() ? "stranger" : Encoder.escape(user.getLogin())) + "!");
  }
}
```

Add the line `org.snipsnap.render.macro.GreetMacro` to
`src/main/resources/META-INF/services/org.radeox.macro.Macro`, restart and write
`{greet}` in a snip. The output of a macro is HTML, so escape everything that
comes from users.

## Tests

| What | Command |
|---|---|
| Unit tests | `./mvnw test` |
| Everything over HTTP | `docker compose -f docker-compose.smoke.yml up --build --abort-on-container-exit --exit-code-from smoke` |

- The test of a class is in the same package below `src/test/java` and its name ends in `Test`
- `JspTest` compiles all pages, so it finds mistakes in a JSP without a browser
- `src/test/smoke/smoke.sh` installs SnipSnap and uses it like a browser. Set
  `DATABASE=jdbc.mckoi` to run it with the bundled database instead of files, and also `CACHE=cache` to not
  keep all snips in memory

## Good to know

- Servlets that change something have to refuse everything but POST, see `RequestGuard.isPost`
- With "Reading without Login" switched off, new addresses are closed for guests.
  Only what is needed to log in belongs on the list in `ReadGuard`
- A new setting needs a constant with getter and setter in `Configuration`, a default in
  `org/snipsnap/config/defaults.conf` and its texts in `i18n/setup.properties` (English) and the translations
- Radeox, J2H, graph-snipsnap, XML-RPC and Mckoi are libraries of 2006 without a
  current version, they come from `repo`
- The [developer guide](developer-guide.adoc) explains rendering, attachments, labels and storages.
  Its examples are in `src/test/java/org/snipsnap/examples`
