package com.pixar.html2pdf;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Chrome Headless PDF 生成工具类（修复版）
 */
public class ChromePdfGenerator {

    // Chrome 可执行文件路径
    private static final String DEFAULT_CHROME_PATH = "C:/Program Files/Google/Chrome/Application/chrome.exe";

    /**
     * 批量生成 PDF - 同步方式
     */
    public static BatchResult generatePdfBatch(List<PdfTask> tasks) {
        return generatePdfBatch(tasks, 1);
    }

    /**
     * 批量生成 PDF - 并行方式
     */
    public static BatchResult generatePdfBatch(List<PdfTask> tasks, int threadCount) {
        BatchResult result = new BatchResult();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        System.out.println("🚀 开始批量生成 PDF，任务总数：" + tasks.size() + "，线程数：" + threadCount);

        if (threadCount <= 1) {
            // 串行执行
            for (int i = 0; i < tasks.size(); i++) {
                PdfTask task = tasks.get(i);
                System.out.println("📄 处理任务 " + (i + 1) + "/" + tasks.size() + "：" + task.getOutputPath());

                boolean success = generatePdf(task.getChromePath(), task.getUrl(), task.getOutputPath(), task.getOptions());
                if (success) {
                    successCount.incrementAndGet();
                    result.addSuccess(task);
                } else {
                    failCount.incrementAndGet();
                    result.addFailure(task);
                }
            }
        } else {
            // 并行执行
            ExecutorService executor = Executors.newFixedThreadPool(threadCount);
            List<Future<PdfTaskResult>> futures = new ArrayList<>();

            for (PdfTask task : tasks) {
                Future<PdfTaskResult> future = executor.submit(() -> {
                    boolean success = generatePdf(task.getChromePath(), task.getUrl(), task.getOutputPath(), task.getOptions());
                    return new PdfTaskResult(task, success);
                });
                futures.add(future);
            }

            for (Future<PdfTaskResult> future : futures) {
                try {
                    PdfTaskResult taskResult = future.get();
                    if (taskResult.isSuccess()) {
                        successCount.incrementAndGet();
                        result.addSuccess(taskResult.getTask());
                    } else {
                        failCount.incrementAndGet();
                        result.addFailure(taskResult.getTask());
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                    System.err.println("❌ 任务执行异常：" + e.getMessage());
                }
            }

            executor.shutdown();
        }

        result.setSuccessCount(successCount.get());
        result.setFailCount(failCount.get());

        System.out.println("✅ 批量生成完成！成功：" + successCount.get() + "，失败：" + failCount.get());
        return result;
    }

    /**
     * 单个 PDF 生成（修复版文件检查逻辑）
     */
    public static boolean generatePdf(String url, String outputPath) {
        return generatePdf(url, outputPath, PdfOptions.getDefault());
    }

    public static boolean generatePdf(String url, String outputPath, PdfOptions options) {
        return generatePdf(DEFAULT_CHROME_PATH, url, outputPath, options);
    }

    public static boolean generatePdf(String chromePath, String url, String outputPath, PdfOptions options) {
        try {
            // 规范化输出路径
            File outputFile = new File(outputPath).getAbsoluteFile();
            String absoluteOutputPath = outputFile.getAbsolutePath();

            List<String> command = buildCommand(chromePath, url, absoluteOutputPath, options);

            System.out.println("🔍 执行命令：" + String.join(" ", command));

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            // 读取输出
            StringBuilder output = new StringBuilder();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
                // 打印关键信息
                if (line.contains("bytes written") || line.contains("Error")) {
                    System.out.println("📄 " + line);
                }
            }

            int exitCode = process.waitFor();
            System.out.println("🏁 Chrome 退出码：" + exitCode);

            // 等待文件写入完成（重要！）
            Thread.sleep(1000);

            // 检查文件（使用绝对路径）
            File pdfFile = new File(absoluteOutputPath);
            System.out.println("📂 检查文件路径：" + pdfFile.getAbsolutePath());
            System.out.println("📊 文件是否存在：" + pdfFile.exists());

            if (pdfFile.exists()) {
                long fileSize = pdfFile.length();
                System.out.println("📏 文件大小：" + fileSize + " 字节");
                if (fileSize > 0) {
                    System.out.println("✅ PDF 生成成功：" + pdfFile.getAbsolutePath());
                    return true;
                } else {
                    System.err.println("❌ PDF 文件为空：" + pdfFile.getAbsolutePath());
                    return false;
                }
            } else {
                System.err.println("❌ PDF 文件未生成：" + pdfFile.getAbsolutePath());
                System.err.println("📝 Chrome 输出：\n" + output.toString());
                return false;
            }

        } catch (Exception e) {
            System.err.println("❌ 生成 PDF 失败：" + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private static List<String> buildCommand(String chromePath, String url, String outputPath, PdfOptions options) {
        List<String> command = new ArrayList<>();

        command.add(chromePath);
        command.add("--headless=new");
//        command.add("--disable-gpu");
        command.add("--run-all-compositor-stages-before-draw");
        command.add("--virtual-time-budget=" + options.getWaitTime());
        command.add("--no-sandbox");
        command.add("--disable-background-networking");
        command.add("--disable-default-apps");
        command.add("--disable-extensions");
        command.add("--disable-sync");
        command.add("--no-first-run");
        command.add("--no-default-browser-check");
        command.add("--print-to-pdf=" + outputPath);  // 保持原始路径
        command.add("--no-pdf-header-footer");

        if (options.isLandscape()) {
            command.add("--landscape");
        }

        command.add("--margin-top=" + options.getMarginTop());
        command.add("--margin-bottom=" + options.getMarginBottom());
        command.add("--margin-left=" + options.getMarginLeft());
        command.add("--margin-right=" + options.getMarginRight());
        command.add("--paper-width=" + options.getPaperWidth());
        command.add("--paper-height=" + options.getPaperHeight());
        command.add(url);

        return command;
    }

    // ==================== 数据类 ====================

    /**
     * PDF 生成任务
     */
    public static class PdfTask {
        private String chromePath = DEFAULT_CHROME_PATH;
        private String url;
        private String outputPath;
        private PdfOptions options = PdfOptions.getDefault();

        public PdfTask(String url, String outputPath) {
            this.url = url;
            this.outputPath = outputPath;
        }

        public PdfTask(String chromePath, String url, String outputPath, PdfOptions options) {
            this.chromePath = chromePath;
            this.url = url;
            this.outputPath = outputPath;
            this.options = options;
        }

        // Getters
        public String getChromePath() { return chromePath; }
        public String getUrl() { return url; }
        public String getOutputPath() { return outputPath; }
        public PdfOptions getOptions() { return options; }

        // Setters
        public PdfTask setChromePath(String chromePath) {
            this.chromePath = chromePath;
            return this;
        }

        public PdfTask setOptions(PdfOptions options) {
            this.options = options;
            return this;
        }
    }

    /**
     * 批量生成结果
     */
    public static class BatchResult {
        private List<PdfTask> successTasks = new ArrayList<>();
        private List<PdfTask> failedTasks = new ArrayList<>();
        private int successCount = 0;
        private int failCount = 0;

        public void addSuccess(PdfTask task) {
            successTasks.add(task);
        }

        public void addFailure(PdfTask task) {
            failedTasks.add(task);
        }

        // Getters
        public List<PdfTask> getSuccessTasks() { return successTasks; }
        public List<PdfTask> getFailedTasks() { return failedTasks; }
        public int getSuccessCount() { return successCount; }
        public int getFailCount() { return failCount; }
        public int getTotalCount() { return successCount + failCount; }

        void setSuccessCount(int successCount) { this.successCount = successCount; }
        void setFailCount(int failCount) { this.failCount = failCount; }

        /**
         * 打印详细结果
         */
        public void printReport() {
            System.out.println("\n📊 批量生成报告：");
            System.out.println("   总任务数：" + getTotalCount());
            System.out.println("   成功：" + getSuccessCount());
            System.out.println("   失败：" + getFailCount());

            if (!failedTasks.isEmpty()) {
                System.out.println("\n❌ 失败任务列表：");
                for (int i = 0; i < failedTasks.size(); i++) {
                    PdfTask task = failedTasks.get(i);
                    System.out.println("   " + (i + 1) + ". " + task.getOutputPath());
                }
            }
        }
    }

    /**
     * 任务执行结果（内部使用）
     */
    private static class PdfTaskResult {
        private PdfTask task;
        private boolean success;

        public PdfTaskResult(PdfTask task, boolean success) {
            this.task = task;
            this.success = success;
        }

        public PdfTask getTask() { return task; }
        public boolean isSuccess() { return success; }
    }

    /**
     * PDF 选项类
     */
    public static class PdfOptions {
        private boolean landscape = false;
        private double marginTop = 0.4;
        private double marginBottom = 0.4;
        private double marginLeft = 0.4;
        private double marginRight = 0.4;
        private double paperWidth = 8.27;
        private double paperHeight = 11.69;
        private int waitTime = 15000;  // 增加等待时间

        private PdfOptions() {}

        public static PdfOptions getDefault() { return new PdfOptions(); }
        public static PdfOptions a4Portrait() { return new PdfOptions(); }

        public static PdfOptions a4Landscape() {
            PdfOptions options = new PdfOptions();
            options.landscape = true;
            options.paperWidth = 11.69;
            options.paperHeight = 8.27;
            return options;
        }

        public static PdfOptions letterPortrait() {
            PdfOptions options = new PdfOptions();
            options.paperWidth = 8.5;
            options.paperHeight = 11.0;
            return options;
        }

        public static PdfOptions letterLandscape() {
            PdfOptions options = new PdfOptions();
            options.landscape = true;
            options.paperWidth = 11.0;
            options.paperHeight = 8.5;
            return options;
        }

        public static class Builder {
            private PdfOptions options = new PdfOptions();

            public Builder landscape(boolean landscape) {
                options.landscape = landscape;
                return this;
            }

            public Builder margins(double all) {
                return margins(all, all, all, all);
            }

            public Builder margins(double top, double bottom, double left, double right) {
                options.marginTop = top;
                options.marginBottom = bottom;
                options.marginLeft = left;
                options.marginRight = right;
                return this;
            }

            public Builder paperSize(double width, double height) {
                options.paperWidth = width;
                options.paperHeight = height;
                return this;
            }

            public Builder waitTime(int milliseconds) {
                options.waitTime = milliseconds;
                return this;
            }

            public PdfOptions build() { return options; }
        }

        public static Builder builder() { return new Builder(); }

        // Getters
        public boolean isLandscape() { return landscape; }
        public double getMarginTop() { return marginTop; }
        public double getMarginBottom() { return marginBottom; }
        public double getMarginLeft() { return marginLeft; }
        public double getMarginRight() { return marginRight; }
        public double getPaperWidth() { return paperWidth; }
        public double getPaperHeight() { return paperHeight; }
        public int getWaitTime() { return waitTime; }
    }
}
