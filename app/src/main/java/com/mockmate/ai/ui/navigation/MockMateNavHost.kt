package com.mockmate.ai.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mockmate.ai.core.components.BottomNavTab
import com.mockmate.ai.core.components.MockMateBottomBar
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.ui.screens.analytics.AnalyticsViewModel
import com.mockmate.ai.ui.screens.analytics.PerformanceAnalyticsScreen
import com.mockmate.ai.ui.screens.auth.AuthViewModel
import com.mockmate.ai.ui.screens.auth.ForgotPasswordScreen
import com.mockmate.ai.ui.screens.auth.LoginScreen
import com.mockmate.ai.ui.screens.auth.OnboardingScreen
import com.mockmate.ai.ui.screens.auth.SignupScreen
import com.mockmate.ai.ui.screens.auth.SplashDestination
import com.mockmate.ai.ui.screens.auth.SplashScreen
import com.mockmate.ai.ui.screens.coach.AiCoachScreen
import com.mockmate.ai.ui.screens.coach.AiCoachViewModel
import com.mockmate.ai.ui.screens.coding.CodingArenaScreen
import com.mockmate.ai.ui.screens.coding.CodingArenaViewModel
import com.mockmate.ai.ui.screens.home.HomeDashboardScreen
import com.mockmate.ai.ui.screens.home.HomeViewModel
import com.mockmate.ai.ui.screens.interview.AiInterviewRoomScreen
import com.mockmate.ai.ui.screens.interview.InterviewCategoriesScreen
import com.mockmate.ai.ui.screens.interview.InterviewConfigScreen
import com.mockmate.ai.ui.screens.interview.InterviewConfigViewModel
import com.mockmate.ai.ui.screens.interview.InterviewResultsScreen
import com.mockmate.ai.ui.screens.interview.InterviewResultsViewModel
import com.mockmate.ai.ui.screens.interview.InterviewRoomViewModel
import com.mockmate.ai.ui.screens.practice.InterviewHistoryScreen
import com.mockmate.ai.ui.screens.practice.InterviewHistoryViewModel
import com.mockmate.ai.ui.screens.practice.QuestionBankScreen
import com.mockmate.ai.ui.screens.practice.QuestionBankViewModel
import com.mockmate.ai.ui.screens.profile.ProfileViewModel
import com.mockmate.ai.ui.screens.profile.SettingsScreen
import com.mockmate.ai.ui.screens.profile.SubscriptionPlansScreen
import com.mockmate.ai.ui.screens.profile.UserProfileScreen
import com.mockmate.ai.ui.screens.resume.ResumeAnalyzerScreen
import com.mockmate.ai.ui.screens.resume.ResumeAnalyzerViewModel
import com.mockmate.ai.ui.screens.schedule.InterviewScheduleScreen
import com.mockmate.ai.ui.screens.schedule.ScheduleViewModel

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"
    const val INTERVIEWS = "interviews"
    const val INTERVIEW_CONFIG = "interview_config/{category}"
    const val INTERVIEW_ROOM = "interview_room/{interviewId}"
    const val INTERVIEW_RESULTS = "interview_results/{interviewId}"
    const val AI_COACH = "ai_coach"
    const val RESUME_ANALYZER = "resume_analyzer"
    const val CODING_ARENA = "coding_arena"
    const val QUESTION_BANK = "question_bank"
    const val SCHEDULE = "schedule"
    const val HISTORY = "history"
    const val ANALYTICS = "analytics"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val SUBSCRIPTION = "subscription"

    fun config(category: InterviewCategory): String =
        "interview_config/${Uri.encode(category.name)}"

    fun room(interviewId: String): String =
        "interview_room/${Uri.encode(interviewId)}"

    fun results(interviewId: String): String =
        "interview_results/${Uri.encode(interviewId)}"
}

@Composable
fun MockMateAppRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val bottomRoutes = setOf(
        BottomNavTab.HOME.route,
        BottomNavTab.INTERVIEWS.route,
        BottomNavTab.COACH.route,
        BottomNavTab.ANALYTICS.route,
        BottomNavTab.PROFILE.route
    )
    val showBottomBar = currentRoute in bottomRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = BackgroundCream,
        bottomBar = {
            if (showBottomBar) {
                MockMateBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { tab -> navigateTopLevel(tab.route) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH
            ) {
                // 1. Splash
                composable(Routes.SPLASH) {
                    val vm: AuthViewModel = viewModel(factory = AuthViewModel.Factory(container))
                    SplashScreen(
                        viewModel = vm,
                        onNavigate = { dest ->
                            val target = when (dest) {
                                SplashDestination.ONBOARDING -> Routes.ONBOARDING
                                SplashDestination.LOGIN -> Routes.LOGIN
                                SplashDestination.HOME -> Routes.HOME
                            }
                            navController.navigate(target) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                // 2. Onboarding
                composable(Routes.ONBOARDING) {
                    val vm: AuthViewModel = viewModel(factory = AuthViewModel.Factory(container))
                    OnboardingScreen(
                        viewModel = vm,
                        onFinished = {
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                // 3. Login
                composable(Routes.LOGIN) {
                    val vm: AuthViewModel = viewModel(factory = AuthViewModel.Factory(container))
                    LoginScreen(
                        viewModel = vm,
                        onLoginSuccess = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        },
                        onNavigateSignup = { navController.navigate(Routes.SIGNUP) },
                        onNavigateForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) }
                    )
                }

                // 4. Signup
                composable(Routes.SIGNUP) {
                    val vm: AuthViewModel = viewModel(factory = AuthViewModel.Factory(container))
                    SignupScreen(
                        viewModel = vm,
                        onSignupSuccess = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        },
                        onBackToLogin = { navController.popBackStack() }
                    )
                }

                // 5. Forgot Password
                composable(Routes.FORGOT_PASSWORD) {
                    val vm: AuthViewModel = viewModel(factory = AuthViewModel.Factory(container))
                    ForgotPasswordScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 6. Home Dashboard
                composable(Routes.HOME) {
                    val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(container))
                    HomeDashboardScreen(
                        viewModel = vm,
                        onStartInterview = { cat -> navController.navigate(Routes.config(cat)) },
                        onOpenInterviewResult = { id -> navController.navigate(Routes.results(id)) },
                        onOpenSchedule = { navController.navigate(Routes.SCHEDULE) },
                        onOpenResumeAnalyzer = { navController.navigate(Routes.RESUME_ANALYZER) },
                        onOpenCodingArena = { navController.navigate(Routes.CODING_ARENA) },
                        onOpenQuestionBank = { navController.navigate(Routes.QUESTION_BANK) },
                        onOpenHistory = { navController.navigate(Routes.HISTORY) },
                        onOpenProfile = { navigateTopLevel(Routes.PROFILE) }
                    )
                }

                // 7. Interview Categories
                composable(Routes.INTERVIEWS) {
                    InterviewCategoriesScreen(
                        onSelectCategory = { cat -> navController.navigate(Routes.config(cat)) },
                        onOpenCodingArena = { navController.navigate(Routes.CODING_ARENA) },
                        onOpenResumeAnalyzer = { navController.navigate(Routes.RESUME_ANALYZER) },
                        onOpenQuestionBank = { navController.navigate(Routes.QUESTION_BANK) },
                        onOpenSchedule = { navController.navigate(Routes.SCHEDULE) },
                        onOpenHistory = { navController.navigate(Routes.HISTORY) }
                    )
                }

                // 8. Interview Configuration
                composable(
                    route = Routes.INTERVIEW_CONFIG,
                    arguments = listOf(navArgument("category") { type = NavType.StringType })
                ) { entry ->
                    val raw = entry.arguments?.getString("category") ?: InterviewCategory.TECHNICAL.name
                    val category = InterviewCategory.fromString(raw)
                    val vm: InterviewConfigViewModel = viewModel(
                        factory = InterviewConfigViewModel.Factory(container, category)
                    )
                    InterviewConfigScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onLaunchRoom = { id ->
                            navController.navigate(Routes.room(id)) {
                                popUpTo(Routes.INTERVIEW_CONFIG) { inclusive = true }
                            }
                        }
                    )
                }

                // 9. AI Interview Room
                composable(
                    route = Routes.INTERVIEW_ROOM,
                    arguments = listOf(navArgument("interviewId") { type = NavType.StringType })
                ) { entry ->
                    val interviewId = entry.arguments?.getString("interviewId").orEmpty()
                    val vm: InterviewRoomViewModel = viewModel(
                        factory = InterviewRoomViewModel.Factory(container, interviewId)
                    )
                    AiInterviewRoomScreen(
                        viewModel = vm,
                        onCompleted = { id ->
                            navController.navigate(Routes.results(id)) {
                                popUpTo(Routes.INTERVIEW_ROOM) { inclusive = true }
                            }
                        },
                        onExitWithoutSaving = { navController.popBackStack() }
                    )
                }

                // 10. Interview Results
                composable(
                    route = Routes.INTERVIEW_RESULTS,
                    arguments = listOf(navArgument("interviewId") { type = NavType.StringType })
                ) { entry ->
                    val interviewId = entry.arguments?.getString("interviewId").orEmpty()
                    val vm: InterviewResultsViewModel = viewModel(
                        factory = InterviewResultsViewModel.Factory(container, interviewId)
                    )
                    InterviewResultsScreen(
                        viewModel = vm,
                        onBackHome = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.HOME) { inclusive = true }
                            }
                        },
                        onAskCoach = { navigateTopLevel(Routes.AI_COACH) }
                    )
                }

                // 11. AI Coach
                composable(Routes.AI_COACH) {
                    val vm: AiCoachViewModel = viewModel(factory = AiCoachViewModel.Factory(container))
                    AiCoachScreen(viewModel = vm)
                }

                // 12. Resume Analyzer
                composable(Routes.RESUME_ANALYZER) {
                    val vm: ResumeAnalyzerViewModel = viewModel(factory = ResumeAnalyzerViewModel.Factory(container))
                    ResumeAnalyzerScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onStartResumeInterview = { cat -> navController.navigate(Routes.config(cat)) }
                    )
                }

                // 13. Coding Arena
                composable(Routes.CODING_ARENA) {
                    val vm: CodingArenaViewModel = viewModel(factory = CodingArenaViewModel.Factory(container))
                    CodingArenaScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 14. Question Bank
                composable(Routes.QUESTION_BANK) {
                    val vm: QuestionBankViewModel = viewModel(factory = QuestionBankViewModel.Factory(container))
                    QuestionBankScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onPracticeCategory = { cat -> navController.navigate(Routes.config(cat)) }
                    )
                }

                // 15. Interview Schedule
                composable(Routes.SCHEDULE) {
                    val vm: ScheduleViewModel = viewModel(factory = ScheduleViewModel.Factory(container))
                    InterviewScheduleScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onStartCategory = { cat -> navController.navigate(Routes.config(cat)) }
                    )
                }

                // 16. Interview History
                composable(Routes.HISTORY) {
                    val vm: InterviewHistoryViewModel = viewModel(factory = InterviewHistoryViewModel.Factory(container))
                    InterviewHistoryScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onOpenResult = { id -> navController.navigate(Routes.results(id)) },
                        onResumeInterview = { id -> navController.navigate(Routes.room(id)) }
                    )
                }

                // 17. Performance Analytics
                composable(Routes.ANALYTICS) {
                    val vm: AnalyticsViewModel = viewModel(factory = AnalyticsViewModel.Factory(container))
                    PerformanceAnalyticsScreen(viewModel = vm)
                }

                // 18. User Profile
                composable(Routes.PROFILE) {
                    val vm: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory(container))
                    UserProfileScreen(
                        viewModel = vm,
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenSubscription = { navController.navigate(Routes.SUBSCRIPTION) },
                        onOpenResumeAnalyzer = { navController.navigate(Routes.RESUME_ANALYZER) },
                        onOpenCodingArena = { navController.navigate(Routes.CODING_ARENA) },
                        onOpenQuestionBank = { navController.navigate(Routes.QUESTION_BANK) },
                        onOpenSchedule = { navController.navigate(Routes.SCHEDULE) },
                        onOpenHistory = { navController.navigate(Routes.HISTORY) },
                        onSignedOut = {
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                // 19. Settings
                composable(Routes.SETTINGS) {
                    val vm: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory(container))
                    SettingsScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 20. Subscription Plans
                composable(Routes.SUBSCRIPTION) {
                    val vm: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory(container))
                    SubscriptionPlansScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
