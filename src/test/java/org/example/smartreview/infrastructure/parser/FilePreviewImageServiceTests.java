package org.example.smartreview.infrastructure.parser;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FilePreviewImageServiceTests {

    @TempDir
    Path tempDir;

    private final FilePreviewImageService service = new FilePreviewImageService();

    @Test
    void renderPdfFirstPageAsPngPreview() throws Exception {
        Path pdf = tempDir.resolve("sample.pdf");
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.save(pdf.toFile());
        }

        FilePreviewImage preview = service.renderPreview(pdf, "sample.pdf").orElseThrow();

        assertThat(preview.fileName()).isEqualTo("sample.pdf");
        assertThat(preview.imageFormat()).isEqualTo("png");
        assertThat(preview.imageBytes()).startsWith(new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47});
        assertThat(ImageIO.read(new ByteArrayInputStream(preview.imageBytes()))).isNotNull();
    }

    @Test
    void renderImageFileAsPngPreview() throws Exception {
        Path image = tempDir.resolve("sample.jpg");
        BufferedImage bufferedImage = new BufferedImage(80, 40, BufferedImage.TYPE_INT_RGB);
        bufferedImage.getGraphics().setColor(Color.BLUE);
        bufferedImage.getGraphics().fillRect(0, 0, 80, 40);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(bufferedImage, "jpg", output);
            Files.write(image, output.toByteArray());
        }

        FilePreviewImage preview = service.renderPreview(image, "sample.jpg").orElseThrow();

        assertThat(preview.imageFormat()).isEqualTo("png");
        assertThat(preview.imageBytes()).startsWith(new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47});
    }
}
