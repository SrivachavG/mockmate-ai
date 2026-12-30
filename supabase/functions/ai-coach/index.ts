import { corsHeaders, errorResponse, jsonResponse } from "../_shared/cors.ts";
import { requireUser } from "../_shared/auth.ts";
import { callGeminiText } from "../_shared/gemini.ts";

interface CoachRequest {
  mode: string;
  target_role?: string;
  message: string;
  history?: Array<{ role: "user" | "assistant"; content: string }>;
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  const { user, supabase, error } = await requireUser(req);
  if (error || !user || !supabase) {
    return errorResponse(error ?? "Unauthorized", 401);
  }

  try {
    const body = (await req.json()) as CoachRequest;

    const systemInstruction = `You are MockMate AI Coach, an encouraging, crisp, highly practical interview mentor.
Current focus mode: ${body.mode || "general"}.
Candidate target role: ${body.target_role || "Software Engineer"}.
Capabilities: practice interview questions, rewrite answers using STAR, teach technical concepts clearly, coach vocal/written communication, build concrete day-by-day preparation plans.
Format clearly with short paragraphs and bullet points suited for mobile reading.`;

    const conversation = [
      ...(body.history ?? []).slice(-10).map((m) => ({
        role: m.role === "assistant" ? ("model" as const) : ("user" as const),
        text: m.content,
      })),
      { role: "user" as const, text: body.message },
    ];

    const reply = await callGeminiText(systemInstruction, conversation, 0.55);

    await supabase.from("coach_messages").insert([
      { user_id: user.id, role: "user", mode: body.mode || "general", content: body.message },
      { user_id: user.id, role: "assistant", mode: body.mode || "general", content: reply },
    ]);

    return jsonResponse({ reply });
  } catch (err) {
    return errorResponse(err instanceof Error ? err.message : "AI Coach request failed", 500);
  }
});
