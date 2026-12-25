package com.elder.health.controller.common;

import com.elder.health.common.result.Result;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/common/file")
public class FileController {

    private final Path uploadDir;

    public FileController(@Value("${file.upload-dir:uploads}") String uploadDir) throws IOException {
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(root);
        this.uploadDir = root.toRealPath();
    }

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                               @RequestParam(defaultValue = "common") String dir) {
        if (file.isEmpty()) {
            return Result.error("文件为空");
        }
        if (dir == null || !dir.matches("[A-Za-z0-9_-]{1,40}")) {
            return Result.error(400, "上传目录无效");
        }
        try {
            String originalName = file.getOriginalFilename();
            String ext = "";
            if (originalName != null && originalName.matches("[^/\\\\]*\\.[A-Za-z0-9]{1,10}")) {
                ext = originalName.substring(originalName.lastIndexOf("."));
            }
            String subPath = dir + "/" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy"));
            Path targetDir = safePath(subPath, true);
            String fileName = UUID.randomUUID().toString() + ext;
            file.transferTo(targetDir.resolve(fileName));
            String accessPath = "/api/common/file/view/" + subPath + "/" + fileName;

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("url", accessPath);
            data.put("name", originalName);
            data.put("size", file.getSize());
            return Result.success(data);
        } catch (IllegalArgumentException e) {
            return Result.error(400, "上传路径无效");
        } catch (IOException e) {
            return Result.error("上传失败");
        }
    }

    @GetMapping("/view/**")
    public void view(HttpServletRequest request, HttpServletResponse response) {
        try {
            String uri = request.getRequestURI();
            String path = uri.substring(uri.indexOf("/api/common/file/view/") + "/api/common/file/view/".length());
            path = java.net.URLDecoder.decode(path.replace("+", "%2B"), java.nio.charset.StandardCharsets.UTF_8);
            Path file = safePath(path, false);
            if (!Files.isRegularFile(file)) {
                response.setStatus(404);
                return;
            }
            String contentType = Files.probeContentType(file);
            if (contentType == null) contentType = "application/octet-stream";
            response.setContentType(contentType);
            Files.copy(file, response.getOutputStream());
        } catch (IllegalArgumentException | java.nio.file.NoSuchFileException e) {
            response.setStatus(404);
        } catch (Exception e) {
            response.setStatus(500);
        }
    }

    private Path safePath(String relative, boolean createDirectory) throws IOException {
        Path target = uploadDir.resolve(relative).normalize();
        if (!target.startsWith(uploadDir)) throw new IllegalArgumentException("路径超出上传目录");
        Path current = uploadDir;
        for (Path segment : uploadDir.relativize(target)) {
            current = current.resolve(segment);
            if (Files.isSymbolicLink(current)) throw new IllegalArgumentException("不允许符号链接");
            if (createDirectory && !Files.exists(current)) Files.createDirectory(current);
            if (Files.exists(current) && !current.toRealPath().startsWith(uploadDir)) {
                throw new IllegalArgumentException("路径超出上传目录");
            }
        }
        return target;
    }
}
