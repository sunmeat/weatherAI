import test from "node:test";
import assert from "node:assert/strict";
import { GET, POST } from "../api/weather-ai.js";

const request = body => new Request("https://example.test/api/weather-ai", {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body)
});

test("health check", async () => {
    assert.equal(GET().status, 200);
    assert.equal((await GET().json()).model, "deepseek-ai/deepseek-v4.1-flash");
});

test("invalid input", async () => {
    assert.equal((await POST(request({ city: "Одеса" }))).status, 400);
});

test("AI response validation and Deploy model", async () => {
    const previous = process.env.DEPLOY_API_KEY;
    const original = globalThis.fetch;
    process.env.DEPLOY_API_KEY = "test-only";
    try {
        const expected = { summary: "Вдягни шапку", wish: "Ти сонечко!", prediction: "Можлива гарна ідея", joke: "Вітер жартує" };
        globalThis.fetch = async (url, options) => {
            assert.match(url, /^https:\/\/api-cdn\.deploy\.com\/api\/v1\/chat\/completions$/);
            assert.equal(JSON.parse(options.body).model, "deepseek-ai/deepseek-v4.1-flash");
            assert.equal(options.headers.Authorization, "Bearer test-only");
            return Response.json({ choices: [{ message: { content: JSON.stringify(expected) } }] });
        };
        const res = await POST(request({ city: "Одеса", weather: "Холодно" }));
        assert.equal(res.status, 200);
        const { requestId, ...actual } = await res.json();
        assert.match(requestId, /^[a-f0-9-]{36}$/i);
        assert.deepEqual(actual, expected);
        globalThis.fetch = async () => Response.json({ choices: [{ message: { content: "{}" } }] });
        const incomplete = await POST(request({ city: "Одеса", weather: "Холодно" }));
        assert.equal(incomplete.status, 502);
        assert.equal((await incomplete.json()).code, "AI_INCOMPLETE");
        globalThis.fetch = async () => Response.json({ error: { message: "rate limit" } }, { status: 429 });
        const limited = await POST(request({ city: "Одеса", weather: "Холодно" }));
        assert.equal(limited.status, 429);
        assert.equal((await limited.json()).code, "DEPLOY_HTTP_429");
        globalThis.fetch = async () => Response.json({ choices: [{ message: { content: "not JSON" } }] });
        const invalid = await POST(request({ city: "Одеса", weather: "Холодно" }));
        assert.equal((await invalid.json()).code, "AI_INVALID_JSON");
    } finally {
        globalThis.fetch = original;
        if (previous === undefined) delete process.env.DEPLOY_API_KEY;
        else process.env.DEPLOY_API_KEY = previous;
    }
});
