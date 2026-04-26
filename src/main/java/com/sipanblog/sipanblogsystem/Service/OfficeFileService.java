package com.sipanblog.sipanblogsystem.Service;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.converter.WordToHtmlConverter;
import org.apache.poi.hwpf.usermodel.PictureType;
import org.apache.poi.xwpf.usermodel.*;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hslf.usermodel.HSLFSlideShow;
import org.apache.poi.hslf.usermodel.HSLFSlide;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.*;
import java.util.Base64;
import java.util.Iterator;

/**
 * Office 文件转换服务
 * 将 Word、Excel、PPT 文件转换为 HTML，实现在线预览（无需联网）
 */
@Service
public class OfficeFileService {

    /**
     * 将 Word 文档转换为 HTML
     */
    public String convertWordToHtml(InputStream inputStream, String fileName) throws Exception {
        String extension = getFileExtension(fileName);
        
        if ("docx".equalsIgnoreCase(extension)) {
            return convertDocxToHtml(inputStream);
        } else if ("doc".equalsIgnoreCase(extension)) {
            return convertDocToHtml(inputStream);
        } else {
            throw new IllegalArgumentException("不支持的 Word 文件格式: " + extension);
        }
    }

    /**
     * 转换 DOCX 格式
     */
    private String convertDocxToHtml(InputStream inputStream) throws Exception {
        XWPFDocument document = new XWPFDocument(inputStream);
        StringBuilder html = new StringBuilder();
        
        html.append("<div style='font-family: Arial, sans-serif; padding: 20px; line-height: 1.6;'>");
        
        // 遍历所有段落
        for (XWPFParagraph paragraph : document.getParagraphs()) {
            String alignment = getAlignment(paragraph.getAlignment());
            html.append("<p style='text-align: ").append(alignment).append("; margin: 10px 0;'>");
            
            // 处理段落中的文本
            for (XWPFRun run : paragraph.getRuns()) {
                String text = run.getText(0);
                if (text != null && !text.isEmpty()) {
                    html.append("<span style='");
                    
                    // 字体样式
                    if (run.isBold()) html.append("font-weight: bold;");
                    if (run.isItalic()) html.append("font-style: italic;");
                    if (run.getFontSize() > 0) html.append("font-size: ").append(run.getFontSize()).append("pt;");
                    if (run.getColor() != null) html.append("color: #").append(run.getColor()).append(";");
                    
                    html.append("'>").append(escapeHtml(text)).append("</span>");
                }
            }
            
            html.append("</p>");
        }
        
        // 处理表格
        for (XWPFTable table : document.getTables()) {
            html.append("<table border='1' cellpadding='8' cellspacing='0' style='border-collapse: collapse; margin: 15px 0; width: 100%;'>");
            
            for (XWPFTableRow row : table.getRows()) {
                html.append("<tr>");
                for (XWPFTableCell cell : row.getTableCells()) {
                    html.append("<td style='padding: 8px; border: 1px solid #ddd;'>");
                    html.append(escapeHtml(cell.getText()));
                    html.append("</td>");
                }
                html.append("</tr>");
            }
            
            html.append("</table>");
        }
        
        html.append("</div>");
        document.close();
        
        return html.toString();
    }

    /**
     * 转换 DOC 格式（旧版 Word）
     */
    private String convertDocToHtml(InputStream inputStream) throws Exception {
        HWPFDocument document = new HWPFDocument(inputStream);
        Document newDocument = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        
        WordToHtmlConverter wordToHtmlConverter = new WordToHtmlConverter(newDocument);
        wordToHtmlConverter.processDocument(document);
        
        StringWriter writer = new StringWriter();
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.METHOD, "html");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        
        transformer.transform(
            new DOMSource(wordToHtmlConverter.getDocument()),
            new StreamResult(writer)
        );
        
        document.close();
        return writer.toString();
    }

    /**
     * 将 Excel 文件转换为 HTML
     */
    public String convertExcelToHtml(InputStream inputStream, String fileName) throws Exception {
        String extension = getFileExtension(fileName);
        Workbook workbook;
        
        if ("xlsx".equalsIgnoreCase(extension)) {
            workbook = new XSSFWorkbook(inputStream);
        } else if ("xls".equalsIgnoreCase(extension)) {
            workbook = new HSSFWorkbook(inputStream);
        } else {
            throw new IllegalArgumentException("不支持的 Excel 文件格式: " + extension);
        }
        
        StringBuilder html = new StringBuilder();
        html.append("<div style='font-family: Arial, sans-serif; padding: 20px; overflow-x: auto;'>");
        
        int sheetCount = workbook.getNumberOfSheets();
        for (int i = 0; i < sheetCount; i++) {
            Sheet sheet = workbook.getSheetAt(i);
            
            // 添加 Sheet 标题
            html.append("<h2 style='margin: 20px 0 10px 0; color: #333;'>")
                .append(escapeHtml(sheet.getSheetName()))
                .append("</h2>");
            
            html.append("<table border='1' cellpadding='8' cellspacing='0' style='border-collapse: collapse; margin-bottom: 30px; width: 100%; min-width: 600px;'>");
            
            Iterator<Row> rowIterator = sheet.iterator();
            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();
                html.append("<tr>");
                
                Iterator<Cell> cellIterator = row.cellIterator();
                while (cellIterator.hasNext()) {
                    Cell cell = cellIterator.next();
                    String cellValue = getCellValue(cell);
                    
                    // 第一行作为表头
                    String tag = row.getRowNum() == 0 ? "th" : "td";
                    String style = row.getRowNum() == 0 
                        ? "background-color: #f5f5f5; font-weight: bold; padding: 10px; border: 1px solid #ddd;'"
                        : "padding: 8px; border: 1px solid #ddd;'";
                    
                    html.append("<").append(tag).append(" style='").append(style);
                    html.append(escapeHtml(cellValue));
                    html.append("</").append(tag).append(">");
                }
                
                html.append("</tr>");
            }
            
            html.append("</table>");
        }
        
        html.append("</div>");
        workbook.close();
        
        return html.toString();
    }

    /**
     * 将 PowerPoint 文件转换为 HTML
     */
    public String convertPptToHtml(InputStream inputStream, String fileName) throws Exception {
        String extension = getFileExtension(fileName);
        StringBuilder html = new StringBuilder();
        html.append("<div style='font-family: Arial, sans-serif; padding: 20px;'>");
        
        if ("pptx".equalsIgnoreCase(extension)) {
            XMLSlideShow pptx = new XMLSlideShow(inputStream);
            int slideNumber = 1;
            
            for (XSLFSlide slide : pptx.getSlides()) {
                html.append("<div style='margin-bottom: 40px; border: 1px solid #ddd; padding: 20px; border-radius: 8px; background: #fff;'>");
                html.append("<h3 style='margin: 0 0 15px 0; color: #667eea;'>幻灯片 ").append(slideNumber++).append("</h3>");
                
                // 提取幻灯片中的文本
                for (var shape : slide.getShapes()) {
                    if (shape instanceof org.apache.poi.xslf.usermodel.XSLFTextShape) {
                        org.apache.poi.xslf.usermodel.XSLFTextShape textShape = 
                            (org.apache.poi.xslf.usermodel.XSLFTextShape) shape;
                        String text = textShape.getText();
                        if (text != null && !text.trim().isEmpty()) {
                            html.append("<p style='margin: 8px 0; line-height: 1.6;'>")
                                .append(escapeHtml(text))
                                .append("</p>");
                        }
                    }
                }
                
                html.append("</div>");
            }
            
            pptx.close();
        } else if ("ppt".equalsIgnoreCase(extension)) {
            HSLFSlideShow ppt = new HSLFSlideShow(inputStream);
            int slideNumber = 1;
            
            for (HSLFSlide slide : ppt.getSlides()) {
                html.append("<div style='margin-bottom: 40px; border: 1px solid #ddd; padding: 20px; border-radius: 8px; background: #fff;'>");
                html.append("<h3 style='margin: 0 0 15px 0; color: #667eea;'>幻灯片 ").append(slideNumber++).append("</h3>");
                
                // 提取幻灯片中的文本
                for (var shape : slide.getShapes()) {
                    if (shape instanceof org.apache.poi.hslf.usermodel.HSLFTextShape) {
                        org.apache.poi.hslf.usermodel.HSLFTextShape textShape = 
                            (org.apache.poi.hslf.usermodel.HSLFTextShape) shape;
                        String text = textShape.getText();
                        if (text != null && !text.trim().isEmpty()) {
                            html.append("<p style='margin: 8px 0; line-height: 1.6;'>")
                                .append(escapeHtml(text))
                                .append("</p>");
                        }
                    }
                }
                
                html.append("</div>");
            }
            
            ppt.close();
        } else {
            throw new IllegalArgumentException("不支持的 PowerPoint 文件格式: " + extension);
        }
        
        html.append("</div>");
        return html.toString();
    }

    /**
     * 获取单元格值
     */
    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    return String.valueOf(cell.getNumericCellValue());
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }

    /**
     * 获取对齐方式
     */
    private String getAlignment(org.apache.poi.xwpf.usermodel.ParagraphAlignment alignment) {
        if (alignment == null) return "left";
        
        switch (alignment) {
            case CENTER: return "center";
            case RIGHT: return "right";
            case BOTH: return "justify";
            default: return "left";
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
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
