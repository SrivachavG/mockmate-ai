import { corsHeaders, errorResponse, jsonResponse } from "../_shared/cors.ts";
import { requireUser } from "../_shared/auth.ts";
import { callGeminiJson } from "../_shared/gemini.ts";

interface ExecuteCodeRequest {
  challenge_id: string;
  challenge_title: string;
  problem_statement: string;
  language: "python" | "java" | "javascript" | "c" | "cpp";
  source_code: string;
  test_cases: Array<{
    input: string;
    expected_output: string;
  }>;
}

const JUDGE0_LANGUAGE_IDS: Record<ExecuteCodeRequest["language"], number> = {
  python: 71,      // Python 3.8+
  java: 62,        // Java OpenJDK
  javascript: 63,  // Node.js
  c: 50,           // GCC C
  cpp: 54,         // GCC C++
};

async function runOnJudge0(languageId: number, sourceCode: string, stdin: string) {
  const judgeUrl = Deno.env.get("JUDGE0_URL") ?? "https://ce.judge0.com";
  const rapidKey = Deno.env.get("JUDGE0_API_KEY");

  const headers: Record<string, string> = { "Content-Type": "application/json" };
  if (rapidKey) {
    headers["X-RapidAPI-Key"] = rapidKey;
  }

  const res = await fetch(`${judgeUrl}/submissions?base64_encoded=false&wait=true`, {
    method: "POST",
    headers,
    body: JSON.stringify({
      language_id: languageId,
      source_code: sourceCode,
      stdin,
    }),
  });

  if (!res.ok) {
    throw new Error(`Judge0 execution error (${res.status}): ${await res.text()}`);
  }
  return await res.json();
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
    const body = (await req.json()) as ExecuteCodeRequest;
    const languageId = JUDGE0_LANGUAGE_IDS[body.language];
    if (!languageId) {
      return errorResponse(`Unsupported language: ${body.language}`, 400);
    }

    const caseResults = [];
    let passedCount = 0;

    for (const tc of body.test_cases ?? []) {
      const result = await runOnJudge0(languageId, body.source_code, tc.input);
      const actual = (result.stdout ?? "").trim();
      const stderr = (result.stderr ?? result.compile_output ?? "").trim();
      const passed = !stderr && actual === tc.expected_output.trim();
      if (passed) passedCount++;
      caseResults.push({
        input: tc.input,
        expected_output: tc.expected_output,
        actual_output: stderr || actual,
        passed,
        runtime_ms: result.time ? Math.round(parseFloat(result.time) * 1000) : 0,
        memory_kb: result.memory ?? 0,
      });
    }

    const review = await callGeminiJson<{
      time_complexity: string;
      space_complexity: string;
      review: string;
      suggestions: string[];
    }>(
      `You are a senior algorithms interviewer. Analyze the candidate's code and return ONLY valid JSON:
{
  "time_complexity": "O(n)",
  "space_complexity": "O(n)",
  "review": "Concise review of correctness, edge cases, and readability",
  "suggestions": ["suggestion 1", "suggestion 2"]
}`,
      `Problem: ${body.challenge_title}\n${body.problem_statement}\nLanguage: ${body.language}\nPassed: ${passedCount}/${caseResults.length}\nCode:\n${body.source_code}`,
      0.2,
    );

    await supabase.from("coding_submissions").insert({
      user_id: user.id,
      challenge_id: body.challenge_id,
      language: body.language,
      source_code: body.source_code,
      passed_cases: passedCount,
      total_cases: caseResults.length,
      stdout: caseResults.map((c) => c.actual_output).join("\n"),
      time_complexity: review.time_complexity,
      space_complexity: review.space_complexity,
      ai_review: review.review,
    });

    return jsonResponse({
      passed_cases: passedCount,
      total_cases: caseResults.length,
      case_results: caseResults,
      time_complexity: review.time_complexity,
      space_complexity: review.space_complexity,
      ai_review: review.review,
      suggestions: review.suggestions ?? [],
    });
  } catch (err) {
    return errorResponse(err instanceof Error ? err.message : "Code execution failed", 500);
  }
});
