package com.example.taskapp;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** ボード（列と、その中のカード）の読み取りと、列の追加・改名・削除・並び替え条件の変更。 */
@Service
@Transactional(readOnly = true)
public class BoardService {
    /** 画面に出す列と、その中のカード。 */
    public record ColumnView(Long id, String name, String sortKey, List<CardResponse> cards) {}

    private final BoardColumnRepository columns;
    private final CardService cardService;

    public BoardService(BoardColumnRepository columns, CardService cardService) {
        this.columns = columns;
        this.cardService = cardService;
    }

    /** 画面に出す全データ（列と、その中のカード）。 */
    public List<ColumnView> board() {
        Map<String, String> names = cardService.labels();
        return columns.findAllByOrderBySortOrderAsc().stream()
            .map(c -> new ColumnView(c.getId(), c.getName(), c.getSortKey(), cardService.inColumn(c.getId(), names)))
            .toList();
    }

    /** 列を右端に追加する。 */
    @Transactional
    public ColumnView addColumn(String name) {
        String checked = columnName(name);
        int next = columns.findAllByOrderBySortOrderAsc().stream()
            .mapToInt(BoardColumn::getSortOrder).max().orElse(0) + 1;
        BoardColumn c = columns.save(new BoardColumn(checked, next));
        return new ColumnView(c.getId(), c.getName(), c.getSortKey(), List.of());
    }

    /** 列の並び替え条件を変える。条件があれば、すぐに並び替える。null はフリー（今の順番のまま）。 */
    @Transactional
    public void sortColumn(Long id, String sortKey) {
        BoardColumn column = findColumn(id);
        if (sortKey != null && !CardService.isSortKey(sortKey)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "並び替え条件が正しくありません");
        }
        column.setSortKey(sortKey);
        cardService.applySort(id);
    }

    @Transactional
    public void renameColumn(Long id, String name) {
        BoardColumn column = findColumn(id);
        column.setName(columnName(name));
        columns.save(column);
    }

    /** 列を、中のカードごと削除する。最後の1列は残す。 */
    @Transactional
    public void deleteColumn(Long id) {
        BoardColumn column = findColumn(id);
        if (columns.count() <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "最後の列は削除できません");
        }
        cardService.deleteInColumn(id);
        columns.delete(column);
    }

    private static String columnName(String value) {
        String name = value == null ? "" : value.trim();
        if (name.isEmpty() || name.length() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "列名は1〜50文字で入力してください");
        }
        return name;
    }

    private BoardColumn findColumn(Long id) {
        return columns.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "列が見つかりません"));
    }
}
