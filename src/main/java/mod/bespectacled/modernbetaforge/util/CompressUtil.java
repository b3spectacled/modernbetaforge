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
    private static final int BYTE_BUFFER_LEN = 1024;
    
    public static <T> byte[] compress(T obj) {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            
            oos.writeObject(obj);
            return compressBytes(bos.toByteArray());
        } catch (Exception e) {
            ModernBeta.log(Level.ERROR, String.format("Object '%s' couldn't be compressed!", obj.getClass()));
            ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
        }
        
        return new byte[0];
    }

    @SuppressWarnings("unchecked")
    public static <T> T decompress(byte[] bytes) {
        try (ByteArrayInputStream bis = new ByteArrayInputStream(decompressBytes(bytes));
            ObjectInputStream ois = new ObjectInputStream(bis)) {
            
            T obj = (T)ois.readObject();
            return obj;
        } catch (Exception e) {
            ModernBeta.log(Level.ERROR, String.format("Byte array couldn't be compressed!"));
            ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
        }
            
        return null;
    }
    
    public static byte[] compressBytes(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return new byte[0];
        }
        
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
            GZIPOutputStream gos = new GZIPOutputStream(bos)
        ) {            
            gos.write(bytes);
            gos.close();
            
            return bos.toByteArray();
            
        } catch (Exception e) {
            ModernBeta.log(Level.ERROR, String.format("Byte array couldn't be compressed!"));
            ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
        }
        
        return new byte[0];
    }
    
    public static byte[] decompressBytes(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return new byte[0];
        }
        
        try (ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            GZIPInputStream gis = new GZIPInputStream(bis)
        ) {
            byte[] buffer = new byte[BYTE_BUFFER_LEN];
            int len;
            
            while ((len = gis.read(buffer)) != -1) {
                bos.write(buffer, 0, len);
            }
            
            return bos.toByteArray();
            
        } catch (Exception e) {
            ModernBeta.log(Level.ERROR, String.format("Byte array couldn't be decompressed!"));
            ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
        }
       
        return new byte[0];
    }
}
