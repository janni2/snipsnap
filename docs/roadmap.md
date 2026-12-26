# Roadmap

## Now: modernization and bug fixes

SnipSnap should do what it always did, on a current technical basis. New
functions have to wait. What is done is described in [migration.md](migration.md).

Still to do:

- Test what nobody has tried yet: MySQL and PostgreSQL, receiving mail,
  import and export, writing posts with a weblog client
- One Spring context instead of two, constructor injection instead of `Components.getComponent`
- Replace the libraries of 2006 that are left: Radeox, XML-RPC, J2H, graph-snipsnap, Mckoi
- Unit tests with JUnit 5
- Decide about the setting for Jabber notifications, which has no effect

## Later: ideas

Not planned yet, only written down:

- **Page types that do something**: templates and overviews for meetings,
  technologies, processes and people. Today a type is only a label
- **Notifications** by mail or webhook
- **Posting by mail**: it exists, but has to be tested, then repaired or removed
- **AI**: help with condensing notes into linked pages, and answers based on them

From the todo list of the original authors ([todo.txt](archive/todo.txt)):

- A page that lists all external libraries and their versions
- Highlighting for SnipSnap macros in the editor text
