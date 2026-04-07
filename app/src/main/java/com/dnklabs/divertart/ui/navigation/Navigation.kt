package com.dnklabs.divertart.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dnklabs.divertart.repository.ProjectRepository
import com.dnklabs.divertart.ui.screens.CategorySelectionScreen
import com.dnklabs.divertart.ui.screens.ColorMixingScreen
import com.dnklabs.divertart.ui.screens.DrawingCanvasScreen
import com.dnklabs.divertart.ui.screens.SavedProjectsScreen
import com.dnklabs.divertart.ui.screens.TemplateGalleryScreen
import com.dnklabs.divertart.ui.screens.WelcomeScreen
import com.dnklabs.divertart.viewmodel.DrawingViewModel

sealed class Screen(val route: String) {
    object Welcome : Screen("welcome")
    object CategorySelection : Screen("category_selection")
    object TemplateGallery : Screen("template_gallery/{category}") {
        fun createRoute(category: String) = "template_gallery/$category"
    }
    object DrawingCanvas : Screen("drawing_canvas/{templateId}?projectId={projectId}") {
        fun createRoute(templateId: Int, projectId: String? = null): String {
            return if (projectId != null) {
                "drawing_canvas/$templateId?projectId=$projectId"
            } else {
                "drawing_canvas/$templateId?projectId=null"
            }
        }
    }
    object ColorMixing : Screen("color_mixing")
    object SavedProjects : Screen("saved_projects")
}

@Composable
fun DivertArtNavigation() {
    val navController = rememberNavController()
    
    NavHost(
        navController = navController,
        startDestination = Screen.Welcome.route
    ) {
        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onVideoFinished = {
                    navController.navigate(Screen.CategorySelection.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                }
            )
        }
        
        composable(Screen.CategorySelection.route) {
            CategorySelectionScreen(
                onCategorySelected = { category ->
                    navController.navigate(Screen.TemplateGallery.createRoute(category))
                },
                onOpenProjects = {
                    navController.navigate(Screen.SavedProjects.route)
                }
            )
        }
        
        composable(
            route = Screen.TemplateGallery.route,
            arguments = listOf(navArgument("category") { type = NavType.StringType })
        ) { backStackEntry ->
            val category = backStackEntry.arguments?.getString("category") ?: ""
            TemplateGalleryScreen(
                category = category,
                onTemplateSelected = { templateId ->
                    navController.navigate(Screen.DrawingCanvas.createRoute(templateId))
                },
                onBackPressed = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(
            route = Screen.DrawingCanvas.route,
            arguments = listOf(
                navArgument("templateId") { type = NavType.IntType },
                navArgument("projectId") { 
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val templateId = backStackEntry.arguments?.getInt("templateId") ?: 0
            val projectId = backStackEntry.arguments?.getString("projectId")
            val context = androidx.compose.ui.platform.LocalContext.current
            
            val viewModel: DrawingViewModel = viewModel()
            
            LaunchedEffect(projectId) {
                if (projectId != null && projectId != "null") {
                    val project = ProjectRepository.getProject(context, projectId)
                    project?.let {
                        viewModel.loadProject(it, context)
                    }
                } else {
                    viewModel.setTemplate(templateId)
                }
            }
            
            DrawingCanvasScreen(
                templateId = templateId,
                projectId = projectId,
                onBackPressed = {
                    navController.popBackStack()
                },
                onColorMixingPressed = {
                    navController.navigate(Screen.ColorMixing.route)
                },
                viewModel = viewModel
            )
        }
        
        composable(Screen.ColorMixing.route) {
            val previousBackStackEntry = navController.previousBackStackEntry
            val drawingViewModel: DrawingViewModel? = if (previousBackStackEntry != null) {
                viewModel(previousBackStackEntry)
            } else {
                null
            }

            ColorMixingScreen(
                onBackPressed = {
                    navController.popBackStack()
                },
                onColorSelectedForPainting = { color ->
                    drawingViewModel?.setColor(color)
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.SavedProjects.route) {
            val context = androidx.compose.ui.platform.LocalContext.current
            SavedProjectsScreen(
                onProjectSelected = { projectId ->
                    val project = ProjectRepository.getProject(context, projectId)
                    project?.let {
                        navController.navigate(Screen.DrawingCanvas.createRoute(it.templateId, projectId)) {
                            popUpTo(Screen.CategorySelection.route)
                        }
                    }
                },
                onBackPressed = {
                    navController.popBackStack()
                }
            )
        }
    }
}
