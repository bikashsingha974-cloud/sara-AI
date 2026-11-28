// SARA Online AI backend (Node.js 18+). Never embed API keys in APK.
import express from "express";
const app = express();
app.use(express.json({limit:"1mb"}));
app.post("/chat", async (req,res) => {
  try {
    const {message,language="auto"} = req.body || {};
    if (!message) return res.status(400).json({error:"message is required"});
    const apiKey = process.env.OPENAI_API_KEY;
    if (!apiKey) return res.status(503).json({error:"Server API key not configured"});
    const response = await fetch("https://api.openai.com/v1/responses", {
      method:"POST",
      headers:{"Authorization":`Bearer ${apiKey}`,"Content-Type":"application/json"},
      body:JSON.stringify({
        model: process.env.OPENAI_MODEL || "gpt-6",
        instructions:`You are SARA, a warm multilingual personal assistant. Reply clearly and naturally in the user's language (Bangla, English, or Hindi). Be empathetic, practical, concise, and do not claim phone actions unless an app tool actually performed them. User language preference: ${language}.`,
        input:message
      })
    });
    const data = await response.json();
    if (!response.ok) return res.status(response.status).json({error:data.error?.message || "AI request failed"});
    const text = (data.output || []).flatMap(o=>o.content||[]).filter(c=>c.type==="output_text").map(c=>c.text).join("\n");
    res.json({reply:text});
  } catch (err) { res.status(500).json({error:"Backend request failed"}); }
});
app.listen(process.env.PORT||3000,()=>console.log("SARA AI backend running"));
