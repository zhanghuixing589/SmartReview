package org.example.smartreview.common.utils;

import java.io.File;
import java.util.Set;
import java.util.UUID;

/**
 * 文件工具类
 * 提供文件名处理、扩展名提取、文件类型判断等常用功能
 *
 * @author SmartReview Team
 * @version 1.0
 */
/**
 * 中文注释：FileUtils 属于公共工具模块，提供可复用的无状态工具方法，避免业务代码重复实现底层细节。
 */
public class FileUtils {

    // ==================== 常量定义 ====================

    /**
     * 图片文件扩展名集合
     */
    private static final Set<String> IMAGE_EXTS = Set.of(
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "ico"
    );

    /**
     * 文本文件扩展名集合
     */
    private static final Set<String> TEXT_EXTS = Set.of(
            "txt", "log", "csv", "json", "xml", "html", "htm",
            "css", "js", "java", "py", "cpp", "c", "h", "go", "rs"
    );

    /**
     * 压缩文件扩展名集合
     */
    private static final Set<String> ARCHIVE_EXTS = Set.of(
            "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "z"
    );

    /**
     * 办公文档扩展名集合
     */
    private static final Set<String> OFFICE_EXTS = Set.of(
            "doc", "docx", "xls", "xlsx", "ppt", "pptx", "pdf"
    );

    // ==================== 私有构造器 ====================

    /**
     * 私有构造器，防止实例化
     * 工具类不应该被实例化
     */
    private FileUtils() {
    }

    // ==================== 扩展名相关方法 ====================

    /**
     * 获取文件扩展名（不包含点号）
     *
     * @param filename 文件名（可以是完整路径）
     * @return 扩展名（小写），如果没有扩展名则返回空字符串
     *
     * <p>示例：
     * <pre>
     * getExtension("document.pdf")     → "pdf"
     * getExtension("archive.tar.gz")   → "gz"
     * getExtension("README")           → ""
     * getExtension(".gitignore")       → "gitignore"
     * getExtension(null)               → ""
     * </pre>
     */
    public static String getExtension(String filename) {
        if (filename == null) {
            return "";
        }
        int dotIndex = filename.lastIndexOf(".");
        return dotIndex == -1 ? "" : filename.substring(dotIndex + 1);
    }

    /**
     * 获取文件名（不包含扩展名）
     *
     * @param filename 文件名（可以是完整路径）
     * @return 不含扩展名的文件名，如果文件名为空则返回空字符串
     *
     * <p>示例：
     * <pre>
     * getNameWithoutExtension("document.pdf")     → "document"
     * getNameWithoutExtension("archive.tar.gz")   → "archive.tar"
     * getNameWithoutExtension("README")           → "README"
     * getNameWithoutExtension(null)               → ""
     * </pre>
     */
    public static String getNameWithoutExtension(String filename) {
        if (filename == null) {
            return "";
        }
        int dotIndex = filename.lastIndexOf(".");
        return dotIndex == -1 ? filename : filename.substring(0, dotIndex);
    }

    /**
     * 检查文件名是否有扩展名
     *
     * @param filename 文件名
     * @return true 如果有扩展名，否则 false
     */
    public static boolean hasExtension(String filename) {
        return !getExtension(filename).isEmpty();
    }

    // ==================== 文件名生成方法 ====================

    /**
     * 生成唯一文件名（使用UUID）
     * 保留原始文件的扩展名
     *
     * @param originalFilename 原始文件名
     * @return 唯一文件名，格式：{UUID}.{ext} 或 {UUID}（无扩展名时）
     *
     * <p>示例：
     * <pre>
     * generateUniqueFileName("document.pdf") → "a1b2c3d4e5f6...pdf"
     * generateUniqueFileName("README")       → "a1b2c3d4e5f6..."
     * generateUniqueFileName(null)           → "a1b2c3d4e5f6..."
     * </pre>
     */
    public static String generateUniqueFileName(String originalFilename) {
        String ext = getExtension(originalFilename);
        String uuid = UUID.randomUUID().toString().replace("-", "");
        return ext.isEmpty() ? uuid : uuid + "." + ext;
    }

    /**
     * 生成带时间戳的唯一文件名
     *
     * @param originalFilename 原始文件名
     * @param timestamp 时间戳
     * @return 格式：{timestamp}_{UUID}.{ext}
     */
    public static String generateUniqueFileNameWithTimestamp(String originalFilename, long timestamp) {
        String ext = getExtension(originalFilename);
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String baseName = timestamp + "_" + uuid;
        return ext.isEmpty() ? baseName : baseName + "." + ext;
    }

    // ==================== 文件类型判断方法 ====================

    /**
     * 判断是否为PDF文件
     *
     * @param filename 文件名
     * @return true 如果是PDF文件
     */
    public static boolean isPdf(String filename) {
        return "pdf".equalsIgnoreCase(getExtension(filename));
    }

    /**
     * 判断是否为Word文档
     * 支持 .doc 和 .docx 格式
     *
     * @param filename 文件名
     * @return true 如果是Word文档
     */
    public static boolean isWord(String filename) {
        String ext = getExtension(filename);
        return "doc".equalsIgnoreCase(ext) || "docx".equalsIgnoreCase(ext);
    }

    /**
     * 判断是否为Excel表格
     * 支持 .xls 和 .xlsx 格式
     *
     * @param filename 文件名
     * @return true 如果是Excel表格
     */
    public static boolean isExcel(String filename) {
        String ext = getExtension(filename);
        return "xls".equalsIgnoreCase(ext) || "xlsx".equalsIgnoreCase(ext);
    }

    /**
     * 判断是否为PowerPoint演示文稿
     * 支持 .ppt 和 .pptx 格式
     *
     * @param filename 文件名
     * @return true 如果是PowerPoint文件
     */
    public static boolean isPowerPoint(String filename) {
        String ext = getExtension(filename);
        return "ppt".equalsIgnoreCase(ext) || "pptx".equalsIgnoreCase(ext);
    }

    /**
     * 判断是否为办公文档
     * 包括：Word、Excel、PowerPoint、PDF
     *
     * @param filename 文件名
     * @return true 如果是办公文档
     */
    public static boolean isOfficeDocument(String filename) {
        return OFFICE_EXTS.contains(getExtension(filename).toLowerCase());
    }

    /**
     * 判断是否为图片文件
     *
     * @param filename 文件名
     * @return true 如果是图片文件
     */
    public static boolean isImage(String filename) {
        return IMAGE_EXTS.contains(getExtension(filename).toLowerCase());
    }

    /**
     * 判断是否为文本文件
     *
     * @param filename 文件名
     * @return true 如果是文本文件
     */
    public static boolean isText(String filename) {
        return TEXT_EXTS.contains(getExtension(filename).toLowerCase());
    }

    /**
     * 判断是否为压缩文件
     *
     * @param filename 文件名
     * @return true 如果是压缩文件
     */
    public static boolean isArchive(String filename) {
        return ARCHIVE_EXTS.contains(getExtension(filename).toLowerCase());
    }

    /**
     * 判断文件类型是否在允许列表中
     *
     * @param filename 文件名
     * @param allowedExtensions 允许的扩展名列表（不区分大小写）
     * @return true 如果文件类型在允许列表中
     *
     * <p>示例：
     * <pre>
     * isAllowedType("document.pdf", "pdf", "doc", "docx") → true
     * isAllowedType("image.jpg", "pdf", "doc") → false
     * </pre>
     */
    public static boolean isAllowedType(String filename, String... allowedExtensions) {
        if (filename == null || allowedExtensions == null || allowedExtensions.length == 0) {
            return false;
        }
        String ext = getExtension(filename);
        for (String allowed : allowedExtensions) {
            if (allowed != null && allowed.equalsIgnoreCase(ext)) {
                return true;
            }
        }
        return false;
    }

    // ==================== 路径处理方法 ====================

    /**
     * 从完整路径中提取文件名
     *
     * @param path 完整路径
     * @return 文件名，如果路径为空则返回空字符串
     *
     * <p>示例：
     * <pre>
     * getFileName("/home/user/document.pdf") → "document.pdf"
     * getFileName("C:\\Users\\document.pdf") → "document.pdf"
     * getFileName("document.pdf")            → "document.pdf"
     * getFileName(null)                      → ""
     * </pre>
     */
    public static String getFileName(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }
        // 处理 Windows 和 Unix 路径分隔符
        int lastSeparator = Math.max(path.lastIndexOf(File.separatorChar),
                path.lastIndexOf('/'));
        return lastSeparator == -1 ? path : path.substring(lastSeparator + 1);
    }

    /**
     * 从完整路径中提取目录路径（不包含文件名）
     *
     * @param path 完整路径
     * @return 目录路径，如果路径为空则返回空字符串
     *
     * <p>示例：
     * <pre>
     * getDirectoryPath("/home/user/document.pdf") → "/home/user/"
     * getDirectoryPath("C:\\Users\\document.pdf") → "C:\\Users\\"
     * getDirectoryPath("document.pdf")            → ""
     * getDirectoryPath(null)                      → ""
     * </pre>
     */
    public static String getDirectoryPath(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }
        int lastSeparator = Math.max(path.lastIndexOf(File.separatorChar),
                path.lastIndexOf('/'));
        return lastSeparator == -1 ? "" : path.substring(0, lastSeparator + 1);
    }

    /**
     * 组合路径和文件名
     * 自动处理路径分隔符
     *
     * @param directory 目录路径
     * @param filename 文件名
     * @return 完整路径
     *
     * <p>示例：
     * <pre>
     * combinePath("/home/user/", "document.pdf") → "/home/user/document.pdf"
     * combinePath("/home/user", "document.pdf")  → "/home/user/document.pdf"
     * </pre>
     */
    public static String combinePath(String directory, String filename) {
        if (directory == null || directory.isEmpty()) {
            return filename;
        }
        if (filename == null || filename.isEmpty()) {
            return directory;
        }

        // 确保目录以分隔符结尾
        String dir = directory;
        if (!dir.endsWith(File.separator) && !dir.endsWith("/")) {
            dir += File.separator;
        }
        return dir + filename;
    }

    // ==================== 文件大小格式化方法 ====================

    /**
     * 格式化文件大小（字节转可读格式）
     *
     * @param bytes 文件大小（字节）
     * @return 格式化后的字符串，如 "1.5 MB"
     */
    public static String formatFileSize(long bytes) {
        if (bytes < 0) {
            return "0 B";
        }

        String[] units = {"B", "KB", "MB", "GB", "TB", "PB"};
        int unitIndex = 0;
        double size = bytes;

        while (size >= 1024 && unitIndex < units.length - 1) {
            size /= 1024;
            unitIndex++;
        }

        return String.format("%.1f %s", size, units[unitIndex]);
    }

    // ==================== 验证方法 ====================

    /**
     * 验证文件名是否合法
     * 检查是否包含非法字符
     *
     * @param filename 文件名
     * @return true 如果文件名合法
     */
    public static boolean isValidFilename(String filename) {
        if (filename == null || filename.isEmpty()) {
            return false;
        }
        // Windows/Linux 非法字符：\ / : * ? " < > |
        return !filename.matches(".*[\\\\/:*?\"<>|].*");
    }

    /**
     * 清理文件名，移除非法字符
     *
     * @param filename 原始文件名
     * @return 清理后的文件名
     */
    public static String sanitizeFilename(String filename) {
        if (filename == null) {
            return "";
        }
        // 替换非法字符为下划线
        return filename.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}