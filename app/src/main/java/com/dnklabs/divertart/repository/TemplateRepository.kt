package com.dnklabs.divertart.repository

import com.dnklabs.divertart.models.Category
import com.dnklabs.divertart.models.Template

object TemplateRepository {
    
    private val templates = listOf(
        // ANIMALES - Existentes
        Template(101, "Perro", Category.ANIMALES, 0, pngFilename = "perro.png"),
        Template(102, "Gato", Category.ANIMALES, 0, pngFilename = "gato.png"),
        Template(103, "Elefante", Category.ANIMALES, 0, pngFilename = "elefante.png"),
        Template(104, "Leon", Category.ANIMALES, 0, pngFilename = "leon.png"),
        Template(105, "Tiburon", Category.ANIMALES, 0, pngFilename = "tiburon.png"),
        Template(106, "Gallo", Category.ANIMALES, 0, pngFilename = "gallo.png"),
        Template(107, "Tortuga", Category.ANIMALES, 0, pngFilename = "tortuga.png"),
        Template(108, "Conejo", Category.ANIMALES, 0, pngFilename = "conejo.png"),
        Template(109, "Caracol", Category.ANIMALES, 0, pngFilename = "caracol.png"),
        Template(110, "Rana", Category.ANIMALES, 0, pngFilename = "rana.png"),
        Template(111, "Buho", Category.ANIMALES, 0, pngFilename = "buho.png"),
        Template(112, "Abeja", Category.ANIMALES, 0, pngFilename = "abeja.png"),
        
        // ANIMALES - Nuevos de newimg
        Template(113, "Aguila", Category.ANIMALES, 0, pngFilename = "aguila.png"),
        Template(114, "Unicornio", Category.ANIMALES, 0, pngFilename = "unicornio.png"),
        
        // PERSONAJES
        Template(201, "Mago", Category.PERSONAJES, 0, pngFilename = "mago.png"),
        Template(202, "Sirena", Category.PERSONAJES, 0, pngFilename = "sirena.png"),
        Template(203, "Masha y el Oso", Category.PERSONAJES, 0, pngFilename = "mashayeloso.png"),
        Template(204, "Ladybug", Category.PERSONAJES, 0, pngFilename = "ladybag.png"),
        
        // PERSONAJES - Nuevos de newimg
        Template(205, "Bailarina", Category.PERSONAJES, 0, pngFilename = "bailarina.png"),
        Template(206, "Zootopia", Category.PERSONAJES, 0, pngFilename = "zootopia.png"),
        Template(207, "Zootopia 1", Category.PERSONAJES, 0, pngFilename = "zootopia1.png"),
        Template(208, "Zootopia 2", Category.PERSONAJES, 0, pngFilename = "zootopia2.png"),
        Template(209, "Zootopia 3", Category.PERSONAJES, 0, pngFilename = "zootopia3.png"),
        Template(210, "Zootopia 4", Category.PERSONAJES, 0, pngFilename = "zootopia4.png"),
        
        // Stitch - personaje de Disney
        Template(211, "Stitch", Category.PERSONAJES, 0, pngFilename = "stitch.png"),
        
        // EDIFICIOS
        Template(301, "Castillo", Category.EDIFICIOS, 0, pngFilename = "castillo.png"),
        Template(302, "Palacio", Category.EDIFICIOS, 0, pngFilename = "palacio.png"),
        Template(303, "Mansion", Category.EDIFICIOS, 0, pngFilename = "mansion.png"),
        Template(304, "Casa Flotante", Category.EDIFICIOS, 0, pngFilename = "casaflotante.png"),
        Template(305, "Palacio Arabe", Category.EDIFICIOS, 0, pngFilename = "palacioarabe.png"),
        Template(306, "Palacio Zares", Category.EDIFICIOS, 0, pngFilename = "palaciozares.png"),
        Template(307, "Piramide", Category.EDIFICIOS, 0, pngFilename = "piramide.png"),
        Template(308, "Cabaña", Category.EDIFICIOS, 0, pngFilename = "cabaña.png"),
        
        // VEHICULOS - Nuevos de newimg
        Template(501, "Avion", Category.VEHICULOS, 0, pngFilename = "avion.png"),
        Template(502, "Coche", Category.VEHICULOS, 0, pngFilename = "coche.png"),
        Template(503, "Barco Velero", Category.VEHICULOS, 0, pngFilename = "barcovelero.png"),
        Template(504, "Viaje en Globo", Category.VEHICULOS, 0, pngFilename = "viajeenglobo.png"),
        Template(505, "Helicoptero", Category.VEHICULOS, 0, pngFilename = "helicoptero.png"),
        Template(506, "Coche Carreras", Category.VEHICULOS, 0, pngFilename = "cochecarreras.png"),
        
        // NATURALEZA
        Template(401, "Bosque", Category.NATURALEZA, 0, pngFilename = "bosque.png"),
        Template(402, "Lago", Category.NATURALEZA, 0, pngFilename = "lago.png"),
        Template(403, "Rio", Category.NATURALEZA, 0, pngFilename = "rio.png"),
        Template(404, "Cataratas", Category.NATURALEZA, 0, pngFilename = "cataratas.png"),
        Template(405, "Playa Caribe", Category.NATURALEZA, 0, pngFilename = "playacaribe.png"),
        Template(406, "Desierto", Category.NATURALEZA, 0, pngFilename = "desierto.png"),
        
        // COMIDA - Nuevos de newimg
        Template(701, "Pizza", Category.COMIDA, 0, pngFilename = "pizza.png"),
        Template(702, "Desayuno", Category.COMIDA, 0, pngFilename = "desayuno.png"),
        Template(703, "Frutas", Category.COMIDA, 0, pngFilename = "frutas.png"),
        Template(704, "Sopa", Category.COMIDA, 0, pngFilename = "sopa.png"),
        Template(705, "Helado", Category.COMIDA, 0, pngFilename = "helado.png"),
        Template(706, "Barbacoa", Category.COMIDA, 0, pngFilename = "barbacoa.png"),
        Template(707, "Tarta", Category.COMIDA, 0, pngFilename = "tarta.png"),
        
        // ESPACIO - Nuevos de newimg
        Template(801, "Nave Espacial", Category.ESPACIO, 0, pngFilename = "naveespacial.png"),
        Template(802, "Astronauta", Category.ESPACIO, 0, pngFilename = "astronauta.png"),
        Template(803, "Cosmos Divertido", Category.ESPACIO, 0, pngFilename = "cosmosdivertido.png"),
        Template(804, "Astronauta en Luna", Category.ESPACIO, 0, pngFilename = "astronautaluna.png"),
        
        // PRUEBA - Imágenes de test
        Template(901, "Circulo Simple", Category.OTROS, 0, pngFilename = "test_simple_circulo_simple.png"),
        Template(902, "Flor", Category.OTROS, 0, pngFilename = "test_medium_flor.png"),
        Template(903, "Paisaje", Category.OTROS, 0, pngFilename = "test_complex_paisaje.png"),
        Template(904, "Cuadro Solido", Category.OTROS, 0, pngFilename = "test_solid_edges_cuadrado_solido.png"),
        Template(905, "Triangulo Solido", Category.OTROS, 0, pngFilename = "test_solid_edges_triangulo_solido.png"),
        Template(906, "Corazon AA", Category.OTROS, 0, pngFilename = "test_anti_aliased_corazon_aa.png"),
    )
    
    fun getAllCategories(): List<Category> = Category.values().toList()
    
    fun getTemplatesByCategory(category: Category): List<Template> {
        return templates.filter { it.category == category }
    }
    
    fun getTemplateById(id: Int): Template? {
        return templates.find { it.id == id }
    }
    
    fun getAllTemplates(): List<Template> = templates
}
