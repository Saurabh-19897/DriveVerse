import {
    buildProviderRequest,
    categoryIds,
    HEIGIT_API_BASE_URL,
    normalizeRouteRequest,
    PLACE_CATEGORY_IDS,
} from "../_shared/route_validation.ts";

Deno.test("validates bounded road directions and coordinates", () => {
    const valid = normalizeRouteRequest({
        operation: "directions",
        coordinates: [[77.5, 12.9], [78.0, 13.0]],
    });
    if (!valid || valid.operation !== "directions" || valid.coordinates.length !== 2) {
        throw new Error("valid route was rejected");
    }
    if (normalizeRouteRequest({ operation: "directions", coordinates: [[181, 12], [78, 13]] })) {
        throw new Error("longitude overflow was accepted");
    }
    if (normalizeRouteRequest({ operation: "directions", coordinates: [[77, 12]] })) {
        throw new Error("one-point route was accepted");
    }
    if (
        normalizeRouteRequest({
            operation: "directions",
            coordinates: Array.from({ length: 11 }, () => [77, 12]),
        })
    ) {
        throw new Error("too many route points were accepted");
    }
});

Deno.test("validates bounded place searches and official category identifiers", () => {
    const places = normalizeRouteRequest({
        operation: "places",
        coordinate: [77.5, 12.9],
        categories: ["fuel", "ev_charging", "hospital"],
        radiusMeters: 2000,
    });
    if (!places || places.operation !== "places") throw new Error("valid place categories were rejected");
    if (categoryIds(["fuel", "ev_charging", "hospital"]).join(",") !== "596,593,594,206") {
        throw new Error("place category IDs do not match the reviewed provider mapping");
    }
    if (!Object.values(PLACE_CATEGORY_IDS).flat().every((id) => Number.isInteger(id))) {
        throw new Error("invalid category ID");
    }
    if (
        normalizeRouteRequest({
            operation: "places",
            coordinate: [0, 0],
            categories: ["all"],
            radiusMeters: 60000,
        })
    ) {
        throw new Error("unsupported or unbounded place request was accepted");
    }
    if (
        normalizeRouteRequest({
            operation: "places",
            coordinate: [0, 0],
            categories: ["fuel"],
            radiusMeters: 2001,
        })
    ) {
        throw new Error("provider radius limit was exceeded");
    }
});

Deno.test("validates geocoding queries", () => {
    if (!normalizeRouteRequest({ operation: "geocoding", text: "Bengaluru" })) {
        throw new Error("valid geocode text was rejected");
    }
    if (normalizeRouteRequest({ operation: "geocoding", text: "  " })) {
        throw new Error("empty geocode text was accepted");
    }
    if (normalizeRouteRequest({ operation: "geocoding", text: "x".repeat(201) })) {
        throw new Error("unbounded geocode text was accepted");
    }
});

Deno.test("builds requests for the current HeiGIT service paths", () => {
    const directions = normalizeRouteRequest({
        operation: "directions",
        coordinates: [[77.5, 12.9], [78, 13]],
    });
    const geocoding = normalizeRouteRequest({ operation: "geocoding", text: "Bengaluru" });
    const reverse = normalizeRouteRequest({ operation: "reverse_geocoding", coordinate: [77.5, 12.9] });
    const places = normalizeRouteRequest({
        operation: "places",
        coordinate: [77.5, 12.9],
        categories: ["fuel"],
    });
    if (!directions || !geocoding || !reverse || !places) {
        throw new Error("valid provider request was rejected");
    }
    if (HEIGIT_API_BASE_URL !== "https://api.heigit.org") throw new Error("outdated HeiGIT API host");
    if (!buildProviderRequest(directions).path.startsWith("/openrouteservice/v2/directions/")) {
        throw new Error("directions path does not match the current HeiGIT API");
    }
    if (!buildProviderRequest(geocoding).path.startsWith("/pelias/v1/search?")) {
        throw new Error("geocoding path is invalid");
    }
    if (!buildProviderRequest(reverse).path.startsWith("/pelias/v1/reverse?")) {
        throw new Error("reverse geocoding path is invalid");
    }
    const placesRequest = buildProviderRequest(places);
    if (
        placesRequest.path !== "/openpoiservice/v0/pois" ||
        JSON.stringify(placesRequest.body?.filters) !== JSON.stringify({ category_ids: [596] })
    ) {
        throw new Error("POI endpoint or category filter does not match OpenPOIService");
    }
});
