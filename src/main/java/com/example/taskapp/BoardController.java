package com.example.taskapp;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class BoardController {
    record CardDto(Long id, String title, boolean done, LocalDate dueDate, String label, String labelColor, String description, int priority) {}
    record ColumnDto(Long id, String name, String sortKey, List<CardDto> cards) {}
    record SortKey(String sortKey) {}
    record NewCard(Long columnId, String title, LocalDate dueDate, String label, String labelColor, String description, Integer priority) {}
    record MoveCard(Long columnId, int position) {}
    record CardEdit(String title, LocalDate dueDate, String label, String labelColor, String description, Integer priority) {}
    record DoneFlag(boolean done) {}
    record ColumnName(String name) {}

    private static final Set<String> COLORS = Set.of("blue", "green", "purple", "pink", "sky");

    private final BoardColumnRepository columns;
    private final CardRepository cards;
    private final LabelColorRepository labelColors;

    public BoardController(BoardColumnRepository columns, CardRepository cards, LabelColorRepository labelColors) {
        this.columns = columns;
        this.cards = cards;
        this.labelColors = labelColors;
    }

    /** 画面に出す全データ（列と、その中のカード）。 */
    @GetMapping("/board")
    public List<ColumnDto> board() {
        Map<String, String> names = labels();
        return columns.findAllByOrderBySortOrderAsc().stream()
            .map(c -> new ColumnDto(c.getId(), c.getName(), c.getSortKey(),
                cards.findByColumnIdOrderBySortOrderAscIdAsc(c.getId()).stream()
                    .map(card -> toDto(card, names)).toList()))
            .toList();
    }

    /** 名前を登録した色の一覧（色→名前）。 */
    @GetMapping("/labels")
    public Map<String, String> labels() {
        return labelColors.findAll().stream()
            .collect(Collectors.toMap(LabelColor::getColor, LabelColor::getName));
    }

    @PostMapping("/cards")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CardDto add(@RequestBody NewCard req) {
        String title = cardTitle(req.title());
        if (req.columnId() == null || !columns.existsById(req.columnId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "列が存在しません");
        }
        int next = cards.findByColumnIdOrderBySortOrderAscIdAsc(req.columnId()).size();
        Card card = new Card(req.columnId(), title, next);
        card.setDueDate(req.dueDate());
        applyLabel(card, req.labelColor(), req.label());
        card.setDescription(cardDescription(req.description()));
        card.setPriority(cardPriority(req.priority(), card.getPriority()));
        Card saved = cards.save(card);
        applySort(saved.getColumnId());
        return toDto(saved, labels());
    }

    @PutMapping("/cards/{id}")
    @Transactional
    public void editCard(@PathVariable Long id, @RequestBody CardEdit req) {
        Card card = find(id);
        card.setTitle(cardTitle(req.title()));
        card.setDueDate(req.dueDate()); // null なら期限を消去
        applyLabel(card, req.labelColor(), req.label()); // 色も名前も空ならラベルを消去
        card.setPriority(cardPriority(req.priority(), card.getPriority()));
        card.setDescription(cardDescription(req.description())); // 空なら説明文を消去
        cards.save(card);
        applySort(card.getColumnId());
    }

    /** カードを別の列（または同じ列の別の位置）へ移し、移動先の順番を振り直す。 */
    @PutMapping("/cards/{id}/move")
    @Transactional
    public void move(@PathVariable Long id, @RequestBody MoveCard req) {
        Card card = find(id);
        if (req.columnId() == null || !columns.existsById(req.columnId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "列が存在しません");
        }
        Long oldColumn = card.getColumnId();
        List<Card> target = new java.util.ArrayList<>(
            cards.findByColumnIdOrderBySortOrderAscIdAsc(req.columnId()));
        boolean sameColumn = oldColumn.equals(req.columnId());
        // 移動前の位置（別の列から来た場合は -1）
        int oldPos = target.stream().map(Card::getId).toList().indexOf(id);
        target.removeIf(k -> k.getId().equals(id));
        int pos = Math.max(0, Math.min(req.position(), target.size()));
        card.setColumnId(req.columnId());
        target.add(pos, card);
        for (int i = 0; i < target.size(); i++) target.get(i).setSortOrder(i);
        cards.saveAll(target);
        if (!sameColumn) {
            renumber(oldColumn);
            applySort(req.columnId()); // 別の列からの移動は、移動先の条件で位置を決める
        } else if (pos != oldPos) {
            findColumn(req.columnId()).setSortKey(null); // 手動で入れ替えたらフリー
        }
    }

    @PutMapping("/cards/{id}/done")
    public void done(@PathVariable Long id, @RequestBody DoneFlag req) {
        Card card = find(id);
        card.setDone(req.done());
        cards.save(card);
    }

    @DeleteMapping("/cards/{id}")
    @Transactional
    public void delete(@PathVariable Long id) {
        Card card = find(id);
        Long col = card.getColumnId();
        cards.delete(card);
        cards.flush();
        renumber(col);
    }

    /** 列を右端に追加する。 */
    @PostMapping("/columns")
    @ResponseStatus(HttpStatus.CREATED)
    public ColumnDto addColumn(@RequestBody ColumnName req) {
        String name = columnName(req);
        int next = columns.findAllByOrderBySortOrderAsc().stream()
            .mapToInt(BoardColumn::getSortOrder).max().orElse(0) + 1;
        BoardColumn c = columns.save(new BoardColumn(name, next));
        return new ColumnDto(c.getId(), c.getName(), c.getSortKey(), List.of());
    }

    /** 列の並び替え条件を変える。条件があれば、すぐに並び替える。null はフリー（今の順番のまま）。 */
    @PutMapping("/columns/{id}/sort")
    @Transactional
    public void sortColumn(@PathVariable Long id, @RequestBody SortKey req) {
        BoardColumn column = findColumn(id);
        if (req.sortKey() != null && comparator(req.sortKey()) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "並び替え条件が正しくありません");
        }
        column.setSortKey(req.sortKey());
        applySort(id);
    }

    @PutMapping("/columns/{id}")
    public void renameColumn(@PathVariable Long id, @RequestBody ColumnName req) {
        BoardColumn column = findColumn(id);
        column.setName(columnName(req));
        columns.save(column);
    }

    /** 列を、中のカードごと削除する。最後の1列は残す。 */
    @DeleteMapping("/columns/{id}")
    @Transactional
    public void deleteColumn(@PathVariable Long id) {
        BoardColumn column = findColumn(id);
        if (columns.count() <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "最後の列は削除できません");
        }
        cards.deleteAll(cards.findByColumnIdOrderBySortOrderAscIdAsc(id));
        columns.delete(column);
    }

    private static CardDto toDto(Card c, Map<String, String> names) {
        String label = c.getLabelColor() == null ? c.getLabel() : names.get(c.getLabelColor());
        return new CardDto(c.getId(), c.getTitle(), c.isDone(), c.getDueDate(), label, c.getLabelColor(),
            c.getDescription(), c.getPriority());
    }

    private String cardTitle(String value) {
        String title = value == null ? "" : value.trim();
        if (title.isEmpty() || title.length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "タスク名は1〜200文字で入力してください");
        }
        return title;
    }

    private String cardLabel(String value) {
        return optionalText(value, 20, "ラベルは20文字以内で入力してください");
    }

    /**
     * カードのラベルを決める。色があれば、名前の指定はその色の名前の登録・変更になる（同じ色の全カードに反映）。
     * 色なしの文字は、カードに以前からあるラベルをそのまま残す場合だけ受け付ける。
     */
    private void applyLabel(Card card, String color, String value) {
        String name = cardLabel(value);
        if (color == null) {
            if (name != null && !name.equals(card.getLabel())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ラベルは色を選んで付けてください");
            }
        } else if (!COLORS.contains(color)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ラベルの色が正しくありません");
        } else if (name != null) {
            labelColors.save(new LabelColor(color, name));
        } else if (!labelColors.existsById(color)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "新しい色にはラベル名を入力してください");
        }
        card.setLabelColor(color);
        card.setLabel(color == null ? name : null);
    }

    private String cardDescription(String value) {
        return optionalText(value, 200, "説明文は200文字以内で入力してください");
    }

    /** 任意の入力。前後の空白を除き、空なら null。長すぎれば 400。 */
    private String optionalText(String value, int max, String error) {
        String text = value == null ? "" : value.trim();
        if (text.length() > max) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, error);
        }
        return text.isEmpty() ? null : text;
    }

    /** 省略（null）のときは今の値のまま。 */
    private int cardPriority(Integer value, int current) {
        if (value == null) return current;
        if (value < 1 || value > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "優先度は1〜3で指定してください");
        }
        return value;
    }

    private String columnName(ColumnName req) {
        String name = req.name() == null ? "" : req.name().trim();
        if (name.isEmpty() || name.length() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "列名は1〜50文字で入力してください");
        }
        return name;
    }

    private BoardColumn findColumn(Long id) {
        return columns.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "列が見つかりません"));
    }

    private Card find(Long id) {
        return cards.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "カードが見つかりません"));
    }

    /** 並び替え条件の比較方法。知らない条件なら null。 */
    private static Comparator<Card> comparator(String sortKey) {
        return switch (sortKey) {
            case "priority" -> Comparator.comparingInt(Card::getPriority).reversed();
            case "due" -> Comparator.comparing(Card::getDueDate,
                Comparator.nullsLast(Comparator.<LocalDate>naturalOrder()));
            default -> null;
        };
    }

    /** 列の条件で並び替える。同じ値のカードは今の順番のまま。フリーなら何もしない。 */
    private void applySort(Long columnId) {
        String sortKey = findColumn(columnId).getSortKey();
        if (sortKey == null) return;
        List<Card> list = new ArrayList<>(cards.findByColumnIdOrderBySortOrderAscIdAsc(columnId));
        list.sort(comparator(sortKey));
        saveOrder(list);
    }

    private void renumber(Long columnId) {
        saveOrder(cards.findByColumnIdOrderBySortOrderAscIdAsc(columnId));
    }

    private void saveOrder(List<Card> list) {
        for (int i = 0; i < list.size(); i++) list.get(i).setSortOrder(i);
        cards.saveAll(list);
    }
}
