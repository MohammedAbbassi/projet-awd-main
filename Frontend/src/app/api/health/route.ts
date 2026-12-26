import { NextResponse } from "next/server";

// Server-side probe: inside Docker the gateway is reachable by service name,
// while the browser keeps using NEXT_PUBLIC_API_URL (http://localhost:8085).
const GATEWAY =
  process.env.GATEWAY_URL ?? process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8085";

export const dynamic = "force-dynamic";

/**
 * Same-origin probe for the gateway health pill. Calling the actuator directly
 * from the browser would trip CORS because actuator endpoints are not part of
 * the gateway's routed CORS configuration.
 */
export async function GET() {
  try {
    const response = await fetch(`${GATEWAY}/actuator/health`, {
      cache: "no-store",
      signal: AbortSignal.timeout(4000),
    });
    if (!response.ok) {
      return NextResponse.json({ status: "DOWN", code: response.status }, { status: 200 });
    }
    const body = (await response.json()) as { status?: string };
    return NextResponse.json({ status: body.status ?? "UNKNOWN" }, { status: 200 });
  } catch {
    return NextResponse.json({ status: "DOWN" }, { status: 200 });
  }
}
