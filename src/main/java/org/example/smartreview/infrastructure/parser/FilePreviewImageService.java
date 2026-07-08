package org.example.smartreview.infrastructure.parser;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.example.smartreview.common.utils.FileUtils;
import org.springframework.stereotype.Service;

/**
 * 中文注释：FilePreviewImageService 属于文档解析基础设施模块，封装外部基础设施或底层能力，业务模块通过它获得存储、解析或向量能力。
 */
@Service
public class FilePreviewImageService {

    private static final int MAX_WIDTH = 640;
    private static final int MAX_HEIGHT = 900;

    public Optional<FilePreviewImage> renderPreview(Long fileId, Path filePath, String originalName) {
        return renderPreview(filePath, originalName)
                .map(preview -> new FilePreviewImage(fileId, preview.fileName(), preview.imageFormat(), preview.imageBytes()));
    }

    public Optional<FilePreviewImage> renderPreview(Path filePath, String originalName) {
        try {
            BufferedImage image;
            if (FileUtils.isPdf(originalName)) {
                image = renderPdf(filePath);
            } else if (FileUtils.isImage(originalName)) {
                image = ImageIO.read(filePath.toFile());
            } else {
                return Optional.empty();
            }
            if (image == null) {
                return Optional.empty();
            }
            return Optional.of(new FilePreviewImage(null, originalName, "png", toPng(resize(image))));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private BufferedImage renderPdf(Path filePath) throws IOException {
        try (PDDocument document = Loader.loadPDF(filePath.toFile())) {
            if (document.getNumberOfPages() == 0) {
                return null;
            }
            return new PDFRenderer(document).renderImageWithDPI(0, 120, ImageType.RGB);
        }
    }

    private BufferedImage resize(BufferedImage source) {
        double scale = Math.min(1D, Math.min((double) MAX_WIDTH / source.getWidth(), (double) MAX_HEIGHT / source.getHeight()));
        if (scale >= 1D) {
            return source;
        }
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private byte[] toPng(BufferedImage image) throws IOException {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, "png", output)) {
                throw new IOException("No PNG writer available");
            }
            return output.toByteArray();
        }
    }

    public static int pictureType(String imageFormat) {
        return "jpeg".equals(imageFormat.toLowerCase(Locale.ROOT)) || "jpg".equals(imageFormat.toLowerCase(Locale.ROOT))
                ? org.apache.poi.ss.usermodel.Workbook.PICTURE_TYPE_JPEG
                : org.apache.poi.ss.usermodel.Workbook.PICTURE_TYPE_PNG;
    }
}
