import { isEmptyObject, readJsonObject } from "../_shared/http.ts";

Deno.test("request object validation rejects arbitrary recipient fields", () => {
    if (!isEmptyObject({})) throw new Error("empty self-only request was rejected");
    if (isEmptyObject({ recipientUid: "another-user", title: "test" })) {
        throw new Error("arbitrary notification recipient fields were accepted");
    }
});

Deno.test("request body reader enforces the byte limit before JSON parsing", async () => {
    const accepted = await readJsonObject(
        new Request("https://local.test", {
            method: "POST",
            body: JSON.stringify({ operation: "health" }),
        }),
        64,
    );
    if (!accepted || accepted.operation !== "health") throw new Error("valid bounded JSON was rejected");
    const oversized = await readJsonObject(
        new Request("https://local.test", {
            method: "POST",
            body: JSON.stringify({ message: "x".repeat(128) }),
        }),
        32,
    );
    if (oversized) throw new Error("oversized request body was accepted");
});
