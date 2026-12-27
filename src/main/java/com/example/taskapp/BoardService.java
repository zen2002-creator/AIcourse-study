package com.example.taskapp;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        Map<Long, List<CardResponse>> cards = cardService.byColumn();
        return columns.findAllByOrderBySortOrderAsc().stream()
            .map(c -> new ColumnView(c.getId(), c.getName(), c.getSortKey(), cards.getOrDefault(c.getId(), List.of())))
            .toList();
    }

    /** 列を右端に追加する。 */
    @Transactional
    public ColumnView addColumn(String name) {
        int next = columns.findAllByOrderBySortOrderAsc().stream()
            .mapToInt(BoardColumn::getSortOrder).max().orElse(0) + 1;
        BoardColumn c = columns.save(new BoardColumn(name, next));
        return new ColumnView(c.getId(), c.getName(), c.getSortKey(), List.of());
    }

    /** 列の並び替え条件を変える。条件があれば、すぐに並び替える。null はフリー（今の順番のまま）。 */
    @Transactional
    public void sortColumn(Long id, String sortKey) {
        BoardColumn column = findColumn(id);
        if (sortKey != null && SortKey.from(sortKey).isEmpty()) {
            throw new InvalidRequestException("並び替え条件が正しくありません");
        }
        column.setSortKey(sortKey);
        cardService.applySort(id);
    }

    @Transactional
    public void renameColumn(Long id, String name) {
        findColumn(id).setName(name);
    }

    /** 列を、中のカードごと削除する。最後の1列は残す。 */
    @Transactional
    public void deleteColumn(Long id) {
        BoardColumn column = findColumn(id);
        if (columns.count() <= 1) {
            throw new InvalidRequestException("最後の列は削除できません");
        }
        cardService.deleteInColumn(id);
        columns.delete(column);
    }

    private BoardColumn findColumn(Long id) {
        return columns.findById(id).orElseThrow(() -> new NotFoundException("列が見つかりません"));
    }
}
