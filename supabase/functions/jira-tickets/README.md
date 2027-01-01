# jira-tickets

The apps send lyric reports, replies and audio contributions here. This function holds the Jira token, calls Jira, and
saves the result in `jira_tickets` and `ticket_messages`.

`POST /functions/v1/jira-tickets` with the project's public key in `apikey`. Signed-in people also send
`Authorization: Bearer <access token>`, which is checked with Supabase Auth. Everyone else sends `deviceId`.

| Call | Fields | Answer |
|---|---|---|
| JSON, `action: "create"` | `platform` (`android`, `ios`), `songType`, `songNumber`, `songTitle`, `description`, `appVersion`, `isAudioContribution` | `ticketKey`, `ticketUrl` |
| JSON, `action: "comment"` | `platform`, `ticketKey`, `message` | `message` (the stored row) |
| JSON, `action: "sync"` | `ticketKeys` (up to 12) | `synced` |
| Multipart form | `ticketKey`, `file` | `ok` |

Errors are `{"error": "<text for the person>", "code": "..."}` with a matching HTTP status.

## Protection against abuse

- Callers can only create a ticket in one fixed project and format, and can only read or write tickets that are theirs
  and carry the `app-reported` label.
- Requests are counted per reporter, per address and in total (`LIMITS` in `handler.ts`, counters in `quota.sql`).
  Once the daily total is reached, nobody can report until the next day (UTC). If the counters cannot be read, requests are refused.
- Text is limited to 4,000 characters, files to 20 MB and audio or MIDI file types.
- Internal Jira notes are not copied to reporters.
- Removing the `JIRA_API_TOKEN` secret switches reporting off at once.

A guest's `deviceId` is not proof of identity: someone can make up new ones, and then only the address and total limits hold them back.

## Secrets

| Name | Value |
|---|---|
| `JIRA_URL` | `https://<site>.atlassian.net` |
| `JIRA_EMAIL` | The Atlassian account the token belongs to |
| `JIRA_API_TOKEN` | A new token, never one that was in an app |
| `JIRA_PROJECT_KEY` | `CHB` |
| `JIRA_API_URL` | Only for a token with scopes: `https://api.atlassian.com/ex/jira/<cloudId>` |

`SUPABASE_URL` and the Supabase secret key are provided by Supabase.

## Tests

```
deno test --allow-read=automation/n8n/code supabase/functions/jira-tickets
psql -v ON_ERROR_STOP=1 -d <empty local database> -f supabase/functions/jira-tickets/quota.test.sql
```

## Deploy and replace the token

The order matters: installed apps use the old token until they are updated, and the iOS app uses one too.

1. **Create the new token.** Best is a separate Atlassian account that can only browse, create, comment and attach in the
   CHB project, because a token can do everything its account can. Enter it only in step 3.
2. **Create the counters.** Run `quota.sql` in the Supabase SQL Editor. Do not use `supabase db push`: this project's
   schema is managed in the dashboard and its history is not in this repository.
3. **Add the secrets** above under Edge Functions > Secrets.
4. **Deploy the function:** `supabase functions deploy jira-tickets --project-ref <ref>` from the repository root. `config.toml` turns off the
   gateway's own JWT check, which the function replaces.
5. **Test before releasing the app.** With a debug build: report as a guest and signed in, reply, and send a MIDI file. Check that the
   tickets arrive in Jira and that the n8n workflow picks up the lyrics report. Delete the test tickets.
6. **Release the Android app.** Remove the four `JIRA_` lines from `local.properties` and from the Jenkins credential
   `csi-hymns-android-local-properties`.
7. **Move the iOS app** to this function and release it.
8. **Wait for people to update.** Installed versions in use:
   `select app_version, count(*) from jira_tickets where created_at > now() - interval '30 days' group by 1;`
   `force_update_min_version` in `app_config` applies to Android and iOS together, so raise it only when both stores have the new version.
9. **Revoke the old token** in the Atlassian account that owns it, after checking that nothing else uses it (n8n has its own Jira
   credential; make sure it is a different token). Apps that were not updated then show "Failed to create ticket: 401" and stop
   refreshing ticket status. Everything else in them keeps working.
10. **Afterwards, close direct writes.** When old versions are gone, drop the insert and update policies for `anon` and
    `authenticated` on `jira_tickets` and the insert policies on `ticket_messages`. Only the function needs to write there.

If the old token is being misused, do step 9 at once. Reporting then stops in installed apps until they are updated.
