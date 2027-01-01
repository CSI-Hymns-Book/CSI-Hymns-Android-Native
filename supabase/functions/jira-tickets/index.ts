import { handle, loadConfig } from "./handler.ts";

Deno.serve((req) => handle(req, loadConfig((name) => Deno.env.get(name)), fetch));
