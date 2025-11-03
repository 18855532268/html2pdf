package com.pixar.html2pdf;


import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BatchPdfExample {
    public static void main(String[] args) {
        // 准备批量任务
        List<ChromePdfGenerator.PdfTask> tasks = new ArrayList<>();

        // 示例 URL 列表（替换为你的实际 URL）
        String[] urls = {
            "http://172.16.2.4/ibsen-ningxiayikeda/#/print?code=CARE_DOCUMENT&ivid=531917861&wardCode=10023&sort=1&id=531917861CARE_DOCUMENT2025-09-02&recordCode=&timePoint=2025-09-02&ts=1761813504740&docIVID=531917861",
            "http://172.16.2.4/ibsen-ningxiayikeda/#/print?code=CARE_DOCUMENT&ivid=531917861&wardCode=10023&sort=1&id=531917861CARE_DOCUMENT2025-09-03&recordCode=&timePoint=2025-09-03&ts=1761813504740&docIVID=531917861",
            "http://172.16.2.4/ibsen-ningxiayikeda/#/print?code=CARE_DOCUMENT&ivid=531917861&wardCode=10023&sort=1&id=531917861CARE_DOCUMENT2025-09-04&recordCode=&timePoint=2025-09-04&ts=1761813504740&docIVID=531917861"
        };

        // 创建任务列表
        for (int i = 0; i < urls.length; i++) {
            String url = urls[i];
            String outputPath = "D:\\pdf\\" + UUID.randomUUID() + ".pdf";
            
            ChromePdfGenerator.PdfTask task = new ChromePdfGenerator.PdfTask(url, outputPath)
                    .setOptions(ChromePdfGenerator.PdfOptions.a4Landscape());
            
            tasks.add(task);
        }

        // 方式1：串行执行（逐个生成）
        System.out.println("=== 串行批量生成 ===");
        ChromePdfGenerator.BatchResult result1 = ChromePdfGenerator.generatePdfBatch(tasks, 1);
        result1.printReport();
        // 方式2：并行执行（4个线程同时生成）
        System.out.println("\n=== 并行批量生成（4线程） ===");
        ChromePdfGenerator.BatchResult result2 = ChromePdfGenerator.generatePdfBatch(tasks, 4);
        result2.printReport();
//        // 方式3：混合配置批量生成
//        List<ChromePdfGenerator.PdfTask> mixedTasks = new ArrayList<>();
//
//        // 添加横向 PDF 任务
//        mixedTasks.add(new ChromePdfGenerator.PdfTask(
//                urls[0],
//                "landscape.pdf"
//        ).setOptions(ChromePdfGenerator.PdfOptions.a4Landscape()));
//
//        // 添加纵向 PDF 任务
//        mixedTasks.add(new ChromePdfGenerator.PdfTask(
//                urls[1],
//                "portrait.pdf"
//        ).setOptions(ChromePdfGenerator.PdfOptions.a4Portrait()));
//
//        // 添加自定义边距任务
//        mixedTasks.add(new ChromePdfGenerator.PdfTask(
//                urls[2],
//                "custom_margin.pdf"
//        ).setOptions(ChromePdfGenerator.PdfOptions.builder()
//                .margins(1.0)  // 1英寸边距
//                .waitTime(15000)  // 等待15秒
//                .build()));
//
//        System.out.println("\n=== 混合配置批量生成 ===");
//        ChromePdfGenerator.BatchResult result3 = ChromePdfGenerator.generatePdfBatch(mixedTasks, 2);
//        result3.printReport();
    }
}
