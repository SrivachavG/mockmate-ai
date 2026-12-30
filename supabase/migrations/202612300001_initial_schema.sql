-- MockMate AI Initial Database Schema, Triggers, RLS Policies, and Storage Setup
-- Covers: profiles, interviews, interview_questions, interview_answers,
--         interview_feedback, resumes, user_progress, learning_tasks, notifications,
--         plus coach_messages and coding_submissions.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================================================================
-- 1. PROFILES
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL DEFAULT 'SRI VACHAV',
    email TEXT NOT NULL DEFAULT 'ranisumansvi@gmail.com',
    avatar_url TEXT,
    target_role TEXT NOT NULL DEFAULT 'Software Engineer',
    experience_level TEXT NOT NULL DEFAULT 'Student / Fresher',
    preferred_skills TEXT[] NOT NULL DEFAULT ARRAY['Kotlin', 'DSA', 'System Design'],
    subscription_tier TEXT NOT NULL DEFAULT 'free' CHECK (subscription_tier IN ('free', 'pro', 'elite')),
    fcm_token TEXT,
    daily_goal_minutes INTEGER NOT NULL DEFAULT 30 CHECK (daily_goal_minutes BETWEEN 5 AND 480),
    streak_days INTEGER NOT NULL DEFAULT 0 CHECK (streak_days >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================================
-- 2. INTERVIEWS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.interviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    category TEXT NOT NULL CHECK (category IN ('Technical', 'HR', 'Behavioral', 'Coding', 'Company-Specific', 'Custom')),
    job_role TEXT NOT NULL,
    experience_level TEXT NOT NULL,
    difficulty TEXT NOT NULL CHECK (difficulty IN ('Easy', 'Medium', 'Hard')),
    duration_minutes INTEGER NOT NULL DEFAULT 20 CHECK (duration_minutes BETWEEN 5 AND 120),
    question_count INTEGER NOT NULL DEFAULT 5 CHECK (question_count BETWEEN 1 AND 20),
    skills TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
    company_name TEXT,
    custom_prompt TEXT,
    status TEXT NOT NULL DEFAULT 'configured' CHECK (status IN ('configured', 'in_progress', 'paused', 'completed', 'abandoned')),
    overall_score NUMERIC(5,2) DEFAULT 0 CHECK (overall_score BETWEEN 0 AND 100),
    readiness_delta NUMERIC(5,2) DEFAULT 0,
    elapsed_seconds INTEGER NOT NULL DEFAULT 0 CHECK (elapsed_seconds >= 0),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_interviews_user_created ON public.interviews(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_interviews_user_status ON public.interviews(user_id, status);

-- ============================================================================
-- 3. INTERVIEW QUESTIONS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.interview_questions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    interview_id UUID NOT NULL REFERENCES public.interviews(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    order_index INTEGER NOT NULL CHECK (order_index >= 0),
    question_text TEXT NOT NULL,
    topic TEXT NOT NULL DEFAULT 'General',
    difficulty TEXT NOT NULL DEFAULT 'Medium',
    expected_points JSONB NOT NULL DEFAULT '[]'::JSONB,
    ideal_answer TEXT NOT NULL DEFAULT '',
    hints TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
    time_limit_seconds INTEGER NOT NULL DEFAULT 180,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_interview_questions_interview ON public.interview_questions(interview_id, order_index);

-- ============================================================================
-- 4. INTERVIEW ANSWERS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.interview_answers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    interview_id UUID NOT NULL REFERENCES public.interviews(id) ON DELETE CASCADE,
    question_id UUID NOT NULL REFERENCES public.interview_questions(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    answer_text TEXT NOT NULL DEFAULT '',
    input_mode TEXT NOT NULL DEFAULT 'text' CHECK (input_mode IN ('voice', 'text', 'code')),
    audio_duration_seconds INTEGER NOT NULL DEFAULT 0 CHECK (audio_duration_seconds >= 0),
    transcript_confidence NUMERIC(4,3) DEFAULT 1.0,
    code_language TEXT,
    code_submission TEXT,
    execution_output TEXT,
    answered_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_interview_answers_interview ON public.interview_answers(interview_id, question_id);

-- ============================================================================
-- 5. INTERVIEW FEEDBACK
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.interview_feedback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    interview_id UUID NOT NULL REFERENCES public.interviews(id) ON DELETE CASCADE,
    question_id UUID REFERENCES public.interview_questions(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    overall_score NUMERIC(5,2) NOT NULL CHECK (overall_score BETWEEN 0 AND 100),
    technical_accuracy NUMERIC(5,2) NOT NULL CHECK (technical_accuracy BETWEEN 0 AND 100),
    communication NUMERIC(5,2) NOT NULL CHECK (communication BETWEEN 0 AND 100),
    relevance NUMERIC(5,2) NOT NULL CHECK (relevance BETWEEN 0 AND 100),
    clarity NUMERIC(5,2) NOT NULL CHECK (clarity BETWEEN 0 AND 100),
    problem_solving NUMERIC(5,2) NOT NULL CHECK (problem_solving BETWEEN 0 AND 100),
    completeness NUMERIC(5,2) NOT NULL CHECK (completeness BETWEEN 0 AND 100),
    strengths JSONB NOT NULL DEFAULT '[]'::JSONB,
    weaknesses JSONB NOT NULL DEFAULT '[]'::JSONB,
    improvement_suggestions JSONB NOT NULL DEFAULT '[]'::JSONB,
    ideal_answer TEXT NOT NULL DEFAULT '',
    summary TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_interview_feedback_interview ON public.interview_feedback(interview_id, question_id);

-- ============================================================================
-- 6. RESUMES
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.resumes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    file_name TEXT NOT NULL,
    file_type TEXT NOT NULL CHECK (file_type IN ('pdf', 'docx')),
    file_size_bytes BIGINT NOT NULL CHECK (file_size_bytes > 0 AND file_size_bytes <= 10485760),
    storage_path TEXT NOT NULL,
    parsed_text TEXT NOT NULL DEFAULT '',
    ats_score NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (ats_score BETWEEN 0 AND 100),
    extracted_skills TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
    education JSONB NOT NULL DEFAULT '[]'::JSONB,
    experience JSONB NOT NULL DEFAULT '[]'::JSONB,
    projects JSONB NOT NULL DEFAULT '[]'::JSONB,
    certifications JSONB NOT NULL DEFAULT '[]'::JSONB,
    structure_feedback JSONB NOT NULL DEFAULT '[]'::JSONB,
    improvement_suggestions JSONB NOT NULL DEFAULT '[]'::JSONB,
    generated_questions JSONB NOT NULL DEFAULT '[]'::JSONB,
    analyzed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_resumes_user_created ON public.resumes(user_id, created_at DESC);

-- ============================================================================
-- 7. USER PROGRESS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.user_progress (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES public.profiles(id) ON DELETE CASCADE,
    total_interviews INTEGER NOT NULL DEFAULT 0,
    completed_interviews INTEGER NOT NULL DEFAULT 0,
    average_score NUMERIC(5,2) NOT NULL DEFAULT 0,
    readiness_score NUMERIC(5,2) NOT NULL DEFAULT 0,
    total_practice_minutes INTEGER NOT NULL DEFAULT 0,
    coding_problems_solved INTEGER NOT NULL DEFAULT 0,
    current_streak INTEGER NOT NULL DEFAULT 0,
    longest_streak INTEGER NOT NULL DEFAULT 0,
    skill_scores JSONB NOT NULL DEFAULT '{}'::JSONB,
    weekly_activity JSONB NOT NULL DEFAULT '[]'::JSONB,
    monthly_progress JSONB NOT NULL DEFAULT '[]'::JSONB,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================================
-- 8. LEARNING TASKS (SCHEDULE & DAILY PRACTICE)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.learning_tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    task_type TEXT NOT NULL DEFAULT 'interview' CHECK (task_type IN ('interview', 'coding', 'resume', 'coach', 'daily_practice')),
    category TEXT NOT NULL DEFAULT 'Technical',
    scheduled_date DATE NOT NULL,
    scheduled_time TIME NOT NULL DEFAULT '10:00:00',
    duration_minutes INTEGER NOT NULL DEFAULT 30 CHECK (duration_minutes BETWEEN 5 AND 240),
    reminder_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    reminder_minutes_before INTEGER NOT NULL DEFAULT 15,
    status TEXT NOT NULL DEFAULT 'scheduled' CHECK (status IN ('scheduled', 'completed', 'cancelled', 'missed')),
    metadata JSONB NOT NULL DEFAULT '{}'::JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_learning_tasks_user_date ON public.learning_tasks(user_id, scheduled_date);

-- ============================================================================
-- 9. NOTIFICATIONS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    type TEXT NOT NULL DEFAULT 'reminder' CHECK (type IN ('reminder', 'evaluation', 'streak', 'system')),
    deep_link TEXT,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    sent_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_notifications_user_unread ON public.notifications(user_id, is_read, created_at DESC);

-- ============================================================================
-- 10. SUPPORTING TABLES: COACH MESSAGES & CODING SUBMISSIONS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.coach_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    session_key TEXT NOT NULL DEFAULT 'default',
    role TEXT NOT NULL CHECK (role IN ('user', 'assistant')),
    mode TEXT NOT NULL DEFAULT 'general',
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_coach_messages_user_created ON public.coach_messages(user_id, created_at ASC);

CREATE TABLE IF NOT EXISTS public.coding_submissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    challenge_id TEXT NOT NULL,
    language TEXT NOT NULL CHECK (language IN ('python', 'java', 'javascript', 'c', 'cpp')),
    source_code TEXT NOT NULL,
    passed_cases INTEGER NOT NULL DEFAULT 0,
    total_cases INTEGER NOT NULL DEFAULT 0,
    stdout TEXT NOT NULL DEFAULT '',
    time_complexity TEXT,
    space_complexity TEXT,
    ai_review TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_coding_submissions_user ON public.coding_submissions(user_id, created_at DESC);

-- ============================================================================
-- TRIGGERS & FUNCTIONS
-- ============================================================================
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

CREATE TRIGGER trg_interviews_updated_at
    BEFORE UPDATE ON public.interviews
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

CREATE TRIGGER trg_user_progress_updated_at
    BEFORE UPDATE ON public.user_progress
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

CREATE TRIGGER trg_learning_tasks_updated_at
    BEFORE UPDATE ON public.learning_tasks
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- Automatically provision profile and user_progress rows on signup
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    INSERT INTO public.profiles (id, full_name, email)
    VALUES (
        NEW.id,
        COALESCE(NULLIF(NEW.raw_user_meta_data ->> 'full_name', ''), 'SRI VACHAV'),
        COALESCE(NULLIF(NEW.email, ''), 'ranisumansvi@gmail.com')
    )
    ON CONFLICT (id) DO NOTHING;

    INSERT INTO public.user_progress (user_id)
    VALUES (NEW.id)
    ON CONFLICT (user_id) DO NOTHING;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();

-- Recompute progress metrics whenever an interview finishes
CREATE OR REPLACE FUNCTION public.recompute_user_progress()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_total INT;
    v_completed INT;
    v_avg NUMERIC(5,2);
    v_minutes INT;
BEGIN
    SELECT
        COUNT(*),
        COUNT(*) FILTER (WHERE status = 'completed'),
        COALESCE(AVG(overall_score) FILTER (WHERE status = 'completed'), 0),
        COALESCE(SUM(GREATEST(1, elapsed_seconds / 60)), 0)
    INTO v_total, v_completed, v_avg, v_minutes
    FROM public.interviews
    WHERE user_id = NEW.user_id;

    UPDATE public.user_progress
    SET total_interviews = v_total,
        completed_interviews = v_completed,
        average_score = ROUND(v_avg, 2),
        readiness_score = LEAST(100, ROUND(v_avg * 0.75 + LEAST(25, v_completed * 2.5), 2)),
        total_practice_minutes = v_minutes,
        updated_at = NOW()
    WHERE user_id = NEW.user_id;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_recompute_progress
    AFTER INSERT OR UPDATE OF status, overall_score, elapsed_seconds ON public.interviews
    FOR EACH ROW EXECUTE FUNCTION public.recompute_user_progress();

-- ============================================================================
-- ROW LEVEL SECURITY (RLS)
-- ============================================================================
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.interviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.interview_questions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.interview_answers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.interview_feedback ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.resumes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_progress ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.learning_tasks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.coach_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.coding_submissions ENABLE ROW LEVEL SECURITY;

-- Profiles policies
CREATE POLICY "Users can view own profile" ON public.profiles
    FOR SELECT USING (auth.uid() = id);
CREATE POLICY "Users can insert own profile" ON public.profiles
    FOR INSERT WITH CHECK (auth.uid() = id);
CREATE POLICY "Users can update own profile" ON public.profiles
    FOR UPDATE USING (auth.uid() = id) WITH CHECK (auth.uid() = id);

-- Generic strict user-scoped policies
CREATE POLICY "Own interviews" ON public.interviews
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Own questions" ON public.interview_questions
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Own answers" ON public.interview_answers
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Own feedback" ON public.interview_feedback
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Own resumes" ON public.resumes
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Own progress" ON public.user_progress
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Own learning tasks" ON public.learning_tasks
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Own notifications" ON public.notifications
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Own coach messages" ON public.coach_messages
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Own coding submissions" ON public.coding_submissions
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);

-- ============================================================================
-- STORAGE BUCKET & OBJECT POLICIES FOR RESUMES (PDF & DOCX ONLY, MAX 10MB)
-- ============================================================================
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'resumes',
    'resumes',
    FALSE,
    10485760,
    ARRAY[
        'application/pdf',
        'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
    ]
)
ON CONFLICT (id) DO UPDATE SET
    public = EXCLUDED.public,
    file_size_limit = EXCLUDED.file_size_limit,
    allowed_mime_types = EXCLUDED.allowed_mime_types;

CREATE POLICY "Users upload own resumes" ON storage.objects
    FOR INSERT TO authenticated
    WITH CHECK (
        bucket_id = 'resumes'
        AND (storage.foldername(name))[1] = auth.uid()::text
    );

CREATE POLICY "Users read own resumes" ON storage.objects
    FOR SELECT TO authenticated
    USING (
        bucket_id = 'resumes'
        AND (storage.foldername(name))[1] = auth.uid()::text
    );

CREATE POLICY "Users delete own resumes" ON storage.objects
    FOR DELETE TO authenticated
    USING (
        bucket_id = 'resumes'
        AND (storage.foldername(name))[1] = auth.uid()::text
    );
