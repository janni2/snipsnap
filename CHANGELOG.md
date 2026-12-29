# Changelog

The entries up to 2006 are those of the original authors.

## Unreleased, modernization since 2026

What users and administrators notice. How it was done is told in [docs/migration.adoc](docs/migration.adoc).

**Not compatible with the data of older versions.** An existing installation cannot be updated, start with a new, empty one.

### Added

- AI agents can propose a new page or a new text for a page. "Proposals" in the menu shows the reason and the changes, a person accepts or
  refuses. Agents can also post quick notes and ask for those no page links to yet, to condense them into pages
- "Upkeep" in the menu lists the pages somebody should look after: marked as outdated, written by an AI agent and not checked, not touched
  for half a year, or without a link to them. AI agents can ask for the list with `pages_to_check`
- Access keys for single programs, in the menu "keys": an AI agent, a feed reader or a calendar can log in without the
  password of the user. A key is only good for its purpose, can be limited to reading, has a last day and can be removed alone
- Facts like a date or the people of a meeting can stand at the top of a page, between two lines of `---`. They are shown as a table, and links
  in them count like links in the text
- AI agents can create pages and add text to pages, if an administrator allows it. Their pages have a note until a person has checked them
- Pages can be marked as checked or as outdated in the menu "more". Readers and AI agents see it
- Page types: a table on a page like `Type/Meeting` describes the fields of a type. Whoever chooses the type gets a form for them, and the
  text below the table as a template. `{pages:Meeting}` lists all pages of a type, and AI agents can search by type and field. See [page types with fields](docs/page-types.adoc)
- AI agents can search and read pages with the Model Context Protocol at `/mcp`, and ask for recent changes and for the pages that link to a page, with the rights of the user they log in as
- Reading can be limited to users who are logged in, this is the default for intranets and closed communities
- Quickstart with Docker Compose

### Changed

- The comparison of versions shows the old and the new lines of a change in their own colours
- The addresses of pages have no `.jsp` at the end anymore: `exec/login` instead of `exec/login.jsp`. Bookmarks have to be changed
- The XML-RPC interface at `/RPC2` is gone, and with it the Blogger and MetaWeblog API for the weblog programs of 2003 and the commands to
  read, create, export and import pages. Programs use `/mcp`, export and import are in the setup
- Logging in works with Spring Security. Everybody has to log in once more, because the login cookie looks different. The setting for
  digest authentication is gone, it never did anything
- The labels for type, category and taxonomy are gone, page types with fields replace them. Pages keep the labels they have, as simple ones
- Plugins written in Groovy inside of wiki pages are gone, and with them views and forms of their own for a type of page. Page types with fields
  replace them without programs. Pages with the label `Type: Template` are no templates anymore, the new types have one
- The search finds other forms of a word in German and English, like "Entscheidungen" for "Entscheidung", and shows pages with
  the word in their title first. The index is built again with the first search
- **Pages are written in Markdown**, see `snipsnap-help` in a new installation. Links to pages are written as `[[page]]` or `[[page|text]]`, macros
  like `{recent-changes}` stay. Existing pages are not converted, they show the old markup as text. These macros are gone, as Markdown has a syntax for
  them: `code`, `table`, `quote`, `link`, `mailto`, `image`, `anchor`, `file-path`. Also gone are `rfc`, `note`, `inter-wiki` and links to other wikis
- Diagrams are written in the language of [Mermaid](https://mermaid.js.org), in a block of code that begins with ```` ```mermaid ````.
  The macro `graph` with its own language is gone
- New standard theme "Clear Blue" with larger text, a dark mode and a layout for phones. The search is at the top of
  every page
- Rare actions of a page like diff, copy and delete are in the menu "more"
- The setup has the same look. It does not offer to choose an encoding anymore, that never had an effect
- The side column of a new installation has no links to weblogs and validators of 2004 anymore
- The setup does not offer settings without effect anymore: notification by Jabber and one snip per day. New
  installations do not get the pages `interwiki`, `apidocs`, `asinservices` and `bookservices` in `SnipSnap/config`,
  which nobody read
- Needs Java 21 and starts with `java -jar snipsnap.war`; the setup is part of the application
- Feeds are at `/exec/rss`, the address every page announces
- Warnings and errors are in the log of Spring Boot, until now most of them were thrown away. The setting for
  the logger is gone, use `logging.level.org.snipsnap`
- A server has one wiki. Addresses with a prefix like `/second` are gone,
  start one server for each wiki.
- `snipsnap.api` is `org.snipsnap.api`: plugins have to be compiled again. Macros extend `org.snipsnap.render.macro.Macro` and are listed in
  `META-INF/services/org.snipsnap.render.macro.Macro`
- The embedded database is H2 instead of Mckoi. Installations with Mckoi do not start anymore

### Fixed

- A mistake in the page `SnipSnap/config` changes nothing. Before, only the settings above the mistake were used, which could
  leave out who may read. With such a page the server does not start and says why
- The setup says so when the settings cannot be stored
- A date format for the weblog that is not valid could make the start page fail
- Removing a user, taking away a role or a new password counts at once, also for sessions that are open. Until now it had no effect until the
  next login, and the end of an old session could bring back the old password, the old roles and even a removed user
- The server does not look up the addresses of Google and of linking sites anymore
- `/raw` and `/rdf` answer with "not found" (404) for pages that do not exist, not with "OK"
- The search does not find the style sheets of themes anymore
- Addresses under `/exec` that do not exist led to an internal error, now they are "not found". So are the history, versions, files and labels of
  pages that do not exist
- An internal error showed details of the program to everybody. They are only in the log now
- Names of pages were not always shown as text. Whoever could create pages could run scripts in the browser of others with a name that
  contains HTML
- Whoever said to be the robot of a search engine could change labels without a login
- The role "NoComment" had no effect. Administrators need no other role to copy pages and to write posts. Editors do not see a
  button to delete pages anymore, it never worked for them
- A search with characters that have a meaning, like `What is (this?`, found nothing. It looks for the words now
- The list of the macro `snips-by-hotness` had no title
- A stylesheet with umlauts was cut off at the end
- The first pages in Italian and Swedish had wrong characters instead of umlauts and accents
- Nested lists were not valid HTML
- The setup showed an address that ends with "null" and failed when the theme step was called without a theme
- The preview of a page with plain text was shown as wiki text
- The feed of a weblog never had more than 10 entries, even if more were asked for with `count`
- The setup could be called again for the database after the installation. All content was gone after the next restart
- Copying a page emptied the attachments of the original
- Logins failed with the database storage
- New users are logged in right after they registered
- Pages could be shown with incomplete formatting right after the start
- Nothing worked if the path of `snipsnap.war` contained a space
- Posts were formatted twice in a weblog, so they could look different from the page of the post
- The page for attachments asked users to log in who already were
- `snipSnap.restoreXml` with flags could not be called by XML-RPC
- SnipSnap did not start with a database and the caching strategy "Least Used Caching". It can be chosen in the setup now
- MySQL: pages with more than 64 KB could not be saved, times were rounded to seconds, and names or logins that differ
  only in accents or case were mixed up. This needs the tables of a new installation, existing tables are not changed
- MySQL and PostgreSQL: lists of pages were sorted in the order of the database, and pages with a
  German sharp s in the name were not found
- The setup failed with an error page if the driver of the database was missing
- Export: one page with `]]>` or a control character made the whole file unreadable. An export to the SnipSnap directory
  had no old versions if pages are stored in files, and failed if the name of the wiki contained a slash
- Import: old versions came in reverse order and again with every import, with a database they were lost. Versions which
  are only in the new installation are kept now, and the search finds the imported text
- Weblog clients (MetaWeblog and Blogger API): posts went to a page called `0`, listed posts had no id, changing a post
  doubled or lost its heading and left no old version, and files could not be sent. The interface is announced with the
  address of the request
- Posts by mail: images were not shown, a mail without sender stopped all others, mails with only HTML became empty posts
  and with an unreachable server the check could hang forever. A mail that cannot be posted is kept now
- The comparison of two versions showed lines as changed that were not, from the second comparison after a start on
- An attached file called `content.txt` or `metadata.properties` replaced the page itself. Such names are refused now
- Calendars, feeds and weblog clients that sent a broken login got an error page
- The calendar starts the week with the day that is usual in the country of the wiki
- A mistake in a pattern of `SnipSnap/blacklist/referrer` broke pages that were opened from other sites
- The maintenance reported links from computers of the local network every time, without removing them

### Security

- Everybody who can read could see the password of the mailbox for posts and the hash of the administrator's password in the page
  `SnipSnap/config`. Passwords are in `application.conf` now. Whoever has set up a mailbox has to enter its password again and should change it
- Pages with permissions of their own, for example `Edit:Admin`, could be changed by every user. This includes the
  configuration and the themes, which are pages too. Posts and comments can be changed by their author, editors and
  administrators now
- Diagrams could load images of other sites, even if the wiki does not allow external images
- Passwords are stored as salted PBKDF2 hashes, login cookies are signed and expire
- The administration by XML-RPC accepted any password
- The installation key was printed at every start, although it still works as a password for XML-RPC
- Requests forged by other sites are refused, nothing is changed by GET requests anymore
- The mail for a forgotten password could be redirected to somebody else
- Guessing passwords is slowed down
- Labels, search words and error messages were shown as HTML
- Links, images, forms, diagrams and announced weblogs could contain scripts that ran in the browser of the readers.
  Links accept `http`, `https`, `ftp`, `ftps`, `sftp`, `mailto`, `news`, `nntp`, `irc`, `ircs`, `file`, `tel` and
  relative addresses
- A page that was included with `{!name}` could contain scripts
- XML with a document type is refused, names cannot leave the storage directory. The same is true for the places of
  attachments in an imported file

### Removed

- The separate installer, the administration port 8574 and its command line client
- Several web applications in one server
- Groovy code in pages (feeders), DAML export, notifications by Jabber
- Pings: weblog services on the internet are not told about new posts anymore, and pings of others are not received.
  The setting and the macro `recent-weblog` are gone
- The macros `api`, `api-docs`, `asin`, `isbn`, `xref` and `hello`, and `logins`, `last-login`, `last-visit` and
  `online-time`. A page that uses one of them shows the text of the macro instead. An existing
  installation has `{logins}` in its side column, the page `snipsnap-portlet-1`, it can be deleted there
- The macro `graph`, see `mermaid` above, and the image of `snip-tree` with three parameters, which was always empty
- The picture of a key next to `--PGP SIGNED--`

## 1.0, not released (2006)

- more componentization
- extracted JDBC storage plugin
- extracted RSS feed plugin
- extracted search engine plugin
- extracted launcher code

## 0.5.2

- Improvement: Dropped mocking classes for jMock
- Created new sub project Gabriel for security with ACLs and interceptors
- Removed last traces of our AOP solution, replaced with Dynaop
- Added feature: internationalization
- Many other bugfixes, see http://bugs.snipsnap.org/
- Added Stream based import/export
- Added Referrer SPAM blacklist
- Merged multi-instance SnipSnap changes into Trunk
- Added version information to database dump
- Fixed compatibility with tomcat (use connector attribute URIEncoding="UTF-8")

## 0.5.1 - 2004-01-22 (2004-02-13)

- Fixed bug: SnipGraph didn't work
- Added feature: HTTP request buiadded to macro parameters
- Fixed bug: Country sorting in Setup fixed
- Fixed bug: UserManager added again
- Fixed bug: 0.4.2a themes
- Added feature: copy snips and subsnips
- Developer: Added javadoc target to build
- Added feature: Snips with a Type:Template label can be used as templates on snip creation
- Added feature: Choosing the parent snip for the namespace when creating new snips
- Improvement: Only the last name of a namespace snip is displayed.

## 0.5 - 2003-12-23

- Fixed bug: Backlinks and SnipLinks are escaped now
- Fixed bug: RSS feed escapes XML characters now
- Fixed bug: special characters in snip names and links are now detected
- Added feature: ThemeImageServlet for theme style images
- Added feature: FileSnipStorage und FileUserStorage to store users and snips in files (properties or XML)
- Refactored Import/Export
- Changed Installation and Setup
- Added feature: Version history of snips
- Added feature: Each post can be a single snip (with comments etc.)
- Developer: Upgrade to Radeox 0.9
- Developer: Moved aspects into container
- Developer: Moved the rest of the XML-RPC handlers into container
- Developer: Upgrade to PicoContainer 1.0-BETA-3
- Improvement: Added edit button to weblog snips
- Fixed bug: SnipSnap XML-RPC handlers are now authentication protected
- Added feature: Multiple weblogs
- Fixed bug: Reimplemented Weblog
- Added feature: new Snip button for Snip creation
- Fixed bug: removed hard coded references to 'start' with getStartSnip
- Added feature: space encoding (+) is now configurable
- Added feature: File system storage for Snips
- Added feature: Stylesheets are now contained within the SnipSpace
- Developer: Macro, Servlet and ContentRenderer for rendering inline content (PNG, ...)
- Added feature: Rendering MindMaps and Organigrams
- Improvement: New Installer (first time run installs a basic SnipSnap applicaton)
- Fixed bug: cyclic dependency temp. fixed for component loading
- Added feature: Snips can be displayed as RDF
- Developer: Added interfaces for XML-RPC webservices (MetaWeblog, ...) and stuffed this in Pico
- Developer: Moved more stuff to Pico
- Added feature: Support for NameFormatters to change the look of snip names (like capitalize etc.)
- Added feature: RenderEngineLabel allows to set a different engine for a snip
- Fixed bug: display login warning instead of edit field when snip auto-create is on
- Fixed bug: attachment download working with deep namespace now
- Added feature: RenderEngineLabel to change rendering of content
- Added feature: /robots.txt editable via Snip
- Added feature: moved configuration settings into SnipSpace
- Added feature: Installer for WAR (w/ Localization)
- Developer: Added support for PicoContainer
- Added feature: moved some messages to messages\_en.properties for language packs
- Added feature: target=... in image macro {image}
- Added feature: parameter for Mail-To-Blog POP3 polling (app.mail.pop3.interval in minutes)
- Added feature: instead of snip-notfound SnipSnap can now display a create page (see app.perm.createSnips)
- Added feature: some basic labels
- Added feature: path is show for snips with namespaces, e.g. SnipSnap \> developer \> stephan
- Added feature: blog posts are now namespaces e.g. start/2003-06-02
- Added feature: made snip names slash '/' insensitive
- Fixed bug: links and images no longer contain complete URLs
- Fixed bug: Reworked URL detection
- Developer: completely reorganized Configuration (macros need recompile!)
- Developer: separated Server and AppConfiguration
- Developer: JSP precompilation switch (build.properties)
- Added feature: Label support (Carsten Pfeiffer, Marco Mosconi)
- Added feature: Support for nested lists (Davar)
- Fixed bug: commenting order beyond 10 was wrong
- Added feature: name parameter to notfound snip. You can add \[{$name}\] to the snip to add \[create name\] on the page
- Fixed bug: strike through with dashes, --Test-Text-- did not render
- Developer: Refactored blog functionality to class Blog
- Developer: Refactored missing to MissingInterceptor in SnipSpace
- Developer: Added first Interceptor unit test
- Fixed bug: /raw/ had problems with UTF-8 characters
- Added feature: Aliases for links \[alias\|link\]
- Added feature: app.perm.register=deny prevents registering

## 0.4.2 - 2003-03-18

- Fixed bug: fixed a major security bug
- Fixed bug: fixed shutdown behaviour to cleanly close database

## 0.4.1 - 2003-03-24

- Fixed bug: fixed performance bug for MacroFilter
- startup message requiring JAVA\_HOME removed (unnecessary)
- removed -server command line option from startup scripts

## 0.4 - 2003-03-18

- Fixed bug: Added more methods to XML-RPC Blogger API
- Added feature: XML-RPC MetaWeblog API support
- Fixed bug: Some links did not detect that the snips was created (when someone changed upper/lowercase)
- fixed css bugs
- Removed URL detection that brakes absolute URLs behind a proxy
- File Upload changed to store files relative to snips
- Fixed bug: zero bytes when decoding %xx encoded urls
- Fixed bug: URLs in \[...\] made the LinkFilter not process any \[...\]
- Fixed bug: Sometimes comments were in wrong order
- Fixed bug: Some urls (search) missed a '/'
- Fixed bug: Under some circumstances SnipSnap escaped HTML
- Added feature: Added {online-time} which displays a string since when the weblog was created
- Added feature: Permalink for comments
- Added feature: Snips from persons now have a icon in the listing
- Added feature: {snip-count-by-user:stephan} macro
- Fixed bug: create link did not follow \[create name\] format
- Fixed bug: Correct date format in Dublin core dc:date
- Security: Fixed posting and editing by unauthorized users
- Introduced a Launcher to start SnipSnap directly from JAR
- Changed Attachments file store concept (WEB-INF/files/SnipName/file.ext)

## 0.3.4 - 2003-02-21

- Added feature: use Java2Html instead of regex \[by Zohar\], currently additional as "njava"
- Fixed bug: implemented getPost in BloggerAPI
- Security: Added warning when weblogs ping is on
- Fixed bug: SnipSnap install has now a SnipSnap snip
- Fixed bug: relative Images and Links in RSS feeds
- Added feature: RSS posts are now determined by headers (post titles) not by day
- Fixed bug: HTML encoding and & encoding in RSS feeds
- Added feature: {table} understands SUM, AVG, MAX, MIN, e.g. =SUM(A1:A3)
- Fixed bug: Mail-To-Weblog didn't work because user "stephan" was used, now admin is used
- Added feature: Configurable weblogs ping. Configuration is read from conf/weblogsping.txt
- Fixed bug: better logging
- Fixed bug: implemented getUserBlogs, getRecentPosts \[by Calvin Yu\] in BloggerAPI
- Added Feature: Attachments for snips
- WAR: introduced configuration properties for indexer and config files
- Developer: Refactored the rendering engine to form sub-project Radeox
- Developer: Added Service class for plugin loading (instead of undocumented sun class)
- Removed Transliterate in favour of UTF-8
- Developer: Added getParamDescription() to MacroParameter
- Fixed bug: RSS would display to many items
- Added feature: SnipSnap has XML-RPC interface with method "generator.version()" to get SnipSnap version
- Added feature: SnipSnap displays version in HTML with META generator tag
- Added feature: SnipSnap displays version information about itself with .../rest/version
- Fixed bug: external images didn't display

## 0.3.3 - 2003-01-22

- Fixed bug: web GUI import, multi-value html form parameter recognised for multipart/form-data
- Fixed bug: RSS feed truncated entities, e.g. &x32...
- Added feature: RFC macro {rfc:123} or {rfc:123\|Great RFC} links to RFCs
- Fixed bug: RSS was accidently refactored and didn't work
- Added feature: "Recently changed" links comments to threads, not to individual posts
- Fixed bug: always find Java under MacOS X (no need for JAVA\_HOME setting)
- Added feature: Increase and decrease the shown month in the calendar view
- Added feature: Calendar now displays correct day names with the correct locale

## 0.3.2 - 2003-01-10

- Added feature: geoURL support, add app.geoCoordinates=x.x, y.y
- Fixed bug: Weblog dates use app.locale (e.g. app.locale=de, default is "en")
- Fixed bug: XML feeds (RSD, RSS) should no be legal UTF-8
- Developer: Refactored Snip to use interface and introduced interceptors (AOP)
- Fixed bug: RSD \<api\> was not closed
- Added feature: /raw/\<snip-name\> displays the raw content of a snip
- Added feature: uploading of images for a snip
- Added UNICODE (UTF-8 by default) support
- Added feature: importing snips from web frontend
- Fixed bug: referer corrected after multiple login tries
- Added feature: upgraded to RSD 1.0
- Added feature: link into a snip with \[sniname#anchor\]. Useful for pointing to sub postings
- Fixed bug: double encrypten when importing dump from 0.3a
- Added feature: support for SVG files
- Added feature: password reset by mailing a key
- Added feature: file-path macro displays a filepath
- Fixed bug: RSD \<settings\> was at the wrong place
- Fixed bug: detection of encrypted passwords on import

## 0.3.1 - 2002-12-11

- Fixed bug: run.bat classpath corrected
- Fixed bug: urls were double decoded (now only '+' is decoded by servlet)
- Fixed bug: some regexp consumed leading/following characters
- Added feature: Plugin architecture for source code formatters
- Added feature: Title for sub blogpost, added permalink to each sub blogpost
- Added feature: anchor Macro
- Fixed bug: Preview in comments
- Added feature: Preview in post blog
- Fixed some smaler bugs
- Refactored heavily the backend to use in-memory queries instead of SQL queries. This should allow us to move to Prevalyer easier

## 0.3 - 2002-11-21

- Added feature: Sky and Oranges themes
- Changed to newer versions of McKoi and ORO Regex
- Added feature: NullCodeFilter, {code:none} will now display the content without colorization, useful for e.g. pre formatted texts like shell examples
- We use RSS/XHTML/CSS buttons from http://www.antipixel.com and icons from chris http:/www.langreiter.com , thanks.
- Added feature: UserCountMacro displays number of registered users
- Added feature: SnipCountMacro displays number of snips (all)
- Added feature: TypographyFilter will replace "..." with ellepsis entity
- Required JAR libararies are now included in snipsnap-template.war
- Added feature: {api} now reads from conf/apidocs.txt so {api} can point to other online api documentation
- re-validated XHTML 1.0
- Fixed bug: correct context path in cookies
- Added feature: {backlinks} macro lists backlinks, e.g. {backlinks:10}
- Added feature: {sniplinks} macro lists sniplinks, e.g. {sniplinks:4}
- Fixed bug: escape '-' and '\*' within code macro
- Fixed bug: first start on a different port than 8668
- Added feature: Introduced themes for SnipSnap, using a more Weblog like theme similiar to MovableType
- Added feature: Interwiki (e.g. \[Wiki@MoinMoin\]) reads from a standard intermap file in conf/intermap.txt
- Added Feature: {isbn} macro now reads books services from conf/bookservices.txt
- Changed logo/validation images
- Introduced snipsnap-copyright snip for page bottom
- Changed semantics of {image} macro, expect images as image-name-id
- Added feature: import/export from web interface
- Fixed bug: list detection
- Changed macro interface: User Writer instead of StringBuffer and Refactoring "Introduce Parameter Object"
- Added Feature: {image} tag allows positioned and floating images
- Added snipsnap-help to default snips (contains text formatting)
- Introduced: {list-of-macros}
- Replaced {snips-by-recent} by {recent-changes} macro
- Defaults snips are now loaded from conf/snipsnap.snip
- Added feature: bullet, square, numerated (numbers, alpha, greek, japanese)
- Changed feature: Post blog prepends to the post
- Fixed bug: SnipSnap now uses \<dc:title\> in RSS and DC.Title in HTML
- Added feature: Introduced portlet snip snipsnap-portlet-\<number\>
- Added feature: VerticalListFormatter introduced
- Added feature: {logins} macro
- Added feature: {calendar} macro
- Changed \<s:snip\> JSTL tag
- Switched to DIV from TABLE layout
- Worked on Accessibility
- Fixed a lot of smaller bugs

## 0.2.7 - 2002-10-10

- Fixed bug: Editing users failed when email field was empty
- Fixed bug: wrong manifest for snipsnap.jar
- Added feature: a installed blog pings to SnipSnap.org and is featured on SnipSnap.org
- Added feature: ping blog.gs with extendedPing
- Added feature: weblogs.ping is now asynchron, so posting is faster with the ping on
- Fixed bug: weblogs.ping now works and is default on (can be turned of in the configuration)
- Added feature: Detect search engine bots (Googlebot, Fast Webcrawler)
- Switched to RSS 2.0 by default
- Added feature: {version} macro displays SnipSnap version.
- Added feature: Added description to RSS, remove HTML from snip content
- Fixed bug: AdminServer did not receive shutdown command
- Fixed bug: application dirs must not contain space (replaced by \_ now)
- Fixed smaller bugs

## 0.2.6 - 2002-10-01

- Added feature: Dublin Core support
- Added feature: Broader search: searching for tree will no also find treehouse
- Added feature: Snip names are case insensitive
- Added feature: Jabber notification for new snips and User logins
- Added feature: {since-last-visit:funzel} to show all changed snips since last visit for funzel
- Added feature: --strike-- for strike through text
- Added feature: {quote}this is a quote{quote}
- Fixed bug: # in external links didn't work, \<ul\>\<ul\> was rendered in weblogs, double images in external links in weblog
- Added feature: RSS Autodiscovery, RSS
- Added feature: {image:http://boing.org/boing.gif} for external images
- Added feature: create snip at search, when snip does not exist
- Added feature: XML-RPC Blogger API newPost()
- Added feature: automatic re-login via cookie
- Added feature: configurable list formatter, made {index:AtoZ} for A to Z listing

## 0.2.5 - 2002-09-18

- Added feature: SnipSnap is multi-server capable
- SnipSnap stores information about snip views, clicked links between snips and incoming snips
- storing information about users, like lastlogin and creation time. Added owner to snips to seperate creator and owner
- Added some macros (like {last-login:funzel}, {snips-by-hotness})
- Preview Button
- Following Jakob Nielsen, start and the logo are no longer clickable on the start page
- Basic RSS support
- Fixed HTML to XHTML 1.0 and CSS to validated CSS

## 0.1a-200207241333 - 2002-07-24

- Added feature: Fulltext search now looks in titles and text
- Added feature: User management improved
- Added feature: Updating procedure from admin tool
- Added feature: Rights management (lock/unlock, delete snips)
- Fixed several bugs

## unknown - 2002-07-19

- Added feature: fulltext search engine
- Added feature: user management

## unknown - 2002-07-17

- no more JDK 1.4
- run.sh start and stop

## unknown - 2002-07-15

- Added feature: snipsnap-index
- Fixed quite a few bugs
- Added feature: {image} macro

## 0.1 - 2002-07-12

- Initial public alpha release
