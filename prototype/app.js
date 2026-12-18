// 画面確認用プロトタイプ。保存は localStorage で代用（本番はRDB）。
const COLUMNS = [
  { id: "todo", label: "未着手" },
  { id: "doing", label: "作業中" },
  { id: "done", label: "完了" },
];
const KEY = "task-prototype";

let cards = load();
let draggingId = null;

function load() {
  try {
    const saved = JSON.parse(localStorage.getItem(KEY));
    if (Array.isArray(saved)) return saved;
  } catch (e) {}
  return [
    { id: 1, name: "要件を確認する", column: "todo", checked: false },
    { id: 2, name: "画面を作る", column: "doing", checked: false },
    { id: 3, name: "要件定義書を書く", column: "done", checked: true },
  ];
}

function save() {
  localStorage.setItem(KEY, JSON.stringify(cards));
  render();
}

function addCard(column, name) {
  name = name.trim();
  if (!name) return; // 空欄は追加しない
  const id = cards.reduce((m, c) => Math.max(m, c.id), 0) + 1;
  cards.push({ id, name, column, checked: false });
  save();
}

function render() {
  const board = document.getElementById("board");
  board.innerHTML = "";
  for (const col of COLUMNS) {
    const colEl = document.createElement("section");
    colEl.className = "column";

    const h = document.createElement("h2");
    h.textContent = col.label;
    colEl.appendChild(h);

    const list = document.createElement("div");
    list.className = "cards";
    list.addEventListener("dragover", (e) => { e.preventDefault(); list.classList.add("drag-over"); });
    list.addEventListener("dragleave", () => list.classList.remove("drag-over"));
    list.addEventListener("drop", (e) => {
      e.preventDefault();
      list.classList.remove("drag-over");
      const card = cards.find((c) => c.id === draggingId);
      if (card && card.column !== col.id) { card.column = col.id; save(); }
    });

    for (const card of cards.filter((c) => c.column === col.id)) {
      const el = document.createElement("div");
      el.className = "card" + (card.checked ? " done" : "");
      el.draggable = true;
      el.addEventListener("dragstart", () => { draggingId = card.id; el.classList.add("dragging"); });
      el.addEventListener("dragend", () => { draggingId = null; el.classList.remove("dragging"); });

      const cb = document.createElement("input");
      cb.type = "checkbox";
      cb.checked = card.checked;
      cb.addEventListener("change", () => { card.checked = cb.checked; save(); });

      const name = document.createElement("span");
      name.className = "name";
      name.textContent = card.name;

      const del = document.createElement("button");
      del.textContent = "削除";
      del.addEventListener("click", () => { cards = cards.filter((c) => c.id !== card.id); save(); });

      el.append(cb, name, del);
      list.appendChild(el);
    }
    colEl.appendChild(list);

    const form = document.createElement("form");
    form.className = "add-form";
    const input = document.createElement("input");
    input.placeholder = "タスク名";
    const btn = document.createElement("button");
    btn.textContent = "追加";
    form.append(input, btn);
    form.addEventListener("submit", (e) => { e.preventDefault(); addCard(col.id, input.value); });
    colEl.appendChild(form);

    board.appendChild(colEl);
  }
}

render();
