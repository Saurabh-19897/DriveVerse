import { authenticateFirebaseRequest } from "../_shared/firebase_request.ts";
import { consumeRateLimit } from "../_shared/supabase_admin.ts";
import { createRouteProviderHandler } from "./handler.ts";

Deno.serve(createRouteProviderHandler({
    authenticate: authenticateFirebaseRequest,
    consumeRateLimit,
    readEnvironment: (name) => Deno.env.get(name),
}));
