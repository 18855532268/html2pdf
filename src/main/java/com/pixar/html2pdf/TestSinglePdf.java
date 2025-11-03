package com.pixar.html2pdf;

public class TestSinglePdf {
    public static void main(String[] args) {
        String url = "http://172.16.2.4/ibsen-ningxiayikeda/#/print?code=CARE_DOCUMENT&ivid=531917861&wardCode=10023&sort=1&id=531917861CARE_DOCUMENT2025-09-02&recordCode=&timePoint=2025-09-02&ts=1761813504740&docIVID=531917861";
        String outputPath = "C:/Users/Administrator/Desktop/test_output.pdf";  // 使用绝对路径
        
        boolean success = ChromePdfGenerator.generatePdf(url, outputPath, 
            ChromePdfGenerator.PdfOptions.a4Landscape());
        
        System.out.println("生成结果：" + (success ? "成功" : "失败"));
    }
}
