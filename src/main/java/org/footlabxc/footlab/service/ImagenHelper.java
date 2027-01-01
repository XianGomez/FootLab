package org.footlabxc.footlab.service;

import net.coobird.thumbnailator.Thumbnails;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class ImagenHelper {

    public static byte[] comprimirJpg(byte[] original) {
        try {
            if (original == null || original.length == 0) {
                return original;
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Thumbnails.of(new ByteArrayInputStream(original))
                    .size(1000, 1000)
                    .outputFormat("jpg")
                    .outputQuality(0.78)
                    .toOutputStream(out);
            return out.toByteArray();

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
