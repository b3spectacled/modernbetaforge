package mod.bespectacled.modernbetaforge.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.Level;

import mod.bespectacled.modernbetaforge.ModernBeta;

public class CompressUtil<T extends Serializable> {
    public static <T> byte[] compress(T obj) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
            GZIPOutputStream gos = new GZIPOutputStream(baos);
            ObjectOutputStream oos = new ObjectOutputStream(gos)) {
            
            oos.writeObject(obj);
            return baos.toByteArray();
        } catch (Exception e) {
            ModernBeta.log(Level.ERROR, String.format("Object '%s' couldn't be compressed!", obj.getClass()));
            ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
        }
        
        return new byte[] {};
    }

    @SuppressWarnings("unchecked")
    public static <T> T decompress(byte[] bytes) {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
            GZIPInputStream gis = new GZIPInputStream(bais);
            ObjectInputStream ois = new ObjectInputStream(gis)) {
            
            T obj = (T)ois.readObject();
            return obj;
        } catch (Exception e) {
            ModernBeta.log(Level.ERROR, String.format("Byte array couldn't be compressed!"));
            ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
        }
        
        return null;
    }
}
