import test from "node:test";
import assert from "node:assert/strict";
import { api } from "./api.js";

test("an expired session cannot send a stale token or create a request", async () => {
  const old = globalThis.fetch;
  let requests = 0;
  globalThis.fetch = async () => {
    requests++;
  };
  try {
    await assert.rejects(
      api(
        {
          authenticated: true,
          updateToken: async () => {
            throw new Error("expired");
          },
        },
        "/claims",
        { method: "POST", body: {} },
      ),
      (e) => e.status === 401,
    );
    assert.equal(requests, 0);
  } finally {
    globalThis.fetch = old;
  }
});
test("a request uses the refreshed token and is never automatically retried", async () => {
  const old = globalThis.fetch;
  let requests = 0;
  const auth = {
    authenticated: true,
    token: "old",
    updateToken: async () => {
      auth.token = "refreshed";
    },
  };
  globalThis.fetch = async (url, options) => {
    requests++;
    assert.equal(url, "/api/claims");
    assert.equal(options.headers.Authorization, "Bearer refreshed");
    return new Response(JSON.stringify({ detail: "Service indisponible" }), {
      status: 503,
    });
  };
  try {
    await assert.rejects(
      api(auth, "/claims", { method: "POST", body: { proof: "test" } }),
      (e) => e.status === 503,
    );
    assert.equal(requests, 1);
  } finally {
    globalThis.fetch = old;
  }
});
