export type Coordinate = [number, number];
export type RouteOperation = "directions" | "geocoding" | "reverse_geocoding" | "places";
export const HEIGIT_API_BASE_URL = "https://api.heigit.org";

export const PLACE_CATEGORY_IDS: Record<string, number[]> = {
    fuel: [596],
    ev_charging: [593, 594],
    restaurant: [570],
    restroom: [179],
    hotel: [108],
    hospital: [206],
    mechanic: [590],
};

export function validCoordinate(value: unknown): value is Coordinate {
    return Array.isArray(value) && value.length === 2 &&
        typeof value[0] === "number" && Number.isFinite(value[0]) && value[0] >= -180 && value[0] <= 180 &&
        typeof value[1] === "number" && Number.isFinite(value[1]) && value[1] >= -90 && value[1] <= 90;
}

export function normalizeRouteRequest(value: Record<string, unknown>):
    | { operation: "directions"; coordinates: Coordinate[] }
    | { operation: "geocoding"; text: string }
    | { operation: "reverse_geocoding"; coordinate: Coordinate }
    | { operation: "places"; coordinate: Coordinate; categories: string[]; radiusMeters: number }
    | null {
    const operation = value.operation;
    if (operation === "directions") {
        const coordinates = value.coordinates;
        if (
            !Array.isArray(coordinates) || coordinates.length < 2 || coordinates.length > 10 ||
            !coordinates.every(validCoordinate)
        ) return null;
        return { operation, coordinates };
    }
    if (operation === "geocoding") {
        if (typeof value.text !== "string") return null;
        const text = value.text.trim();
        return text.length > 0 && text.length <= 200 ? { operation, text } : null;
    }
    if (operation === "reverse_geocoding") {
        return validCoordinate(value.coordinate) ? { operation, coordinate: value.coordinate } : null;
    }
    if (operation === "places") {
        const coordinate = value.coordinate;
        const categories = value.categories;
        const radiusMeters = value.radiusMeters ?? 2000;
        if (
            !validCoordinate(coordinate) || !Array.isArray(categories) || categories.length < 1 ||
            categories.length > 7
        ) return null;
        if (
            !categories.every((category) =>
                typeof category === "string" && Object.hasOwn(PLACE_CATEGORY_IDS, category)
            )
        ) return null;
        if (new Set(categories).size !== categories.length) return null;
        if (
            typeof radiusMeters !== "number" || !Number.isInteger(radiusMeters) || radiusMeters < 100 ||
            radiusMeters > 2000
        ) return null;
        return { operation, coordinate, categories, radiusMeters };
    }
    return null;
}

export function categoryIds(categories: string[]): number[] {
    return [...new Set(categories.flatMap((category) => PLACE_CATEGORY_IDS[category] ?? []))];
}

export function buildProviderRequest(operation: NonNullable<ReturnType<typeof normalizeRouteRequest>>): {
    method: "GET" | "POST";
    path: string;
    body?: Record<string, unknown>;
} {
    switch (operation.operation) {
        case "directions":
            return {
                method: "POST",
                path: "/openrouteservice/v2/directions/driving-car/geojson",
                body: { coordinates: operation.coordinates },
            };
        case "geocoding":
            return {
                method: "GET",
                path: `/pelias/v1/search?${new URLSearchParams({ text: operation.text, size: "10" })}`,
            };
        case "reverse_geocoding":
            return {
                method: "GET",
                path: `/pelias/v1/reverse?${new URLSearchParams({
                    "point.lon": String(operation.coordinate[0]),
                    "point.lat": String(operation.coordinate[1]),
                    size: "10",
                })}`,
            };
        case "places":
            return {
                method: "POST",
                path: "/openpoiservice/v0/pois",
                body: {
                    request: "pois",
                    geometry: {
                        geojson: { type: "Point", coordinates: operation.coordinate },
                        buffer: operation.radiusMeters,
                    },
                    filters: { category_ids: categoryIds(operation.categories) },
                    limit: 100,
                },
            };
    }
}
