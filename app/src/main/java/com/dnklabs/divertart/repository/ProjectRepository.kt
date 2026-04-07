package com.dnklabs.divertart.repository

import android.content.Context
import android.graphics.Bitmap
import com.dnklabs.divertart.models.SavedProject
import com.dnklabs.divertart.models.SerializableDrawingPath
import com.dnklabs.divertart.viewmodel.DrawingPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object ProjectRepository {
    private const val PREFS_NAME = "divertart_projects"
    private const val PROJECTS_KEY = "saved_projects"
    private const val PROJECTS_DIR = "projects"
    private const val PROJECT_FILE_PREFIX = "project_"
    private const val PROJECT_FILE_EXT = ".json"
    
    /**
     * Guarda el proyecto de forma asíncrona para mejor rendimiento
     */
    suspend fun saveProjectAsync(
        context: Context,
        templateId: Int,
        templateName: String,
        drawingPaths: List<DrawingPath>,
        thumbnailBitmap: Bitmap? = null,
        colorLayerBitmap: Bitmap? = null,
        onComplete: (SavedProject) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        val project = saveProject(context, templateId, templateName, drawingPaths, thumbnailBitmap, colorLayerBitmap)
        withContext(Dispatchers.Main) {
            onComplete(project)
        }
    }
    
    /**
     * Carga los proyectos de forma asíncrona para mejor rendimiento
     */
    suspend fun getProjectsAsync(context: Context) = withContext(Dispatchers.IO) {
        getProjects(context)
    }
    
    /**
     * Versión optimizada que usa StringBuilder para serialización más rápida
     */
    fun saveProject(
        context: Context,
        templateId: Int,
        templateName: String,
        drawingPaths: List<DrawingPath>,
        thumbnailBitmap: Bitmap? = null,
        colorLayerBitmap: Bitmap? = null
    ): SavedProject {
        val projects = getProjects(context)
        val existingIndex = projects.indexOfFirst { it.templateId == templateId }
        
        val projectId = if (existingIndex >= 0) projects[existingIndex].id else UUID.randomUUID().toString()
        
        var thumbnailPath: String? = null
        if (thumbnailBitmap != null) {
            thumbnailPath = saveThumbnail(context, projectId, thumbnailBitmap)
        } else if (existingIndex >= 0) {
            thumbnailPath = projects[existingIndex].thumbnailPath
        }
        
        val project = SavedProject(
            id = projectId,
            templateId = templateId,
            templateName = templateName,
            lastSaved = Date(),
            drawingPaths = drawingPaths.map { SerializableDrawingPath.fromDrawingPath(it) },
            thumbnailPath = thumbnailPath,
            colorLayerPath = saveColorLayer(context, projectId, colorLayerBitmap)
        )
        
        if (existingIndex >= 0) {
            projects[existingIndex] = project
        } else {
            projects.add(0, project)
        }
        
        saveProjectFile(context, project)
        return project
    }
    
    fun getProjects(context: Context): MutableList<SavedProject> {
        val projectsDir = ensureProjectsDir(context)
        val projects = mutableListOf<SavedProject>()
        
        val projectFiles = projectsDir.listFiles { file ->
            file.isFile && file.name.startsWith(PROJECT_FILE_PREFIX) && file.name.endsWith(PROJECT_FILE_EXT)
        }?.toList().orEmpty()
        
        if (projectFiles.isNotEmpty()) {
            projectFiles.forEach { file ->
                try {
                    val json = file.readText()
                    val jsonObj = JSONObject(json)
                    projects.add(parseProject(jsonObj))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            return projects.sortedByDescending { it.lastSaved.time }.toMutableList()
        }
        
        // Migración desde SharedPreferences si aún no hay archivos
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val legacyJson = prefs.getString(PROJECTS_KEY, "[]") ?: "[]"
        val legacyArray = JSONArray(legacyJson)
        
        if (legacyArray.length() > 0) {
            for (i in 0 until legacyArray.length()) {
                try {
                    val jsonObj = legacyArray.getJSONObject(i)
                    val project = parseProject(jsonObj)
                    projects.add(project)
                    saveProjectFile(context, project)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            // Limpiar prefs legacy tras migración
            prefs.edit().remove(PROJECTS_KEY).apply()
        }
        
        return projects.sortedByDescending { it.lastSaved.time }.toMutableList()
    }
    
    fun getProject(context: Context, projectId: String): SavedProject? {
        return getProjects(context).find { it.id == projectId }
    }

    /**
     * Actualiza (o crea) la capa de color de un proyecto existente.
     * Útil para convertir proyectos antiguos a imagen fija.
     */
    fun updateProjectColorLayer(
        context: Context,
        projectId: String,
        colorLayerBitmap: Bitmap,
        clearDrawingPaths: Boolean = false
    ): SavedProject? {
        val project = getProject(context, projectId) ?: return null
        val colorPath = saveColorLayer(context, projectId, colorLayerBitmap)
        val updated = project.copy(
            colorLayerPath = colorPath,
            lastSaved = Date(),
            drawingPaths = if (clearDrawingPaths) emptyList() else project.drawingPaths
        )
        saveProjectFile(context, updated)
        return updated
    }
    
    fun deleteProject(context: Context, projectId: String) {
        val projects = getProjects(context)
        val project = projects.find { it.id == projectId }
        
        project?.thumbnailPath?.let { path ->
            try {
                File(path).delete()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        project?.colorLayerPath?.let { path ->
            try {
                File(path).delete()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        deleteProjectFile(context, projectId)
    }
    
    private fun saveProjectFile(context: Context, project: SavedProject) {
        val dir = ensureProjectsDir(context)
        val file = File(dir, "$PROJECT_FILE_PREFIX${project.id}$PROJECT_FILE_EXT")
        file.writeText(projectToJson(project).toString())
    }
    
    private fun deleteProjectFile(context: Context, projectId: String) {
        val dir = ensureProjectsDir(context)
        val file = File(dir, "$PROJECT_FILE_PREFIX$projectId$PROJECT_FILE_EXT")
        if (file.exists()) {
            file.delete()
        }
    }
    
    private fun ensureProjectsDir(context: Context): File {
        val dir = File(context.filesDir, PROJECTS_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }
    
    private fun projectToJson(project: SavedProject): JSONObject {
        return JSONObject().apply {
            put("id", project.id)
            put("templateId", project.templateId)
            put("templateName", project.templateName)
            put("lastSaved", project.lastSaved.time)
            put("thumbnailPath", project.thumbnailPath ?: "")
            put("colorLayerPath", project.colorLayerPath ?: "")
            
            val pathsArray = JSONArray()
            project.drawingPaths.forEach { path ->
                pathsArray.put(pathToJson(path))
            }
            put("drawingPaths", pathsArray)
        }
    }
    
    private fun pathToJson(path: SerializableDrawingPath): JSONObject {
        return JSONObject().apply {
            val pointsArray = JSONArray()
            path.points.forEach { point ->
                pointsArray.put(JSONObject().apply {
                    put("x", point.x)
                    put("y", point.y)
                })
            }
            put("points", pointsArray)
            put("colorRed", path.colorRed)
            put("colorGreen", path.colorGreen)
            put("colorBlue", path.colorBlue)
            put("colorAlpha", path.colorAlpha)
            put("brushTypeName", path.brushTypeName)
            put("brushSizeName", path.brushSizeName)
            put("opacity", path.opacity)
        }
    }
    
    private fun parseProject(json: JSONObject): SavedProject {
        val pathsArray = json.getJSONArray("drawingPaths")
        val paths = mutableListOf<SerializableDrawingPath>()
        
        for (i in 0 until pathsArray.length()) {
            paths.add(parsePath(pathsArray.getJSONObject(i)))
        }
        
        val thumbnailPath = json.optString("thumbnailPath", "")
        val colorLayerPath = json.optString("colorLayerPath", "")
        
        return SavedProject(
            id = json.getString("id"),
            templateId = json.getInt("templateId"),
            templateName = json.getString("templateName"),
            lastSaved = Date(json.getLong("lastSaved")),
            drawingPaths = paths,
            thumbnailPath = if (thumbnailPath.isNotEmpty()) thumbnailPath else null,
            colorLayerPath = if (colorLayerPath.isNotEmpty()) colorLayerPath else null
        )
    }
    
    private fun parsePath(json: JSONObject): SerializableDrawingPath {
        val pointsArray = json.getJSONArray("points")
        val points = mutableListOf<com.dnklabs.divertart.models.SerializableOffset>()
        
        for (i in 0 until pointsArray.length()) {
            val pointJson = pointsArray.getJSONObject(i)
            points.add(com.dnklabs.divertart.models.SerializableOffset(
                pointJson.getDouble("x").toFloat(),
                pointJson.getDouble("y").toFloat()
            ))
        }
        
        return SerializableDrawingPath(
            points = points,
            colorRed = json.getDouble("colorRed").toFloat(),
            colorGreen = json.getDouble("colorGreen").toFloat(),
            colorBlue = json.getDouble("colorBlue").toFloat(),
            colorAlpha = json.getDouble("colorAlpha").toFloat(),
            brushTypeName = json.getString("brushTypeName"),
            brushSizeName = json.getString("brushSizeName"),
            opacity = json.getDouble("opacity").toFloat()
        )
    }
    
    private fun saveThumbnail(context: Context, projectId: String, bitmap: Bitmap): String {
        val file = File(context.filesDir, "thumbnail_$projectId.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 80, out)
        }
        return file.absolutePath
    }
    
    private fun saveColorLayer(context: Context, projectId: String, bitmap: Bitmap?): String? {
        if (bitmap == null) return null
        return try {
            val dir = ensureProjectsDir(context)
            val file = File(dir, "color_$projectId.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    fun formatDate(date: Date): String {
        val format = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        return format.format(date)
    }
}
