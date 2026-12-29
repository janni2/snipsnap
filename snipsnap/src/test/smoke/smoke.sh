#!/bin/sh
# Black-box smoke test: installs a fresh SnipSnap over HTTP and walks through
# login, page creation, rendering and search. It only relies on URLs and form
# fields, so it stays valid while the implementation underneath is replaced.
#
# usage: smoke.sh <host> <installation key> [file|jdbc.h2|jdbc.mysql|jdbc.postgresql] [full|cache]
# needs an unconfigured server; run it through docker-compose.smoke.yml

HOST=$1
KEY=$2
DATABASE=${3:-file}
CACHE=${4:-full}
BASE="http://$HOST:8668"
JAR=/tmp/admin.cookies
ANON=/tmp/anon.cookies
FAILED=0

ok()   { echo "ok    $1"; }
fail() { echo "FAIL  $1"; FAILED=$((FAILED + 1)); }
# has <description> <text> <expected substring>
has()  { case "$2" in *"$3"*) ok "$1" ;; *) fail "$1 (expected: $3)" ;; esac; }
# hasnt <description> <text> <unexpected substring>
hasnt() { case "$2" in *"$3"*) fail "$1 (unexpected: $3)" ;; *) ok "$1" ;; esac; }

admin() { curl -s -m 30 -b $JAR -c $JAR "$@"; }
anon()  { curl -s -m 30 -b $ANON -c $ANON "$@"; }
status() { "$@" -o /dev/null -w '%{http_code}'; }
location() { "$@" -o /dev/null -w '%{redirect_url}'; }

i=0
until curl -s -m 2 -o /dev/null "$BASE/theme/default.css"; do
  i=$((i + 1))
  if [ $i -ge 60 ]; then echo "FAIL  server did not start"; exit 1; fi
  sleep 1
done
ok "server starts"

# --- installation -----------------------------------------------------------
CONF="$BASE/admin/configure"
has "an unconfigured server shows the installation" "$(location anon "$BASE/")" "/admin/configure"
has "all other pages do so too" "$(location anon "$BASE/space/start")" "/admin/configure"
hasnt "installation refuses a wrong key" "$(anon "$CONF?key=wrong")" 'name="app.database"'
hasnt "the address of the wiki is complete" "$(anon "$CONF")" "null</li>"
has "wizard opens with the database step" "$(admin -L "$BASE/?key=$KEY")" 'name="app.database"'
# the same as the script in database.html fills in
case $DATABASE in
  jdbc.mysql) DRIVER=com.mysql.cj.jdbc.Driver URL=jdbc:mysql://mysql/snipsnapdb ;;
  jdbc.postgresql) DRIVER=org.postgresql.Driver URL="jdbc:postgresql://postgresql/snipsnapdb?charSet=utf-8" ;;
  *) DRIVER= URL= ;;
esac
database() {
  admin -F step=database -F next=1 -F app.database=$DATABASE -F app.file.store=%WEBINF%/files \
    -F app.jdbc.driver=$DRIVER -F "app.jdbc.url=$URL" -F app.jdbc.user=snipsnap -F "app.jdbc.password=$1" "$CONF"
}
if [ -n "$URL" ]; then
  has "installation refuses a missing driver" "$(DRIVER=; database smoketest)" 'name="app.database"'
  has "installation refuses a wrong database password" "$(database wrong)" 'name="app.database"'
  # a database server needs a while to start, several minutes on a busy computer
  i=0
  until PAGE=$(database smoketest); case "$PAGE" in *'name="app.admin.login"'*) true ;; *) false ;; esac; do
    i=$((i + 1))
    if [ $i -ge 150 ]; then break; fi
    sleep 3
  done
else
  PAGE=$(database "")
fi
has "database step accepted" "$PAGE" 'name="app.admin.login"'
has "administrator step accepted" "$(admin -F step=administrator -F next=1 \
  -F app.admin.login=admin -F app.admin.password=smoke123 \
  -F app.admin.password.vrfy=smoke123 -F app.admin.email= "$CONF")" 'name="app.name"'
# "closed" also turns off pinging external weblog services
has "application step accepted" "$(admin -F step=application -F next=1 \
  -F app.name=SmokeWiki -F app.tagline=test -F usage=closed "$CONF")" 'name="finish"'
has "expert step accepted" "$(admin -F step=expert -F next=1 -F app.auth=Cookie \
  -F app.cache=$CACHE "$CONF")" 'name="app.database"'
has "installation redirects to the application" "$(location admin -m 120 -F step=finish -F finish=1 "$CONF")" "$BASE/"

# --- reading only with login ------------------------------------------------
# a closed community shows nothing but the login to strangers
# asks like an AI agent: mcp_call <tool> <argument> <value>
mcp() { curl -s -m 30 -H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' "$@" "$BASE/mcp"; }
mcp_call() { mcp -d "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"$1\",\"arguments\":{\"$2\":\"$3\"}}}"; }
READ_SECRET='{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"read_page","arguments":{"name":"SecretPage"}}}'
permissions() { admin -o /dev/null -F step=permissions -F save=1 "$@" "$CONF"; }
rm -f $JAR
admin -o /dev/null -F login=admin -F password=smoke123 "$BASE/exec/authenticate"
admin -o /dev/null -F name=SecretPage -F content=secretword "$BASE/exec/store"
admin -o /dev/null -F name=SecretPage -F upload=1 -F "file=@/etc/hostname;filename=secretword.txt;type=text/plain" "$BASE/exec/upload"
has "closed: page is there for the administrator" "$(admin "$BASE/space/SecretPage")" "secretword"
has "closed: feed is there with a login" "$(curl -s -u admin:smoke123 "$BASE/exec/rss?type=recentlychanged")" "SecretPage"
has "closed: feed refuses a wrong password" "$(status curl -s -u admin:wrong "$BASE/exec/rss")" 401
for url in '' space/start space/SecretPage space/SecretPage/secretword.txt 'space/snipsnap-search?query=secretword' \
    space/snipsnap-index comments/SecretPage raw/SecretPage rdf/SecretPage exec/rss 'exec/rss?type=recentlychanged' \
    'exec/history?name=SecretPage' 'exec/version?name=SecretPage&version=1' 'exec/edit?name=SecretPage' \
    'exec/labels?snipname=SecretPage' exec/snip.jsp main.jsp snip.jsp \
    'theme/default.css;x/../../space/SecretPage' 'exec/ical/../../raw/SecretPage' '%2e/raw/SecretPage' \
    'theme/default.css?theme=x' no/such/page; do
  : > /tmp/page; : > /tmp/robot
  code=$(anon --path-as-is -A Googlebot -o /tmp/robot -w '%{http_code}' "$BASE/$url")
  code="$code $(curl -s --path-as-is -o /tmp/page -w '%{http_code}' "$BASE/$url")"
  # the login page remembers the requested address, which is no content
  if cat /tmp/page /tmp/robot | sed 's/<input name="referer"[^>]*>//' | grep -qiE 'secret(word|page)'; then fail "closed: /$url shows content"
  else case "$code" in 40[0134]" "40[0134]) ok "closed: /$url" ;; *) fail "closed: /$url (status $code)" ;; esac; fi
done
rm -f $ANON
for url in exec/login exec/forgot exec/changepass theme/default.css favicon.ico robots.txt; do
  has "closed: /$url is available" "$(status anon "$BASE/$url")" 200
done
PAGE=$(anon "$BASE/space/SecretPage?a=b")
has "closed: a page leads to the login" "$PAGE" 'action="exec/authenticate"'
has "closed: the login returns to the page" "$PAGE" "$BASE/space/SecretPage?a=b"
hasnt "closed: the login shows no other content" "$PAGE" "snipsnap-portlet"
hasnt "closed: the login does not offer the registration" "$PAGE" "exec/register"
permissions -F app.perm.register=allow
has "closed: registration can be offered" "$(anon "$BASE/space/SecretPage")" "exec/register"
anon -o /dev/null -F login=reader -F email= -F password=reader123 -F password2=reader123 "$BASE/exec/newuser"
PAGE=$(anon "$BASE/space/SecretPage")
has "closed: new users can read" "$PAGE" "secretword"
has "closed: new users are logged in" "$PAGE" "logoff=true"
anon -o /dev/null "$BASE/exec/authenticate?logoff=true"
hasnt "closed: nothing to read after the logoff" "$(anon "$BASE/space/SecretPage")" "secretword"
has "closed: agents need a login" "$(status mcp -d "$READ_SECRET")" 401
has "closed: agents need the right password" "$(status mcp -u admin:wrong -d "$READ_SECRET")" 401
has "closed: agents can read with a login" "$(mcp -u admin:smoke123 -d "$READ_SECRET")" "secretword"
permissions -F app.perm.register=allow -F app.perm.read=allow
has "reading can be allowed for everybody" "$(anon "$BASE/space/SecretPage")" "secretword"

# --- anonymous --------------------------------------------------------------
PAGE=$(anon "$BASE/space/start")
has "start page is rendered" "$PAGE" "Welcome to"
has "start page shows the application name" "$PAGE" "SmokeWiki"
hasnt "anonymous user is not logged in" "$PAGE" "logoff=true"

anon -o /dev/null -F name=AnonPage -F content=anonword -F "referer=$BASE/space/start" "$BASE/exec/store"
hasnt "anonymous user cannot create pages" "$(anon "$BASE/space/AnonPage")" "anonword"

# --- login ------------------------------------------------------------------
rm -f $JAR
admin -o /dev/null -F login=admin -F password=wrong -F "referer=$BASE/space/start" "$BASE/exec/authenticate"
hasnt "login with a wrong password fails" "$(admin "$BASE/space/start")" "logoff=true"
admin -o /dev/null -F login=admin -F password=smoke123 -F "referer=$BASE/space/start" "$BASE/exec/authenticate"
has "login with the right password works" "$(admin "$BASE/space/start")" "logoff=true"

# --- pages ------------------------------------------------------------------
admin -o /dev/null -F name=SmokeTest -F "referer=$BASE/" -F 'content=# Heading
**bold** zebraword äöüß [[start]]' "$BASE/exec/store"
PAGE=$(anon "$BASE/space/SmokeTest")
has "heading is rendered" "$PAGE" '<h1 id="heading" class="heading-1">Heading</h1>'
has "bold text is rendered" "$PAGE" '<strong>bold</strong>'
has "wiki link is rendered" "$PAGE" '<a href="space/start">start</a>'
has "umlauts survive" "$PAGE" 'zebraword äöüß'

admin -o /dev/null -F name=SmokeTest -F "referer=$BASE/" -F 'content=giraffeword' "$BASE/exec/store"
PAGE=$(anon "$BASE/space/SmokeTest")
has "page can be edited" "$PAGE" "giraffeword"
hasnt "old content is replaced" "$PAGE" "zebraword"

admin -o /dev/null -F name=FieldTest --form-string 'content=---
Date: 2026-12-28
About: [[SmokeTest]]
---
fieldword' "$BASE/exec/store"
has "fields are a table" "$(anon "$BASE/space/FieldTest")" "<tr><th>Date</th><td>2026-12-28</td></tr>"
has "links in fields work" "$(anon "$BASE/space/FieldTest")" "<tr><th>About</th><td><a href="
admin -o /dev/null -F name=Type/Server --form-string 'content=| Field | Kind | Details |
|--|--|--|
| Owner | pages | required |
| State | choice | on, off |

templateword' "$BASE/exec/store"
FORM=$(admin "$BASE/exec/edit?name=ServerTest&type=Server")
has "a type has a form" "$FORM" '<option value="off">off</option>'
has "a type has a template" "$FORM" ">templateword</textarea>"
admin -o /dev/null -F name=ServerTest -F type=Server -F field.name=Owner -F field.kind=pages -F "field.value=SmokeTest, start" \
  -F field.name=State -F field.kind=choice -F field.value=broken -F content=serverword "$BASE/exec/store"
has "fields of a form are in the text" "$(anon "$BASE/raw/ServerTest" | tr '\n' ' ')" \
  "--- Type: Server Owner: [[SmokeTest]], [[start]] State: broken --- serverword"
admin -o /dev/null -F name=ServerList --form-string 'content={pages:Server|Owner=SmokeTest}' "$BASE/exec/store"
has "pages of a type are listed" "$(anon "$BASE/space/ServerList")" ">ServerTest</a></td>"
admin -o /dev/null -F name=ServerList --form-string 'content={pages:Server|Owner=Nobody}' "$BASE/exec/store"
hasnt "a list can be limited by a field" "$(anon "$BASE/space/ServerList")" ">ServerTest</a></td>"
has "agents find pages by type and field" "$(mcp -d '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"find_pages","arguments":{"type":"Server","fields":{"State":"broken"}}}}')" "Page: ServerTest"
has "a wrong value gives a hint" "$(admin "$BASE/exec/edit?name=ServerTest")" 'class="field-hint"'
PAGE=$(admin "$BASE/space/snipsnap-upkeep")
has "upkeep: a page without links to it is listed" "$PAGE" "<td>no page links to it</td>"
has "upkeep: the list leads to the page" "$PAGE" ">ServerList</a></td>"
hasnt "upkeep: a link in a field is enough" "$PAGE" ">SmokeTest</a></td>"
hasnt "upkeep: a list of the type is enough" "$PAGE" ">ServerTest</a></td>"
hasnt "upkeep: pages of the program are not listed" "$PAGE" ">snipsnap-help</a></td>"
has "upkeep: the menu leads to the list" "$PAGE" '<a href="space/snipsnap-upkeep">upkeep</a>'
hasnt "upkeep: guests do not need it in the menu" "$(anon "$BASE/space/SmokeTest")" 'href="space/snipsnap-upkeep"'
has "upkeep: agents have to give a number" "$(mcp_call pages_to_check days 180)" 'has to be a number'
has "upkeep: agents get the reasons" "$(mcp -d '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"pages_to_check","arguments":{"limit":50}}}')" "Needs care: no page links to it"
admin -o /dev/null -F name=ScriptTest -F "referer=$BASE/" --form-string "content=<script>alert(1)</script>" "$BASE/exec/store"
hasnt "script tags are escaped" "$(anon "$BASE/space/ScriptTest")" "<script>alert(1)"

admin -o /dev/null -F name=LinkTest -F "referer=$BASE/" --form-string 'content=[good](https://example.org/?a=b&c=d) [bad](javascript:alert(1)) ![x](<y"onload="alert(2)>)
[[start#"onclick="alert(3)]] {field:"onfocus="alert(4)}
![photo](photo.png) ![other](SmokeTest/other.png)' "$BASE/exec/store"
PAGE=$(anon "$BASE/space/LinkTest")
has "links work" "$PAGE" 'href="https://example.org/?a=b&amp;c=d">good</a>'
has "pictures are attachments" "$PAGE" '<img src="space/LinkTest/photo.png" alt="photo"/> <img src="space/SmokeTest/other.png" alt="other"/>'
admin -o /dev/null -F name=IncludeTest --form-string 'content=x {!ScriptTest}' "$BASE/exec/store"
PAGE2=$(anon "$BASE/space/IncludeTest")
has "a page can be included" "$PAGE2" "alert(1)"
hasnt "script tags of an included page are escaped" "$PAGE2" "<script>alert(1)"
hasnt "links do not run scripts" "$PAGE" 'href="javascript:'
hasnt "text cannot add attributes" "$PAGE" '"onclick="alert'
hasnt "text cannot add attributes to images" "$PAGE" '"onload="alert'

admin -o /dev/null --data-urlencode name='Zwölf Größen' --data-urlencode "content=umlautword ñ" -d "referer=" "$BASE/exec/store"
PAGE=$(anon "$BASE/space/Zw%C3%B6lf+Gr%C3%B6%C3%9Fen")
has "umlauts in names and simple forms survive" "$PAGE" "umlautword ñ"
has "umlauts in names are shown" "$PAGE" "Zwölf Größen"
has "stylesheet is served" "$(anon "$BASE/theme/default.css")" "#page-content"
has "root redirects to the start page" "$(location anon "$BASE/")" "/space/start"
has "history is rendered" "$(admin "$BASE/exec/history?name=SmokeTest")" "SmokeTest"
has "configuration is available for the administrator" "$(admin "$CONF?step=users")" "admin"
has "the setup shows the last login of users" "$(admin "$CONF?step=users")" "<td>$(date +%Y-%m-%d) "
hasnt "configuration is not available for others" "$(anon "$CONF?step=users")" "config.users"

# --- comments, attachments, labels ------------------------------------------
admin -o /dev/null -F comment=SmokeTest -F content=commentword -F save=1 "$BASE/exec/storecomment"
has "comment can be posted" "$(anon "$BASE/comments/SmokeTest")" "commentword"

echo "attachmentword" > /tmp/note.txt
echo "<script>alert(1)</script>" > /tmp/note.html
admin -o /dev/null -F name=SmokeTest -F upload=1 -F "file=@/tmp/note.txt;type=text/plain" "$BASE/exec/upload"
admin -o /dev/null -F name=SmokeTest -F upload=1 -F "file=@/tmp/note.html;type=text/html" "$BASE/exec/upload"
has "attachment can be downloaded" "$(anon "$BASE/space/SmokeTest/note.txt")" "attachmentword"
has "HTML attachment is not shown inline" "$(anon -D - "$BASE/space/SmokeTest/note.html")" "Content-Disposition: attachment"
anon -o /dev/null -F name=SmokeTest -F upload=1 -F "file=@/tmp/note.txt;type=text/plain;filename=anon.txt" "$BASE/exec/upload"
admin -o /dev/null -F name=SmokeTest -F upload=1 -F "file=@/tmp/note.txt;type=text/plain;filename=content.txt" "$BASE/exec/upload"
hasnt "attachment cannot have the name of a file of the snip" "$(anon "$BASE/space/SmokeTest/content.txt")" "attachmentword"
head -c 3000000 /dev/urandom > /tmp/large.bin
LONG=Ü$(printf '%0200d' 0).bin
admin -o /dev/null -F name=SmokeTest -F upload=1 -F "file=@/tmp/large.bin;type=application/octet-stream;filename=\"$LONG\"" "$BASE/exec/upload"
has "large file with a long name can be uploaded" \
  "$(anon "$BASE/space/SmokeTest/%C3%9C$(printf '%0200d' 0).bin" | cksum)" "$(cksum < /tmp/large.bin)"
FIELDS=$(i=0; while [ $i -lt 100 ]; do printf -- '-F field%s=x ' $i; i=$((i + 1)); done)
admin -o /dev/null $FIELDS -F name=FormTest -F "content=umlaut Ärger über Größe" -F save=1 "$BASE/exec/store"
has "form with many fields and umlauts" "$(anon "$BASE/raw/FormTest")" "umlaut Ärger über Größe"
hasnt "anonymous user cannot upload" "$(anon "$BASE/space/SmokeTest")" "anon.txt"

admin -o /dev/null -F snipname=SmokeTest -F labeltype=SnipLabel -F label.name=kind -F label.value=smokelabel "$BASE/exec/storelabel"
has "label can be added" "$(admin "$BASE/exec/labels?snipname=SmokeTest")" "smokelabel"
admin -o /dev/null -F snipname=SmokeTest -F labeltype=SnipLabel -F label.name=x --form-string "label.value=<script>alert(1)</script>" "$BASE/exec/storelabel"
has "page shows its labels" "$(anon "$BASE/space/SmokeTest")" "<td>kind</td><td>smokelabel</td>"
has "the kinds of labels are offered" "$(admin "$BASE/exec/labels?snipname=SmokeTest")" "<option>SnipLabel</option>"
has "unknown kinds of labels are refused" "$(status admin "$BASE/exec/labels?snipname=SmokeTest&add=1&labeltype=TypeLabel")" 400
has "wiki pages are not executed" "$(status admin "$BASE/plugin/SmokeTest")" 404
hasnt "labels are escaped" "$(admin "$BASE/exec/labels?snipname=SmokeTest")" "<script>alert(1)"
has "anonymous user cannot remove labels" \
  "$(status anon -F snipname=SmokeTest -F delete=1 -F "label=kind|smokelabel" "$BASE/exec/labels")" 403

admin -o /dev/null -F name=start -F post=weblog -F title=Post -F content=firstpost -F save=1 "$BASE/exec/storepost"
admin -o /dev/null -F name=start -F post=weblog -F title=Post -F content=secondpost -F save=1 "$BASE/exec/storepost"
FEED=$(anon "$BASE/exec/rss")
has "weblog shows a post" "$FEED" "firstpost"
admin -o /dev/null -F name=start -F post=weblog -F title=Stars --form-string "content=Press \*\*two\*\*" -F save=1 "$BASE/exec/storepost"
admin -o /dev/null -F name=start -F post=weblog -F title= --form-string "content=# First part
firstpart
# Second part
secondpart" -F save=1 "$BASE/exec/storepost"
PARTS=$(anon "$BASE/exec/rss")
has "a post with headings has several entries" "$PARTS" "<title>Second part</title>"
has "an entry links to its part of the post" "$PARTS" "#first-part</link>"
has "the number of entries can be chosen" "$(anon "$BASE/exec/rss?count=1" | grep -c '<item>')" 1
has "a preview of a plain text page is plain" "$(admin -F name=SnipSnap/config/robots.txt -F preview=1 -F content=__plaintext__ "$BASE/exec/store")" "<pre>__plaintext__"
has "a post is formatted once" "$(anon "$BASE/space/start")" 'Press **two**'
has "weblog shows a second post on the same day" "$FEED" "secondpost"
has "the weblog shows the day of a post" "$(anon "$BASE/space/start")" "<div class=\"blog-date\">$(LC_ALL=C date '+%A, %d. %B %Y')"
has "caching strategy is kept" "$(admin "$CONF?select=expert" | tr -d '\r\n' | tr -s ' ')" "value=\"$CACHE\" selected"

admin -o /dev/null -F name=DiagramTest --form-string 'content=```mermaid
graph TD; A[[x]] --> B{version}
```' "$BASE/exec/store"
has "a diagram is in the page as text" "$(anon "$BASE/space/DiagramTest")" '<pre class="mermaid">graph TD; A[[x]] --&gt; B{version}</pre>'
has "pictures of other sites are not allowed" "$(anon -o /dev/null -D - "$BASE/space/DiagramTest")" "Content-Security-Policy: img-src 'self' data: $BASE/"
has "the program that draws diagrams is there" "$(anon "$BASE/mermaid/mermaid.min.js" | tail -c 200)" 'globalThis["mermaid"]'
admin -o /dev/null -F name=CodeTest --form-string 'content=```java
public int x = 1; // giraffe <b>
```' "$BASE/exec/store"
CODE=$(anon "$BASE/space/CodeTest")
has "Java code is shown" "$CODE" "public"
hasnt "HTML in Java code is escaped" "$CODE" "<b>"

# --- passwords of the setup --------------------------------------------------
admin -o /dev/null -F step=moblog -F save=1 -F app.mail.pop3.host= -F app.mail.pop3.user=robot -F app.mail.pop3.interval=15 \
  -F app.mail.pop3.password=mailboxsecret -F app.mail.blog.password=subjectsecret "$CONF"
CONFIG=$(admin "$BASE/raw/SnipSnap/config")
has "the setup is stored in a page" "$CONFIG" "app.mail.pop3.user=robot"
hasnt "the page has no passwords" "$CONFIG" "secret"
hasnt "the page has no password of the administrator" "$CONFIG" "pbkdf2"

# --- locked pages -----------------------------------------------------------
READER=/tmp/reader.cookies
reader() { curl -s -m 30 -b $READER -c $READER "$@"; }
reader -o /dev/null -F login=reader -F password=reader123 "$BASE/exec/authenticate"
has "readers can write pages" "$(reader -L -F name=ReaderPage -F content=readerword "$BASE/exec/store")" "readerword"
POST=$(admin "$BASE/space/start" | grep -o 'start/[0-9-]*/[0-9]*' | head -n 1)
reader -o /dev/null -F "name=$POST" -F content=evilword "$BASE/exec/store"
has "posts have a page of their own" "$(status admin "$BASE/raw/$POST")" 200
hasnt "readers cannot change posts of others" "$(admin "$BASE/raw/$POST")" "evilword"
reader -o /dev/null -F name=SnipSnap/config/robots -F content=evilword "$BASE/exec/store"
hasnt "readers cannot change locked pages" "$(admin "$BASE/raw/SnipSnap/config/robots")" "evilword"
hasnt "readers do not see the editor of locked pages" "$(reader "$BASE/exec/edit?name=SnipSnap/config/robots")" "<textarea"
admin -o /dev/null -F name=SnipSnap/config/robots -F "content=$(admin "$BASE/raw/SnipSnap/config/robots") adminword" "$BASE/exec/store"
has "administrators can" "$(admin "$BASE/raw/SnipSnap/config/robots")" "adminword"

has "readers see how to mark a page" "$(reader "$BASE/space/ReaderPage")" 'value="outdated"'
reader -o /dev/null -F name=ReaderPage -F status=outdated "$BASE/exec/mark"
has "an outdated page says so" "$(anon "$BASE/space/ReaderPage")" 'class="snip-outdated"'
has "agents see that a page is outdated" \
  "$(mcp -d '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"read_page","arguments":{"name":"ReaderPage"}}}')" "OUTDATED"
reader -o /dev/null -F name=ReaderPage -F status=checked "$BASE/exec/mark"
has "a checked page knows who did it" "$(anon "$BASE/raw/ReaderPage" | tr '\n' ' ')" ", [[reader]] --- readerword"
anon -o /dev/null -F name=ReaderPage -F status=outdated "$BASE/exec/mark"
hasnt "marking needs a login" "$(anon "$BASE/raw/ReaderPage")" "Outdated"
has "the configuration cannot be marked" "$(status admin -F name=SnipSnap/config -F status=checked "$BASE/exec/mark")" 400

# --- roles --------------------------------------------------------------------
# a role counts at once, without a new login
role() { admin -o /dev/null -F step=users -F save=1 -F config.users.login=reader -F config.users.email= "$@" "$CONF"; }
comment() { reader -o /dev/null -F comment=ReaderPage -F "content=$1" -F save=1 "$BASE/exec/storecomment"; }
comments() { admin "$BASE/comments/ReaderPage"; }
label() { "$@" -o /dev/null -F snipname=ReaderPage -F labeltype=SnipLabel -F label.name=word -F label.value=labelword "$BASE/exec/storelabel"; }
label anon
label curl -s -m 30 -A Googlebot
hasnt "guests and robots cannot add labels" "$(admin "$BASE/exec/labels?snipname=ReaderPage")" "labelword"
label reader
has "readers can add labels" "$(admin "$BASE/exec/labels?snipname=ReaderPage")" "labelword"
comment firstcomment
has "readers can comment" "$(comments)" "firstcomment"
has "readers do not see how to copy and delete" "$(reader "$BASE/space/ReaderPage" | grep -c 'exec/copy\|exec/remove')" 0
has "readers cannot post" "$(status reader -F name=start -F title=x -F content=evilword "$BASE/exec/storepost")" 403
role -F config.users.roles=NoComment
comment secondcomment
hasnt "comments can be forbidden for a user" "$(comments)" "secondcomment"
role -F config.users.roles=Editor
comment thirdcomment
has "editors can comment" "$(comments)" "thirdcomment"
PAGE=$(reader "$BASE/space/ReaderPage")
has "editors see how to copy" "$PAGE" "exec/copy"
hasnt "editors do not see how to delete" "$PAGE" "exec/remove"
reader -o /dev/null -F name=ReaderPage "$BASE/exec/remove"
has "editors cannot delete" "$(admin "$BASE/raw/ReaderPage")" "readerword"
role -F config.users.roles=Admin
has "administrators can post without another role" "$(status reader -F name=start -F title=x -F content=rolepost "$BASE/exec/storepost")" 302
has "administrators see how to copy and delete" "$(reader "$BASE/space/ReaderPage" | grep -c 'exec/copy\|exec/remove')" 2
role
has "a role can be taken away from a user who is logged in" "$(reader "$BASE/space/ReaderPage" | grep -c 'exec/copy\|exec/remove')" 0

# --- sessions follow the user ---------------------------------------------------
LEAVER=/tmp/leaver.cookies
leaver() { curl -s -m 30 -b $LEAVER -c $LEAVER "$@"; }
password() { admin -o /dev/null -F step=users -F save=1 -F "config.users.login=$1" -F config.users.email= \
  -F "config.users.password=$2" -F "config.users.password.vrfy=$2" $3 "$CONF"; }
curl -s -m 30 -o /dev/null -F login=leaver -F email= -F password=leaver123 -F password2=leaver123 "$BASE/exec/newuser"
leaver -o /dev/null -F login=leaver -F password=leaver123 "$BASE/exec/authenticate"
has "a new user is logged in" "$(leaver "$BASE/space/start")" "logoff=true"
password leaver leaver456
hasnt "a new password ends the sessions of a user" "$(leaver "$BASE/space/start")" "logoff=true"
leaver -o /dev/null -F login=leaver -F password=leaver123 "$BASE/exec/authenticate"
hasnt "the old password is refused" "$(leaver "$BASE/space/start")" "logoff=true"
leaver -o /dev/null -F login=leaver -F password=leaver456 "$BASE/exec/authenticate"
has "the new password works" "$(leaver "$BASE/space/start")" "logoff=true"
admin -o /dev/null -F step=users -F remove=leaver "$CONF"
hasnt "a removed user is logged out" "$(leaver "$BASE/space/start")" "logoff=true"
password admin smoke123 "-F config.users.roles=Admin"
has "administrators stay logged in with a new password of their own" "$(admin "$BASE/space/start")" "logoff=true"

# --- names with characters of HTML ---------------------------------------------
EVIL='Evil "><evil>name</evil>/Below <evil>it</evil>'
EVILURL='Evil%20%22%3E%3Cevil%3Ename%3C/evil%3E/Below%20%3Cevil%3Eit%3C/evil%3E'
admin -o /dev/null -F "name=$EVIL" -F content=evilone "$BASE/exec/store"
admin -o /dev/null -F "name=$EVIL" -F content=eviltwo "$BASE/exec/store"
for url in "space/$EVILURL" "comments/$EVILURL" space/snipsnap-index "space/snipsnap-search?query=eviltwo" "exec/edit?name=$EVILURL" \
    "exec/new?parent=$EVILURL" "exec/copy?snip=$EVILURL" "exec/history?name=$EVILURL" "exec/version?name=$EVILURL&version=1" \
    "exec/diff?name=$EVILURL&oldVersion=1&newVersion=2" "exec/upload?name=$EVILURL" "exec/labels?snipname=$EVILURL" \
    "exec/labels?snipname=$EVILURL&add=1&labeltype=SnipLabel"; do
  PAGE=$(admin "$BASE/$url")
  has "names are text: $url is there" "$PAGE" "Below"
  hasnt "names are text: $url" "$PAGE" "<evil>"
done

CAL="$BASE/exec/ical/admin/work.ics"
has "calendar: can be stored" "$(status curl -s -m 30 -u admin:smoke123 -X PUT -H 'Content-Type: text/calendar' -d BEGIN:VCALENDAR "$CAL")" 201
has "calendar: can be read" "$(curl -s -m 30 -u admin:smoke123 "$CAL")" "BEGIN:VCALENDAR"
has "calendar: a login that cannot be read is refused" "$(status curl -s -m 30 -H 'Authorization: Basic eA==' "$CAL")" 401
admin -o /dev/null -F snip=SmokeTest -F name=CopyTest -F copy=1 "$BASE/exec/copy"
has "page can be copied" "$(anon "$BASE/raw/CopyTest")" "giraffeword"
has "copied page has the attachment" "$(anon "$BASE/space/CopyTest/note.txt")" "attachmentword"
has "attachment is still there after copying" "$(anon "$BASE/space/SmokeTest/note.txt")" "attachmentword"
admin -o /dev/null -F name=SmokeTest -F 'content=giraffeword secondversion' "$BASE/exec/store"
has "old versions are kept" "$(admin "$BASE/exec/diff?name=SmokeTest&oldVersion=1&newVersion=2")" "giraffeword"

# --- export and import ------------------------------------------------------
export_() { admin -F step=export -F export=1 -F export.file=download "$@" "$CONF"; }
# the import runs in the background, the page tells when it is finished
import_() {
  admin -o /dev/null -F step=import -F import=1 -F import.types=snips -F import.overwrite=on -F "import.file=@$1;type=text/xml" "$CONF"
  i=0
  while admin "$CONF?step=import" | grep -q 'configure?step=import'; do
    i=$((i + 1))
    if [ $i -ge 30 ]; then break; fi
    sleep 1
  done
}
version() { admin "$BASE/exec/version?name=MovedTest&version=$1"; }
admin -o /dev/null -F name=ExportTest -F content=firstexport "$BASE/exec/store"
admin -o /dev/null -F name=ExportTest --form-string 'content=secondexport ]]> &uml; end' "$BASE/exec/store"
admin -o /dev/null -F name=ExportTest -F upload=1 -F "file=@/tmp/note.txt;type=text/plain" "$BASE/exec/upload"
export_ -F export.types=snips -F export.match=ExportTest > /tmp/export.xml
has "a page can be exported" "$(cat /tmp/export.xml)" "secondexport"
# as if it came from another installation
sed 's/ExportTest/MovedTest/g; s#<application>[^<]*#<application>other#g' /tmp/export.xml > /tmp/import.xml
import_ /tmp/import.xml
has "a page can be imported" "$(anon "$BASE/raw/MovedTest")" "secondexport ]]> &uml; end"
has "imported page has the attachment" "$(anon "$BASE/space/MovedTest/note.txt")" "attachmentword"
has "imported page has the first version" "$(version 1)" "firstexport"
has "imported page has the second version" "$(version 2)" "secondexport"
admin -o /dev/null -F name=MovedTest -F content=localword "$BASE/exec/store"
import_ /tmp/import.xml
has "an import can be repeated" "$(anon "$BASE/raw/MovedTest")" "secondexport"
has "an import keeps newer versions" "$(version 4)" "localword"
has "the imported page is the last version" "$(version 5)" "secondexport"
has "search finds the imported text" "$(anon "$BASE/space/snipsnap-search?query=secondexport")" '<a href="space/MovedTest">'
has "search forgets the replaced text" "$(anon "$BASE/space/snipsnap-search?query=localword")" "Nothing found"
sed 's/MovedTest/EvilTest/g; s#<location>[^<]*#<location>../../../evil.txt#' /tmp/import.xml > /tmp/evil.xml
import_ /tmp/evil.xml
hasnt "attachments cannot leave their directory" "$(anon -L "$BASE/raw/EvilTest")" "secondexport"
has "an export without a selection is refused" "$(status export_)" 200
has "the page of the export can be refreshed" "$(status admin "$CONF?step=export")" 200

# --- tour -------------------------------------------------------------------
# every page and every configuration step at least renders
for url in space/start space/SmokeTest space/snipsnap-index comments/SmokeTest \
    exec/login exec/register exec/forgot exec/changepass exec/post exec/new \
    'exec/edit?name=SmokeTest' 'exec/history?name=SmokeTest' 'exec/version?name=SmokeTest&version=1' \
    'exec/diff?name=SmokeTest&oldVersion=1&newVersion=2' 'exec/labels?snipname=SmokeTest' \
    exec/proposals 'exec/upload?name=SmokeTest' 'exec/copy?snip=SmokeTest' raw/SmokeTest robots.txt \
    rest/version favicon.ico theme/images/Icon-Comment.png \
    $(for step in theme localization permissions mail moblog proxy expert users import export search \
      maintenance application; do echo "admin/configure?select=$step"; done) 'admin/configure?step=theme'; do
  code=$(admin -o /tmp/page -w '%{http_code}' "$BASE/$url")
  if [ "$code" != 200 ]; then fail "$url (status $code)"
  elif grep -qE 'Exception|class="error"|\?\?\?' /tmp/page; then fail "$url ($(grep -oE '.{0,60}(Exception|class="error"|\?\?\?).{0,80}' /tmp/page | head -1))"
  else ok "$url"; fi
done

has "the history of a missing page is not found" "$(status admin "$BASE/exec/history?name=NoSuchPage")" 404
has "the files of a missing page are not found" "$(status admin "$BASE/exec/upload?name=NoSuchPage")" 404
has "a version has to be a number" "$(status admin "$BASE/exec/diff?name=SmokeTest&oldVersion=x&newVersion=2") $(status admin "$BASE/exec/version?name=SmokeTest&version=")" "400 400"
has "a version that never was is not found" "$(status admin "$BASE/exec/diff?name=SmokeTest&oldVersion=1&newVersion=999")" 404
has "the old addresses of pages are gone" "$(status admin "$BASE/exec/login.jsp") $(status admin "$BASE/exec/edit.jsp")" "404 404"
has "only pages that need nothing else have an address" "$(status admin "$BASE/exec/showlabels")" 404
hasnt "an internal error keeps its details" "$(admin "$BASE/exec/diff?name=SmokeTest&oldVersion=x&newVersion=y")" "NumberFormatException"

# --- forged requests --------------------------------------------------------
has "POST from another site is refused" "$(status admin -H 'Origin: http://evil.example' \
  -F name=SmokeTest -F content=evilword "$BASE/exec/store")" 403
has "GET does not delete pages" "$(status admin "$BASE/exec/remove?name=SmokeTest")" 405
has "GET does not remove users" "$(status admin "$BASE/admin/configure?step=users&remove=admin")" 405
has "page is still there" "$(anon "$BASE/space/SmokeTest")" "giraffeword"
hasnt "login does not redirect to other sites" "$(location anon -F cancel=1 \
  -F 'referer=http://evil.example/' "$BASE/exec/authenticate")" "evil.example"
anon -o /dev/null -F login=../evil -F email= -F password=evil123 -F password2=evil123 "$BASE/exec/newuser"
hasnt "file names cannot be registered as user" "$(anon -F login=../evil -F password=evil123 \
  -L "$BASE/exec/authenticate")" "logoff=true"

# --- guessing passwords -----------------------------------------------------
for i in 1 2 3 4; do anon -o /dev/null -F login=reader -F password=guess$i "$BASE/exec/authenticate"; done
has "some wrong passwords are possible" "$(status anon -F login=reader -F password=guess4 "$BASE/exec/authenticate")" 200
has "guessing passwords is refused" "$(status anon -F login=reader -F password=guess5 "$BASE/exec/authenticate")" 429
has "guessing is refused with the right password" "$(status anon -F login=reader -F password=reader123 "$BASE/exec/authenticate")" 429
has "guessing is refused for programs" "$(status mcp -u reader:reader123 -d '{"jsonrpc":"2.0","id":1,"method":"ping"}')" 401
has "the login page tells to wait" "$(anon -F login=READER -F password=reader123 "$BASE/exec/authenticate")" "Too many wrong passwords"
has "other users can still log in" "$(curl -s -m 30 -o /dev/null -w '%{http_code}' -F login=admin -F password=smoke123 "$BASE/exec/authenticate")" 302
has "forgotten password: a key can be entered" "$(anon "$BASE/exec/changepass")" '<input id="key" name="key" type="text"'
has "forgotten password: the answer does not tell who exists" "$(anon -d login=nobody "$BASE/exec/mailkey")" "Check your inbox"
has "forgotten password: a wrong key is refused" "$(anon -d key=wrong -d password=evil123 -d password2=evil123 "$BASE/exec/changepass")" "tampered"

# --- login cookie and login of the browser -----------------------------------
for COOKIE in x YTpiOmM "YTo5OTk5OTk5OTk5OTk5OnjDpDp4" JXp6OjE6Mg 41646D696E:9999999999999:00; do
  PAGE=$(curl -s -m 30 -w '%{http_code}' -b "SnipSnapUser=$COOKIE" "$BASE/space/SmokeTest")
  has "a damaged login cookie does not hurt: $COOKIE" "$PAGE" "giraffeword"
  hasnt "a damaged login cookie is no login: $COOKIE" "$PAGE" "logoff=true"
done
TOKEN=$(awk '$6 == "SnipSnapUser" { print $7 }' $JAR)
has "the login cookie is enough to log in" "$(curl -s -m 30 -b "SnipSnapUser=$TOKEN" "$BASE/space/SmokeTest")" "logoff=true"
admin -o /dev/null --form-string "name=odd;x%y..z" -F content=oddword "$BASE/exec/store"
has "names of pages may contain special characters" "$(anon "$BASE/space/odd%3Bx%25y..z")" "oddword"
has "two slashes at the start of an address do not matter" "$(anon "$BASE//space/SmokeTest")" "giraffeword"
expert() { "$@" -o /dev/null -F step=expert -F save=1 -F app.cache=$CACHE "$CONF"; }
expert admin -F app.auth=Basic
has "browser login: everybody is asked" "$(curl -s -m 30 -i "$BASE/space/SmokeTest")" 'WWW-Authenticate: Basic realm="SmokeWiki"'
has "browser login: refused without a password" "$(status curl -s -m 30 "$BASE/space/SmokeTest")" 401
has "browser login: refused with a wrong one" "$(status curl -s -m 30 -u admin:wrong "$BASE/space/SmokeTest")" 401
has "browser login: works" "$(curl -s -m 30 -u admin:smoke123 "$BASE/space/SmokeTest")" "logoff=true"
has "browser login: agents still use their own way" "$(status mcp -u admin:smoke123 -d '{"jsonrpc":"2.0","id":1,"method":"ping"}')" 200
expert curl -s -m 30 -u admin:smoke123 -F app.auth=Certificate
has "certificates: without one everybody is a guest" "$(status curl -s -m 30 "$BASE/space/SmokeTest")" 200
expert admin -F app.auth=Cookie
has "the usual login is back" "$(anon "$BASE/space/SmokeTest")" "giraffeword"

# --- restart ----------------------------------------------------------------
has "login cookie is not readable by scripts" "$(grep SnipSnapUser $JAR)" "#HttpOnly_"
if [ -d /ctl ]; then
  touch /ctl/restart
  while [ -e /ctl/restart ]; do sleep 1; done
  i=0
  until [ "$(curl -s -m 2 -o /dev/null -w '%{http_code}' "$BASE/theme/default.css")" = 200 ]; do
    i=$((i + 1))
    if [ $i -ge 60 ]; then echo "FAIL  server did not come back"; exit 1; fi
    sleep 1
  done
  # a busy computer needs a while for the first page
  for n in 1 2 3 4 5 6 7 8; do anon -m 120 -o /tmp/first.$n "$BASE/space/SmokeTest" & done; wait
  has "first pages can be requested at the same time" "$(grep -l giraffeword /tmp/first.* | wc -l | tr -d ' ')" 8
  PAGE=$(admin "$BASE/space/SmokeTest")
  has "page survives a restart" "$PAGE" "giraffeword"
  has "login survives a restart" "$PAGE" "logoff=true"
  has "passwords of the setup survive a restart" "$(admin "$CONF?select=moblog")" "subjectsecret"
  has "attachment survives a restart" "$(anon "$BASE/space/SmokeTest/note.txt")" "attachmentword"
fi

# --- search -----------------------------------------------------------------
has "search finds the page" "$(anon "$BASE/space/snipsnap-search?query=giraffeword")" '<a href="space/SmokeTest">'
has "search finds other forms of a word" "$(anon "$BASE/space/snipsnap-search?query=giraffewords")" '<a href="space/SmokeTest">'
has "search reports no hits" "$(anon "$BASE/space/snipsnap-search?query=nosuchword")" "Nothing found"

has "search text is escaped" "$(anon "$BASE/space/snipsnap-search?query=%3Cscript%3Ealert(1)%3C/script%3E")" '&#60;script&#62;alert(1)&#60;/script&#62;'
hasnt "search text is not shown as HTML" "$(anon "$BASE/space/snipsnap-search?query=%3Cscript%3Ealert(1)%3C/script%3E+giraffeword")" "<script>alert(1)"

# --- AI agents --------------------------------------------------------------
has "agents can introduce themselves" "$(mcp -d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25"}}')" '"protocolVersion":"2025-11-25"'
has "agents find the server without that" "$(mcp -H 'MCP-Protocol-Version: 2026-07-28' -H 'Mcp-Method: server/discover' -d '{"jsonrpc":"2.0","id":1,"method":"server/discover","params":{"_meta":{"io.modelcontextprotocol/protocolVersion":"2026-07-28","io.modelcontextprotocol/clientCapabilities":{}}}}')" '"supportedVersions":["2026-07-28"]'
has "agents can search" "$(mcp_call search_pages query giraffeword)" 'Page: SmokeTest'
has "agents can search with a question" "$(mcp_call search_pages query 'What is (giraffeword?')" 'Page: SmokeTest'
has "agents can read" "$(mcp_call read_page name SmokeTest)" 'giraffeword'
has "agents see what is new" "$(mcp_call recent_changes since "$(date +%Y-%m-%d)")" 'Page: SmokeTest'
admin -o /dev/null -F name=LinkingPage -F 'content=See [[SmokeTest]].' "$BASE/exec/store"
has "agents see what links to a page" "$(mcp_call find_links name smoketest)" 'Page: LinkingPage'
write() { mcp -u "$1" -d "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"$2\",\"arguments\":{\"name\":\"$3\",\"content\":\"$4\"}}}"; }
has "agents cannot write unless it is allowed" "$(write reader:reader123 create_page AgentPage agentword)" '"isError":true'
permissions -F app.perm.register=allow -F app.perm.read=allow -F app.perm.agentsWrite=allow
has "agents cannot write without a login" "$(mcp_call create_page name AgentPage)" '"isError":true'
has "agents can create pages" "$(write reader:reader123 create_page AgentPage agentword)" "Created."
has "agents cannot replace pages" "$(write reader:reader123 create_page AgentPage otherword)" '"isError":true'
has "agents can add to pages" "$(write reader:reader123 append_to_page AgentPage moreword)" "Added."
PAGE=$(anon "$BASE/space/AgentPage")
has "pages by agents say so" "$PAGE" 'class="snip-outdated"'
has "pages by agents have all of the text" "$(anon "$BASE/raw/AgentPage" | tr -d "\n")" "agentwordmoreword"
has "missing pages are not found as text" "$(status anon "$BASE/raw/NoSuchPage")" 404
has "missing pages are not found as RDF" "$(status anon "$BASE/rdf/NoSuchPage")" 404
has "agents cannot write into the configuration" "$(write admin:smoke123 append_to_page SnipSnap/config evilword)" '"isError":true'
propose() { mcp -u reader:reader123 -d "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"propose_page\",\"arguments\":{\"name\":\"$1\",\"content\":\"$2\",\"reason\":\"<b>reasonword</b>\"}}}"; }
proposal() { propose "$@" | grep -o 'proposals?id=[0-9a-f]*' | cut -d= -f2; }
note() { mcp -u "$1" -d '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"write_note","arguments":{"title":"Disk of heron","content":"noteword"}}}'; }
decide() { "$1" -F "id=$2" -F "decision=$3" "$BASE/exec/proposals"; }
has "notes: agents can post" "$(note admin:smoke123)" "Posted."
NOTE=$(admin "$BASE/space/start" | grep -o 'start/[0-9-]*/[0-9]*' | head -n 1)
has "notes: the weblog shows it" "$(admin "$BASE/raw/$NOTE")" "noteword"
has "notes: the title stays the title" "$(admin "$BASE/exec/rss")" "<title>Disk of heron</title>"
loose() { mcp -d '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"loose_notes","arguments":{"limit":50}}}'; }
has "notes: without a page they are loose" "$(loose)" "Page: $NOTE"
has "proposals: agents can make one" "$(propose AgentPage 'See [['"$NOTE"']]. firstdraft')" "Proposed."
hasnt "notes: with a proposal they are not" "$(loose)" "Page: $NOTE\\\\n"
ID=$(proposal AgentPage 'See [['"$NOTE"']]. <b>draftword</b>')
hasnt "proposals: nothing changes at first" "$(anon "$BASE/raw/AgentPage")" "draftword"
has "proposals: the menu shows them" "$(admin "$BASE/space/start")" '<a href="exec/proposals">proposals (1)</a>'
hasnt "proposals: guests do not see them" "$(anon "$BASE/space/AgentPage")" 'exec/proposals'
has "proposals: the page tells about it" "$(admin "$BASE/space/AgentPage")" "exec/proposals?id=$ID"
has "proposals: they are listed" "$(admin "$BASE/exec/proposals")" "&lt;b&gt;reasonword"
PAGE=$(admin "$BASE/exec/proposals?id=$ID")
has "proposals: the changes are shown" "$PAGE" "&lt;b&gt;draftword"
has "proposals: the text before is shown" "$PAGE" "agentword"
hasnt "proposals: they are no HTML" "$PAGE" "<b>draftword"
has "proposals: guests have to log in" "$(curl -s -m 30 "$BASE/exec/proposals?id=$ID")" 'action="exec/authenticate"'
has "proposals: guests cannot decide" "$(status curl -s -m 30 -F "id=$ID" -F decision=accept "$BASE/exec/proposals")" 403
has "proposals: a link cannot decide" "$(admin "$BASE/exec/proposals?id=$ID&decision=accept")" "draftword"
has "proposals: other decisions are refused" "$(status admin -F "id=$ID" -F decision=x "$BASE/exec/proposals")" 400
has "proposals: accepting leads to the page" "$(location admin -F "id=$ID" -F decision=accept "$BASE/exec/proposals")" "/space/AgentPage"
PAGE=$(anon "$BASE/raw/AgentPage" | tr "\n" " ")
has "proposals: the page has the new text" "$PAGE" "draftword"
has "proposals: who accepts has checked it" "$PAGE" "Checked: $(date +%Y-%m-%d), [[admin]]"
has "proposals: the text before is an old version" "$(admin "$BASE/exec/version?name=AgentPage&version=2")" "agentword"
has "proposals: a decision is made once" "$(status admin -F "id=$ID" -F decision=accept "$BASE/exec/proposals")" 404
ID=$(proposal AgentPage latedraft)
admin -o /dev/null -F name=AgentPage -F content=personword "$BASE/exec/store"
has "proposals: they do not undo what a person wrote" "$(location admin -F "id=$ID" -F decision=accept "$BASE/exec/proposals")" "exec/proposals?id=$ID"
has "proposals: the page is as before" "$(anon "$BASE/raw/AgentPage")" "personword"
hasnt "proposals: an old one can only be refused" "$(admin "$BASE/exec/proposals?id=$ID")" 'value="accept"'
decide admin "$ID" refuse
has "proposals: a refused one is gone" "$(status admin "$BASE/exec/proposals?id=$ID")" 404
ID=$(proposal ProposedPage newword)
has "proposals: new pages are possible" "$(admin "$BASE/exec/proposals?id=$ID")" "newword"
decide admin "$ID" accept
has "proposals: the new page is there" "$(anon "$BASE/raw/ProposedPage")" "newword"
permissions -F app.perm.register=allow -F app.perm.read=allow
has "writing by agents can be switched off" "$(write reader:reader123 append_to_page AgentPage lateword)" '"isError":true'
has "agents are told if a page is missing" "$(mcp_call read_page name NoSuchPage)" '"isError":true'
hasnt "reading creates no session" "$(mcp -i -d '{"jsonrpc":"2.0","id":1,"method":"ping"}')" "Set-Cookie"
has "agents only send messages" "$(status curl -s -m 30 "$BASE/mcp")" 405
has "web sites cannot use the interface for agents" "$(status mcp -H "Origin: $BASE" -d '{"jsonrpc":"2.0","id":1,"method":"ping"}')" 403

# --- access keys ------------------------------------------------------------
newkey() { reader -F "name=$1" -F "use=$2" -F days=30 "$BASE/exec/keys" | grep -o 'snip_[0-9a-f]*_[0-9a-f]*' | head -1; }
has "keys: guests have to log in" "$(curl -s -m 30 "$BASE/exec/keys")" 'action="exec/authenticate"'
has "keys: guests cannot create one" "$(status curl -s -m 30 -F name=x -F use=agent-read -F days=30 "$BASE/exec/keys")" 403
rm -f $READER; reader -o /dev/null -F login=reader -F password=reader123 "$BASE/exec/authenticate"
AGENT=$(newkey AgentReads agent-read)
WRITER=$(newkey AgentWrites agent-write)
FEEDS=$(newkey FeedReader program-read)
CLIENT=$(newkey Calendar program-write)
has "keys: a new one is shown" "$AGENT" "snip_"
PAGE=$(reader "$BASE/exec/keys")
has "keys: they are listed" "$PAGE" "AgentReads"
hasnt "keys: they are only shown once" "$PAGE" "$AGENT"
has "keys: unknown uses are refused" "$(status reader -F name=x -F use=all -F days=30 "$BASE/exec/keys")" 400
has "keys: names are no HTML" "$(reader --form-string 'name=<b>x</b>' -F use=agent-read -F days=30 "$BASE/exec/keys")" "&lt;b&gt;x"
hasnt "keys: others do not see them" "$(admin "$BASE/exec/keys")" "AgentReads"
hasnt "keys: the login page does not take them" "$(curl -s -m 30 -L -F login=reader -F "password=$AGENT" "$BASE/exec/authenticate")" "logoff=true"
permissions -F app.perm.register=allow -F app.perm.agentsWrite=allow
bearer() { K=$1; shift; mcp -H "Authorization: Bearer $K" "$@"; }
PING='{"jsonrpc":"2.0","id":1,"method":"ping"}'
has "keys: agents need one in a closed wiki" "$(status mcp -d "$PING")" 401
has "keys: agents can log in" "$(status bearer "$AGENT" -d "$PING")" 200
has "keys: agents can send one as password" "$(status mcp -u "reader:$AGENT" -d "$PING")" 200
has "keys: not with the name of somebody else" "$(status mcp -u "admin:$AGENT" -d "$PING")" 401
has "keys: a changed one is refused" "$(status bearer "${AGENT%?}x" -d "$PING")" 401
has "keys: one for feeds is not good for agents" "$(status bearer "$FEEDS" -d "$PING")" 401
has "keys: one for reading cannot write" "$(write "reader:$AGENT" create_page KeyPage keyword)" '"isError":true'
has "keys: one for writing can" "$(write "reader:$WRITER" create_page KeyPage keyword)" "Created."
has "the old interface for weblog programs is gone" "$(status admin "$BASE/RPC2")" 404
has "keys: feeds need one in a closed wiki" "$(status curl -s -m 30 "$BASE/exec/rss")" 401
has "keys: feeds can be read" "$(status curl -s -m 30 -u "reader:$FEEDS" "$BASE/exec/rss")" 200
has "keys: one for agents is not good for feeds" "$(status curl -s -m 30 -u "reader:$AGENT" "$BASE/exec/rss")" 401
hasnt "keys: a feed does not open the wiki" "$(rm -f /tmp/feed; curl -s -m 30 -c /tmp/feed -o /dev/null -u "reader:$FEEDS" "$BASE/exec/rss"; curl -s -m 30 -b /tmp/feed "$BASE/space/KeyPage")" "keyword"
CAL="$BASE/exec/ical/reader/keys.ics"
has "keys: a calendar cannot be changed with one for reading" "$(status curl -s -m 30 -u "reader:$FEEDS" -X DELETE "$CAL")" 403
has "keys: a calendar can be changed with one for writing" "$(status curl -s -m 30 -u "reader:$CLIENT" -X DELETE "$CAL")" 201
ID=$(echo "$AGENT" | cut -d_ -f2)
admin -o /dev/null -F "remove=$ID" "$BASE/exec/keys"
has "keys: others cannot remove them" "$(status bearer "$AGENT" -d "$PING")" 200
reader -o /dev/null -F "remove=$ID" "$BASE/exec/keys"
has "keys: a removed one is refused" "$(status bearer "$AGENT" -d "$PING")" 401
has "keys: the others still work" "$(status bearer "$WRITER" -d "$PING")" 200
permissions -F app.perm.register=allow -F app.perm.read=allow

# --- feeds ------------------------------------------------------------------
FEED=$(anon "$BASE/exec/rss?type=recentlychanged")
has "RSS feed is a feed" "$FEED" "<rss "
has "RSS feed contains changed pages" "$FEED" "SmokeTest</link>"
has "blog feed works" "$(anon "$BASE/exec/rss?version=atom_1.0")" "http://www.w3.org/2005/Atom"
has "RDF describes the page" "$(anon "$BASE/rdf/SmokeTest")" "<s:name>SmokeTest</s:name>"
has "RDF contains comments" "$(anon "$BASE/rdf/SmokeTest")" "commentword"

# --- removal ----------------------------------------------------------------
admin -o /dev/null -F name=SmokeTest "$BASE/exec/remove"
hasnt "page can be removed" "$(anon -L "$BASE/space/SmokeTest")" "giraffeword"

# --- logoff -----------------------------------------------------------------
# what is new for somebody counts from the moment they left
admin -o /dev/null -F name=SinceVisit -F 'content={since-last-visit:reader}' "$BASE/exec/store"
rm -f $READER; reader -o /dev/null -F login=reader -F password=reader123 "$BASE/exec/authenticate"
sleep 1; reader -o /dev/null "$BASE/space/SinceVisit"; reader -o /dev/null "$BASE/exec/authenticate?logoff=true"
has "nothing is new right after somebody left" "$(admin "$BASE/space/SinceVisit")" "no changed snips"
sleep 1; admin -o /dev/null -F name=AfterVisit -F content=afterword "$BASE/exec/store"
hasnt "later there is something new" "$(admin "$BASE/space/SinceVisit")" "no changed snips"
admin -o /dev/null "$BASE/exec/authenticate?logoff=true"
hasnt "logoff works" "$(admin "$BASE/space/start")" "logoff=true"

echo
if [ $FAILED -gt 0 ]; then echo "$FAILED smoke check(s) failed"; exit 1; fi
echo "all smoke checks passed"
