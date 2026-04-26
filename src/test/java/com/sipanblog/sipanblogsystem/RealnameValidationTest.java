package com.sipanblog.sipanblogsystem;

import org.junit.jupiter.api.Test;
import java.util.regex.Pattern;

/**
 * 实名认证数据校验测试
 */
public class RealnameValidationTest {

    // 修复后的身份证号正则表达式
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("^[1-9]\\d{5}(18|19|20)\\d{2}((0[1-9])|(1[0-2]))(([0-2][1-9])|10|20|30|31)\\d{3}[0-9Xx]$");
    
    // 修复后的手机号正则表达式
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    /**
     * 测试身份证号校验
     */
    @Test
    public void testIdCardValidation() {
        // 有效的身份证号
        String[] validIdCards = {
            "110101199003077777",
            "110101200001011234",
            "11010119851212123X"
        };
        
        System.out.println("=== 测试有效的身份证号 ===");
        for (String idCard : validIdCards) {
            boolean matches = ID_CARD_PATTERN.matcher(idCard).matches();
            System.out.println(idCard + " -> " + (matches ? "✓ 有效" : "✗ 无效"));
        }
        
        // 无效的身份证号
        String[] invalidIdCards = {
            "11010119900307777",  // 位数不对
            "110101200013011234", // 月份错误
            "110101200001321234", // 日期错误
            "010101199003077777"  // 开头不能为 0
        };
        
        System.out.println("\n=== 测试无效的身份证号 ===");
        for (String idCard : invalidIdCards) {
            boolean matches = ID_CARD_PATTERN.matcher(idCard).matches();
            System.out.println(idCard + " -> " + (matches ? "✗ 应该无效" : "✓ 正确识别为无效"));
        }
    }
    
    /**
     * 测试手机号校验
     */
    @Test
    public void testPhoneValidation() {
        // 有效的手机号
        String[] validPhones = {
            "13800138000",
            "19876543210",
            "15012345678"
        };
        
        System.out.println("\n=== 测试有效的手机号 ===");
        for (String phone : validPhones) {
            boolean matches = PHONE_PATTERN.matcher(phone).matches();
            System.out.println(phone + " -> " + (matches ? "✓ 有效" : "✗ 无效"));
        }
        
        // 无效的手机号
        String[] invalidPhones = {
            "12345678901",  // 第二位不能是 2
            "1380013800",   // 位数不对
            "23800138000"   // 开头必须是 1
        };
        
        System.out.println("\n=== 测试无效的手机号 ===");
        for (String phone : invalidPhones) {
            boolean matches = PHONE_PATTERN.matcher(phone).matches();
            System.out.println(phone + " -> " + (matches ? "✗ 应该无效" : "✓ 正确识别为无效"));
        }
    }
}
