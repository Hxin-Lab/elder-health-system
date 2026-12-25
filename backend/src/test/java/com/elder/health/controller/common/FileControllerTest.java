package com.elder.health.controller.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class FileControllerTest {
    @TempDir Path directory;

    @ParameterizedTest
    @ValueSource(strings = {"../outside", "/outside", "C:\\outside", "..\\outside", "%2e%2e", "a/b"})
    void rejectsTraversalDirectoriesBeforeWriting(String dir) throws Exception {
        Path root = directory.resolve("uploads");
        var controller = new FileController(root.toString());
        assertEquals(400, controller.upload(new MockMultipartFile("file", "x.txt", "text/plain", new byte[]{1}), dir).getCode());
        try (var files = Files.list(root)) { assertEquals(0, files.count()); }
    }

    @Test void uploadedFileCanBeReadFromItsReturnedUrl() throws Exception {
        var controller = new FileController(directory.resolve("uploads").toString());
        byte[] content = "uploaded data".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var result = controller.upload(new MockMultipartFile("file", "x.png", "image/png", content), "service");
        assertEquals(200, result.getCode());
        var request = new MockHttpServletRequest("GET", (String) result.getData().get("url"));
        var response = new MockHttpServletResponse();
        controller.view(request, response);
        assertEquals(200, response.getStatus()); assertArrayEquals(content, response.getContentAsByteArray());
    }

    @Test void viewCannotReadEncodedParentPaths() throws Exception {
        Files.writeString(directory.resolve("secret.txt"), "secret");
        var controller = new FileController(directory.resolve("uploads").toString());
        var response = new MockHttpServletResponse();
        controller.view(new MockHttpServletRequest("GET", "/api/common/file/view/%2e%2e/secret.txt"), response);
        assertEquals(404, response.getStatus()); assertEquals(0, response.getContentAsByteArray().length);
    }
}
