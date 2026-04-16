package com.dormitory.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ImportResultDTO {
    private int totalRows;
    private int successCount;
    private int skipCount;
    private int failCount;
    private List<String> skipReasons = new ArrayList<>();
    private List<String> failReasons = new ArrayList<>();

    public void addSkipReason(String reason) {
        this.skipReasons.add(reason);
        this.skipCount++;
    }

    public void addFailReason(String reason) {
        this.failReasons.add(reason);
    }

    public void addFailReasons(List<String> reasons) {
        if (reasons != null && !reasons.isEmpty()) {
            this.failReasons.addAll(reasons);
            this.failCount++;
        }
    }

    public void incrementFailCount() {
        this.failCount++;
    }

    public boolean hasErrors() {
        return failCount > 0;
    }

    public String getSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("共读取 ").append(totalRows).append(" 条数据，");
        sb.append("成功导入 ").append(successCount).append(" 条");
        if (skipCount > 0) {
            sb.append("，跳过 ").append(skipCount).append(" 条");
        }
        if (failCount > 0) {
            sb.append("，失败 ").append(failCount).append(" 条");
        }
        return sb.toString();
    }
}
