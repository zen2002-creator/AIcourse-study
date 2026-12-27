package com.example.taskapp;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** カードの読み取り（検索・1件取得）と書き込み（追加・編集・移動・完了・削除）。DB の状態に依存する検証と、返す形への変換を受け持つ。 */
@Service
@Transactional(readOnly = true)
public class CardService {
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
        if (cond.labelColor() != null) checkColor(cond.labelColor());
        Map<String, String> names = labels();
        return cards.findAll(toSpec(cond), Sort.by("sortOrder", "id")).stream()
            .map(c -> CardResponse.of(c, names)).toList();
    }

    public CardResponse get(Long id) {
        return CardResponse.of(find(id), labels());
    }

    /** 全カードを列ごとに分ける（列内は並び順どおり）。 */
    public Map<Long, List<CardResponse>> byColumn() {
        Map<String, String> names = labels();
        return cards.findAll(Sort.by("sortOrder", "id")).stream()
            .map(c -> CardResponse.of(c, names))
            .collect(Collectors.groupingBy(CardResponse::columnId));
    }

    /** 名前を登録した色の一覧（色→名前）。 */
    public Map<String, String> labels() {
        return labelColors.findAll().stream()
            .collect(Collectors.toMap(LabelColor::getColor, LabelColor::getName));
    }

    // ---- 書き込み ----

    @Transactional
    public CardResponse add(NewCard req) {
        if (!columns.existsById(req.columnId())) throw new InvalidRequestException("列が存在しません");
        int next = Math.toIntExact(cards.countByColumnId(req.columnId()));
        Card card = new Card(req.columnId(), req.title(), next);
        card.setDueDate(req.dueDate());
        applyLabel(card, req.labelColor(), req.label());
        card.setDescription(req.description());
        if (req.priority() != null) card.setPriority(req.priority());
        Card saved = cards.save(card);
        applySort(saved.getColumnId());
        return CardResponse.of(saved, labels());
    }

    @Transactional
    public void edit(Long id, CardEdit req) {
        Card card = find(id);
        card.setTitle(req.title());
        card.setDueDate(req.dueDate()); // null なら期限を消去
        applyLabel(card, req.labelColor(), req.label()); // 色も名前も空ならラベルを消去
        if (req.priority() != null) card.setPriority(req.priority()); // 省略時は今の値のまま
        card.setDescription(req.description()); // null なら説明文を消去
        applySort(card.getColumnId());
    }

    /** カードを別の列（または同じ列の別の位置）へ移し、移動先の順番を振り直す。 */
    @Transactional
    public void move(Long id, Long columnId, int position) {
        Card card = find(id);
        if (columnId == null || !columns.existsById(columnId)) throw new InvalidRequestException("列が存在しません");
        Long oldColumn = card.getColumnId();
        List<Card> target = new ArrayList<>(inOrder(columnId));
        boolean sameColumn = oldColumn.equals(columnId);
        // 移動前の位置（別の列から来た場合は -1）
        int oldPos = target.stream().map(Card::getId).toList().indexOf(id);
        target.removeIf(k -> k.getId().equals(id));
        int pos = Math.max(0, Math.min(position, target.size()));
        card.setColumnId(columnId);
        target.add(pos, card);
        number(target);
        if (!sameColumn) {
            number(inOrder(oldColumn));
            applySort(columnId); // 別の列からの移動は、移動先の条件で位置を決める
        } else if (pos != oldPos) {
            findColumn(columnId).setSortKey(null); // 手動で入れ替えたらフリー
        }
    }

    @Transactional
    public void setDone(Long id, boolean done) {
        find(id).setDone(done);
    }

    @Transactional
    public void delete(Long id) {
        Card card = find(id);
        Long col = card.getColumnId();
        cards.delete(card);
        cards.flush();
        number(inOrder(col));
    }

    /** 列の条件で並び替える。同じ値のカードは今の順番のまま。フリーなら何もしない。 */
    @Transactional
    public void applySort(Long columnId) {
        SortKey.from(findColumn(columnId).getSortKey()).ifPresent(key -> {
            List<Card> list = new ArrayList<>(inOrder(columnId));
            list.sort(key.comparator());
            number(list);
        });
    }

    /** 列を削除する前に、中のカードを消す。 */
    @Transactional
    public void deleteInColumn(Long columnId) {
        cards.deleteAll(inOrder(columnId));
    }

    private List<Card> inOrder(Long columnId) {
        return cards.findByColumnIdOrderBySortOrderAscIdAsc(columnId);
    }

    /** 0 からの連番を振る。管理中のエンティティなので、変更はコミット時に保存される。 */
    private static void number(List<Card> list) {
        for (int i = 0; i < list.size(); i++) list.get(i).setSortOrder(i);
    }

    // ---- 検証・変換 ----

    private Card find(Long id) {
        return cards.findById(id).orElseThrow(() -> new NotFoundException("カードが見つかりません"));
    }

    private BoardColumn findColumn(Long id) {
        return columns.findById(id).orElseThrow(() -> new NotFoundException("列が見つかりません"));
    }

    private static void checkColor(String color) {
        if (!ColorKey.exists(color)) throw new InvalidRequestException("ラベルの色が正しくありません");
    }

    /**
     * カードのラベルを決める。色があれば、名前の指定はその色の名前の登録・変更になる（同じ色の全カードに反映）。
     * 色なしの文字は、カードに以前からあるラベルをそのまま残す場合だけ受け付ける。
     */
    private void applyLabel(Card card, String color, String name) {
        if (color == null) {
            if (name != null && !name.equals(card.getLabel())) {
                throw new InvalidRequestException("ラベルは色を選んで付けてください");
            }
        } else {
            checkColor(color);
            if (name != null) {
                // カードが色を参照する（外部キー）ので、先に書き込む
                labelColors.saveAndFlush(new LabelColor(color, name));
            } else if (!labelColors.existsById(color)) {
                throw new InvalidRequestException("新しい色にはラベル名を入力してください");
            }
        }
        card.setLabelColor(color);
        card.setLabel(color == null ? name : null);
    }

    private static Specification<Card> toSpec(CardSearchCondition cond) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (cond.q() != null && !cond.q().isBlank()) {
                String like = "%" + cond.q().trim().toLowerCase(Locale.ROOT)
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
