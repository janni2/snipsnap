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

# --- search -----------------------------------------------------------------
has "search finds the page" "$(anon "$BASE/space/snipsnap-search?query=giraffeword")" '<a href="space/SmokeTest">'
has "search reports no hits" "$(anon "$BASE/space/snipsnap-search?query=nosuchword")" "Nothing found"

# --- logoff -----------------------------------------------------------------
admin -o /dev/null "$BASE/exec/authenticate?logoff=true"
hasnt "logoff works" "$(admin "$BASE/space/start")" "logoff=true"

echo
if [ $FAILED -gt 0 ]; then echo "$FAILED smoke check(s) failed"; exit 1; fi
echo "all smoke checks passed"
