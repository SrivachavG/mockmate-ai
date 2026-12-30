import { corsHeaders, errorResponse, jsonResponse } from "../_shared/cors.ts";
import { requireUser } from "../_shared/auth.ts";
import { callGeminiJson } from "../_shared/gemini.ts";

interface GenerateInterviewRequest {
  category: string;
  job_role: string;
  experience_level: string;
  difficulty: string;
  duration_minutes: number;
  question_count: number;
  skills: string[];
  company_name?: string | null;
  custom_prompt?: string | null;
}

interface GeneratedQuestion {
  question_text: string;
  topic: string;
  difficulty: string;
  expected_points: string[];
  ideal_answer: string;
  hints: string[];
  time_limit_seconds: number;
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
    const body = (await req.json()) as GenerateInterviewRequest;
    const count = Math.min(Math.max(body.question_count || 5, 1), 15);
    const perQuestionSeconds = Math.max(
      90,
      Math.round(((body.duration_minutes || 20) * 60) / count),
    );

    const systemPrompt = `You are a senior technical and leadership interviewer at a top tech company.
Generate structured, realistic interview questions tailored to the candidate's configuration.
Return ONLY valid JSON matching:
{
  "title": "Concise interview title",
  "questions": [
    {
      "question_text": "Clear spoken-friendly interview question",
      "topic": "Specific skill or competency",
      "difficulty": "Easy | Medium | Hard",
      "expected_points": ["point 1", "point 2", "point 3"],
      "ideal_answer": "Structured exemplary answer (STAR or technical depth)",
      "hints": ["subtle hint 1", "subtle hint 2"],
      "time_limit_seconds": 180
    }
  ]
}`;

    const userPrompt = `Generate ${count} ${body.category} interview questions.
Role: ${body.job_role}
Experience: ${body.experience_level}
Difficulty: ${body.difficulty}
Target Skills: ${(body.skills ?? []).join(", ") || "General problem solving"}
Company Context: ${body.company_name || "Modern product engineering company"}
Custom Instructions: ${body.custom_prompt || "None"}
Target seconds per question: ${perQuestionSeconds}`;

    const aiResult = await callGeminiJson<{
      title: string;
      questions: GeneratedQuestion[];
    }>(systemPrompt, userPrompt, 0.5);

    const { data: interview, error: insertInterviewErr } = await supabase
      .from("interviews")
      .insert({
        user_id: user.id,
        title: aiResult.title || `${body.job_role} ${body.category} Interview`,
        category: body.category,
        job_role: body.job_role,
        experience_level: body.experience_level,
        difficulty: body.difficulty,
        duration_minutes: body.duration_minutes || 20,
        question_count: count,
        skills: body.skills ?? [],
        company_name: body.company_name ?? null,
        custom_prompt: body.custom_prompt ?? null,
        status: "configured",
      })
      .select()
      .single();

    if (insertInterviewErr || !interview) {
      throw new Error(insertInterviewErr?.message ?? "Failed to persist interview");
    }

    const questionsPayload = (aiResult.questions ?? []).slice(0, count).map((q, idx) => ({
      interview_id: interview.id,
      user_id: user.id,
      order_index: idx,
      question_text: q.question_text,
      topic: q.topic || body.category,
      difficulty: q.difficulty || body.difficulty,
      expected_points: q.expected_points ?? [],
      ideal_answer: q.ideal_answer ?? "",
      hints: q.hints ?? [],
      time_limit_seconds: q.time_limit_seconds || perQuestionSeconds,
    }));

    const { data: savedQuestions, error: qErr } = await supabase
      .from("interview_questions")
      .insert(questionsPayload)
      .select()
      .order("order_index", { ascending: true });

    if (qErr) {
      throw new Error(qErr.message);
    }

    return jsonResponse({
      interview,
      questions: savedQuestions ?? [],
    });
  } catch (err) {
    return errorResponse(err instanceof Error ? err.message : "Failed to generate interview", 500);
  }
});
