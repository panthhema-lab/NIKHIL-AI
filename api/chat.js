import OpenAI from "openai";

export const config = { api: { bodyParser: { sizeLimit: "1mb" } } };

export default async function handler(req, res) {
  res.setHeader("Cache-Control", "no-store");
  if (req.method !== "POST") {
    res.setHeader("Allow", "POST");
    return res.status(405).json({ error: "Method not allowed." });
  }
  try {
    const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
    const history = Array.isArray(req.body?.history) ? req.body.history.slice(-12) : [];
    if (!message) return res.status(400).json({ error: "Please enter a message." });
    if (message.length > 8000) return res.status(413).json({ error: "Message is too long (8,000 characters max)." });
    if (!process.env.OPENAI_API_KEY) return res.status(503).json({ error: "AI is not configured yet. Add OPENAI_API_KEY in Vercel Project Settings → Environment Variables, then redeploy." });

    const safeHistory = history
      .filter(item => item && ["user", "assistant"].includes(item.role) && typeof item.content === "string")
      .map(item => ({ role: item.role, content: item.content.slice(0, 4000) }));
    const client = new OpenAI({ apiKey: process.env.OPENAI_API_KEY });
    const response = await client.responses.create({
      model: process.env.OPENAI_MODEL || "gpt-5-mini",
      instructions: "You are NIKHIL AI, a helpful assistant. Reply naturally in the language the user uses, especially Hindi or English. Be accurate, friendly, and clear. Never claim to have performed actions you have not performed.",
      input: [...safeHistory, { role: "user", content: message }]
    });
    return res.status(200).json({ reply: response.output_text || "I couldn't generate a response. Please try again." });
  } catch (error) {
    console.error("NIKHIL AI chat error:", error?.status || error?.message || "unknown");
    const status = error?.status === 429 ? 429 : 502;
    return res.status(status).json({ error: status === 429 ? "AI usage limit reached. Please try again later." : "AI service error. Check your API key, model access, and billing, then try again." });
  }
}
