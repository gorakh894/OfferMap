package com.offermap.config;

import com.offermap.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorageServiceTest {

    @TempDir
    Path tempDir;

    private StorageService createLocalStorageService() {
        return new StorageService("", "", "", tempDir.toString());
    }

    @Test
    void acceptsValidPngMagicBytes() {
        StorageService service = createLocalStorageService();
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D};
        MockMultipartFile file = new MockMultipartFile("file", "deal.png", "image/png", pngHeader);

        String url = service.uploadImage(file, "offers");
        assertThat(url).startsWith("/uploads/");
    }

    @Test
    void rejectsSpoofedHtmlPayloadWithPngExtension() {
        StorageService service = createLocalStorageService();
        byte[] scriptBytes = "<script>alert(1)</script>".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "evil.png", "image/png", scriptBytes);

        assertThatThrownBy(() -> service.uploadImage(file, "offers"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsDisallowedMimeType() {
        StorageService service = createLocalStorageService();
        MockMultipartFile file = new MockMultipartFile("file", "evil.svg", "image/svg+xml", "<svg/>".getBytes());

        assertThatThrownBy(() -> service.uploadImage(file, "offers"))
                .isInstanceOf(BadRequestException.class);
    }
}
