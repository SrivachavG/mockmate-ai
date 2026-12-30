package com.mockmate.ai.ui.screens.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mockmate.ai.core.components.DarkPillButton
import com.mockmate.ai.core.components.LimePrimaryButton
import com.mockmate.ai.core.components.OutlinedPillButton
import com.mockmate.ai.core.components.TopBackBar
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.BorderLight
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.PastelOrange
import com.mockmate.ai.core.theme.PastelPurple
import com.mockmate.ai.core.theme.SemanticError
import com.mockmate.ai.core.theme.SemanticErrorSoft
import com.mockmate.ai.core.theme.SemanticSuccess
import com.mockmate.ai.core.theme.SemanticSuccessSoft
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    viewModel: AuthViewModel,
    onNavigate: (SplashDestination) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pulse by rememberInfiniteTransition(label = "splashPulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale"
    )

    LaunchedEffect(Unit) {
        viewModel.resolveSplashRoute()
    }

    LaunchedEffect(state.splashDestination) {
        state.splashDestination?.let(onNavigate)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkCharcoal),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .scale(pulse)
                    .clip(RoundedCornerShape(28.dp))
                    .background(LimePrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "MockMate AI Logo",
                    tint = DarkCharcoal,
                    modifier = Modifier.size(48.dp)
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "MOCKMATE AI",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = SurfaceWhite
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Practice. Evaluate. Get Hired.",
                style = MaterialTheme.typography.bodyMedium,
                color = LimePrimary
            )
        }
    }
}

private data class OnboardingPageData(
    val title: String,
    val description: String,
    val badge: String,
    val accentColor: Color,
    val icon: ImageVector
)

@Composable
fun OnboardingScreen(
    viewModel: AuthViewModel,
    onFinished: () -> Unit
) {
    val pages = remember {
        listOf(
            OnboardingPageData(
                title = "Realistic AI Mock Interviews",
                description = "Simulate Technical, HR, Behavioral, Coding, and Company-specific rounds with live voice & camera preview.",
                badge = "Voice + Video Room",
                accentColor = PastelBlue,
                icon = Icons.Rounded.GraphicEq
            ),
            OnboardingPageData(
                title = "6-Dimension AI Rubric Scoring",
                description = "Get instant feedback across technical depth, clarity, relevance, and problem solving—plus ideal answers.",
                badge = "Deep Evaluation",
                accentColor = PastelPurple,
                icon = Icons.Rounded.AutoAwesome
            ),
            OnboardingPageData(
                title = "Resume Audit & Coding Arena",
                description = "Upload PDF/DOCX resumes for tailored questions and run Python, Java, JS, C, and C++ challenges with Big-O reviews.",
                badge = "All-In-One Prep",
                accentColor = PastelOrange,
                icon = Icons.Rounded.Code
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = DarkCharcoal, shape = RoundedCornerShape(14.dp)) {
                Text(
                    text = "MOCKMATE AI",
                    style = MaterialTheme.typography.labelLarge,
                    color = LimePrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
            TextButton(onClick = { viewModel.completeOnboarding(onFinished) }) {
                Text("Skip", color = TextSecondary, fontWeight = FontWeight.SemiBold)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { idx ->
            val page = pages[idx]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 18.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = page.accentColor,
                    shape = RoundedCornerShape(36.dp),
                    modifier = Modifier.size(210.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(SurfaceWhite.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = null,
                                tint = DarkCharcoal,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(30.dp))
                Surface(color = SurfaceWhite, shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = page.badge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = DarkCharcoal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = page.description,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = TextSecondary
                )
            }
        }

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pages.size) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(if (selected) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (selected) LimePrimary else BorderLight)
                    )
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
            LimePrimaryButton(
                text = if (pagerState.currentPage == pages.lastIndex) "Get Started" else "Continue",
                onClick = {
                    if (pagerState.currentPage < pages.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        viewModel.completeOnboarding(onFinished)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateSignup: () -> Unit,
    onNavigateForgotPassword: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(color = LimePrimary, shape = RoundedCornerShape(16.dp)) {
                Text(
                    text = "MOCKMATE AI",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DarkCharcoal,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Welcome back",
                style = MaterialTheme.typography.displayLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Sign in to sync your interview history, resumes, and readiness score.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(28.dp))

            AuthMessageBanner(error = state.errorMessage, info = state.infoMessage)

            MockMateInputField(
                value = email,
                onValueChange = { email = it; viewModel.clearMessages() },
                label = "Email address",
                leadingIcon = Icons.Rounded.Mail,
                keyboardType = KeyboardType.Email
            )
            Spacer(modifier = Modifier.height(14.dp))
            MockMateInputField(
                value = password,
                onValueChange = { password = it; viewModel.clearMessages() },
                label = "Password",
                leadingIcon = Icons.Rounded.Lock,
                isPassword = true,
                passwordVisible = passwordVisible,
                onTogglePassword = { passwordVisible = !passwordVisible }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onNavigateForgotPassword) {
                    Text("Forgot password?", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            LimePrimaryButton(
                text = "Sign In",
                onClick = { viewModel.signIn(email, password, onLoginSuccess) },
                isLoading = state.isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedPillButton(
                text = "Explore Local Practice Mode",
                onClick = { viewModel.continueInPracticeMode(onLoginSuccess) },
                icon = Icons.Rounded.AutoAwesome,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("New to MockMate AI? ", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Create account",
                color = DarkCharcoal,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clickable(onClick = onNavigateSignup)
            )
        }
    }
}

@Composable
fun SignupScreen(
    viewModel: AuthViewModel,
    onSignupSuccess: () -> Unit,
    onBackToLogin: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val roles = listOf("Android Engineer", "Backend Engineer", "Full-Stack Dev", "Data Scientist", "Product Manager")
    var selectedRole by rememberSaveable { mutableStateOf(roles.first()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(title = "Create Account", onBack = onBackToLogin)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Personalize your AI prep workspace",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Questions, coding drills, and resume reviews adapt to your target role.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))

            AuthMessageBanner(error = state.errorMessage, info = state.infoMessage)

            MockMateInputField(
                value = fullName,
                onValueChange = { fullName = it; viewModel.clearMessages() },
                label = "Full name",
                leadingIcon = Icons.Rounded.Person
            )
            Spacer(modifier = Modifier.height(12.dp))
            MockMateInputField(
                value = email,
                onValueChange = { email = it; viewModel.clearMessages() },
                label = "Email address",
                leadingIcon = Icons.Rounded.Mail,
                keyboardType = KeyboardType.Email
            )
            Spacer(modifier = Modifier.height(12.dp))
            MockMateInputField(
                value = password,
                onValueChange = { password = it; viewModel.clearMessages() },
                label = "Password (6+ chars)",
                leadingIcon = Icons.Rounded.Lock,
                isPassword = true,
                passwordVisible = passwordVisible,
                onTogglePassword = { passwordVisible = !passwordVisible }
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WorkOutline, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Target Role", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                roles.chunked(2).forEach { rowRoles ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowRoles.forEach { role ->
                            val chosen = role == selectedRole
                            FilterChip(
                                selected = chosen,
                                onClick = { selectedRole = role },
                                label = { Text(role) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LimePrimary,
                                    selectedLabelColor = DarkCharcoal
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            LimePrimaryButton(
                text = "Create Account",
                onClick = { viewModel.signUp(fullName, email, password, selectedRole, onSignupSuccess) },
                isLoading = state.isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(title = "Reset Password", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Surface(color = PastelBlue, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = DarkCharcoal)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Enter your account email and Supabase will dispatch a secure recovery link.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkCharcoal
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            AuthMessageBanner(error = state.errorMessage, info = state.infoMessage)

            MockMateInputField(
                value = email,
                onValueChange = { email = it; viewModel.clearMessages() },
                label = "Registered email",
                leadingIcon = Icons.Rounded.Mail,
                keyboardType = KeyboardType.Email
            )
            Spacer(modifier = Modifier.height(20.dp))
            LimePrimaryButton(
                text = "Send Reset Link",
                onClick = { viewModel.sendPasswordReset(email) },
                isLoading = state.isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            DarkPillButton(
                text = "Back to Login",
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AuthMessageBanner(error: String?, info: String?) {
    if (!error.isNullOrBlank()) {
        Surface(
            color = SemanticErrorSoft,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Text(
                text = error,
                color = SemanticError,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
    if (!info.isNullOrBlank()) {
        Surface(
            color = SemanticSuccessSoft,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Text(
                text = info,
                color = SemanticSuccess,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun MockMateInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null) },
        trailingIcon = if (isPassword && onTogglePassword != null) {
            {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle password"
                    )
                }
            }
        } else null,
        singleLine = true,
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
            focusedBorderColor = DarkCharcoal,
            unfocusedBorderColor = BorderLight
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
