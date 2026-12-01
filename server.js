import express from "express";
import rateLimit from "express-rate-limit";
import OpenAI from "openai";
import path from "node:path";
import { fileURLToPath } from "node:url";

const app = express();
const port = Number(process.env.PORT || 3000);
const here = path.dirname(fileURLToPath(import.meta.url));

app.disable("x-powered-by");
app.use(express.json({ limit: "1mb" }));
app.use("/api/", rateLimit({ windowMs: 60_000, limit: 20, standardHeaders: "draft-8", legacyHeaders: false }));

app.get("/api/health", (_req, res) => {
  res.json({ ok: true, service: "NIKHIL AI", aiConfigured: Boolean(process.env.OPENAI_API_KEY) });
});

app.post("/api/chat", async (req, res) => {
  try {
    const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
    const history = Array.isArray(req.body?.history) ? req.body.history.slice(-12) : [];

    if (!message) return res.status(400).json({ error: "Please enter a message." });
    if (message.length > 8000) return res.status(413).json({ error: "Message is too long (8,000 characters max)." });
    if (!process.env.OPENAI_API_KEY) {
      return res.status(503).json({ error: "AI service is not configured yet. Add OPENAI_API_KEY to the hosting provider's environment variables." });
    }

    const safeHistory = history
      .filter(item => item && ["user", "assistant"].includes(item.role) && typeof item.content === "string")
      .map(item => ({ role: item.role, content: item.content.slice(0, 4000) }));

    const client = new OpenAI({ apiKey: process.env.OPENAI_API_KEY });
    const response = await client.responses.create({
      model: process.env.OPENAI_MODEL || "gpt-5.5",
      instructions: "You are NIKHIL AI, a helpful assistant. Reply naturally in the language the user uses, especially Hindi or English. Be accurate, friendly, and clear. Never claim to have performed actions you have not performed.",
      input: [...safeHistory, { role: "user", content: message }]
    });

    res.json({ reply: response.output_text || "I couldn't generate a response. Please try again." });
  } catch (error) {
    console.error("Chat request failed:", error?.status || error?.message || "unknown error");
    const status = error?.status === 429 ? 429 : 502;
    res.status(status).json({ error: status === 429 ? "AI usage limit reached. Please try again later." : "The AI service could not answer right now. Please try again." });
  }
});

app.use(express.static(path.join(here, "public")));
app.get("*path", (_req, res) => res.sendFile(path.join(here, "public", "index.html")));

app.listen(port, () => console.log(`NIKHIL AI server listening on port ${port}`));
