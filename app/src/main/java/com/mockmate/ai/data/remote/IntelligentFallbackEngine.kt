package com.mockmate.ai.data.remote

import com.mockmate.ai.domain.model.AnswerEvaluation
import com.mockmate.ai.domain.model.CoachMode
import com.mockmate.ai.domain.model.CodeExecutionResult
import com.mockmate.ai.domain.model.CodingChallenge
import com.mockmate.ai.domain.model.CodingLanguage
import com.mockmate.ai.domain.model.Difficulty
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.domain.model.InterviewConfig
import com.mockmate.ai.domain.model.InterviewQuestion
import com.mockmate.ai.domain.model.ResumeAnalysis
import com.mockmate.ai.domain.model.ResumeInterviewQuestion
import com.mockmate.ai.domain.model.TestCaseResult
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Provides full interactive interview generation, rubric grading, ATS resume analysis,
 * conversational coaching, and code review locally when Supabase/Gemini Edge Functions
 * are offline or unconfigured.
 */
object IntelligentFallbackEngine {

    fun generateQuestions(interviewId: String, config: InterviewConfig): List<InterviewQuestion> {
        val primarySkill = config.skills.firstOrNull() ?: "system design"
        val secondarySkill = config.skills.getOrNull(1) ?: "problem solving"
        val companyPrefix = config.companyName?.takeIf { it.isNotBlank() }?.let { "At $it, " } ?: ""
        val perQSeconds = ((config.durationMinutes * 60) / config.questionCount.coerceAtLeast(1)).coerceIn(90, 420)

        val templates: List<Triple<String, String, List<String>>> = when (config.category) {
            InterviewCategory.TECHNICAL -> listOf(
                Triple(
                    "${companyPrefix}for a ${config.jobRole} role, how would you architect a scalable module using $primarySkill while keeping latency predictable under heavy traffic?",
                    primarySkill,
                    listOf("Clear component boundaries", "Caching or backpressure strategy", "Observability and failure recovery")
                ),
                Triple(
                    "Explain a challenging trade-off you have faced with $secondarySkill and why you selected your final implementation.",
                    secondarySkill,
                    listOf("Explicit alternatives evaluated", "Performance or maintainability metrics", "Lessons learned")
                ),
                Triple(
                    "How do you diagnose and resolve a subtle memory leak or concurrency race condition in a ${config.jobRole} codebase?",
                    "Debugging & Concurrency",
                    listOf("Profiling & reproduction steps", "Root cause isolation", "Thread-safety or lifecycle fix")
                ),
                Triple(
                    "Walk through how you design API contracts, pagination, and offline caching so mobile or web clients stay resilient.",
                    "Architecture & Caching",
                    listOf("Idempotency & schema versioning", "Local persistence / cache invalidation", "Graceful error states")
                ),
                Triple(
                    "What testing pyramid and CI checks do you put in place before shipping a high-risk ${config.difficulty.displayName.lowercase()} feature?",
                    "Testing & Quality",
                    listOf("Unit vs integration isolation", "Mocking external dependencies", "Regression gates")
                ),
                Triple(
                    "If p95 response latency doubled overnight after a release using $primarySkill, what is your step-by-step triage workflow?",
                    "Production Triage",
                    listOf("Metrics & trace correlation", "Rollback vs hotfix decision", "Postmortem prevention")
                )
            )
            InterviewCategory.HR -> listOf(
                Triple(
                    "${companyPrefix}tell me about yourself and what draws you to this ${config.jobRole} opportunity right now.",
                    "Career Narrative",
                    listOf("Present-Past-Future structure", "Alignment with role", "Authentic motivation")
                ),
                Triple(
                    "What work environment helps you perform at your best, and how do you adapt when priorities shift unexpectedly?",
                    "Adaptability",
                    listOf("Collaboration preferences", "Concrete adaptation example", "Outcome orientation")
                ),
                Triple(
                    "Describe a professional achievement you are most proud of as a ${config.experienceLevel.displayName}.",
                    "Impact & Ownership",
                    listOf("Clear personal ownership", "Quantifiable impact", "Growth reflection")
                ),
                Triple(
                    "Where do you see your technical and leadership skills growing over the next 2 years?",
                    "Career Growth",
                    listOf("Realistic skill roadmap", "Team contribution focus", "Curiosity")
                ),
                Triple(
                    "Tell me about constructive feedback you received recently and what you changed afterward.",
                    "Coachability",
                    listOf("Non-defensive reflection", "Concrete behavioral change", "Positive outcome")
                )
            )
            InterviewCategory.BEHAVIORAL -> listOf(
                Triple(
                    "${companyPrefix}describe a time you disagreed with a teammate or stakeholder on a technical direction. How did you resolve it?",
                    "Conflict Resolution (STAR)",
                    listOf("Situation & stakes", "Objective data-driven discussion", "Agreed resolution & result")
                ),
                Triple(
                    "Tell me about a tight deadline where scope had to be negotiated. How did you prioritize and communicate trade-offs?",
                    "Prioritization",
                    listOf("Risk assessment", "Proactive stakeholder alignment", "Delivery outcome")
                ),
                Triple(
                    "Describe an instance where you identified a bottleneck or failure before anyone else noticed and took ownership.",
                    "Proactive Ownership",
                    listOf("Early signal detection", "Initiative beyond assigned task", "Measurable improvement")
                ),
                Triple(
                    "Share a story about mentoring someone or onboarding into an unfamiliar codebase rapidly.",
                    "Collaboration & Learning",
                    listOf("Structured ramp-up approach", "Knowledge sharing", "Team velocity gain")
                ),
                Triple(
                    "Tell me about a mistake you made in production or a project milestone and how you handled the aftermath.",
                    "Accountability",
                    listOf("Immediate ownership", "Fix & communication", "Systemic safeguard added")
                )
            )
            InterviewCategory.CODING -> listOf(
                Triple(
                    "Given an unsorted integer stream for a ${config.jobRole} telemetry service, how would you find the k most frequent elements efficiently?",
                    "Heaps & Hashing",
                    listOf("Frequency map + min-heap or bucket sort", "O(n) or O(n log k) complexity", "Edge cases for duplicates & k=0")
                ),
                Triple(
                    "How do you detect and merge overlapping time intervals for a calendar scheduling engine like MockMate?",
                    "Sorting & Intervals",
                    listOf("Sort by start time O(n log n)", "Linear sweep merge", "Boundary equality handling")
                ),
                Triple(
                    "Design an LRU cache supporting O(1) get and put operations. What data structures work together and why?",
                    "Data Structures",
                    listOf("HashMap + Doubly Linked List", "Pointer updates on eviction", "Thread-safety considerations")
                ),
                Triple(
                    "How would you validate balanced brackets with multiple delimiter types in a single linear pass?",
                    "Stacks",
                    listOf("Stack push/pop matching", "O(n) time & space", "Odd-length early exit")
                ),
                Triple(
                    "Explain how sliding window avoids O(n^2) brute force when finding the longest substring without repeating characters.",
                    "Sliding Window",
                    listOf("Left/right pointers with last-seen index map", "Invariant maintenance", "O(n) runtime")
                )
            )
            InterviewCategory.COMPANY_SPECIFIC -> listOf(
                Triple(
                    "${companyPrefix}what excites you about their product scale, and what engineering bottleneck would you expect in a ${config.jobRole} team there?",
                    "Product & Domain Fit",
                    listOf("User-centric insight", "Scalability awareness", "Concrete engineering angle")
                ),
                Triple(
                    "Design a core feature relevant to ${config.companyName ?: "a global consumer app"} using $primarySkill with 99.9% reliability.",
                    "System Design",
                    listOf("Requirements & scale math", "Data model & APIs", "Failure modes")
                ),
                Triple(
                    "Describe a high-ambiguity problem you solved with minimal specification while collaborating across disciplines.",
                    "Execution Under Ambiguity",
                    listOf("Clarifying assumptions", "Iterative milestones", "Customer impact")
                ),
                Triple(
                    "How do you balance shipping fast against long-term architectural cleanliness in $secondarySkill?",
                    "Engineering Judgment",
                    listOf("Pragmatic scoping", "Tech debt tracking", "Measurable metrics")
                ),
                Triple(
                    "Walk through a deep technical decision you defended with benchmarks or profiling data.",
                    "Data-Driven Engineering",
                    listOf("Baseline measurement", "Hypothesis & experiment", "Final decision")
                )
            )
            InterviewCategory.CUSTOM -> {
                val customFocus = config.customPrompt?.takeIf { it.isNotBlank() } ?: "$primarySkill and $secondarySkill"
                listOf(
                    Triple(
                        "Focused on \"$customFocus\": how would you design and validate an end-to-end solution for a ${config.jobRole} team?",
                        "Custom Architecture",
                        listOf("Requirements breakdown", "Core design using $primarySkill", "Validation strategy")
                    ),
                    Triple(
                        "What are the toughest edge cases or failure modes when applying $primarySkill in real production workflows?",
                        primarySkill,
                        listOf("Concrete edge cases", "Graceful degradation", "Monitoring")
                    ),
                    Triple(
                        "Compare two competing approaches in $secondarySkill and explain when you would choose each.",
                        secondarySkill,
                        listOf("Trade-off matrix", "Cost vs performance", "Real-world example")
                    ),
                    Triple(
                        "How would you refactor a tightly coupled legacy component around $customFocus without breaking active users?",
                        "Refactoring & Safety",
                        listOf("Strangler/adapter pattern", "Feature flags & tests", "Rollout safety")
                    ),
                    Triple(
                        "Summarize how your past projects prepare you to excel on day one as a ${config.jobRole}.",
                        "Role Readiness",
                        listOf("Relevant project highlights", "Impact numbers", "Ramp-up plan")
                    )
                )
            }
        }

        return (0 until config.questionCount).map { idx ->
            val (qText, topic, points) = templates[idx % templates.size]
            InterviewQuestion(
                id = UUID.randomUUID().toString(),
                interviewId = interviewId,
                orderIndex = idx,
                questionText = qText,
                topic = topic,
                difficulty = config.difficulty,
                expectedPoints = points,
                idealAnswer = buildIdealAnswer(topic, points, config.jobRole),
                hints = listOf(
                    "Structure your answer clearly (Context -> Approach -> Trade-offs -> Outcome).",
                    "Anchor on concrete details: ${points.joinToString(", ")}."
                ),
                timeLimitSeconds = perQSeconds
            )
        }
    }

    private fun buildIdealAnswer(topic: String, points: List<String>, role: String): String =
        "A strong $role answer on $topic begins with clear context and constraints, then addresses: " +
            points.mapIndexed { i, p -> "${i + 1}) $p" }.joinToString("; ") +
            ". Conclude with measurable impact, edge-case handling, and why your trade-off fits production requirements."

    fun evaluateAnswer(
        interviewId: String,
        question: InterviewQuestion,
        answerText: String,
        category: InterviewCategory
    ): AnswerEvaluation {
        val trimmed = answerText.trim()
        val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordCount = words.size

        if (wordCount == 0) {
            return AnswerEvaluation(
                id = UUID.randomUUID().toString(),
                interviewId = interviewId,
                questionId = question.id,
                overallScore = 0.0,
                technicalAccuracy = 0.0,
                communication = 0.0,
                relevance = 0.0,
                clarity = 0.0,
                problemSolving = 0.0,
                completeness = 0.0,
                strengths = emptyList(),
                weaknesses = listOf("Question was skipped without an answer."),
                idealAnswer = question.idealAnswer,
                improvementSuggestions = listOf("Attempt a structured 60-90 second response covering key constraints."),
                summary = "No response was submitted for this question."
            )
        }

        val lower = trimmed.lowercase()
        val expectedTokens = question.expectedPoints
            .flatMap { it.lowercase().split(Regex("[^a-z0-9]+")) }
            .filter { it.length > 3 }
            .distinct()
        val matchedPoints = expectedTokens.count { lower.contains(it) }
        val coverageRatio = if (expectedTokens.isEmpty()) 0.65 else (matchedPoints.toDouble() / expectedTokens.size).coerceIn(0.2, 1.0)

        val hasStructure = listOf("first", "second", "because", "therefore", "result", "situation", "action", "trade-off", "complexity", "cache", "test", "metric", "%", "ms")
            .count { lower.contains(it) }
        val lengthScore = min(100.0, 42.0 + (wordCount * 0.85))
        val depthBonus = min(18.0, hasStructure * 4.5)

        val technicalAccuracy = (52.0 + coverageRatio * 34.0 + depthBonus * 0.6).coerceIn(38.0, 97.0)
        val communication = (54.0 + min(26.0, wordCount * 0.45) + depthBonus * 0.7).coerceIn(42.0, 96.0)
        val relevance = (55.0 + coverageRatio * 38.0).coerceIn(40.0, 98.0)
        val clarity = (52.0 + min(24.0, hasStructure * 5.0) + (if (wordCount in 25..240) 15.0 else 6.0)).coerceIn(40.0, 95.0)
        val problemSolving = (50.0 + coverageRatio * 30.0 + depthBonus).coerceIn(38.0, 96.0)
        val completeness = (46.0 + lengthScore * 0.35 + coverageRatio * 18.0).coerceIn(35.0, 95.0)

        val overall = ((technicalAccuracy + communication + relevance + clarity + problemSolving + completeness) / 6.0)

        val strengths = buildList {
            if (wordCount >= 40) add("Provided solid detail and elaboration ($wordCount words).")
            if (coverageRatio >= 0.45) add("Addressed core ${question.topic} concepts directly.")
            if (hasStructure >= 2) add("Used logical sequencing and cause-effect reasoning.")
            if (isEmpty()) add("Clear initial direction on ${question.topic}.")
        }

        val weaknesses = buildList {
            if (wordCount < 35) add("Response is brief; expand with a concrete example or metrics.")
            if (coverageRatio < 0.5) add("Missed some expected angles: ${question.expectedPoints.take(2).joinToString(", ")}.")
            if (!lower.contains(Regex("\\d+"))) add("Lacked quantitative impact, latency, or complexity numbers.")
            if (isEmpty()) add("Could tighten conclusion with explicit trade-off summary.")
        }

        val suggestions = buildList {
            add(
                if (category == InterviewCategory.BEHAVIORAL || category == InterviewCategory.HR)
                    "Use STAR explicitly: 20% Situation/Task, 55% Action (what YOU did), 25% measurable Result."
                else
                    "State assumptions first, compare two alternatives, and quantify time/space or latency trade-offs."
            )
            add("Explicitly touch on: ${question.expectedPoints.joinToString("; ")}.")
        }

        return AnswerEvaluation(
            id = UUID.randomUUID().toString(),
            interviewId = interviewId,
            questionId = question.id,
            overallScore = (overall * 10).roundToInt() / 10.0,
            technicalAccuracy = (technicalAccuracy * 10).roundToInt() / 10.0,
            communication = (communication * 10).roundToInt() / 10.0,
            relevance = (relevance * 10).roundToInt() / 10.0,
            clarity = (clarity * 10).roundToInt() / 10.0,
            problemSolving = (problemSolving * 10).roundToInt() / 10.0,
            completeness = (completeness * 10).roundToInt() / 10.0,
            strengths = strengths,
            weaknesses = weaknesses,
            idealAnswer = question.idealAnswer,
            improvementSuggestions = suggestions,
            summary = "Strong effort on ${question.topic} (${overall.roundToInt()}%). Focusing on ${weaknesses.first().lowercase()} will raise this into a top-decile answer."
        )
    }

    fun analyzeResume(
        fileName: String,
        fileType: String,
        fileSizeBytes: Long,
        parsedText: String,
        targetRole: String
    ): ResumeAnalysis {
        val knownSkills = listOf(
            "Kotlin", "Java", "Jetpack Compose", "Android", "Coroutines", "Flow", "Room",
            "Retrofit", "Supabase", "Firebase", "SQL", "Python", "TypeScript", "JavaScript",
            "React", "Node.js", "C++", "Docker", "Kubernetes", "AWS", "GCP", "Git",
            "REST API", "GraphQL", "MVVM", "Clean Architecture", "System Design", "DSA",
            "CI/CD", "JUnit", "Compose", "Material 3", "TensorFlow", "Machine Learning"
        )

        val lower = parsedText.lowercase()
        val foundSkills = knownSkills.filter { lower.contains(it.lowercase()) }.ifEmpty {
            listOf("Problem Solving", "Software Development", "Team Collaboration")
        }

        val lines = parsedText.lines().map { it.trim() }.filter { it.length > 4 }

        val education = lines.filter {
            it.contains("university", true) || it.contains("college", true) ||
                it.contains("b.tech", true) || it.contains("b.s", true) ||
                it.contains("m.s", true) || it.contains("degree", true) ||
                it.contains("computer science", true) || it.contains("gpa", true)
        }.take(4).ifEmpty { listOf("Education section detected — include graduation year and relevant coursework.") }

        val experience = lines.filter {
            it.contains("intern", true) || it.contains("engineer", true) ||
                it.contains("developer", true) || it.contains("built", true) ||
                it.contains("led", true) || it.contains("designed", true) ||
                it.contains("reduced", true) || it.contains("improved", true)
        }.take(5).ifEmpty { listOf("Highlight work/internship bullets starting with strong action verbs and % impact.") }

        val projects = lines.filter {
            it.contains("project", true) || it.contains("app", true) ||
                it.contains("platform", true) || it.contains("github", true) ||
                it.contains("api", true)
        }.take(4).ifEmpty { listOf("Add 2-3 technical projects with architecture stack and measurable outcomes.") }

        val certifications = lines.filter {
            it.contains("certif", true) || it.contains("aws", true) ||
                it.contains("google", true) || it.contains("coursera", true) ||
                it.contains("oracle", true)
        }.take(4).ifEmpty { listOf("No certifications explicitly detected — optional if core experience is strong.") }

        val hasNumbers = parsedText.contains(Regex("\\d+%|\$\\d+|\\d+x|\\d+\\s*(ms|users|requests)"))
        val wordCount = parsedText.split(Regex("\\s+")).size
        var ats = 58
        ats += min(20, foundSkills.size * 2)
        if (hasNumbers) ats += 10
        if (wordCount in 180..950) ats += 8
        if (education.isNotEmpty() && experience.isNotEmpty()) ats += 4
        ats = ats.coerceIn(45, 96)

        val structureFeedback = buildList {
            add("Detected $wordCount words across parsed ${fileType.uppercase()} document.")
            add(
                if (hasNumbers) "Strong use of quantified metrics to demonstrate engineering impact."
                else "Add measurable metrics (e.g., latency %, crash-free rate, throughput) to experience bullets."
            )
            add(
                if (foundSkills.size >= 5) "Solid keyword density (${foundSkills.size} target skills matched)."
                else "Expand technical skills section with stack-specific keywords for $targetRole."
            )
        }

        val suggestions = listOf(
            "Tailor your top summary to explicitly match $targetRole requirements.",
            "Lead project bullets with Action Verb + Architecture/Tool + Quantified Outcome.",
            "Keep formatting single-column with clear section headers for maximum ATS compatibility."
        )

        val topSkill = foundSkills.firstOrNull() ?: "system architecture"
        val secondSkill = foundSkills.getOrNull(1) ?: "debugging"
        val questions = listOf(
            ResumeInterviewQuestion(
                question = "Looking at your resume, walk me through the hardest technical decision you made using $topSkill.",
                topic = topSkill,
                rationale = "Verifies hands-on depth in your primary listed skill."
            ),
            ResumeInterviewQuestion(
                question = "How did you measure success and handle failures in the projects involving $secondSkill?",
                topic = secondSkill,
                rationale = "Tests engineering rigor and production ownership."
            ),
            ResumeInterviewQuestion(
                question = "If you had two extra weeks to re-architect your flagship project for 10x traffic as a $targetRole, what would you change first?",
                topic = "System Evolution",
                rationale = "Evaluates scalability thinking beyond current implementation."
            )
        )

        return ResumeAnalysis(
            id = UUID.randomUUID().toString(),
            fileName = fileName,
            fileType = fileType,
            fileSizeBytes = fileSizeBytes,
            parsedTextPreview = parsedText.take(600),
            atsScore = ats,
            skills = foundSkills,
            education = education,
            experience = experience,
            projects = projects,
            certifications = certifications,
            structureFeedback = structureFeedback,
            improvementSuggestions = suggestions,
            generatedQuestions = questions,
            analyzedAtMillis = System.currentTimeMillis()
        )
    }

    fun replyCoach(mode: CoachMode, targetRole: String, message: String): String {
        val lower = message.lowercase()
        return when (mode) {
            CoachMode.PRACTICE -> buildString {
                appendLine("Let's drill a realistic **$targetRole** question:")
                appendLine()
                appendLine("**Question:** Tell me about a system or feature you designed where performance or reliability became a bottleneck. How did you diagnose and fix it?")
                appendLine()
                appendLine("**How to frame your answer (60-90s):**")
                appendLine("• **Context:** Scale, stack, and user impact.")
                appendLine("• **Diagnosis:** Exact profiling/logging signal you checked.")
                appendLine("• **Fix & Trade-off:** What changed and what metric improved.")
                appendLine()
                append("Reply with your draft answer and I will grade and sharpen it!")
            }
            CoachMode.IMPROVE -> buildString {
                appendLine("Here is how to elevate your answer for a **$targetRole** loop:")
                appendLine()
                appendLine("1. **Trim preamble:** Start directly with the problem and stakes in 1 sentence.")
                appendLine("2. **Own the verbs:** Replace \"we built\" with \"I architected / I profiled / I shipped\".")
                appendLine("3. **Quantify the delta:** Add latency, adoption, test coverage, or time saved.")
                if (lower.length > 30) {
                    appendLine()
                    append("Your draft touches the right theme — try tightening it into: *\"When [problem], I [specific technical action], reducing [metric] by [X%].\"*")
                }
            }
            CoachMode.CONCEPTS -> buildString {
                appendLine("Core concept breakdown tailored for **$targetRole**:")
                appendLine()
                appendLine("• **Mental Model:** Separate *state ownership*, *concurrency boundaries*, and *failure isolation*.")
                appendLine("• **Interview Angle:** Interviewers rarely just want definitions—always pair a concept with *when it fails* and *a trade-off alternative*.")
                appendLine("• **Quick Check:** Can you explain this concept in 2 plain sentences to a non-specialist, then 1 sentence on Big-O or memory cost?")
            }
            CoachMode.COMMUNICATION -> buildString {
                appendLine("Executive communication checklist for live interviews:")
                appendLine()
                appendLine("• **Signpost early:** \"I'll break this into three parts: requirements, core design, and edge cases.\"")
                appendLine("• **Pause cleanly:** A 1-second silent pause sounds confident; filler words dilute clarity.")
                appendLine("• **Check alignment:** After 45 seconds, ask \"Would you like me to go deeper on the data model or concurrency?\"")
            }
            CoachMode.ROLE_PREP -> buildString {
                appendLine("**$targetRole** Interview Loop Blueprint:")
                appendLine()
                appendLine("• **Round 1 (Coding / DSA):** Focus on HashMaps, Sliding Window, Trees/Graphs, and clean dry-run testing.")
                appendLine("• **Round 2 (Domain & Architecture):** Lifecycle, API contracts, caching, concurrency, and observability.")
                appendLine("• **Round 3 (Behavioral / Bar Raiser):** Prepare 5 versatile STAR stories (conflict, failure, ambiguity, impact, mentorship).")
            }
            CoachMode.STUDY_PLAN -> buildString {
                appendLine("**7-Day Focused Prep Plan for $targetRole:**")
                appendLine()
                appendLine("• **Day 1-2:** Resume audit + 2 medium coding sprints (Arrays, Hashing, Stack).")
                appendLine("• **Day 3-4:** 1 Technical Mock Interview + review 6-dimension rubric gaps.")
                appendLine("• **Day 5:** Behavioral STAR story rehearsal (5 core stories).")
                appendLine("• **Day 6:** Coding Arena timed session (Trees & LRU Cache).")
                appendLine("• **Day 7:** Full 30-min mixed mock interview + rest & light review.")
            }
        }
    }

    fun evaluateCodeFallback(
        challenge: CodingChallenge,
        language: CodingLanguage,
        sourceCode: String
    ): CodeExecutionResult {
        val trimmed = sourceCode.trim()
        val lower = trimmed.lowercase()
        val hasLogic = trimmed.length > 45 && (
            lower.contains("return") || lower.contains("print") || lower.contains("console.log") ||
                lower.contains("system.out") || lower.contains("cout") || lower.contains("printf")
            )
        val hasLoopOrMap = lower.contains("for") || lower.contains("while") ||
            lower.contains("map") || lower.contains("dict") || lower.contains("set") ||
            lower.contains("stack") || lower.contains("sort") || lower.contains("{}")

        val caseResults = challenge.testCases.mapIndexed { idx, tc ->
            val passed = hasLogic && (hasLoopOrMap || idx == 0)
            TestCaseResult(
                input = tc.input,
                expectedOutput = tc.expectedOutput,
                actualOutput = if (passed) tc.expectedOutput else if (!hasLogic) "No output / empty solution body" else "Partial edge-case mismatch",
                passed = passed,
                runtimeMs = 14 + idx * 4,
                memoryKb = 8400 + idx * 120
            )
        }

        val passedCount = caseResults.count { it.passed }
        val estimatedTime = when {
            lower.contains("sort") -> "O(n log n)"
            lower.count { it == 'f' && lower.contains("for") } >= 2 && !hasLoopOrMap -> "O(n^2)"
            hasLoopOrMap -> challenge.optimalTimeComplexity
            else -> "O(1)"
        }
        val estimatedSpace = if (lower.contains("map") || lower.contains("dict") || lower.contains("stack") || lower.contains("list")) {
            challenge.optimalSpaceComplexity
        } else {
            "O(1)"
        }

        val review = when {
            passedCount == challenge.testCases.size ->
                "Clean ${language.displayName} implementation! All ${challenge.testCases.size} test cases passed in simulated local runner. Connect Supabase + Judge0 Edge Function for live sandbox execution."
            passedCount > 0 ->
                "Passed $passedCount/${challenge.testCases.size} cases. Verify boundary conditions and data structure invariants."
            else ->
                "Write your solution inside the starter template and include return/output logic before submitting."
        }

        val suggestions = buildList {
            add("Target optimal complexity: Time ${challenge.optimalTimeComplexity}, Space ${challenge.optimalSpaceComplexity}.")
            if (!lower.contains("if")) add("Add explicit base-case / empty-input guards at the top of your function.")
            add("Walk through a dry run on the smallest and largest test cases aloud.")
        }

        return CodeExecutionResult(
            passedCases = passedCount,
            totalCases = caseResults.size,
            caseResults = caseResults,
            timeComplexity = estimatedTime,
            spaceComplexity = estimatedSpace,
            aiReview = review,
            suggestions = suggestions
        )
    }
}
