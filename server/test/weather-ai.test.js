import test from "node:test";
import assert from "node:assert/strict";
import { GET, POST } from "../api/weather-ai.js";

const request = body => new Request("https://example.test/api/weather-ai", {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body)
});

test("health check", async () => {
    assert.equal(GET().status, 200);
    assert.equal((await GET().json()).model, "kilo-auto/free");
});

test("invalid input", async () => {
    assert.equal((await POST(request({ city: "Одеса" }))).status, 400);
});

test("AI response validation and free model", async () => {
    const previous = process.env.KILO_API_KEY;
    const original = globalThis.fetch;
    process.env.KILO_API_KEY = "test-only";
    try {
        const expected = { summary: "Вдягни шапку", wish: "Ти сонечко!", prediction: "Можлива гарна ідея", joke: "Вітер жартує" };
        globalThis.fetch = async (url, options) => {
            assert.match(url, /ai-gateway\.kilo\.ai/);
            assert.equal(JSON.parse(options.body).model, "kilo-auto/free");
            return Response.json({ choices: [{ message: { content: JSON.stringify(expected) } }] });
        };
        const res = await POST(request({ city: "Одеса", weather: "Холодно" }));
        assert.equal(res.status, 200);
        assert.deepEqual(await res.json(), expected);
        globalThis.fetch = async () => Response.json({ choices: [{ message: { content: "{}" } }] });
        assert.equal((await POST(request({ city: "Одеса", weather: "Холодно" }))).status, 502);
    } finally {
        globalThis.fetch = original;
        if (previous === undefined) delete process.env.KILO_API_KEY;
        else process.env.KILO_API_KEY = previous;
    }
});
