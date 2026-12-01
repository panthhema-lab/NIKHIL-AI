export default function handler(_req, res) {
  res.setHeader("Cache-Control", "no-store");
  return res.status(200).json({
    ok: true,
    service: "NIKHIL AI",
    aiConfigured: Boolean(process.env.OPENAI_API_KEY)
  });
}
