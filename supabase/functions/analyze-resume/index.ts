import { corsHeaders, errorResponse, jsonResponse } from "../_shared/cors.ts";
import { requireUser } from "../_shared/auth.ts";
import { callGeminiJson } from "../_shared/gemini.ts";

interface AnalyzeResumeRequest {
  file_name: string;
  file_type: "pdf" | "docx";
  file_size_bytes: number;
  storage_path: string;
  parsed_text: string;
  target_role?: string;
}

interface ResumeAiOutput {
  ats_score: number;
  extracted_skills: string[];
  education: string[];
  experience: string[];
  projects: string[];
  certifications: string[];
  structure_feedback: string[];
  improvement_suggestions: string[];
  generated_questions: Array<{
    question: string;
    topic: string;
    rationale: string;
  }>;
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
    const body = (await req.json()) as AnalyzeResumeRequest;

    if (!["pdf", "docx"].includes(body.file_type)) {
      return errorResponse("Only PDF and DOCX files are supported", 400);
    }
    if (body.file_size_bytes <= 0 || body.file_size_bytes > 10 * 1024 * 1024) {
      return errorResponse("Resume file size must be between 1 byte and 10 MB", 400);
    }
    if (!body.parsed_text || body.parsed_text.trim().length < 40) {
      return errorResponse("Parsed resume text is too short to analyze", 400);
    }

    const systemPrompt = `You are a technical recruiter and ATS resume specialist.
Analyze the candidate's resume text and return ONLY valid JSON:
{
  "ats_score": 84,
  "extracted_skills": ["Kotlin", "Jetpack Compose"],
  "education": ["B.Tech Computer Science - XYZ University (2024)"],
  "experience": ["Android Intern at Acme - Built offline sync reducing load time 35%"],
  "projects": ["MockMate AI - Compose & Room interview prep client"],
  "certifications": ["Associate Android Developer"],
  "structure_feedback": ["Good reverse-chronological layout", "Quantify impact on 2 project bullets"],
  "improvement_suggestions": ["Add measurable latency/user metrics", "Highlight architecture patterns"],
  "generated_questions": [
    {
      "question": "Walk me through the architecture choices you made in...",
      "topic": "Android Architecture",
      "rationale": "Tests ownership of listed project"
    }
  ]
}`;

    const userPrompt = `Target Role: ${body.target_role ?? "Software Engineer"}
Filename: ${body.file_name}
Resume Text:
${body.parsed_text.slice(0, 16000)}`;

    const analysis = await callGeminiJson<ResumeAiOutput>(systemPrompt, userPrompt, 0.3);

    const { data: savedResume, error: dbErr } = await supabase
      .from("resumes")
      .insert({
        user_id: user.id,
        file_name: body.file_name,
        file_type: body.file_type,
        file_size_bytes: body.file_size_bytes,
        storage_path: body.storage_path,
        parsed_text: body.parsed_text.slice(0, 50000),
        ats_score: analysis.ats_score,
        extracted_skills: analysis.extracted_skills ?? [],
        education: analysis.education ?? [],
        experience: analysis.experience ?? [],
        projects: analysis.projects ?? [],
        certifications: analysis.certifications ?? [],
        structure_feedback: analysis.structure_feedback ?? [],
        improvement_suggestions: analysis.improvement_suggestions ?? [],
        generated_questions: analysis.generated_questions ?? [],
      })
      .select()
      .single();

    if (dbErr) throw new Error(dbErr.message);

    return jsonResponse({ resume: savedResume });
  } catch (err) {
    return errorResponse(err instanceof Error ? err.message : "Resume analysis failed", 500);
  }
});
