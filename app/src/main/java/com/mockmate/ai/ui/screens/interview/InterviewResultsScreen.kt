package com.mockmate.ai.ui.screens.interview

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mockmate.ai.core.components.CircularReadinessRing
import com.mockmate.ai.core.components.LimePrimaryButton
import com.mockmate.ai.core.components.ScoreBadge
import com.mockmate.ai.core.components.SkillPerformanceBars
import com.mockmate.ai.core.components.TopBackBar
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.PastelOrange
import com.mockmate.ai.core.theme.PastelPurple
import com.mockmate.ai.core.theme.SemanticSuccess
import com.mockmate.ai.core.theme.SemanticWarning
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.SkillPerformance
import kotlin.math.roundToInt

@Composable
fun InterviewResultsScreen(
    viewModel: InterviewResultsViewModel,
    onBackHome: () -> Unit,
    onAskCoach: () -> Unit
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(
            title = "Evaluation Report",
            onBack = onBackHome,
            trailingAction = {
                report?.let { r ->
                    IconButton(onClick = {
                        val shareText = buildString {
                            appendLine("MockMate AI Report: ${r.session.title}")
                            appendLine("Overall Score: ${r.aggregateEvaluation.overallScore.roundToInt()}%")
                            appendLine("Summary: ${r.aggregateEvaluation.summary}")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Evaluation"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share report")
                    }
                }
            }
        )

        val currentReport = report
        if (currentReport == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DarkCharcoal)
            }
            return@Column
        }

        val eval = currentReport.aggregateEvaluation
        val dimensions = listOf(
            SkillPerformance("Technical Accuracy", eval.technicalAccuracy.roundToInt(), 1),
            SkillPerformance("Communication", eval.communication.roundToInt(), 1),
            SkillPerformance("Relevance", eval.relevance.roundToInt(), 1),
            SkillPerformance("Clarity", eval.clarity.roundToInt(), 1),
            SkillPerformance("Problem-Solving", eval.problemSolving.roundToInt(), 1),
            SkillPerformance("Completeness", eval.completeness.roundToInt(), 1)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Overall Score Header
            item {
                Surface(color = DarkCharcoal, shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(color = LimePrimary, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = currentReport.session.category.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkCharcoal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = currentReport.session.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = SurfaceWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = eval.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = SurfaceWhite.copy(alpha = 0.78f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        CircularReadinessRing(
                            percentage = eval.overallScore.roundToInt(),
                            size = 86.dp,
                            ringColor = LimePrimary,
                            trackColor = SurfaceWhite.copy(alpha = 0.16f)
                        )
                    }
                }
            }

            // 6-Dimension Rubric Card
            item {
                Surface(color = SurfaceWhite, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "6-Dimension Rubric Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SkillPerformanceBars(skills = dimensions)
                    }
                }
            }

            // Strengths & Weaknesses & Suggestions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(color = PastelBlue, shape = RoundedCornerShape(22.dp), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SemanticSuccess)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Strengths", fontWeight = FontWeight.Bold, color = DarkCharcoal)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            eval.strengths.forEach { s ->
                                Text("• $s", style = MaterialTheme.typography.bodySmall, color = DarkCharcoal)
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }

                    Surface(color = PastelOrange, shape = RoundedCornerShape(22.dp), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = SemanticWarning)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gaps", fontWeight = FontWeight.Bold, color = DarkCharcoal)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            eval.weaknesses.forEach { w ->
                                Text("• $w", style = MaterialTheme.typography.bodySmall, color = DarkCharcoal)
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }

            item {
                Surface(color = PastelPurple, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Actionable Improvement Plan", fontWeight = FontWeight.Bold, color = DarkCharcoal)
                        Spacer(modifier = Modifier.height(8.dp))
                        eval.improvementSuggestions.forEach { tip ->
                            Text("• $tip", style = MaterialTheme.typography.bodyMedium, color = DarkCharcoal)
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }

            // Individual Question Breakdowns
            if (currentReport.details.isNotEmpty()) {
                item {
                    Text(
                        text = "Question-by-Question Review",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                itemsIndexed(currentReport.details) { idx, detail ->
                    var expanded by remember { mutableStateOf(idx == 0) }
                    val qScore = detail.evaluation?.overallScore?.roundToInt() ?: 0
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Q${idx + 1} • ${detail.question.topic}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = detail.question.questionText,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                ScoreBadge(score = qScore)
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Expand"
                                )
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Text("Your Answer:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = detail.answer?.answerText?.takeIf { it.isNotBlank() } ?: "(Skipped)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Ideal Answer Blueprint:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = detail.evaluation?.idealAnswer?.ifBlank { detail.question.idealAnswer }
                                            ?: detail.question.idealAnswer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                LimePrimaryButton(
                    text = "Improve Weak Areas with AI Coach",
                    onClick = onAskCoach,
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
