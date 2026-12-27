import { describe, expect, it } from "vitest";
import app from "./index";

describe("Worker", () => {
  it("returns a public liveness response", async () => {
    const response = await app.request("/health");
    expect(response.status).toBe(200);
    expect(response.headers.get("content-type")).toContain("application/json");
    expect(await response.json()).toEqual({ status: "ok" });
  });

  it("does not expose financial routes", async () => {
    const response = await app.request("/transactions");
    expect(response.status).toBe(404);
  });
});
