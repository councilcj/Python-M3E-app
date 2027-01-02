package com.councilcj.pygamespike

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.councilcj.pygamespike.ui.BossScreen
import com.councilcj.pygamespike.ui.BuilderScreen
import com.councilcj.pygamespike.ui.IdeScreen
import com.councilcj.pygamespike.ui.RootScreen
import com.councilcj.pygamespike.ui.StudioScreen
import com.councilcj.pygamespike.ui.TerminalScreen
import com.councilcj.pygamespike.ui.DrillScreen
import com.councilcj.pygamespike.ui.Fx
import com.councilcj.pygamespike.ui.HomeScreen
import com.councilcj.pygamespike.ui.LessonScreen
import com.councilcj.pygamespike.ui.LocalFx
import com.councilcj.pygamespike.ui.LocalLowEnd
import com.councilcj.pygamespike.ui.LocalTablet
import com.councilcj.pygamespike.ui.TabletFrame
import com.councilcj.pygamespike.ui.OnboardingScreen
import com.councilcj.pygamespike.ui.PyTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private val device by lazy { com.councilcj.pygamespike.data.DeviceProfile.detect(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val st by vm.state.collectAsState()
            val s = st
            val screenW = LocalConfiguration.current.smallestScreenWidthDp
            val tablet = when (s?.layout) { "tablet" -> true; "phone" -> false; else -> screenW >= 600 }
            val low = when (s?.perf) { "low" -> true; "full" -> false; else -> device.lowEnd }
            PyTheme(seed = Color(s?.seedColor ?: 0xFFFF4081.toInt()), useDynamic = s?.useDynamic ?: false, lowEnd = low) {
                // Surface provides the content colour: without it plain Text is black on our dark background.
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
                    CompositionLocalProvider(LocalFx provides Fx(s?.haptics ?: true, s?.sound ?: true), LocalLowEnd provides low, LocalTablet provides tablet) {
                        if (s == null) {
                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                                Text("🐍", style = MaterialTheme.typography.displayLarge)
                            }
                        } else {
                            val nav = rememberNavController()
                            val start = remember { if (s.onboarded) "home" else "onboarding" }
                            NavHost(
                                navController = nav, startDestination = start,
                                enterTransition = { if (low) EnterTransition.None else fadeIn(spring(stiffness = Spring.StiffnessMedium)) + scaleIn(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.92f) },
                                exitTransition = { if (low) ExitTransition.None else fadeOut(spring(stiffness = Spring.StiffnessMedium)) },
                                popEnterTransition = { if (low) EnterTransition.None else fadeIn(spring(stiffness = Spring.StiffnessMedium)) },
                                popExitTransition = { if (low) ExitTransition.None else fadeOut(spring(stiffness = Spring.StiffnessMedium)) + scaleOut(targetScale = 0.92f) },
                            ) {
                                composable("onboarding") {
                                    TabletFrame(640.dp) { OnboardingScreen(vm) { nav.navigate("home") { popUpTo("onboarding") { inclusive = true } } } }
                                }
                                composable("home") {
                                    HomeScreen(
                                        vm,
                                        onOpenLesson = { nav.navigate("lesson/$it") },
                                        onOpenBoss = { nav.navigate("boss/$it") },
                                        onOpenDrill = { practice -> nav.navigate("drill/$practice") },
                                        onOpenTool = { nav.navigate(it) },
                                        onReset = { nav.navigate("onboarding") { popUpTo("home") { inclusive = true } } },
                                    )
                                }
                                composable("lesson/{id}") { e -> TabletFrame(680.dp) { LessonScreen(vm, e.arguments?.getString("id") ?: "") { nav.popBackStack() } } }
                                composable("boss/{n}") { e -> TabletFrame(680.dp) { BossScreen(vm, e.arguments?.getString("n")?.toIntOrNull() ?: 1) { nav.popBackStack() } } }
                                composable("ide") { TabletFrame(900.dp) { IdeScreen(vm) { nav.popBackStack() } } }
                                composable("studio") { TabletFrame(900.dp) { StudioScreen(vm) { nav.popBackStack() } } }
                                composable("terminal") { TabletFrame(900.dp) { TerminalScreen(vm) { nav.popBackStack() } } }
                                composable("compile") { TabletFrame(720.dp) { BuilderScreen(vm) { nav.popBackStack() } } }
                                composable("root") { TabletFrame(720.dp) { RootScreen(vm) { nav.popBackStack() } } }
                                composable("drill/{practice}") { e -> TabletFrame(680.dp) { DrillScreen(vm, e.arguments?.getString("practice") == "true") { nav.popBackStack() } } }
                            }
                        }
                    }
                }
            }
        }
    }
}
