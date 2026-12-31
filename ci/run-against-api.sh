#!/bin/bash
# Every web test against a fresh Go server built from the redix-api checkout beside this one, as its ci/dev-server.sh starts it: Dev, an empty
# database, the admin named below, each email kept in a folder the tests read the codes from, its web on 5020. The Telegram cases run alone against
# a server started fresh with Telegram on, then every other case without it, as the PC's web-tests.ps1 runs them (redix-api #215 D11). Both CIs run
# it: this repo's on every push, nightly and from Run workflow, and redix-api's on every push, with the server built for coverage, so a change that
# breaks a web case fails at its own push (redix-api #141). Never qa (redix-api #161).
set -euo pipefail
automation="$(cd "$(dirname "$0")/.." && pwd)"
export REDIX_ADMIN_EMAIL=ci-admin@redix.test REDIX_EMAIL_FOLDER="$RUNNER_TEMP/emails"
start="$automation/../redix-api/ci/dev-server.sh"
failed() {
  echo "The API's log:"
  cat "$RUNNER_TEMP/api.log"
  exit 1
}
cd "$automation"
bash "$start" telegram mvn -B test -Dgroups=telegram || failed
# Every other case runs its classes four at a time, each on a thread with its own Chrome and its own data, as no class reads what another
# writes (the owner, 31 Dec 2026: four or five browsers); the Telegram group above stays one at a time, since its fake is shared.
bash "$start" none mvn -B test -DexcludedGroups=telegram -Dparallel=classes -DthreadCount=4 || failed
