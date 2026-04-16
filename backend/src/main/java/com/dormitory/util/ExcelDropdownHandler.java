package com.dormitory.util;

import com.alibaba.excel.write.handler.SheetWriteHandler;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.holder.WriteWorkbookHolder;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddressList;

import java.util.List;

/**
 * Excel 下拉选择处理器，为指定列添加数据验证
 */
public class ExcelDropdownHandler implements SheetWriteHandler {

    private final int colIndex;
    private final String[] options;
    private final int maxRows;

    /**
     * @param colIndex 列索引（0-based）
     * @param options  下拉选项
     * @param maxRows  应用下拉的最大行数（不含表头）
     */
    public ExcelDropdownHandler(int colIndex, List<String> options, int maxRows) {
        this.colIndex = colIndex;
        this.options = options != null && !options.isEmpty()
                ? options.toArray(new String[0])
                : new String[]{"（暂无数据）"};
        this.maxRows = Math.max(maxRows, 100);
    }

    public ExcelDropdownHandler(int colIndex, String[] options, int maxRows) {
        this.colIndex = colIndex;
        this.options = options != null && options.length > 0 ? options : new String[]{"（暂无数据）"};
        this.maxRows = Math.max(maxRows, 100);
    }

    @Override
    public void afterSheetCreate(WriteWorkbookHolder writeWorkbookHolder, WriteSheetHolder writeSheetHolder) {
        Sheet sheet = writeSheetHolder.getSheet();
        DataValidationHelper helper = sheet.getDataValidationHelper();
        DataValidationConstraint constraint = helper.createExplicitListConstraint(options);
        CellRangeAddressList range = new CellRangeAddressList(1, maxRows, colIndex, colIndex);
        DataValidation validation = helper.createValidation(constraint, range);
        validation.setSuppressDropDownArrow(true);
        validation.setShowErrorBox(true);
        sheet.addValidationData(validation);
    }
}
