package mod.bespectacled.modernbetaforge.util;

import java.util.Random;

import org.apache.logging.log4j.Level;
import org.lwjgl.util.vector.Vector4f;

import mod.bespectacled.modernbetaforge.ModernBeta;
import net.minecraft.util.math.Vec3d;

public class MathUtil {
    public static double lerp(double delta, double start, double end) {
        return start + delta * (end - start);
    }
    
    public static float lerp(float delta, float start, float end) {
        return start + delta * (end - start);
    }
    
    public static double clampedLerp(double start, double end, double delta) {
        if (delta < 0.0) {
            return start;
        }
        
        if (delta > 1.0) {
            return end;
        }
        
        return lerp(delta, start, end);
    }
    
    public static float clampedLerp(float start, float end, float delta) {
        if (delta < 0.0) {
            return start;
        }
        
        if (delta > 1.0) {
            return end;
        }
        
        return lerp(delta, start, end);
    }
    
    public static double distance(int x, int z, int pX, int pZ) {
        return Math.sqrt((pX - x) * (pX - x) + (pZ - z) * (pZ - z));
    }
    
    public static float getRandomFloatInRange(float min, float max, Random random) {
        return min + random.nextFloat() * (max - min);
    }
    
    public static Vec3d convertRGBIntToVec3d(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        
        return new Vec3d((float)(r / 255.0), (float)(g / 255.0), (float)(b / 255.0));
    }
    
    public static Vector4f convertARGBIntToVector4f(int color) {
        int a = (color >> 24) & 0xFF;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        
        return new Vector4f((float)(a / 255.0), (float)(r / 255.0), (float)(g / 255.0), (float)(b / 255.0));
    }
    
    public static int convertRGBVec3dToInt(Vec3d color) {
        return convertRGBComponentsToInt((int)(color.x * 255.0), (int)(color.y * 255.0), (int)(color.z * 255.0));
    }
    
    public static int convertARGBVector4fToInt(Vector4f color) {
        return convertARGBComponentsToInt((int)(color.x * 255.0), (int)(color.y * 255.0), (int)(color.z * 255.0), (int)(color.w * 255.0));
    }
    
    public static int convertRGBComponentsToInt(int r, int g, int b) {
        return (r << 16) | (g << 8) | b;
    }
    
    public static int convertARGBComponentsToInt(int a, int r, int g, int b) {
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    
    public static int convertRGBtoARGB(int color) {
        Vec3d rgb = convertRGBIntToVec3d(color);
        
        return convertARGBComponentsToInt(255, (int)(rgb.x * 255.0), (int)(rgb.y * 255.0), (int)(rgb.z * 255.0));
    }
    
    public static int convertARGBtoRGB(int color) {
        Vector4f argb = convertARGBIntToVector4f(color);
        
        return convertRGBComponentsToInt((int)(argb.x * 255.0), (int)(argb.y * 255.0), (int)(argb.z * 255.0));
    }
    
    public static int lerpARGBColor(int color, int target, double delta) {
        Vector4f colorVec = convertARGBIntToVector4f(color);
        Vector4f targetVec = convertARGBIntToVector4f(target);
        Vector4f lerpVec = new Vector4f(
            1.0f,
            (float)clampedLerp(colorVec.y, targetVec.y, delta),
            (float)clampedLerp(colorVec.z, targetVec.z, delta),
            (float)clampedLerp(colorVec.w, targetVec.w, delta)
        );
        
        return convertARGBVector4fToInt(lerpVec);
    }
    
    public static int lerpRGBColor(int color, int target, double delta) {
        return lerpARGBColor(convertRGBtoARGB(color), convertRGBtoARGB(target), delta);
    }
    
    public static void printARGBComponents(int color) {
        Vector4f colorVec = convertARGBIntToVector4f(color);
        int a = (int)(colorVec.x * 255.0f);
        int r = (int)(colorVec.y * 255.0f);
        int g = (int)(colorVec.z * 255.0f);
        int b = (int)(colorVec.w * 255.0f);
        
        ModernBeta.log(Level.DEBUG, String.format("Color %d: %d/%d/%d/%d", color, a, r, g, b));
    }
    
    public static void printRGBComponents(int color) {
        Vec3d colorVec = convertRGBIntToVec3d(color);
        
        int r = (int)(colorVec.x * 255.0d);
        int g = (int)(colorVec.y * 255.0d);
        int b = (int)(colorVec.z * 255.0d);
        
        ModernBeta.log(Level.DEBUG, String.format("Color %d: %d/%d/%d", color, r, g, b));
    }
}
