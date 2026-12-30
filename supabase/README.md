# MockMate AI — Supabase Backend Setup

This directory contains the PostgreSQL schema, Row Level Security (RLS) policies, Storage policies, and Deno Edge Functions for MockMate AI.

## 1. Database Schema & RLS

Apply [202612300001_initial_schema.sql](migrations/202612300001_initial_schema.sql):

- Tables: `profiles`, `interviews`, `interview_questions`, `interview_answers`, `interview_feedback`, `resumes`, `user_progress`, `learning_tasks`, `notifications`, plus `coach_messages` and `coding_submissions`.
- Triggers: auto-creates `profiles` and `user_progress` rows on user sign-up; recalculates readiness and interview averages upon completion.
- Storage: private `resumes` bucket accepting only `.pdf` and `.docx` up to 10 MiB, scoped per `auth.uid()`.

## 2. Server-Side Secrets (Never store API keys in the Android APK)

```bash
supabase link --project-ref <YOUR_PROJECT_REF>
supabase db push

supabase secrets set GEMINI_API_KEY=<YOUR_GEMINI_API_KEY>
supabase secrets set GEMINI_MODEL=gemini-2.5-flash
supabase secrets set JUDGE0_URL=https://ce.judge0.com
# Optional if using RapidAPI Judge0:
# supabase secrets set JUDGE0_API_KEY=<YOUR_JUDGE0_KEY>
# Optional for server-triggered FCM v1 pushes:
# supabase secrets set FIREBASE_PROJECT_ID=<YOUR_FIREBASE_PROJECT_ID>
# supabase secrets set FCM_ACCESS_TOKEN=<YOUR_OAUTH_BEARER_TOKEN>
```

## 3. Deploy Edge Functions

```bash
supabase functions deploy generate-interview
supabase functions deploy evaluate-answer
supabase functions deploy ai-coach
supabase functions deploy analyze-resume
supabase functions deploy execute-code
supabase functions deploy send-reminder
```
