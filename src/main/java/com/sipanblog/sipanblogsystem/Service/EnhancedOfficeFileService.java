package com.sipanblog.sipanblogsystem.Service;

import org.springframework.stereotype.Service;

import java.io.InputStream;

/**
 * 增强版 Office 文件转换服务
 * 基于 Apache POI，通过优化样式提供更好的预览效果
 * 无需安装额外软件，开箱即用
 */
@Service
public class EnhancedOfficeFileService {

    private final OfficeFileService officeFileService = new OfficeFileService();

    public EnhancedOfficeFileService() {
        System.out.println("✅ [Office转换] 增强版 Office 转换服务初始化成功（基于 Apache POI + 优化样式）");
    }

    /**
     * 将 Word 文档转换为 HTML（增强版）
     */
    public String convertWordToHtml(InputStream inputStream, String fileName) throws Exception {
        String htmlContent = officeFileService.convertWordToHtml(inputStream, fileName);
        return wrapWithBetterStyle(htmlContent, fileName);
    }

    /**
     * 将 Excel 文件转换为 HTML（增强版）
     */
    public String convertExcelToHtml(InputStream inputStream, String fileName) throws Exception {
        String htmlContent = officeFileService.convertExcelToHtml(inputStream, fileName);
        return wrapWithBetterStyle(htmlContent, fileName);
    }

    /**
     * 将 PowerPoint 文件转换为 HTML（增强版）
     */
    public String convertPptToHtml(InputStream inputStream, String fileName) throws Exception {
        String htmlContent = officeFileService.convertPptToHtml(inputStream, fileName);
        return wrapWithBetterStyle(htmlContent, fileName);
    }

    /**
     * 用更好的样式包装 HTML 内容
     */
    private String wrapWithBetterStyle(String htmlContent, String fileName) {
        // 如果已经是完整的 HTML 文档，直接返回
        if (htmlContent.contains("<!DOCTYPE") || htmlContent.contains("<html")) {
            return htmlContent;
        }
        
        StringBuilder wrapped = new StringBuilder();
        wrapped.append("<!DOCTYPE html>\n");
        wrapped.append("<html lang='zh-CN'>\n");
        wrapped.append("<head>\n");
        wrapped.append("    <meta charset='UTF-8'>\n");
        wrapped.append("    <meta name='viewport' content='width=device-width, initial-scale=1.0'>\n");
        wrapped.append("    <title>").append(escapeHtml(fileName)).append("</title>\n");
        wrapped.append("    <style>\n");
        wrapped.append("        * { margin: 0; padding: 0; box-sizing: border-box; }\n");
        wrapped.append("        body {\n");
        wrapped.append("            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Microsoft YaHei', Arial, sans-serif;\n");
        wrapped.append("            line-height: 1.8;\n");
        wrapped.append("            color: #333;\n");
        wrapped.append("            background: #f5f7fa;\n");
        wrapped.append("            padding: 20px;\n");
        wrapped.append("        }\n");
        wrapped.append("        .document-container {\n");
        wrapped.append("            max-width: 1200px;\n");
        wrapped.append("            margin: 0 auto;\n");
        wrapped.append("            background: white;\n");
        wrapped.append("            padding: 40px;\n");
        wrapped.append("            border-radius: 12px;\n");
        wrapped.append("            box-shadow: 0 2px 12px rgba(0,0,0,0.08);\n");
        wrapped.append("        }\n");
        wrapped.append("        h1, h2, h3, h4, h5, h6 {\n");
        wrapped.append("            margin: 24px 0 16px 0;\n");
        wrapped.append("            color: #1a1a1a;\n");
        wrapped.append("            font-weight: 600;\n");
        wrapped.append("            line-height: 1.4;\n");
        wrapped.append("        }\n");
        wrapped.append("        h1 { font-size: 28px; border-bottom: 2px solid #e8e8e8; padding-bottom: 12px; }\n");
        wrapped.append("        h2 { font-size: 24px; }\n");
        wrapped.append("        h3 { font-size: 20px; }\n");
        wrapped.append("        p { margin: 12px 0; text-align: justify; }\n");
        wrapped.append("        table {\n");
        wrapped.append("            width: 100%;\n");
        wrapped.append("            border-collapse: collapse;\n");
        wrapped.append("            margin: 20px 0;\n");
        wrapped.append("            background: white;\n");
        wrapped.append("            box-shadow: 0 1px 3px rgba(0,0,0,0.1);\n");
        wrapped.append("        }\n");
        wrapped.append("        th, td {\n");
        wrapped.append("            border: 1px solid #e8e8e8;\n");
        wrapped.append("            padding: 12px 16px;\n");
        wrapped.append("            text-align: left;\n");
        wrapped.append("        }\n");
        wrapped.append("        th {\n");
        wrapped.append("            background: linear-gradient(to bottom, #f8f9fa, #f0f1f2);\n");
        wrapped.append("            font-weight: 600;\n");
        wrapped.append("            color: #1a1a1a;\n");
        wrapped.append("        }\n");
        wrapped.append("        tr:hover { background-color: #f8f9fa; }\n");
        wrapped.append("        img {\n");
        wrapped.append("            max-width: 100%;\n");
        wrapped.append("            height: auto;\n");
        wrapped.append("            display: block;\n");
        wrapped.append("            margin: 16px 0;\n");
        wrapped.append("            border-radius: 8px;\n");
        wrapped.append("        }\n");
        wrapped.append("        ul, ol { margin: 12px 0; padding-left: 24px; }\n");
        wrapped.append("        li { margin: 6px 0; }\n");
        wrapped.append("        a { color: #1890ff; text-decoration: none; }\n");
        wrapped.append("        a:hover { text-decoration: underline; }\n");
        wrapped.append("        strong, b { font-weight: 600; }\n");
        wrapped.append("        em, i { font-style: italic; }\n");
        wrapped.append("    </style>\n");
        wrapped.append("</head>\n");
        wrapped.append("<body>\n");
        wrapped.append("    <div class='document-container'>\n");
        wrapped.append(htmlContent);
        wrapped.append("    </div>\n");
        wrapped.append("</body>\n");
        wrapped.append("</html>");
        
        return wrapped.toString();
    }

    /**
     * HTML 转义
     */
    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
}
