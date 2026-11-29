package com.campus.secondhand.controller;

import com.campus.secondhand.dto.Result;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private static final String UPLOAD_DIR = "e:/secondhand/uploads/";

    @PostMapping
    public Result upload(@RequestParam MultipartFile[] files) {
        File dir = new File(UPLOAD_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            return Result.fail("上传目录创建失败");
        }
        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                continue;
            }
            String original = file.getOriginalFilename();
            String ext = "";
            if (original != null && original.contains(".")) {
                ext = original.substring(original.lastIndexOf("."));
            }
            String filename = UUID.randomUUID().toString().replace("-", "") + ext;
            try {
                file.transferTo(new File(dir, filename));
                urls.add("/uploads/" + filename);
            } catch (IOException e) {
                return Result.fail("文件保存失败: " + e.getMessage());
            }
        }
        return Result.ok(urls);
    }
}
