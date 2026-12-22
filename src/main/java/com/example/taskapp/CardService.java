package com.example.taskapp;

import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** カードの読み取り（検索・1件取得）と書き込み（追加・編集・移動・完了・削除）。条件の検証と、返す形への変換を受け持つ。 */
@Service
@Transactional(readOnly = true)
public class CardService {
    private static final Set<String> COLORS = Set.of("blue", "green", "purple", "pink", "sky");

    private final CardRepository cards;
    private final BoardColumnRepository columns;
    private final LabelColorRepository labelColors;

    public CardService(CardRepository cards, BoardColumnRepository columns, LabelColorRepository labelColors) {
        this.cards = cards;
        this.columns = columns;
        this.labelColors = labelColors;
    }

    // ---- 読み取り ----

    public List<CardResponse> search(CardSearchCondition cond) {
        checkPriority(cond.priority());
        if (cond.labelColor() != null && !COLORS.contains(cond.labelColor())) {
            throw badRequest("ラベルの色が正しくありません");
        }
        Map<String, String> names = labels();
        return cards.findAll(toSpec(cond), Sort.by("sortOrder", "id")).stream()
            .map(c -> CardResponse.of(c, names)).toList();
    }

    public CardResponse get(Long id) {
        return CardResponse.of(find(id), labels());
    }

    /** 列の中のカード（並び順どおり）。 */
    public List<CardResponse> inColumn(Long columnId, Map<String, String> names) {
        return cards.findByColumnIdOrderBySortOrderAscIdAsc(columnId).stream()
            .map(c -> CardResponse.of(c, names)).toList();
    }

    /** 名前を登録した色の一覧（色→名前）。 */
    public Map<String, String> labels() {
        return labelColors.findAll().stream()
            .collect(Collectors.toMap(LabelColor::getColor, LabelColor::getName));
    }

    // ---- 書き込み ----

    @Transactional
    public CardResponse add(Long columnId, String title, LocalDate dueDate, String label, String labelColor,
                            String description, Integer priority) {
        String checkedTitle = cardTitle(title);
        if (columnId == null || !columns.existsById(columnId)) throw badRequest("列が存在しません");
        int next = cards.findByColumnIdOrderBySortOrderAscIdAsc(columnId).size();
        Card card = new Card(columnId, checkedTitle, next);
        card.setDueDate(dueDate);
        applyLabel(card, labelColor, label);
        card.setDescription(cardDescription(description));
        card.setPriority(cardPriority(priority, card.getPriority()));
        Card saved = cards.save(card);
        applySort(saved.getColumnId());
        return CardResponse.of(saved, labels());
    }

    @Transactional
    public void edit(Long id, String title, LocalDate dueDate, String label, String labelColor,
                     String description, Integer priority) {
        Card card = find(id);
        card.setTitle(cardTitle(title));
        card.setDueDate(dueDate); // null なら期限を消去
        applyLabel(card, labelColor, label); // 色も名前も空ならラベルを消去
        card.setPriority(cardPriority(priority, card.getPriority()));
        card.setDescription(cardDescription(description)); // 空なら説明文を消去
        cards.save(card);
        applySort(card.getColumnId());
    }

    /** カードを別の列（または同じ列の別の位置）へ移し、移動先の順番を振り直す。 */
    @Transactional
    public void move(Long id, Long columnId, int position) {
        Card card = find(id);
        if (columnId == null || !columns.existsById(columnId)) throw badRequest("列が存在しません");
        Long oldColumn = card.getColumnId();
        List<Card> target = new ArrayList<>(cards.findByColumnIdOrderBySortOrderAscIdAsc(columnId));
        boolean sameColumn = oldColumn.equals(columnId);
        // 移動前の位置（別の列から来た場合は -1）
        int oldPos = target.stream().map(Card::getId).toList().indexOf(id);
        target.removeIf(k -> k.getId().equals(id));
        int pos = Math.max(0, Math.min(position, target.size()));
        card.setColumnId(columnId);
        target.add(pos, card);
        for (int i = 0; i < target.size(); i++) target.get(i).setSortOrder(i);
        cards.saveAll(target);
        if (!sameColumn) {
            renumber(oldColumn);
            applySort(columnId); // 別の列からの移動は、移動先の条件で位置を決める
        } else if (pos != oldPos) {
            findColumn(columnId).setSortKey(null); // 手動で入れ替えたらフリー
        }
    }

    @Transactional
    public void setDone(Long id, boolean done) {
        Card card = find(id);
        card.setDone(done);
        cards.save(card);
    }

    @Transactional
    public void delete(Long id) {
        Card card = find(id);
        Long col = card.getColumnId();
        cards.delete(card);
        cards.flush();
        renumber(col);
    }

    // ---- 並び替え ----

    /** 知っている並び替え条件か。 */
    public static boolean isSortKey(String sortKey) {
        return comparator(sortKey) != null;
    }

    /** 列の条件で並び替える。同じ値のカードは今の順番のまま。フリーなら何もしない。 */
    @Transactional
    public void applySort(Long columnId) {
        String sortKey = findColumn(columnId).getSortKey();
        if (sortKey == null) return;
        List<Card> list = new ArrayList<>(cards.findByColumnIdOrderBySortOrderAscIdAsc(columnId));
        list.sort(comparator(sortKey));
        saveOrder(list);
    }

    /** 列の中の順番を 0 からの連番に振り直す。 */
    @Transactional
    public void renumber(Long columnId) {
        saveOrder(cards.findByColumnIdOrderBySortOrderAscIdAsc(columnId));
    }

    /** 列を削除する前に、中のカードを消す。 */
    @Transactional
    public void deleteInColumn(Long columnId) {
        cards.deleteAll(cards.findByColumnIdOrderBySortOrderAscIdAsc(columnId));
    }

    private void saveOrder(List<Card> list) {
        for (int i = 0; i < list.size(); i++) list.get(i).setSortOrder(i);
        cards.saveAll(list);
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

    // ---- 検証・変換 ----

    private Card find(Long id) {
        return cards.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "カードが見つかりません"));
    }

    private BoardColumn findColumn(Long id) {
        return columns.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "列が見つかりません"));
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static String cardTitle(String value) {
        String title = value == null ? "" : value.trim();
        if (title.isEmpty() || title.length() > 200) throw badRequest("タスク名は1〜200文字で入力してください");
        return title;
    }

    private static String cardDescription(String value) {
        return optionalText(value, 200, "説明文は200文字以内で入力してください");
    }

    /** 任意の入力。前後の空白を除き、空なら null。長すぎれば 400。 */
    private static String optionalText(String value, int max, String error) {
        String text = value == null ? "" : value.trim();
        if (text.length() > max) throw badRequest(error);
        return text.isEmpty() ? null : text;
    }

    private static void checkPriority(Integer value) {
        if (value != null && (value < 1 || value > 3)) throw badRequest("優先度は1〜3で指定してください");
    }

    /** 省略（null）のときは今の値のまま。 */
    private static int cardPriority(Integer value, int current) {
        if (value == null) return current;
        checkPriority(value);
        return value;
    }

    /**
     * カードのラベルを決める。色があれば、名前の指定はその色の名前の登録・変更になる（同じ色の全カードに反映）。
     * 色なしの文字は、カードに以前からあるラベルをそのまま残す場合だけ受け付ける。
     */
    private void applyLabel(Card card, String color, String value) {
        String name = optionalText(value, 20, "ラベルは20文字以内で入力してください");
        if (color == null) {
            if (name != null && !name.equals(card.getLabel())) throw badRequest("ラベルは色を選んで付けてください");
        } else if (!COLORS.contains(color)) {
            throw badRequest("ラベルの色が正しくありません");
        } else if (name != null) {
            labelColors.save(new LabelColor(color, name));
        } else if (!labelColors.existsById(color)) {
            throw badRequest("新しい色にはラベル名を入力してください");
        }
        card.setLabelColor(color);
        card.setLabel(color == null ? name : null);
    }

    private static Specification<Card> toSpec(CardSearchCondition cond) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (cond.q() != null && !cond.q().isBlank()) {
                String like = "%" + cond.q().trim().toLowerCase()
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                ps.add(cb.or(
                    cb.like(cb.lower(root.get("title")), like, '\\'),
                    cb.like(cb.lower(cb.coalesce(root.<String>get("description"), "")), like, '\\')));
            }
            if (cond.columnId() != null) ps.add(cb.equal(root.get("columnId"), cond.columnId()));
            if (cond.done() != null) ps.add(cb.equal(root.get("done"), cond.done()));
            if (cond.priority() != null) ps.add(cb.equal(root.get("priority"), cond.priority()));
            if (cond.labelColor() != null) ps.add(cb.equal(root.get("labelColor"), cond.labelColor()));
            if (cond.dueBefore() != null) ps.add(cb.lessThanOrEqualTo(root.get("dueDate"), cond.dueBefore()));
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
