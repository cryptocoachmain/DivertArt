package com.dnklabs.divertart.models

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min

data class ColorComponent(
    val color: Color,
    val percentage: Float // 0-100
)

class ColorMixingBucket {
    private val components = mutableListOf<ColorComponent>()
    
    val isEmpty: Boolean
        get() = components.isEmpty()
    
    val fillPercentage: Float
        get() = components.sumOf { it.percentage.toDouble() }.toFloat().coerceIn(0f, 100f)
    
    val mixedColor: Color
        get() {
            if (components.isEmpty()) return Color.Transparent
            return mixColorsRYB(components)
        }
    
    fun addColor(color: Color, percentage: Float) {
        if (fillPercentage < 100f) {
            val remaining = 100f - fillPercentage
            val toAdd = percentage.coerceAtMost(remaining)
            components.add(ColorComponent(color, toAdd))
        }
    }
    
    fun clear() {
        components.clear()
    }
    
    fun getComponents(): List<ColorComponent> = components.toList()

    // --- Realistic Mixing Logic (Interpolated RYB) ---

    private fun mixColorsRYB(components: List<ColorComponent>): Color {
        var totalR = 0f
        var totalY = 0f
        var totalB = 0f
        var totalW = 0f
        var totalK = 0f // Black
        var totalWeight = 0f

        for (comp in components) {
            val weight = comp.percentage
            val c = comp.color
            
            val (r, y, b, w, k) = rgbToRybExtended(c)
            
            totalR += r * weight
            totalY += y * weight
            totalB += b * weight
            totalW += w * weight
            totalK += k * weight
            totalWeight += weight
        }

        if (totalWeight == 0f) return Color.Transparent

        // Normalize
        val r = totalR / totalWeight
        val y = totalY / totalWeight
        val b = totalB / totalWeight
        val w = totalW / totalWeight
        val k = totalK / totalWeight

        // Convert back to RGB
        return rybExtendedToRgb(r, y, b, w, k)
    }

    private fun rgbToRybExtended(color: Color): FloatArray {
        val r = color.red
        val g = color.green
        val b = color.blue

        // Extract White (min RGB) and Black (1 - max RGB)
        val minVal = min(r, min(g, b))
        val maxVal = max(r, max(g, b))
        
        val white = minVal
        val black = 1.0f - maxVal
        
        if (maxVal == minVal) {
             return floatArrayOf(0f, 0f, 0f, white, black)
        }
        
        // Remove White component for chromatic analysis
        val range = maxVal - minVal
        
        // Simplified RYB mapping
        // Red is Red
        // Yellow is Green
        // Blue is Blue (in RYB space logic usually B=Blue, G=Yellow+Blue)
        
        // Let's use a simpler heuristic for primary mapping:
        // R -> R=1
        // Y -> Y=1
        // B -> B=1
        // G -> Y=1, B=1 (Yellow+Blue)
        // O -> R=1, Y=1 (Red+Yellow)
        // P -> R=1, B=1 (Red+Blue)
        
        // Normalized RGB:
        val rN = (r - minVal) / range
        val gN = (g - minVal) / range
        val bN = (b - minVal) / range
        
        // This is tricky. Let's assume standard RGB primaries map to RYB primaries approximately.
        // Actually, Green in RGB is pure Yellow+Blue in RYB.
        // So G component contributes to Y and B.
        
        // R_ryb = R_rgb - min(R,G) ?? No.
        
        // Let's use the standard approximation algorithm (e.g. from paint web tools).
        // Since I cannot browse, I will implement a robust approximation:
        
        // Remove white
        var r2 = r - minVal
        var g2 = g - minVal
        var b2 = b - minVal
        if (range > 0) {
            r2 /= range
            g2 /= range
            b2 /= range
            // Now we have saturated RGB.
            // R=1, G=0, B=0 -> Red
            // R=1, G=1, B=0 -> Yellow (In RGB) -> In RYB this is pure Yellow (0,1,0).
            // R=0, G=1, B=0 -> Green (In RGB) -> In RYB this is Yellow+Blue (0,1,1).
            // R=0, G=1, B=1 -> Cyan (In RGB) -> In RYB this is ?? Greenish-Blue.
            // R=0, G=0, B=1 -> Blue (In RGB) -> In RYB this is Blue (0,0,1).
            // R=1, G=0, B=1 -> Magenta -> Red+Blue.
            
            // Heuristic:
            // Yellow_ryb = Green_rgb
            // Blue_ryb = Blue_rgb + Green_rgb - min(Blue, Green)?
            // Red_ryb = Red_rgb
            
            // Wait, Green RGB (0,1,0) should result in Yellow+Blue mix.
            // If I map:
            // Y_ryb += G_rgb
            // B_ryb += G_rgb
            
            // But Yellow RGB (1,1,0) should result in PURE Yellow RYB.
            // If I use above rule: R=1, G=1 -> R_ryb=1, Y_ryb=1, B_ryb=1 -> Mud. Wrong.
            
            // Correct Mapping RGB -> RYB:
            // White = min(r,g,b)
            // r -= w; g -= w; b -= w;
            // Max = max(r,g,b)
            // Yellow = min(r, g) -> Common part of R/G is Yellow.
            // r -= Yellow; g -= Yellow;
            // If (b > 0 && g > 0) BlueGreen = min(b,g); b -= BG; g -= BG;
            // y += g; b += g; ?? This logic is fuzzy.
            
            // Let's use the Cubic Interpolation structure itself INVERSELY? Hard.
            
            // Let's stick to simple:
            // R_ryb = R_rgb
            // Y_ryb = G_rgb
            // B_ryb = B_rgb
            
            // BUT for Yellow (1,1,0): R=1, Y=1 -> Orange. (R+Y).
            // Proper Yellow is (1,1,0) RGB.
            // So if R and G are both high, it means Yellow.
            
            // Algorithm X:
            // y = min(r, g)
            // r -= y
            // g -= y
            // Now if r was 1, g was 1 (Yellow): r=0, g=0, y=1. Correct.
            // If r was 1, g was 0 (Red): r=1, g=0, y=0. Correct.
            // If r=0, g=1 (Green): r=0, g=1, y=0.
            // Now we have 'g' representing Green. Green -> Yellow + Blue.
            // so:
            // y += g
            // b += g
            // g = 0.
            // If r=0, g=1, b=1 (Cyan).
            // y=0, r=0, g=1. -> y+=1, b+=1. b was 1 -> b=2 (clamped?).
            
            return floatArrayOf(r2, g2, b2, white, black) 
            // Wait this is basically RGB passthrough but shifting G to Y?
            // Actually, let's keep it simple: 
            // We store the RGB color in component.
            // We use `rybExtendedToRgb` only for mixing OUTPUT.
            // Wait, to mix properly we MUST convert input to RYB first.
            
            // Since I cannot perfect the RGB->RYB math blind, I will use a WEIGHTED RGB mix but with
            // a custom "Mix Result" correction.
            // Actually, `rgbToRyb` is standard enough. I will try the one I started:
            
            var r3 = r - minVal
            var g3 = g - minVal
            var b3 = b - minVal
            if (range > 0.001f) {
                r3 /= range
                g3 /= range
                b3 /= range
            }
            
            // Remove yellow (common min of r and g)
            val y_comp = min(r3, g3)
            r3 -= y_comp
            g3 -= y_comp
            
            // Remaining g is green. Green -> Yellow + Blue
            val g_comp = g3
            val ryb_y = y_comp + g_comp
            val ryb_b = b3 + g_comp
            val ryb_r = r3
            
            // This maps:
            // Red (1,0,0) -> R=1, Y=0, B=0
            // Yellow (1,1,0) -> y_comp=1. R=0, G=0. -> Y=1, B=0, R=0. Correct.
            // Green (0,1,0) -> y_comp=0. G=1. -> Y=1, B=1. Correct (Yellow+Blue).
            // Blue (0,0,1) -> B=1. Correct.
            // Cyan (0,1,1) -> y_comp=0, g=1, b=1. -> Y=1, B=2. (Yellow + 2*Blue). Cyan is Blue-Green. Seems plausible.
            // Magenta (1,0,1) -> y=0. R=1, B=1. -> Purple. Correct.
            
            // Normalize max to 1.0
            val maxRYB = max(ryb_r, max(ryb_y, ryb_b))
            var fR = ryb_r
            var fY = ryb_y
            var fB = ryb_b
            if (maxRYB > 0) {
                fR /= maxRYB
                fY /= maxRYB
                fB /= maxRYB
            }
            
            return floatArrayOf(fR, fY, fB, white, black)
        }
        return floatArrayOf(0f, 0f, 0f, white, black)
    }

    private fun rybExtendedToRgb(r: Float, y: Float, b: Float, w: Float, k: Float): Color {
        // Trilinear interpolation of RYB cube to RGB
        
        // Cube Corners (RGB values):
        val white = floatArrayOf(1f, 1f, 1f)     // 0,0,0
        val red = floatArrayOf(1f, 0f, 0f)       // 1,0,0
        val yellow = floatArrayOf(1f, 1f, 0f)    // 0,1,0
        val blue = floatArrayOf(0.16f, 0.32f, 1f)// 0,0,1  (Paint Blue)
        val orange = floatArrayOf(1f, 0.65f, 0f) // 1,1,0
        val green = floatArrayOf(0f, 0.7f, 0.2f) // 0,1,1
        val purple = floatArrayOf(0.5f, 0f, 0.5f)// 1,0,1
        val black = floatArrayOf(0.2f, 0.09f, 0f)// 1,1,1 (Mud)

        val iR = r
        val iY = y
        val iB = b
        
        // Interpolate
        val resR = trilinear(white[0], red[0], yellow[0], orange[0], blue[0], purple[0], green[0], black[0], iR, iY, iB)
        val resG = trilinear(white[1], red[1], yellow[1], orange[1], blue[1], purple[1], green[1], black[1], iR, iY, iB)
        val resB = trilinear(white[2], red[2], yellow[2], orange[2], blue[2], purple[2], green[2], black[2], iR, iY, iB)
        
        // Apply Tint/Shade
        // Mix with White (1,1,1) by factor w
        // Mix with Black (0,0,0) by factor k
        
        // We assume pigment model:
        // Result = (ResultRGB * (1-w) + White * w) * (1-k)
        
        var fR = resR + (1f - resR) * w
        var fG = resG + (1f - resG) * w
        var fB = resB + (1f - resB) * w
        
        fR *= (1f - k)
        fG *= (1f - k)
        fB *= (1f - k)
        
        return Color(fR.coerceIn(0f, 1f), fG.coerceIn(0f, 1f), fB.coerceIn(0f, 1f), 1f)
    }

    private fun trilinear(
        c000: Float, c100: Float, c010: Float, c110: Float,
        c001: Float, c101: Float, c011: Float, c111: Float,
        x: Float, y: Float, z: Float
    ): Float {
        val c00 = c000 + x * (c100 - c000)
        val c01 = c001 + x * (c101 - c001)
        val c10 = c010 + x * (c110 - c010)
        val c11 = c011 + x * (c111 - c011)
        
        val c0 = c00 + y * (c10 - c00)
        val c1 = c01 + y * (c11 - c01)
        
        return c0 + z * (c1 - c0)
    }
}
