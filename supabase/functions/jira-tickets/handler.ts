// Jira calls for the CSI Hymns apps. The Jira token lives only in this function's secrets.
// Request format, limits and deployment steps are in README.md.

export interface Config {
  supabaseUrl: string;
  serviceKey: string;
  /** Site the reporter's "View in Jira" link opens. */
  jiraSiteUrl: string;
  /** Where API calls go. Differs from the site for scoped tokens (api.atlassian.com/ex/jira/<cloudId>). */
  jiraApiUrl: string;
  jiraEmail: string;
  jiraToken: string;
  projectKey: string;
}

type Fetch = typeof fetch;
type Platform = "android" | "ios";

interface Reporter {
  userId: string | null;
  deviceId: string | null;
}

interface TicketRow {
  id: string;
  ticket_key: string;
  jira_status: string | null;
  jira_status_id: string | null;
}

interface JiraComment {
  body?: unknown;
  jsdPublic?: boolean;
  visibility?: unknown;
  properties?: { key?: string; value?: { internal?: boolean } }[];
}

interface Limit {
  scope: "reporter" | "ip" | "all";
  max: number;
  seconds: number;
}

class HttpError extends Error {
  constructor(readonly status: number, readonly code: string, message: string) {
    super(message);
  }
}

const HOUR = 3600;
const DAY = 86400;

// The busiest day so far had 11 tickets in total and 6 from one reporter. Mobile networks put many
// people behind one address, so the address limits are looser than the reporter limits.
export const LIMITS: Record<"create" | "comment" | "attach" | "sync", Limit[]> = {
  create: [
    { scope: "reporter", max: 10, seconds: HOUR },
    { scope: "reporter", max: 20, seconds: DAY },
    { scope: "ip", max: 30, seconds: HOUR },
    { scope: "all", max: 150, seconds: DAY },
  ],
  comment: [
    { scope: "reporter", max: 20, seconds: HOUR },
    { scope: "ip", max: 60, seconds: HOUR },
    { scope: "all", max: 300, seconds: DAY },
  ],
  attach: [
    { scope: "reporter", max: 10, seconds: DAY },
    { scope: "ip", max: 20, seconds: HOUR },
    { scope: "all", max: 40, seconds: DAY },
  ],
  sync: [
    { scope: "reporter", max: 120, seconds: HOUR },
    { scope: "ip", max: 600, seconds: HOUR },
    { scope: "all", max: 10000, seconds: DAY },
  ],
};

export const MAX_ATTACHMENT_BYTES = 20 * 1024 * 1024;
const MAX_JSON_BYTES = 64 * 1024;
const MAX_TEXT = 4000;
const MAX_SYNC_TICKETS = 12;

const AUDIO_EXTENSIONS = ["mid", "midi", "mp3", "ogg", "wav", "m4a", "aac", "flac"];

// automation/n8n/code/01-parse-ticket.js reads these exact names from the ticket title.
const SONG_TYPES = [
  "Hymn",
  "Keerthane",
  "M.T. Hymn",
  "Order of Service Regular",
  "Order of Service Festival",
];

const PLATFORMS: Record<Platform, { label: string; via: string; commentTag: string }> = {
  android: {
    label: "android-app",
    via: "CSI Hymns App Android",
    commentTag: "[via CSI Android App]",
  },
  ios: { label: "ios-app", via: "CSI Hymns App iOS", commentTag: "[via CSI iOS App]" },
};

export function loadConfig(env: (name: string) => string | undefined): Config {
  const site = (env("JIRA_URL") ?? "").replace(/\/+$/, "");
  return {
    supabaseUrl: (env("SUPABASE_URL") ?? "").replace(/\/+$/, ""),
    serviceKey: secretKey(env("SUPABASE_SECRET_KEYS")) ?? env("SUPABASE_SERVICE_ROLE_KEY") ?? "",
    jiraSiteUrl: site,
    jiraApiUrl: (env("JIRA_API_URL") || site).replace(/\/+$/, ""),
    jiraEmail: env("JIRA_EMAIL") ?? "",
    jiraToken: env("JIRA_API_TOKEN") ?? "",
    projectKey: env("JIRA_PROJECT_KEY") ?? "",
  };
}

function secretKey(raw: string | undefined): string | undefined {
  try {
    return JSON.parse(raw ?? "{}").default;
  } catch {
    return undefined;
  }
}

export async function handle(req: Request, config: Config, fetcher: Fetch): Promise<Response> {
  try {
    if (req.method !== "POST") throw new HttpError(405, "method_not_allowed", "Use POST.");
    if (
      !config.supabaseUrl || !config.serviceKey || !config.jiraSiteUrl || !config.jiraEmail ||
      !config.jiraToken || !config.projectKey
    ) {
      console.error("jira-tickets: a required secret is not set");
      throw unavailable();
    }
    return json(200, await route(req, new Backend(config, fetcher)));
  } catch (error) {
    if (error instanceof HttpError) {
      return json(error.status, { error: error.message, code: error.code });
    }
    console.error("jira-tickets: unexpected error", error instanceof Error ? error.message : "");
    return json(500, { error: "Something went wrong. Please try again.", code: "internal" });
  }
}

async function route(req: Request, backend: Backend): Promise<unknown> {
  const isUpload = (req.headers.get("content-type") ?? "").startsWith("multipart/form-data");
  const bytes = await readBody(req, isUpload ? MAX_ATTACHMENT_BYTES + MAX_JSON_BYTES : MAX_JSON_BYTES);

  if (isUpload) {
    let form: FormData;
    try {
      form = await new Response(bytes, {
        headers: { "content-type": req.headers.get("content-type")! },
      }).formData();
    } catch {
      throw invalid("The upload could not be read.");
    }
    const reporter = await identify(req, backend, form.get("deviceId"));
    return attach(req, backend, reporter, form);
  }

  let input: Record<string, unknown>;
  try {
    input = JSON.parse(new TextDecoder().decode(bytes));
  } catch {
    throw invalid("The request is not valid JSON.");
  }
  if (input === null || typeof input !== "object" || Array.isArray(input)) {
    throw invalid("The request must be a JSON object.");
  }

  const reporter = await identify(req, backend, input.deviceId);
  switch (input.action) {
    case "create":
      return create(req, backend, reporter, input);
    case "comment":
      return comment(req, backend, reporter, input);
    case "sync":
      return sync(req, backend, reporter, input);
    default:
      throw invalid("Unknown action.");
  }
}

// --- Actions ---

async function create(
  req: Request,
  backend: Backend,
  reporter: Reporter,
  input: Record<string, unknown>,
) {
  const platform = platformOf(input.platform);
  const songType = SONG_TYPES.find((t) => t.toLowerCase() === String(input.songType).toLowerCase());
  if (!songType) throw invalid("Unknown song type.");
  const songNumber = input.songNumber;
  if (typeof songNumber !== "number" || !Number.isInteger(songNumber) || songNumber < 0 || songNumber > 99999) {
    throw invalid("The song number is not valid.");
  }
  const songTitle = line(input.songTitle, "song title", 300);
  const appVersion = line(input.appVersion, "app version", 40);
  const description = text(input.description ?? "", "description");
  const isAudio = input.isAudioContribution === true;

  await takeQuota(req, backend, reporter, "create");

  const response = await backend.jira("/rest/api/3/issue", {
    method: "POST",
    json: {
      fields: {
        project: { key: backend.config.projectKey },
        issuetype: { name: "Task" },
        summary: `${songType} ${songNumber} ${isAudio ? "Audio Contribution" : "Lyrics Issue"}`,
        description: adf(ticketText(songType, songNumber, songTitle, appVersion, description, platform)),
        labels: [
          isAudio ? "audio-contribution" : "lyrics-issue",
          "app-reported",
          PLATFORMS[platform].label,
        ],
      },
    },
  });
  if (response.status !== 201) throw await jiraFailed("create", response);
  const ticketKey = String((await response.json()).key);
  const ticketUrl = `${backend.config.jiraSiteUrl}/browse/${ticketKey}`;

  // The Jira ticket exists now. Failing here would make the reporter send it again.
  const saved = await backend.rest("jira_tickets", {
    method: "POST",
    json: {
      ticket_key: ticketKey,
      ticket_url: ticketUrl,
      song_type: songType,
      song_number: songNumber,
      song_title: songTitle,
      description,
      app_version: appVersion,
      user_id: reporter.userId,
      device_id: reporter.userId ? null : reporter.deviceId,
    },
  });
  if (!saved.ok) console.error(`jira-tickets: ${ticketKey} not saved, status ${saved.status}`);
  await saved.body?.cancel();

  return { ticketKey, ticketUrl };
}

async function comment(
  req: Request,
  backend: Backend,
  reporter: Reporter,
  input: Record<string, unknown>,
) {
  const platform = platformOf(input.platform);
  const key = ticketKeyOf(backend, input.ticketKey);
  const message = text(input.message, "message");
  if (!message) throw invalid("The message is empty.");

  await takeQuota(req, backend, reporter, "comment");
  const ticket = await ownedTicket(backend, reporter, key);
  await requireAppTicket(backend, key);

  const response = await backend.jira(`/rest/api/3/issue/${key}/comment`, {
    method: "POST",
    json: { body: adf(`${message}\n\n${PLATFORMS[platform].commentTag}`) },
  });
  if (response.status !== 201) throw await jiraFailed("comment", response);
  await response.body?.cancel();

  const saved = await backend.rest("ticket_messages", {
    method: "POST",
    headers: { Prefer: "return=representation" },
    json: { ticket_id: ticket.id, ticket_key: key, sender: "user", message },
  });
  if (!saved.ok) {
    console.error(`jira-tickets: reply on ${key} not saved, status ${saved.status}`);
    await saved.body?.cancel();
    return { message: { ticket_id: ticket.id, ticket_key: key, sender: "user", message } };
  }
  return { message: (await saved.json())[0] };
}

async function attach(req: Request, backend: Backend, reporter: Reporter, form: FormData) {
  const key = ticketKeyOf(backend, form.get("ticketKey"));
  const file = form.get("file");
  if (!(file instanceof File) || file.size === 0) throw invalid("No file was sent.");
  if (file.size > MAX_ATTACHMENT_BYTES) throw tooLarge();
  const name = (file.name.split(/[\\/]/).pop() ?? "").replace(/[\p{Cc}"]/gu, "").slice(-150);
  if (!AUDIO_EXTENSIONS.includes(name.split(".").pop()!.toLowerCase())) {
    throw invalid("Please choose an audio or MIDI file.");
  }

  await takeQuota(req, backend, reporter, "attach");
  await ownedTicket(backend, reporter, key);
  const labels = await requireAppTicket(backend, key);
  if (!labels.includes("audio-contribution")) throw notFound();

  const upload = new FormData();
  upload.append("file", new File([file], name, { type: "application/octet-stream" }));
  const response = await backend.jira(`/rest/api/3/issue/${key}/attachments`, {
    method: "POST",
    headers: { "X-Atlassian-Token": "no-check" },
    body: upload,
  });
  if (!response.ok) throw await jiraFailed("attach", response);
  await response.body?.cancel();
  return { ok: true };
}

/** Copies the status and public replies of the reporter's own tickets from Jira into Supabase. */
async function sync(
  req: Request,
  backend: Backend,
  reporter: Reporter,
  input: Record<string, unknown>,
) {
  if (!Array.isArray(input.ticketKeys) || input.ticketKeys.length === 0) {
    throw invalid("No tickets were given.");
  }
  if (input.ticketKeys.length > MAX_SYNC_TICKETS) throw invalid("Too many tickets were given.");
  // Old rows can hold keys that never reached Jira ("PENDING-..."), so skip those.
  const keys = [...new Set(input.ticketKeys.filter((key) => isTicketKey(backend, key)))];
  if (keys.length === 0) return { synced: [] };

  await takeQuota(req, backend, reporter, "sync");
  const tickets = await ownedTickets(backend, reporter, keys);
  const results = await Promise.all(tickets.map(async (ticket) => {
    try {
      await syncTicket(backend, ticket);
      return ticket.ticket_key;
    } catch (error) {
      console.error(`jira-tickets: sync of ${ticket.ticket_key} failed`, error instanceof Error ? error.message : "");
      return null;
    }
  }));
  return { synced: results.filter((key) => key !== null) };
}

async function syncTicket(backend: Backend, ticket: TicketRow) {
  const key = ticket.ticket_key;
  const issue = await backend.jira(`/rest/api/3/issue/${key}?fields=status,labels`);
  if (!issue.ok) throw await jiraFailed("sync", issue);
  const fields = (await issue.json()).fields ?? {};
  if (!(fields.labels ?? []).includes("app-reported")) return;

  const status = fields.status?.name;
  const statusId = fields.status?.id ?? null;
  if (status && (status !== ticket.jira_status || statusId !== ticket.jira_status_id)) {
    const updated = await backend.rest(`jira_tickets?id=eq.${ticket.id}`, {
      method: "PATCH",
      json: { jira_status: status, jira_status_id: statusId },
    });
    await updated.body?.cancel();
    if (!updated.ok) throw new Error(`status not saved, ${updated.status}`);
  }

  const response = await backend.jira(
    `/rest/api/3/issue/${key}/comment?orderBy=-created&maxResults=50&expand=properties`,
  );
  if (!response.ok) throw await jiraFailed("sync", response);
  const comments: JiraComment[] = (await response.json()).comments ?? [];
  const replies = comments.reverse().filter(isPublic).map((c) => adfText(c.body))
    .filter((t) => t && !Object.values(PLATFORMS).some((p) => t.includes(p.commentTag)));
  if (replies.length === 0) return;

  const stored = await backend.rest(
    `ticket_messages?select=message&ticket_id=eq.${ticket.id}&sender=eq.admin`,
  );
  if (!stored.ok) throw new Error(`replies not read, ${stored.status}`);
  const known = new Set((await stored.json()).map((row: { message: string }) => row.message));
  const fresh = [...new Set(replies)].filter((t) => !known.has(t));
  if (fresh.length === 0) return;

  // One insert gives every row the same now(), so space them to keep the order of the replies.
  const now = Date.now();
  const saved = await backend.rest("ticket_messages", {
    method: "POST",
    json: fresh.map((message, i) => ({
      ticket_id: ticket.id,
      ticket_key: key,
      sender: "admin",
      message,
      created_at: new Date(now + i).toISOString(),
    })),
  });
  await saved.body?.cancel();
  if (!saved.ok) throw new Error(`replies not saved, ${saved.status}`);
}

// --- Who is calling, and what they may touch ---

async function identify(req: Request, backend: Backend, deviceId: unknown): Promise<Reporter> {
  const token = (req.headers.get("authorization") ?? "").replace(/^Bearer\s+/i, "").trim();
  // Supabase clients send the public key as the bearer token when nobody is signed in.
  if (token && token !== req.headers.get("apikey")) {
    return { userId: await backend.userId(token), deviceId: null };
  }
  if (typeof deviceId !== "string" || !/^[A-Za-z0-9_-]{20,100}$/.test(deviceId)) {
    throw invalid("This device could not be identified.");
  }
  return { userId: null, deviceId };
}

async function takeQuota(
  req: Request,
  backend: Backend,
  reporter: Reporter,
  action: keyof typeof LIMITS,
) {
  const ids = {
    reporter: await backend.hash(reporter.userId ? `user:${reporter.userId}` : `device:${reporter.deviceId}`),
    ip: await backend.hash(`ip:${clientIp(req)}`),
    all: "all",
  };
  const response = await backend.rest("rpc/take_jira_quota", {
    method: "POST",
    json: {
      p_limits: LIMITS[action].map(({ scope, max, seconds }) => ({
        bucket: `${action}:${scope}:${seconds}:${ids[scope]}`,
        max,
        seconds,
      })),
    },
  });
  if (!response.ok) {
    console.error(`jira-tickets: quota check failed, status ${response.status}`);
    await response.body?.cancel();
    throw unavailable();
  }
  const full = await response.json();
  if (full !== null) {
    console.warn(`jira-tickets: limit reached, ${String(full).split(":").slice(0, 3).join(":")}`);
    throw new HttpError(429, "rate_limited", "Too many requests. Please try again later.");
  }
}

/** Cloudflare sets cf-connecting-ip. A caller can prepend to x-forwarded-for, so only its last entry counts. */
function clientIp(req: Request): string {
  return req.headers.get("cf-connecting-ip")?.trim() ||
    req.headers.get("x-forwarded-for")?.split(",").pop()?.trim() || "unknown";
}

async function ownedTickets(
  backend: Backend,
  reporter: Reporter,
  keys: string[],
): Promise<TicketRow[]> {
  const owner = reporter.userId ? `user_id=eq.${reporter.userId}` : `user_id=is.null&device_id=eq.${reporter.deviceId}`;
  const response = await backend.rest(
    `jira_tickets?select=id,ticket_key,jira_status,jira_status_id&ticket_key=in.(${keys.join(",")})&${owner}`,
  );
  if (!response.ok) {
    console.error(`jira-tickets: ticket lookup failed, status ${response.status}`);
    await response.body?.cancel();
    throw unavailable();
  }
  return await response.json();
}

async function ownedTicket(backend: Backend, reporter: Reporter, key: string): Promise<TicketRow> {
  const [ticket] = await ownedTickets(backend, reporter, [key]);
  if (!ticket) throw notFound();
  return ticket;
}

/**
 * Installed apps may still insert jira_tickets rows directly, so a row alone does not prove that the
 * ticket came from the app. Only tickets with the app's own label can be read or written.
 */
async function requireAppTicket(backend: Backend, key: string): Promise<string[]> {
  const response = await backend.jira(`/rest/api/3/issue/${key}?fields=labels`);
  if (response.status === 404) {
    await response.body?.cancel();
    throw notFound();
  }
  if (!response.ok) throw await jiraFailed("lookup", response);
  const labels: string[] = (await response.json()).fields?.labels ?? [];
  if (!labels.includes("app-reported")) throw notFound();
  return labels;
}

// --- Jira and Supabase requests ---

interface CallOptions {
  method?: string;
  headers?: Record<string, string>;
  json?: unknown;
  body?: BodyInit;
}

class Backend {
  constructor(readonly config: Config, private readonly fetcher: Fetch) {}

  jira(path: string, options: CallOptions = {}): Promise<Response> {
    const { jiraEmail, jiraToken, jiraApiUrl } = this.config;
    const credentials = btoa(String.fromCharCode(...new TextEncoder().encode(`${jiraEmail}:${jiraToken}`)));
    return this.call(`${jiraApiUrl}${path}`, { Authorization: `Basic ${credentials}` }, options);
  }

  rest(path: string, options: CallOptions = {}): Promise<Response> {
    const { supabaseUrl, serviceKey } = this.config;
    const headers: Record<string, string> = { apikey: serviceKey };
    // The new sb_secret_ keys are not JWTs and must not be sent as a bearer token.
    if (!serviceKey.startsWith("sb_")) headers.Authorization = `Bearer ${serviceKey}`;
    return this.call(`${supabaseUrl}/rest/v1/${path}`, headers, options);
  }

  async userId(token: string): Promise<string> {
    const { supabaseUrl, serviceKey } = this.config;
    const response = await this.call(`${supabaseUrl}/auth/v1/user`, {
      apikey: serviceKey,
      Authorization: `Bearer ${token}`,
    }, {});
    if (!response.ok) {
      await response.body?.cancel();
      if (response.status >= 500) throw unavailable();
      throw new HttpError(401, "signed_out", "Your sign-in has expired. Please sign in again.");
    }
    return (await response.json()).id;
  }

  /** Keyed, so the counters table never holds an address or a device id. */
  async hash(value: string): Promise<string> {
    const encoder = new TextEncoder();
    const key = await crypto.subtle.importKey(
      "raw",
      encoder.encode(this.config.serviceKey),
      { name: "HMAC", hash: "SHA-256" },
      false,
      ["sign"],
    );
    const digest = new Uint8Array(await crypto.subtle.sign("HMAC", key, encoder.encode(value)));
    return [...digest.slice(0, 16)].map((b) => b.toString(16).padStart(2, "0")).join("");
  }

  private async call(url: string, auth: Record<string, string>, options: CallOptions): Promise<Response> {
    const headers: Record<string, string> = { Accept: "application/json", ...auth, ...options.headers };
    let body = options.body;
    if (options.json !== undefined) {
      headers["Content-Type"] = "application/json";
      body = JSON.stringify(options.json);
    }
    try {
      return await this.fetcher(url, {
        method: options.method ?? "GET",
        headers,
        body,
        signal: AbortSignal.timeout(60_000),
      });
    } catch (error) {
      console.error(`jira-tickets: no answer from ${new URL(url).host}`, error instanceof Error ? error.name : "");
      throw unavailable();
    }
  }
}

// --- Text ---

/** The layout that automation/n8n/code/01-parse-ticket.js reads. */
function ticketText(
  songType: string,
  songNumber: number,
  songTitle: string,
  appVersion: string,
  description: string,
  platform: Platform,
): string {
  return [
    "*Song Information:*",
    `* Type: ${songType}`,
    `* Number: ${songNumber}`,
    `* Title: ${songTitle}`,
    "",
    "*App Information:*",
    `* Version: ${appVersion}`,
    "",
    "*Issue Description:*",
    description || "No description provided",
    "",
    `*Reported via:* ${PLATFORMS[platform].via}`,
  ].join("\n");
}

function adf(value: string) {
  return {
    type: "doc",
    version: 1,
    content: [{ type: "paragraph", content: [{ type: "text", text: value }] }],
  };
}

/**
 * Same reading of a comment as the installed apps. They find out whether a reply is already stored by
 * comparing its text, so a different reading here would store every older reply a second time.
 */
function adfText(body: unknown): string {
  // deno-lint-ignore no-explicit-any
  const blocks = (body as any)?.content ?? [];
  let result = "";
  for (const block of blocks) {
    if (!block?.content) continue;
    for (const leaf of block.content) result += leaf?.text ?? "";
    result += "\n";
  }
  return result.trim();
}

/** The n8n workflow leaves internal notes for the maintainers, which reporters must not see. */
function isPublic(comment: JiraComment): boolean {
  return comment.jsdPublic !== false && !comment.visibility &&
    !(comment.properties ?? []).some((p) => p.key === "sd.public.comment" && p.value?.internal === true);
}

// --- Input checks ---

function platformOf(value: unknown): Platform {
  if (value !== "android" && value !== "ios") throw invalid("Unknown platform.");
  return value;
}

function isTicketKey(backend: Backend, value: unknown): value is string {
  const prefix = `${backend.config.projectKey}-`;
  return typeof value === "string" && value.startsWith(prefix) && /^\d{1,9}$/.test(value.slice(prefix.length));
}

function ticketKeyOf(backend: Backend, value: unknown): string {
  if (!isTicketKey(backend, value)) throw notFound();
  return value;
}

function line(value: unknown, name: string, max: number): string {
  if (typeof value !== "string") throw invalid(`The ${name} is missing.`);
  return value.replace(/[\p{Cc}\u2028\u2029]+/gu, " ").trim().slice(0, max);
}

function text(value: unknown, name: string): string {
  if (typeof value !== "string") throw invalid(`The ${name} is missing.`);
  const clean = value.replace(/\r\n?/g, "\n").replace(/[^\P{Cc}\n\t]/gu, "").trim();
  if (clean.length > MAX_TEXT) throw invalid(`The ${name} is too long (${MAX_TEXT} characters at most).`);
  return clean;
}

/** Counts while reading, because content-length can be missing or wrong. */
async function readBody(req: Request, max: number): Promise<Uint8Array<ArrayBuffer>> {
  if (Number(req.headers.get("content-length") ?? 0) > max) throw tooLarge();
  const chunks: Uint8Array[] = [];
  let size = 0;
  for await (const chunk of req.body ?? []) {
    size += chunk.length;
    if (size > max) throw tooLarge();
    chunks.push(chunk);
  }
  const bytes = new Uint8Array(size);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.length;
  }
  return bytes;
}

// --- Responses ---

/** Jira's answer stays in the log, without headers, and never reaches the app. */
async function jiraFailed(step: string, response: Response): Promise<HttpError> {
  const detail = (await response.text()).slice(0, 300);
  console.error(`jira-tickets: Jira ${step} failed, status ${response.status}: ${detail}`);
  return new HttpError(502, "jira_failed", "The ticket system did not accept the request. Please try again later.");
}

const invalid = (message: string) => new HttpError(400, "invalid", message);
const notFound = () => new HttpError(404, "not_found", "That ticket was not found.");
const tooLarge = () => new HttpError(413, "too_large", "The file is too large (20 MB at most).");
const unavailable = () =>
  new HttpError(503, "unavailable", "Reporting is not available right now. Please try again later.");

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}
