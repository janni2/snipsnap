#!/bin/sh
# Black-box smoke test: installs a fresh SnipSnap over HTTP and walks through
# login, page creation, rendering and search. It only relies on URLs and form
# fields, so it stays valid while the implementation underneath is replaced.
#
# usage: smoke.sh <host> <installer password>
# needs an unconfigured server; run it through docker-compose.smoke.yml

HOST=$1
KEY=$2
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
until curl -s -m 2 -o /dev/null "$BASE/install/default.css"; do
  i=$((i + 1))
  if [ $i -ge 60 ]; then echo "FAIL  server did not start"; exit 1; fi
  sleep 1
done
ok "server starts"

# --- installation -----------------------------------------------------------
has "installer rejects a wrong password" "$(anon "$BASE/install/wrong")" 'name="password"'

URL=$(location admin "$BASE/install/$KEY")
has "installer creates the application" "$URL" "/?key="
APPKEY=${URL##*key=}

CONF="$BASE/admin/configure"
has "wizard opens with the database step" "$(admin -L "$BASE/?key=$APPKEY")" 'name="app.database"'
has "database step accepted" "$(admin -F step=database -F prefix=/ -F next=1 \
  -F app.database=file -F app.file.store=%WEBINF%/files "$CONF")" 'name="app.admin.login"'
has "administrator step accepted" "$(admin -F step=administrator -F prefix=/ -F next=1 \
  -F app.admin.login=admin -F app.admin.password=smoke123 \
  -F app.admin.password.vrfy=smoke123 -F app.admin.email= "$CONF")" 'name="app.name"'
# "closed" also turns off pinging external weblog services
has "application step accepted" "$(admin -F step=application -F prefix=/ -F next=1 \
  -F app.name=SmokeWiki -F app.tagline=test -F usage=closed "$CONF")" 'name="finish"'
has "installation redirects to the application" "$(location admin -F step=finish -F prefix=/ -F finish=1 "$CONF")" "$BASE/"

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
admin -o /dev/null -F name=SmokeTest -F "referer=$BASE/" -F 'content=1 Heading
__bold__ zebraword äöüß [start]' "$BASE/exec/store"
PAGE=$(anon "$BASE/space/SmokeTest")
has "heading is rendered" "$PAGE" '<h3 class="heading-1">Heading</h3>'
has "bold text is rendered" "$PAGE" '<b class="bold">bold</b>'
has "wiki link is rendered" "$PAGE" '<a href="space/start">start</a>'
has "umlauts survive" "$PAGE" 'zebraword äöüß'

admin -o /dev/null -F name=SmokeTest -F "referer=$BASE/" -F 'content=giraffeword' "$BASE/exec/store"
PAGE=$(anon "$BASE/space/SmokeTest")
has "page can be edited" "$PAGE" "giraffeword"
hasnt "old content is replaced" "$PAGE" "zebraword"

admin -o /dev/null -F name=ScriptTest -F "referer=$BASE/" -F "content=<script>alert(1)</script>" "$BASE/exec/store"
hasnt "script tags are escaped" "$(anon "$BASE/space/ScriptTest")" "<script>alert(1)"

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
hasnt "anonymous user cannot upload" "$(anon "$BASE/space/SmokeTest")" "anon.txt"

admin -o /dev/null -F snipname=SmokeTest -F labeltype=SnipLabel -F label.name=kind -F label.value=smokelabel "$BASE/exec/storelabel"
has "label can be added" "$(admin "$BASE/exec/labels?snipname=SmokeTest")" "smokelabel"
admin -o /dev/null -F snipname=SmokeTest -F labeltype=SnipLabel -F label.name=x -F "label.value=<script>alert(1)</script>" "$BASE/exec/storelabel"
hasnt "labels are escaped" "$(admin "$BASE/exec/labels?snipname=SmokeTest")" "<script>alert(1)"
has "anonymous user cannot remove labels" \
  "$(status anon -F snipname=SmokeTest -F delete=1 -F "label=kind|smokelabel" "$BASE/exec/labels")" 403

# --- XML-RPC ----------------------------------------------------------------
rpc() { curl -s -m 30 -H 'Content-Type: text/xml' "$@" "$BASE/RPC2"; }
SNIP='<methodCall><methodName>snipSnap.getSnip</methodName><params><param><value>SmokeTest</value></param></params></methodCall>'
has "XML-RPC answers" "$(rpc -d '<methodCall><methodName>snipSnap.getVersion</methodName><params/></methodCall>')" "<methodResponse>"
has "XML-RPC refuses wrong passwords" "$(rpc -u admin:wrong -d "$SNIP")" "<fault>"
has "XML-RPC reads pages" "$(rpc -u admin:smoke123 -d "$SNIP")" "giraffeword"
hasnt "administration port is not reachable from outside" "$(curl -s -m 5 -o /dev/null -w '%{http_code}' "http://$HOST:8574/RPC2")" 200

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

# --- restart ----------------------------------------------------------------
has "login cookie is not readable by scripts" "$(grep SnipSnapUser $JAR)" "#HttpOnly_"
if [ -d /ctl ]; then
  touch /ctl/restart
  while [ -e /ctl/restart ]; do sleep 1; done
  i=0
  until [ "$(curl -s -m 2 -o /dev/null -w '%{http_code}' "$BASE/space/start")" = 200 ]; do
    i=$((i + 1))
    if [ $i -ge 60 ]; then echo "FAIL  server did not come back"; exit 1; fi
    sleep 1
  done
  PAGE=$(admin "$BASE/space/SmokeTest")
  has "page survives a restart" "$PAGE" "giraffeword"
  has "login survives a restart" "$PAGE" "logoff=true"
  has "attachment survives a restart" "$(anon "$BASE/space/SmokeTest/note.txt")" "attachmentword"
fi

# --- search -----------------------------------------------------------------
has "search finds the page" "$(anon "$BASE/space/snipsnap-search?query=giraffeword")" '<a href="space/SmokeTest">'
has "search reports no hits" "$(anon "$BASE/space/snipsnap-search?query=nosuchword")" "Nothing found"

has "search text is escaped" "$(anon "$BASE/space/snipsnap-search?query=%3Cscript%3Ealert(1)%3C/script%3E")" "Nothing found"
hasnt "search text is not shown as HTML" "$(anon "$BASE/space/snipsnap-search?query=%3Cscript%3Ealert(1)%3C/script%3E+giraffeword")" "<script>alert(1)"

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
admin -o /dev/null "$BASE/exec/authenticate?logoff=true"
hasnt "logoff works" "$(admin "$BASE/space/start")" "logoff=true"

echo
if [ $FAILED -gt 0 ]; then echo "$FAILED smoke check(s) failed"; exit 1; fi
echo "all smoke checks passed"
