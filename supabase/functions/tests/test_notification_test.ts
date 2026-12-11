import {
    buildFcmTestRequest,
    loadOwnDeviceTokens,
    parseTestNotificationMode,
    sanitizeFcmError,
} from "../_shared/test_notification.ts";

Deno.test("test-notification accepts an empty send request and explicit validation-only mode", () => {
    if (parseTestNotificationMode({}) !== "send") {
        throw new Error("empty body must retain test-send behavior");
    }
    if (parseTestNotificationMode({ validate_only: true }) !== "validate_only") {
        throw new Error("explicit validation-only request was not accepted");
    }
});

Deno.test("test-notification rejects client token and recipient fields", () => {
    for (
        const body of [
            { validate_only: false },
            { validate_only: true, token: "synthetic-token" },
            { uid: "synthetic-user" },
            { recipient_uid: "synthetic-user" },
            { device_key: "synthetic-device" },
            { message: { token: "synthetic-token" } },
        ]
    ) {
        if (parseTestNotificationMode(body) !== null) {
            throw new Error("unauthorized request field was accepted");
        }
    }
});

Deno.test("FCM validation request uses the server-selected token and a string-only milestone payload", () => {
    const request = buildFcmTestRequest("synthetic-fcm-token", "dev-event", true) as {
        validate_only?: boolean;
        message?: {
            token?: string;
            data?: Record<string, unknown>;
            notification?: unknown;
        };
    };
    if (request.validate_only !== true) throw new Error("FCM validation_only flag is missing");
    if (request.message?.token !== "synthetic-fcm-token") {
        throw new Error("server-selected token was not targeted");
    }
    if (request.message?.data?.category !== "MILESTONE" || request.message?.data?.event_id !== "dev-event") {
        throw new Error("fixed milestone data payload is incorrect");
    }
    if (Object.values(request.message?.data ?? {}).some((value) => typeof value !== "string")) {
        throw new Error("FCM data payload values must be strings");
    }
    if (request.message?.notification !== undefined) {
        throw new Error("validation request must not include a notification payload");
    }

    const sendRequest = buildFcmTestRequest("synthetic-fcm-token", "dev-event", false) as {
        validate_only?: boolean;
    };
    if (sendRequest.validate_only !== undefined) {
        throw new Error("normal test send must not set validate_only");
    }
});

Deno.test("FCM diagnostics distinguish bad request fields from FCM token errors and redact values", () => {
    const registrationToken = "synthetic-registration-token-secret";
    const badRequest = sanitizeFcmError(400, {
        error: {
            code: 400,
            status: "INVALID_ARGUMENT",
            message: `Invalid value for ${registrationToken}`,
            details: [{
                "@type": "type.googleapis.com/google.rpc.BadRequest",
                fieldViolations: [{ field: "message.token", description: `bad value ${registrationToken}` }],
            }],
        },
    }, registrationToken);
    const tokenError = sanitizeFcmError(400, {
        error: {
            code: 400,
            status: "INVALID_ARGUMENT",
            message: "Invalid registration token",
            details: [{
                "@type": "type.googleapis.com/google.firebase.fcm.v1.FcmError",
                errorCode: "INVALID_ARGUMENT",
            }],
        },
    }, registrationToken);

    if (badRequest.code !== 400 || badRequest.status !== "INVALID_ARGUMENT") {
        throw new Error("standard API error fields were not retained");
    }
    if (badRequest.details[0]?.type !== "google.rpc.BadRequest") {
        throw new Error("BadRequest field validation details were not retained");
    }
    if (JSON.stringify(badRequest).includes(registrationToken)) {
        throw new Error("registration token was not redacted");
    }
    if (
        tokenError.details[0]?.type !== "google.firebase.fcm.v1.FcmError" ||
        tokenError.details[0]?.errorCode !== "INVALID_ARGUMENT"
    ) {
        throw new Error("FCM-specific error code was not retained");
    }
});

Deno.test("reads only the authenticated user's device-token path with Firebase rules", async () => {
    const captured: { requestedUrl?: URL; authorizationHeader?: string | null } = {};
    const fetcher: typeof fetch = async (input, init) => {
        captured.requestedUrl = new URL(input instanceof Request ? input.url : String(input));
        captured.authorizationHeader = new Headers(init?.headers).get("authorization");
        return new Response(
            JSON.stringify({
                android: { token: "synthetic-android-token", platform: "android" },
                ios: { token: "synthetic-ios-token", platform: "ios" },
            }),
            { status: 200, headers: { "Content-Type": "application/json" } },
        );
    };

    const tokens = await loadOwnDeviceTokens(
        new URL("https://driveverse-test-default-rtdb.firebaseio.com"),
        "synthetic-user",
        "synthetic-firebase-id-token",
        fetcher,
    );

    if (captured.requestedUrl?.pathname !== "/deviceTokens/synthetic-user.json") {
        throw new Error("device path was not UID-scoped");
    }
    if (captured.requestedUrl?.searchParams.get("auth") !== "synthetic-firebase-id-token") {
        throw new Error("Firebase ID token was not used for rule-checked access");
    }
    if (captured.authorizationHeader) {
        throw new Error(
            "Firebase ID token was exposed in an Authorization header instead of the RTDB auth parameter",
        );
    }
    if (tokens.length !== 1 || tokens[0] !== "synthetic-android-token") {
        throw new Error("only own Android tokens should be returned");
    }
});

Deno.test("does not send a Firebase ID token to an untrusted database host", async () => {
    let fetchCalled = false;
    const fetcher: typeof fetch = async () => {
        fetchCalled = true;
        return new Response("{}", { status: 200 });
    };

    let rejected = false;
    try {
        await loadOwnDeviceTokens(
            new URL("https://example.invalid"),
            "synthetic-user",
            "synthetic-id-token",
            fetcher,
        );
    } catch {
        rejected = true;
    }
    if (!rejected || fetchCalled) {
        throw new Error("untrusted database host was not rejected before token forwarding");
    }
});
