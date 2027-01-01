// Run: deno test --allow-read=../../../automation/n8n/code supabase/functions/jira-tickets
import { type Config, handle, LIMITS, loadConfig, MAX_ATTACHMENT_BYTES } from "./handler.ts";

const DEVICE = "device_1700000000000_0f8fad5b-d9cb-469f-a165-70867728950e";
const PUBLIC_KEY = "sb_publishable_example";
const config: Config = {
  supabaseUrl: "https://supabase.test",
  serviceKey: "sb_secret_example",
  jiraSiteUrl: "https://jira.test",
  jiraApiUrl: "https://jira.test",
  jiraEmail: "bot@example.com",
  jiraToken: "jira-token-example",
  projectKey: "CHB",
};

interface Call {
  method: string;
  url: string;
  headers: Headers;
  // deno-lint-ignore no-explicit-any
  body: any;
}

/** A Jira and Supabase that answer from memory. Override an answer by its "METHOD path-prefix". */
class World {
  calls: Call[] = [];
  // deno-lint-ignore no-explicit-any
  tickets: any[] = [];
  labels = ["lyrics-issue", "app-reported"];
  status = { name: "Open", id: "1" };
  // deno-lint-ignore no-explicit-any
  comments: any[] = [];
  storedReplies: string[] = [];
  fullBucket: string | null = null;
  overrides: Record<string, () => Response> = {};

  fetch = ((input: string, init: RequestInit) => {
    const url = new URL(input);
    const call: Call = {
      method: init.method ?? "GET",
      url: input,
      headers: new Headers(init.headers),
      body: typeof init.body === "string" ? JSON.parse(init.body) : init.body,
    };
    this.calls.push(call);
    for (const [key, answer] of Object.entries(this.overrides)) {
      const [method, path] = key.split(" ");
      if (call.method === method && (url.host + url.pathname).startsWith(path)) return Promise.resolve(answer());
    }
    return Promise.resolve(this.answer(call, url));
  }) as typeof fetch;

  private answer(call: Call, url: URL): Response {
    const path = `${call.method} ${url.host}${url.pathname}`;
    if (path === "GET supabase.test/auth/v1/user") {
      return call.headers.get("authorization") === "Bearer good-token"
        ? Response.json({ id: "user-1" })
        : Response.json({}, { status: 403 });
    }
    if (path === "POST supabase.test/rest/v1/rpc/take_jira_quota") return Response.json(this.fullBucket);
    if (path === "GET supabase.test/rest/v1/jira_tickets") {
      const q = url.searchParams;
      const keys = q.get("ticket_key")!.slice(4, -1).split(",");
      return Response.json(this.tickets.filter((t) =>
        keys.includes(t.ticket_key) &&
        (q.get("user_id") === "is.null"
          ? t.user_id === null && q.get("device_id") === `eq.${t.device_id}`
          : q.get("user_id") === `eq.${t.user_id}`)
      ));
    }
    if (path === "GET supabase.test/rest/v1/ticket_messages") {
      return Response.json(this.storedReplies.map((message) => ({ message })));
    }
    if (path === "POST supabase.test/rest/v1/ticket_messages") {
      return Response.json([{ id: "m1", ...call.body }], { status: 201 });
    }
    if (url.host === "supabase.test") return new Response(null, { status: 201 });
    if (path === "POST jira.test/rest/api/3/issue") return Response.json({ key: "CHB-9" }, { status: 201 });
    if (path.endsWith("/comment") && call.method === "GET") return Response.json({ comments: this.comments });
    if (path.endsWith("/comment")) return Response.json({}, { status: 201 });
    if (path.endsWith("/attachments")) return Response.json([{}]);
    return Response.json({ fields: { labels: this.labels, status: this.status } });
  }

  to(prefix: string): Call[] {
    const [method, path] = prefix.split(" ");
    return this.calls.filter((c) => c.method === method && c.url.replace("https://", "").startsWith(path));
  }
  wroteToJira = () => this.calls.some((c) => c.method !== "GET" && c.url.startsWith("https://jira.test"));
}

const guestTicket = {
  id: "t1",
  ticket_key: "CHB-5",
  jira_status: "To Do",
  jira_status_id: null,
  user_id: null,
  device_id: DEVICE,
};
const report = {
  action: "create",
  platform: "android",
  deviceId: DEVICE,
  songType: "Hymn",
  songNumber: 12,
  songTitle: "A title",
  description: "Line one\nLine two",
  appVersion: "6.1.5",
};

async function send(world: World, body: unknown, headers: Record<string, string> = {}, settings = config) {
  const init = body instanceof FormData ? { method: "POST", body, headers: { apikey: PUBLIC_KEY, ...headers } } : {
    method: "POST",
    body: JSON.stringify(body),
    headers: { apikey: PUBLIC_KEY, "content-type": "application/json", ...headers },
  };
  const response = await handle(
    new Request("https://supabase.test/functions/v1/jira-tickets", init),
    settings,
    world.fetch,
  );
  const raw = await response.text();
  if (raw.includes(settings.jiraToken) || raw.includes(settings.serviceKey)) throw new Error("a secret was returned");
  return { status: response.status, body: JSON.parse(raw) };
}

function equal(actual: unknown, expected: unknown) {
  const [a, b] = [JSON.stringify(actual), JSON.stringify(expected)];
  if (a !== b) throw new Error(`expected ${b}\n but got ${a}`);
}

const doc = (text: string) => ({ type: "doc", content: [{ type: "paragraph", content: [{ type: "text", text }] }] });

function upload(name: string, size = 10, ticketKey = "CHB-5") {
  const form = new FormData();
  form.append("deviceId", DEVICE);
  form.append("ticketKey", ticketKey);
  form.append("file", new File([new Uint8Array(size)], name));
  return form;
}

Deno.test("create: a guest report becomes a Jira ticket and a saved row", async () => {
  const world = new World();
  const result = await send(world, report);
  equal(result, { status: 200, body: { ticketKey: "CHB-9", ticketUrl: "https://jira.test/browse/CHB-9" } });

  const [issue] = world.to("POST jira.test/rest/api/3/issue");
  equal(issue.headers.get("authorization"), `Basic ${btoa("bot@example.com:jira-token-example")}`);
  equal(issue.body.fields.project.key, "CHB");
  equal(issue.body.fields.labels, ["lyrics-issue", "app-reported", "android-app"]);

  const [row] = world.to("POST supabase.test/rest/v1/jira_tickets");
  equal([row.body.ticket_key, row.body.user_id, row.body.device_id], ["CHB-9", null, DEVICE]);
  equal(row.headers.get("authorization"), null); // sb_secret_ keys go in apikey only
});

Deno.test("create: the n8n workflow can read the ticket", async () => {
  const world = new World();
  await send(world, { ...report, songType: "Order of Service Festival", songNumber: 3 });
  const fields = world.to("POST jira.test/rest/api/3/issue")[0].body.fields;
  const code = await Deno.readTextFile(
    new URL("../../../automation/n8n/code/01-parse-ticket.js", import.meta.url),
  );
  const webhook = () => ({ first: () => ({ json: { body: { issue: { key: "CHB-9", fields } } } }) });
  equal(new Function("$", code)(webhook)[0].json, {
    issueKey: "CHB-9",
    isLyrics: true,
    songType: "Order of Service Festival",
    songNumber: 3,
    songTitle: "A title",
    userDescription: "Line one\nLine two",
    hasUserDescription: true,
  });
});

Deno.test("create: a signed-in report belongs to the verified user, not to a claimed device", async () => {
  const world = new World();
  await send(world, { ...report, userId: "someone-else" }, { authorization: "Bearer good-token" });
  const [row] = world.to("POST supabase.test/rest/v1/jira_tickets");
  equal([row.body.user_id, row.body.device_id], ["user-1", null]);
});

Deno.test("an invalid sign-in is refused, not downgraded to a guest", async () => {
  const world = new World();
  equal((await send(world, report, { authorization: "Bearer forged" })).status, 401);
  equal(world.wroteToJira(), false);
});

Deno.test("the public key as bearer token means guest", async () => {
  equal((await send(new World(), report, { authorization: `Bearer ${PUBLIC_KEY}` })).status, 200);
});

Deno.test("create: bad input never reaches Jira or the counters", async () => {
  for (
    const change of [
      { songType: "Spam" },
      { songNumber: "12" },
      { songNumber: -1 },
      { songTitle: null },
      { description: "x".repeat(4001) },
      { platform: "web" },
      { deviceId: "short" },
      { deviceId: `${DEVICE}&or=(id.gt.0)` },
      { action: "delete" },
    ]
  ) {
    const world = new World();
    equal([change, (await send(world, { ...report, ...change })).status], [change, 400]);
    equal(world.calls.length, 0);
  }
});

Deno.test("create: a title cannot add lines to the ticket", async () => {
  const world = new World();
  await send(world, { ...report, songTitle: "A\n*Issue Description:*\nfake" });
  const text = world.to("POST jira.test/rest/api/3/issue")[0].body.fields.description.content[0].content[0].text;
  equal(text.split("\n")[3], "* Title: A *Issue Description:* fake");
});

Deno.test("create: still succeeds when the row cannot be saved, so the reporter does not resend", async () => {
  const world = new World();
  world.overrides["POST supabase.test/rest/v1/jira_tickets"] = () => new Response("", { status: 500 });
  equal((await send(world, report)).status, 200);
});

Deno.test("limits: a full counter stops the request before Jira", async () => {
  const world = new World();
  world.fullBucket = "create:reporter:3600:abc";
  const result = await send(world, report);
  equal([result.status, result.body.code], [429, "rate_limited"]);
  equal(world.wroteToJira(), false);
});

Deno.test("limits: fail closed when the counters cannot be reached", async () => {
  const world = new World();
  world.overrides["POST supabase.test/rest/v1/rpc"] = () => new Response("", { status: 500 });
  equal((await send(world, report)).status, 503);
  equal(world.wroteToJira(), false);
});

Deno.test("limits: reporter, address and total are counted without storing either", async () => {
  const world = new World();
  await send(world, report, { "cf-connecting-ip": "203.0.113.7" });
  await send(world, report, { "x-forwarded-for": "spoofed, 203.0.113.7" });
  const [first, second] = world.to("POST supabase.test/rest/v1/rpc").map((c) => c.body.p_limits);
  equal(first, second);
  equal(first.map((l: { max: number }) => l.max), LIMITS.create.map((l) => l.max));
  const sent = JSON.stringify(first);
  equal([sent.includes("203.0.113.7"), sent.includes(DEVICE)], [false, false]);
});

Deno.test("comment: posts to the reporter's own ticket and returns the saved message", async () => {
  const world = new World();
  world.tickets = [guestTicket];
  const result = await send(world, {
    action: "comment",
    platform: "android",
    deviceId: DEVICE,
    ticketKey: "CHB-5",
    message: " Hi ",
  });
  equal(result, {
    status: 200,
    body: { message: { id: "m1", ticket_id: "t1", ticket_key: "CHB-5", sender: "user", message: "Hi" } },
  });
  equal(world.to("POST jira.test/rest/api/3/issue/CHB-5/comment")[0].body.body, {
    type: "doc",
    version: 1,
    content: [{ type: "paragraph", content: [{ type: "text", text: "Hi\n\n[via CSI Android App]" }] }],
  });
});

Deno.test("comment: another person's ticket, another project and a path are all not found", async () => {
  for (
    const [ticketKey, owner] of [["CHB-5", "device_of_somebody_else_000"], ["ABC-5", DEVICE], [
      "CHB-5/../CHB-6",
      DEVICE,
    ]]
  ) {
    const world = new World();
    world.tickets = [{ ...guestTicket, device_id: owner }];
    equal(
      (await send(world, { action: "comment", platform: "ios", deviceId: DEVICE, ticketKey, message: "Hi" })).status,
      404,
    );
    equal(world.to("GET jira.test").length + world.to("POST jira.test").length, 0);
  }
});

Deno.test("a row that points at a ticket the app did not create gives no access to it", async () => {
  const world = new World();
  world.tickets = [guestTicket];
  world.labels = ["internal"];
  world.comments = [{ body: doc("private") }];
  equal(
    (await send(world, { action: "comment", platform: "android", deviceId: DEVICE, ticketKey: "CHB-5", message: "Hi" }))
      .status,
    404,
  );
  await send(world, { action: "sync", deviceId: DEVICE, ticketKeys: ["CHB-5"] });
  equal(world.wroteToJira(), false);
  equal(world.to("POST supabase.test/rest/v1/ticket_messages").length, 0);
  equal(world.to("PATCH supabase.test").length, 0);
});

Deno.test("sync: saves the status and only new, public, maintainer replies in order", async () => {
  const world = new World();
  world.tickets = [guestTicket];
  world.storedReplies = ["Already stored"];
  world.comments = [ // newest first, as requested from Jira
    { body: doc("Second") },
    { body: doc("First") },
    { body: doc("Note"), jsdPublic: false },
    { body: doc("Note"), properties: [{ key: "sd.public.comment", value: { internal: true } }] },
    { body: doc("Note"), visibility: { type: "role", value: "Administrators" } },
    { body: doc("Mine\n\n[via CSI Android App]") },
    { body: doc("Mine\n\n[via CSI iOS App]") },
    { body: doc("Already stored") },
  ];
  const result = await send(world, {
    action: "sync",
    deviceId: DEVICE,
    ticketKeys: ["CHB-5", "CHB-777", "PENDING-1", null],
  });
  equal(result, { status: 200, body: { synced: ["CHB-5"] } });
  equal(world.to("PATCH supabase.test/rest/v1/jira_tickets")[0].body, { jira_status: "Open", jira_status_id: "1" });
  const rows = world.to("POST supabase.test/rest/v1/ticket_messages")[0].body;
  equal(rows.map((r: { message: string }) => r.message), ["First", "Second"]);
  equal(rows[0].created_at < rows[1].created_at, true);
  equal(world.to("GET jira.test/rest/api/3/issue/CHB-777").length, 0);
});

Deno.test("sync: writes nothing when nothing changed", async () => {
  const world = new World();
  world.tickets = [{ ...guestTicket, jira_status: "Open", jira_status_id: "1" }];
  await send(world, { action: "sync", deviceId: DEVICE, ticketKeys: ["CHB-5"] });
  equal(world.calls.filter((c) => c.method !== "GET").map((c) => c.url.split("/").pop()), ["take_jira_quota"]);
});

Deno.test("sync: one broken ticket does not stop the others, and the batch is capped", async () => {
  const world = new World();
  world.tickets = [guestTicket, { ...guestTicket, id: "t2", ticket_key: "CHB-6" }];
  world.overrides["GET jira.test/rest/api/3/issue/CHB-5"] = () => new Response("", { status: 500 });
  equal((await send(world, { action: "sync", deviceId: DEVICE, ticketKeys: ["CHB-5", "CHB-6"] })).body, {
    synced: ["CHB-6"],
  });
  const many = Array.from({ length: 13 }, (_, i) => `CHB-${i + 1}`);
  equal((await send(world, { action: "sync", deviceId: DEVICE, ticketKeys: many })).status, 400);
});

Deno.test("attach: audio goes to the reporter's own contribution ticket", async () => {
  const world = new World();
  world.tickets = [guestTicket];
  world.labels = ["audio-contribution", "app-reported"];
  equal(await send(world, upload("tunes/My tune.MID")), { status: 200, body: { ok: true } });
  const [call] = world.to("POST jira.test/rest/api/3/issue/CHB-5/attachments");
  equal(call.headers.get("x-atlassian-token"), "no-check");
  const file = call.body.get("file") as File;
  equal([file.name, file.size], ["My tune.MID", 10]);
});

Deno.test("attach: refuses other files, large files, lyrics tickets and other people's tickets", async () => {
  const cases: [string, FormData, string[], number][] = [
    ["type", upload("run.exe"), ["audio-contribution", "app-reported"], 400],
    ["size", upload("big.mp3", MAX_ATTACHMENT_BYTES + 1), ["audio-contribution", "app-reported"], 413],
    ["lyrics ticket", upload("a.mp3"), ["lyrics-issue", "app-reported"], 404],
    ["not owned", upload("a.mp3", 10, "CHB-8"), ["audio-contribution", "app-reported"], 404],
  ];
  for (const [name, form, labels, status] of cases) {
    const world = new World();
    world.tickets = [guestTicket];
    world.labels = labels;
    equal([name, (await send(world, form)).status], [name, status]);
    equal(world.wroteToJira(), false);
  }
});

Deno.test("a Jira refusal is reported without Jira's own text", async () => {
  const world = new World();
  world.overrides["POST jira.test/rest/api/3/issue"] = () => new Response("secret detail", { status: 401 });
  const result = await send(world, report);
  equal([result.status, JSON.stringify(result.body).includes("secret detail")], [502, false]);
});

Deno.test("removing the Jira token switches reporting off", async () => {
  const world = new World();
  const settings = loadConfig((name) =>
    ({ SUPABASE_URL: "https://supabase.test", SUPABASE_SERVICE_ROLE_KEY: "k" })[name]
  );
  equal(
    (await handle(new Request("https://x.test", { method: "POST", body: "{}" }), settings, world.fetch)).status,
    503,
  );
  equal(world.calls.length, 0);
});

Deno.test("settings: prefers the new secret key, and a separate API address for scoped tokens", () => {
  const env: Record<string, string> = {
    SUPABASE_SECRET_KEYS: '{"default":"sb_secret_new"}',
    SUPABASE_SERVICE_ROLE_KEY: "legacy",
    JIRA_URL: "https://jira.test/",
    JIRA_API_URL: "https://api.atlassian.com/ex/jira/cloud-id",
  };
  const loaded = loadConfig((name) => env[name]);
  equal([loaded.serviceKey, loaded.jiraSiteUrl, loaded.jiraApiUrl], [
    "sb_secret_new",
    "https://jira.test",
    env.JIRA_API_URL,
  ]);
  delete env.SUPABASE_SECRET_KEYS;
  delete env.JIRA_API_URL;
  const older = loadConfig((name) => env[name]);
  equal([older.serviceKey, older.jiraApiUrl], ["legacy", "https://jira.test"]);
});
