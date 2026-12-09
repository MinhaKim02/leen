package com.leen.poc.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 후보 목록을 엑셀로. 회의에서 바로 띄우거나 팀에 공유할 수 있게 한 줄에 한 명, 메모와 채널 주소까지 넣는다.
 */
@Component
public class ShortlistExcel {

    private static final Map<String, String> STATUS = Map.of("SAVED", "검토 중", "CONTACTED", "연락함",
            "NEGOTIATING", "조건 확인 중", "CONFIRMED", "확정", "DROPPED", "제외");
    private static final String[] HEAD = {"우선순위", "이름", "국가", "구독자", "평균 조회수", "추정 단가(만 원)", "주력 분야",
            "점수", "분야", "국가", "예산", "K-뷰티 이력", "보너스", "상태", "추천 이유", "메모", "유튜브", "인스타그램", "틱톡"};

    public byte[] write(ShortlistService.CampaignView c) throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sh = wb.createSheet("후보 목록");
            CellStyle bold = wb.createCellStyle();
            Font f = wb.createFont();
            f.setBold(true);
            bold.setFont(f);
            CellStyle wrap = wb.createCellStyle();
            wrap.setWrapText(true);
            wrap.setVerticalAlignment(VerticalAlignment.TOP);

            Row t = sh.createRow(0);
            t.createCell(0).setCellValue("캠페인: " + c.title());
            t.getCell(0).setCellStyle(bold);
            Row h = sh.createRow(2);
            for (int i = 0; i < HEAD.length; i++) {
                h.createCell(i).setCellValue(HEAD[i]);
                h.getCell(i).setCellStyle(bold);
            }
            int r = 3;
            for (var it : c.items()) {
                Row row = sh.createRow(r++);
                int k = 0;
                row.createCell(k++).setCellValue("★".repeat(it.priority()));
                row.createCell(k++).setCellValue(it.name());
                row.createCell(k++).setCellValue(it.country() == null ? "" : it.country());
                row.createCell(k++).setCellValue(it.followers());
                row.createCell(k++).setCellValue(it.medianViews());
                row.createCell(k++).setCellValue(it.price() / 10.0);
                row.createCell(k++).setCellValue(it.mainTopic());
                row.createCell(k++).setCellValue(it.score());
                for (var p : it.parts()) row.createCell(k++).setCellValue(p.score() + " / " + p.max());
                row.createCell(k++).setCellValue(STATUS.getOrDefault(it.status().name(), it.status().name()));
                Cell reasons = row.createCell(k++);
                reasons.setCellValue(String.join("\n", it.reasons()));
                reasons.setCellStyle(wrap);
                Cell memo = row.createCell(k++);
                memo.setCellValue(it.notes().stream().map(n -> "- " + n.body()).collect(Collectors.joining("\n")));
                memo.setCellStyle(wrap);
                row.createCell(k++).setCellValue(link(it.links(), "YouTube"));
                row.createCell(k++).setCellValue(link(it.links(), "Instagram"));
                row.createCell(k).setCellValue(link(it.links(), "TikTok"));
            }
            int[] widths = {8, 22, 8, 12, 12, 14, 10, 6, 8, 8, 8, 10, 8, 12, 48, 36, 40, 34, 30};
            for (int i = 0; i < widths.length; i++) sh.setColumnWidth(i, widths[i] * 256);
            sh.createFreezePane(2, 3);
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static String link(List<com.leen.poc.dto.Recommendation.Link> links, String platform) {
        return links.stream().filter(l -> l.platform().equals(platform)).map(l -> l.url()).findFirst().orElse("");
    }
}
