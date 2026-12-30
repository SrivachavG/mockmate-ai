import { corsHeaders, errorResponse, jsonResponse } from "../_shared/cors.ts";
import { requireUser } from "../_shared/auth.ts";
import { callGeminiJson } from "../_shared/gemini.ts";

interface EvaluateRequest {
  interview_id: string;
  question_id: string;
  question_text: string;
  expected_points?: string[];
  answer_text: string;
  job_role?: string;
  category?: string;
  input_mode?: "voice" | "text" | "code";
  audio_duration_seconds?: number;
}

interface EvaluationResult {
  overall_score: number;
  technical_accuracy: number;
  communication: number;
  relevance: number;
  clarity: number;
  problem_solving: number;
  completeness: number;
  strengths: string[];
  weaknesses: string[];
  ideal_answer: string;
  improvement_suggestions: string[];
  summary: string;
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
    const body = (await req.json()) as EvaluateRequest;

    const systemPrompt = `You are an expert interview evaluator. Score the candidate's answer objectively from 0 to 100 across 6 dimensions.
Return ONLY valid JSON:
{
  "overall_score": 82,
  "technical_accuracy": 84,
  "communication": 80,
  "relevance": 88,
  "clarity": 81,
  "problem_solving": 79,
  "completeness": 78,
  "strengths": ["specific strength 1", "specific strength 2"],
  "weaknesses": ["specific gap 1", "specific gap 2"],
  "ideal_answer": "Concise, high-scoring model answer",
  "improvement_suggestions": ["actionable step 1", "actionable step 2"],
  "summary": "2-sentence constructive evaluation summary"
}`;

    const userPrompt = `Role: ${body.job_role ?? "Software Engineer"}
Interview Category: ${body.category ?? "Technical"}
Question: ${body.question_text}
Expected Key Points: ${(body.expected_points ?? []).join("; ") || "Clear structure, technical correctness, examples"}
Candidate Answer (${body.input_mode ?? "text"}): ${body.answer_text || "(No answer provided)"}`;

    const evalResult = await callGeminiJson<EvaluationResult>(systemPrompt, userPrompt, 0.25);

    const { error: ansErr } = await supabase.from("interview_answers").insert({
      interview_id: body.interview_id,
      question_id: body.question_id,
      user_id: user.id,
      answer_text: body.answer_text,
      input_mode: body.input_mode ?? "text",
      audio_duration_seconds: body.audio_duration_seconds ?? 0,
    });
    if (ansErr) throw new Error(ansErr.message);

    const { data: savedFeedback, error: fbErr } = await supabase
      .from("interview_feedback")
      .insert({
        interview_id: body.interview_id,
        question_id: body.question_id,
        user_id: user.id,
        overall_score: evalResult.overall_score,
        technical_accuracy: evalResult.technical_accuracy,
        communication: evalResult.communication,
        relevance: evalResult.relevance,
        clarity: evalResult.clarity,
        problem_solving: evalResult.problem_solving,
        completeness: evalResult.completeness,
        strengths: evalResult.strengths ?? [],
        weaknesses: evalResult.weaknesses ?? [],
        ideal_answer: evalResult.ideal_answer ?? "",
        improvement_suggestions: evalResult.improvement_suggestions ?? [],
        summary: evalResult.summary ?? "",
      })
      .select()
      .single();

    if (fbErr) throw new Error(fbErr.message);

    return jsonResponse({ feedback: savedFeedback });
  } catch (err) {
    return errorResponse(err instanceof Error ? err.message : "Evaluation failed", 500);
  }
});
