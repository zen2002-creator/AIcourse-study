package com.example.taskapp;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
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

/** カードの読み取り（検索・1件取得）。条件の検証と、返す形への変換を受け持つ。 */
@Service
@Transactional(readOnly = true)
public class CardService {
    private static final Set<String> COLORS = Set.of("blue", "green", "purple", "pink", "sky");

    private final CardRepository cards;
    private final LabelColorRepository labelColors;

    public CardService(CardRepository cards, LabelColorRepository labelColors) {
        this.cards = cards;
        this.labelColors = labelColors;
    }

    public List<CardResponse> search(CardSearchCondition cond) {
        if (cond.priority() != null && (cond.priority() < 1 || cond.priority() > 3)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "優先度は1〜3で指定してください");
        }
        if (cond.labelColor() != null && !COLORS.contains(cond.labelColor())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ラベルの色が正しくありません");
        }
        Map<String, String> names = colorNames();
        return cards.findAll(toSpec(cond), Sort.by("sortOrder", "id")).stream()
            .map(c -> CardResponse.of(c, names)).toList();
    }

    public CardResponse get(Long id) {
        Card card = cards.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "カードが見つかりません"));
        return CardResponse.of(card, colorNames());
    }

    private Map<String, String> colorNames() {
        return labelColors.findAll().stream()
            .collect(Collectors.toMap(LabelColor::getColor, LabelColor::getName));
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
